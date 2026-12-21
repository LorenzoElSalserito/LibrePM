package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.AuditEvent;
import com.lorenzodm.librepm.core.entity.ImportExportJob;
import com.lorenzodm.librepm.core.entity.SyncStatus;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.ImportExportJobRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import jakarta.validation.Validator;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Users from a members sheet (the ODS or XLSX template, or a CSV with the same five columns). The file is only read:
 * {@link #preview} validates every row and writes nothing; {@link #importRows} takes the rows as the person corrected
 * them, validates them again against the database of that moment and creates them all or none. Existing profiles are
 * never updated, linked or merged: a username or email already taken blocks its row. No row carries a password.
 * PLACEHOLDER rows become placeholder users; UTENTE_DA_ATTIVARE rows become profiles that cannot be entered until a
 * later activation.
 */
@Service
public class UserImportService {

    public static final List<String> COLUMNS = List.of("username", "displayName", "email", "active", "accountType");
    /** The readable labels of the template's second row, never imported. */
    private static final List<String> LABELS = List.of("username", "nome visualizzato", "email", "attivo (si/no)", "tipo account");
    public static final String PLACEHOLDER = "PLACEHOLDER";
    public static final String TO_ACTIVATE = "UTENTE_DA_ATTIVARE";
    static final int MAX_ROWS = 1000;
    /** No blanks or control characters; the length is checked on its own, with its own message. */
    private static final Pattern USERNAME = Pattern.compile("[^\\s\\p{Cntrl}]+");
    /** The combining accents the unicode_ci collation ignores. Vowel signs of Indic and Thai scripts are letters
     *  there, so they are kept: «काम» and «कम» are two names. */
    private static final Pattern MARKS = Pattern.compile("[\\u0300-\\u036F\\u1AB0-\\u1AFF\\u1DC0-\\u1DFF\\u20D0-\\u20FF\\uFE20-\\uFE2F\\u3099\\u309A]+");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s\\p{Cntrl}]+@[^@\\s\\p{Cntrl}]+\\.[^@\\s\\p{Cntrl}]+");

    /** One row as read or as corrected; {@code row} is its line in the file. */
    public record Row(int row, String username, String displayName, String email, String active, String accountType) { }

    public record Problem(String field, String code) { }

    public record RowReport(int row, String username, String displayName, String email, String active, String accountType,
                            List<Problem> errors, String userId) { }

    public record Report(String sheet, List<RowReport> rows, int valid, int invalid, int imported, String jobId) { }

    /** Raised when a row is not valid at the moment of writing: nothing is written, the report says why. */
    public static class RejectedException extends RuntimeException {
        private final transient Report report;

        public RejectedException(Report report) {
            super("USER_IMPORT_REJECTED");
            this.report = report;
        }

        public Report report() { return report; }
    }

    private final Validator validator;
    private final UserRepository users;
    private final ImportExportJobRepository jobs;
    private final IdempotentOperationService idempotency;
    private final AuditService audit;
    private final ObjectMapper json;

    public UserImportService(UserRepository users, ImportExportJobRepository jobs, IdempotentOperationService idempotency,
                             AuditService audit, ObjectMapper json, Validator validator) {
        this.validator = validator;
        this.users = users;
        this.jobs = jobs;
        this.idempotency = idempotency;
        this.audit = audit;
        this.json = json;
    }

    /** The rows of the file with their problems; nothing is written. */
    @Transactional(readOnly = true)
    public Report preview(String fileName, byte[] data) {
        List<TableReader.Sheet> sheets = TableReader.read(fileName, data);
        TableReader.Sheet sheet = sheets.stream().filter(s -> "members".equalsIgnoreCase(s.name())).findFirst()
                .orElse(sheets.isEmpty() ? null : sheets.get(0));
        if (sheet == null || sheet.rows().isEmpty()) throw new BadRequestException("USER_IMPORT_HEADER");
        List<List<String>> table = sheet.rows();
        int[] at = new int[COLUMNS.size()];
        List<String> header = table.get(0).stream().map(cell -> cell.strip().toLowerCase(Locale.ROOT)).toList();
        for (int i = 0; i < COLUMNS.size(); i++) {
            at[i] = header.indexOf(COLUMNS.get(i).toLowerCase(Locale.ROOT));
            if (at[i] < 0) throw new BadRequestException("USER_IMPORT_HEADER");
        }
        List<Row> rows = new ArrayList<>();
        for (int i = 1; i < table.size(); i++) {
            List<String> cells = table.get(i);
            String[] values = new String[COLUMNS.size()];
            for (int c = 0; c < values.length; c++) values[c] = at[c] < cells.size() ? cells.get(at[c]).strip() : "";
            if (Arrays.stream(values).allMatch(String::isEmpty)) continue;
            if (i == 1 && isLabelRow(values)) continue;
            if (rows.size() >= MAX_ROWS) throw new BadRequestException("USER_IMPORT_TOO_MANY");
            rows.add(new Row(i + 1, values[0], values[1], values[2], values[3], values[4]));
        }
        return check(sheet.name(), rows, 0, null);
    }

    /** Rows corrected in the preview, checked again; nothing is written. */
    @Transactional(readOnly = true)
    public Report verify(List<Row> rows) {
        return check(null, limited(rows).stream().map(UserImportService::strip).toList(), 0, null);
    }

    /**
     * Creates the rows, all or none, after checking them again. With the same key a repeated request returns the
     * first result instead of creating anything twice.
     */
    @Transactional
    public Report importRows(String actorId, List<Row> rows, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) throw new BadRequestException("Idempotency-Key obbligatoria");
        limited(rows);
        User actor = users.findById(actorId).orElseThrow(() -> new ResourceNotFoundException("Utente non trovato"));
        List<Row> clean = rows.stream().map(UserImportService::strip).toList();
        ImportExportJob job = idempotency.execute(actorId, "USER_IMPORT", "users", idempotencyKey, idempotency.hash(clean),
                () -> create(actor, clean), id -> jobs.findById(id).orElseThrow(), ImportExportJob::getId);
        return read(job);
    }

    private ImportExportJob create(User actor, List<Row> rows) {
        Report checked = check(null, rows, 0, null);
        if (checked.invalid() > 0) throw new RejectedException(checked);
        Map<Integer, String> created = new HashMap<>();
        Row current = null;
        try {
            for (Row row : rows) {
                current = row;
                User user = new User();
                user.setUsername(row.username());
                user.setDisplayName(row.displayName());
                user.setEmail(row.email().isEmpty() ? null : row.email());
                user.setActive(active(row.active()));
                boolean placeholder = PLACEHOLDER.equals(row.accountType().toUpperCase(Locale.ROOT));
                user.setGhost(placeholder);
                user.setActivationPending(!placeholder);
                user.setCreatedBy(actor);
                user.setSyncStatus(SyncStatus.LOCAL_ONLY);
                user.setPasswordHash("");
                created.put(row.row(), users.saveAndFlush(user).getId());
            }
        } catch (DataIntegrityViolationException e) {
            // A username or an email taken between the check and the write, or held equal by the database: nothing of
            // this import stays, and the row that could not be saved says so.
            throw new RejectedException(refused(checked, current.row(), e));
        }
        ImportExportJob job = new ImportExportJob();
        job.setUserId(actor.getId());
        job.setJobType(ImportExportJob.JobType.IMPORT_USERS);
        job.setStatus(ImportExportJob.JobStatus.COMPLETED);
        job.setRecordCount(created.size());
        job.setCompletedAt(Instant.now());
        job = jobs.save(job);
        Report report = check(null, rows, created.size(), job.getId(), created);
        job.setResultPayload(write(report));
        jobs.save(job);
        audit.log("User", actor.getId(), AuditEvent.Action.IMPORTED, actor.getId(),
                "{\"users\":" + created.size() + ",\"job\":\"" + job.getId() + "\"}");
        return job;
    }

    /**
     * The checked report with the one row the database refused marked, on the field its unique index names: the name
     * clashed with another row or a profile saved meanwhile, as the database compares names.
     */
    private static Report refused(Report checked, int rowNumber, DataIntegrityViolationException e) {
        String cause = String.valueOf(e.getMostSpecificCause().getMessage()).toLowerCase(Locale.ROOT);
        // MariaDB names the index after the value («Duplicate entry '…' for key 'idx_users_email_u'»); SQLite names the column.
        String index = cause.contains("for key") ? cause.substring(cause.lastIndexOf("for key")) : cause;
        Problem problem = index.contains("email") ? new Problem("email", "EMAIL_CLASH") : new Problem("username", "USERNAME_CLASH");
        List<RowReport> rows = checked.rows().stream().map(r -> r.row() != rowNumber ? r : new RowReport(r.row(), r.username(),
                r.displayName(), r.email(), r.active(), r.accountType(), List.of(problem), null)).toList();
        return new Report(checked.sheet(), rows, checked.valid() - 1, 1, 0, null);
    }

    private Report check(String sheet, List<Row> rows, int imported, String jobId) {
        return check(sheet, rows, imported, jobId, Map.of());
    }

    /** Every row against the rules, the other rows of the file and the profiles already saved. */
    private Report check(String sheet, List<Row> rows, int imported, String jobId, Map<Integer, String> created) {
        Map<String, Integer> usernames = new HashMap<>();
        Map<String, Integer> emails = new HashMap<>();
        for (Row row : rows) {
            usernames.merge(sameName(row.username()), 1, Integer::sum);
            if (!row.email().isEmpty()) emails.merge(sameName(row.email()), 1, Integer::sum);
        }
        List<RowReport> reports = new ArrayList<>();
        int invalid = 0;
        for (Row row : rows) {
            String userId = created.get(row.row());
            List<Problem> errors = userId != null ? List.of() : problems(row, usernames, emails);
            if (!errors.isEmpty()) invalid++;
            String active = row.active().isEmpty() ? "SI" : row.active().toUpperCase(Locale.ROOT);
            String type = row.accountType().toUpperCase(Locale.ROOT);
            reports.add(new RowReport(row.row(), row.username(), row.displayName(), row.email(),
                    validActive(active) ? (active(active) ? "SI" : "NO") : row.active(),
                    List.of(PLACEHOLDER, TO_ACTIVATE).contains(type) ? type : row.accountType(), errors, userId));
        }
        return new Report(sheet, reports, rows.size() - invalid, invalid, imported, jobId);
    }

    /**
     * The form under which the shared database's unique indexes (utf8mb4_unicode_ci) hold two names as one: case in
     * every alphabet, combining accents, full-width letters and ligatures folded, «ß» as «ss». Hyphens and other punctuation still
     * count, as they do there. Whatever the database folds beyond this is caught at the write, on its row.
     */
    static String sameName(String value) {
        String decomposed = Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFKD);
        return MARKS.matcher(decomposed).replaceAll("").toLowerCase(Locale.ROOT).replace("ß", "ss");
    }

    private List<Problem> problems(Row row, Map<String, Integer> usernames, Map<String, Integer> emails) {
        List<Problem> errors = new ArrayList<>();
        String username = row.username();
        if (username.isEmpty()) errors.add(new Problem("username", "USERNAME_REQUIRED"));
        else if (username.length() < 3 || username.length() > 50) errors.add(new Problem("username", "USERNAME_LENGTH"));
        else if (!USERNAME.matcher(username).matches()) errors.add(new Problem("username", "USERNAME_INVALID"));
        else if (usernames.getOrDefault(sameName(username), 0) > 1) errors.add(new Problem("username", "USERNAME_DUPLICATE"));
        else if (users.existsByUsernameIgnoreCase(username)) errors.add(new Problem("username", "USERNAME_TAKEN"));

        if (row.displayName().isEmpty()) errors.add(new Problem("displayName", "DISPLAY_NAME_REQUIRED"));
        else if (row.displayName().length() > 100) errors.add(new Problem("displayName", "DISPLAY_NAME_LENGTH"));

        String email = row.email();
        if (!email.isEmpty()) {
            if (email.length() > 100) errors.add(new Problem("email", "EMAIL_LENGTH"));
            // The profile is saved under the entity's own rule: the dry run applies it too, so a typo such as a final dot
            // is pointed out on its row instead of failing the whole import.
            else if (!EMAIL.matcher(email).matches() || !validator.validateValue(User.class, "email", email).isEmpty()) {
                errors.add(new Problem("email", "EMAIL_INVALID"));
            }
            else if (emails.getOrDefault(sameName(email), 0) > 1) errors.add(new Problem("email", "EMAIL_DUPLICATE"));
            else if (users.existsByEmailIgnoreCase(email)) errors.add(new Problem("email", "EMAIL_TAKEN"));
        }
        if (!row.active().isEmpty() && !validActive(row.active().toUpperCase(Locale.ROOT))) errors.add(new Problem("active", "ACTIVE_INVALID"));
        if (!List.of(PLACEHOLDER, TO_ACTIVATE).contains(row.accountType().toUpperCase(Locale.ROOT))) {
            errors.add(new Problem("accountType", "ACCOUNT_TYPE_INVALID"));
        }
        return errors;
    }

    private static List<Row> limited(List<Row> rows) {
        if (rows == null || rows.isEmpty() || rows.contains(null)) throw new BadRequestException("USER_IMPORT_EMPTY");
        if (rows.size() > MAX_ROWS) throw new BadRequestException("USER_IMPORT_TOO_MANY");
        return rows;
    }

    private static final Set<String> YES = Set.of("SI", "SÌ", "TRUE");
    private static final Set<String> NO = Set.of("NO", "FALSE");

    private static boolean validActive(String value) {
        return YES.contains(value) || NO.contains(value);
    }

    /** Empty means yes, as the template proposes for a new profile. */
    private static boolean active(String value) {
        String v = value.toUpperCase(Locale.ROOT);
        return v.isEmpty() || YES.contains(v);
    }

    private static boolean isLabelRow(String[] values) {
        for (int i = 0; i < values.length; i++) {
            if (!values[i].toLowerCase(Locale.ROOT).equals(LABELS.get(i))) return false;
        }
        return true;
    }

    private static Row strip(Row row) {
        return new Row(row.row(), text(row.username()), text(row.displayName()), text(row.email()), text(row.active()), text(row.accountType()));
    }

    private static String text(String value) {
        return value == null ? "" : value.strip();
    }

    private String write(Report report) {
        try {
            return json.writeValueAsString(report);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private Report read(ImportExportJob job) {
        try {
            return json.readValue(job.getResultPayload(), Report.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
