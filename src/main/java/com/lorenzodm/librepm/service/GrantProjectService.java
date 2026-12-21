package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.request.CreateProjectRequest;
import com.lorenzodm.librepm.api.dto.request.InstantiateTemplateRequest;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.core.entity.GrantVocabulary.*;
import com.lorenzodm.librepm.repository.*;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Supplier;

/**
 * A project started from an awarded grant call: made from a template when one is named, it receives the call with its
 * requirements, the awarded amount and co-financing as funding sources, the reporting periods with a reminder before
 * each due date, and the approved budget lines as a draft budget.
 * <p>
 * The request is the same whether the call is one of LibrePM's or comes from another app of the suite; only the title
 * is required. Its origin ({@code app}, {@code type}, {@code id}) makes the call idempotent: asking again with the same
 * origin returns the project already started. Amounts are decimal text or numbers with at most two decimals.
 */
@Service
@Transactional
public class GrantProjectService {

    /** The origin given to a project started from one of LibrePM's own calls. */
    public static final String LOCAL_APP = "librepm";
    public static final String LOCAL_TYPE = "grant_call";

    private static final Set<String> ORIGIN_TYPES = Set.of("grant_call", "application");
    private static final int REPORT_REMINDER_DAYS = 14;
    private static final int MAX_NAME = 200;

    private final ProjectService projects;
    private final TemplateInstantiationService templates;
    private final GrantCallRepository calls;
    private final CallRequirementRepository requirements;
    private final ReportingPeriodRepository periods;
    private final ObligationRecordRepository obligations;
    private final FundingSourceRepository funding;
    private final FinanceBudgetService budgets;
    private final ProjectAccess access;

    public GrantProjectService(ProjectService projects, TemplateInstantiationService templates, GrantCallRepository calls,
                               CallRequirementRepository requirements, ReportingPeriodRepository periods,
                               ObligationRecordRepository obligations, FundingSourceRepository funding,
                               FinanceBudgetService budgets, ProjectAccess access) {
        this.projects = projects;
        this.templates = templates;
        this.calls = calls;
        this.requirements = requirements;
        this.periods = periods;
        this.obligations = obligations;
        this.funding = funding;
        this.budgets = budgets;
        this.access = access;
    }

    /** One of LibrePM's awarded calls: its fields and requirements go into the request, its id is the origin. */
    public Map<String, Object> startFromCall(String actor, GrantCall call, List<Map<String, Object>> callRequirements,
                                             String templateId, String projectName) {
        Map<String, Object> request = new HashMap<>();
        request.put("title", call.getTitle());
        request.put("projectName", projectName);
        request.put("templateId", templateId);
        request.put("description", call.getDescription());
        request.put("referenceCode", call.getReferenceCode());
        request.put("issuer", call.getIssuer());
        request.put("awardedAmount", call.getAwardedAmount());
        request.put("cofinancingAmount", call.getCofinancingAmount());
        request.put("currency", call.getCurrency());
        request.put("startDate", call.getStartDate() != null ? call.getStartDate().toString() : null);
        request.put("endDate", call.getEndDate() != null ? call.getEndDate().toString() : null);
        request.put("requirements", callRequirements);
        request.put("origin", Map.of("app", LOCAL_APP, "type", LOCAL_TYPE, "id", call.getId(),
                "code", Objects.requireNonNullElse(call.getReferenceCode(), ""), "label", call.getTitle()));
        return start(actor, request);
    }

    /**
     * Runs a start outside its transaction: when two requests for the same origin arrive together, the second one
     * meets the unique origin only as it commits, and gets a conflict to retry instead of a server error.
     */
    public static Map<String, Object> once(Supplier<Map<String, Object>> start) {
        try {
            return start.get();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("A project is already being started from this call: try again");
        }
    }

    /** Starts the project, or returns the one already started from the same origin. */
    public Map<String, Object> start(String actor, Map<String, Object> request) {
        Spec spec = Spec.of(request);
        if (spec.origin != null) {
            Optional<GrantCall> earlier = calls.findByOriginAppAndOriginTypeAndOriginId(spec.origin.app, spec.origin.type, spec.origin.id);
            if (earlier.isPresent()) {
                if (!access.reads(actor, earlier.get().getProjectId())) {
                    throw new ConflictException("A project was already started from this call: ask its owner to add you to it");
                }
                return result(earlier.get(), false);
            }
        }
        Project project = spec.templateId != null
                ? templates.instantiate(actor, spec.templateId, new InstantiateTemplateRequest(spec.projectName, spec.description, null, null, null))
                : projects.create(actor, new CreateProjectRequest(spec.projectName, spec.description, null, null, null, null, null, null, null, null));
        String projectId = project.getId();

        GrantCall call = new GrantCall();
        call.setProjectId(projectId);
        call.setTitle(spec.title);
        call.setDescription(spec.description);
        call.setStatus(CallStatus.AWARDED.name());
        call.setReferenceCode(spec.referenceCode);
        call.setIssuer(spec.issuer);
        call.setCurrency(spec.currency);
        call.setAwardedAmount(money(spec.awarded));
        call.setCofinancingAmount(money(spec.cofinancing));
        call.setStartDate(spec.startDate);
        call.setEndDate(spec.endDate);
        if (spec.origin != null) {
            call.setOriginApp(spec.origin.app);
            call.setOriginType(spec.origin.type);
            call.setOriginId(spec.origin.id);
            call.setOriginCode(spec.origin.code);
            call.setOriginLabel(spec.origin.label);
        }
        // Written now, so that a second start of the same origin meets the unique index inside once().
        call = calls.saveAndFlush(call);

        int order = 0;
        for (Map<String, Object> source : spec.requirements) {
            CallRequirement requirement = new CallRequirement();
            requirement.setCallId(call.getId());
            requirement.setDescription(RequestValues.text(source.get("description"), "description"));
            requirement.setRequirementType(RequestValues.optionalChoice(RequirementType.class, source.get("requirementType")));
            requirement.setMandatory(source.get("mandatory") == null || RequestValues.flag(source.get("mandatory"), "mandatory"));
            requirement.setIsMet(RequestValues.flag(source.get("isMet"), "isMet"));
            requirement.setEvidenceNote(RequestValues.optionalText(source.get("evidenceNote"), "evidenceNote"));
            requirement.setSortOrder(order++);
            requirements.save(requirement);
        }

        for (Period source : spec.periods) {
            ReportingPeriod period = new ReportingPeriod();
            period.setProjectId(projectId);
            period.setName(source.from + " – " + source.to);
            period.setPeriodStart(source.from);
            period.setPeriodEnd(source.to);
            period.setDueDate(source.dueOn);
            period.setStatus(ReportingStatus.UPCOMING.name());
            periods.save(period);
            if (source.dueOn != null) {
                ObligationRecord report = new ObligationRecord();
                report.setProjectId(projectId);
                report.setTitle(period.getName());
                report.setType(ObligationType.REPORTING.name());
                report.setStatus(ObligationStatus.PENDING.name());
                report.setDeadline(source.dueOn);
                report.setRemindDaysBefore(REPORT_REMINDER_DAYS);
                obligations.save(report);
            }
        }

        addFunding(projectId, spec, spec.awarded, "GRANT");
        addFunding(projectId, spec, spec.cofinancing, "CO_FUNDING");

        if (!spec.lines.isEmpty()) {
            ProjectBudget budget = budgets.create(actor, projectId, Map.of("name", spec.title, "currency", spec.currency));
            for (Line source : spec.lines) {
                Map<String, Object> line = new HashMap<>();
                line.put("name", source.label);
                line.put("category", "MISC");
                line.put("plannedAmount", source.amount.doubleValue());
                if (source.code != null) line.put("description", source.code);
                budgets.createLine(actor, budget, line, null, null);
            }
        }
        return result(call, true);
    }

    private void addFunding(String projectId, Spec spec, BigDecimal amount, String type) {
        if (amount == null) return;
        FundingSource source = new FundingSource();
        source.setProjectId(projectId);
        source.setName(spec.title);
        source.setType(type);
        source.setTotalAmount(amount.doubleValue());
        source.setCurrency(spec.currency);
        funding.save(source);
    }

    private static Double money(BigDecimal amount) {
        return amount == null ? null : amount.doubleValue();
    }

    private static Map<String, Object> result(GrantCall call, boolean created) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("projectId", call.getProjectId());
        m.put("callId", call.getId());
        m.put("created", created);
        return m;
    }

    /** The origin of a call as a suite reference, or null for a call entered by hand. */
    public static Map<String, Object> origin(GrantCall call) {
        if (call.getOriginId() == null) return null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("schema", 1);
        m.put("app", call.getOriginApp());
        m.put("type", call.getOriginType());
        m.put("id", call.getOriginId());
        m.put("code", call.getOriginCode());
        m.put("label", call.getOriginLabel());
        return m;
    }

    // ---- the request, validated in full before anything is written ----

    private record Origin(String app, String type, String id, String code, String label) { }

    private record Period(LocalDate from, LocalDate to, LocalDate dueOn) { }

    private record Line(String code, String label, BigDecimal amount) { }

    private record Spec(String title, String projectName, String templateId, String description, String referenceCode,
                        String issuer, BigDecimal awarded, BigDecimal cofinancing, String currency, LocalDate startDate,
                        LocalDate endDate, List<Map<String, Object>> requirements, List<Period> periods, List<Line> lines,
                        Origin origin) {

        static Spec of(Map<String, Object> r) {
            String title = RequestValues.text(r.get("title"), "title");
            String projectName = Objects.requireNonNullElse(RequestValues.optionalText(r.get("projectName"), "projectName"), title);
            if (projectName.length() > MAX_NAME) throw new BadRequestException("The project name is longer than " + MAX_NAME + " characters");
            LocalDate start = date(r.get("startDate"));
            LocalDate end = date(r.get("endDate"));
            RequestValues.range(start, end);
            return new Spec(title, projectName,
                    RequestValues.optionalText(r.get("templateId"), "templateId"),
                    RequestValues.optionalText(r.get("description"), "description"),
                    RequestValues.optionalText(r.get("referenceCode"), "referenceCode"),
                    RequestValues.optionalText(r.get("issuer"), "issuer"),
                    amount(r.get("awardedAmount")), amount(r.get("cofinancingAmount")),
                    r.get("currency") == null ? "EUR" : RequestValues.currency(r.get("currency")),
                    start, end, maps(r.get("requirements"), "requirements"),
                    maps(r.get("reportingPeriods"), "reportingPeriods").stream().map(Spec::period).toList(),
                    maps(r.get("budgetLines"), "budgetLines").stream().map(Spec::line).toList(),
                    origin(r.get("origin")));
        }

        private static BigDecimal amount(Object value) {
            return value == null || value instanceof String text && text.isBlank() ? null : RequestValues.decimal(value);
        }

        private static LocalDate date(Object value) {
            return value == null || value instanceof String text && text.isBlank() ? null : RequestValues.date(value);
        }

        @SuppressWarnings("unchecked")
        private static List<Map<String, Object>> maps(Object value, String field) {
            if (value == null) return List.of();
            if (!(value instanceof List<?> list) || list.stream().anyMatch(item -> !(item instanceof Map))) {
                throw new BadRequestException(field + " must be a list of objects");
            }
            return (List<Map<String, Object>>) list;
        }

        private static Period period(Map<String, Object> p) {
            LocalDate from = RequestValues.date(p.get("from"));
            LocalDate to = RequestValues.date(p.get("to"));
            RequestValues.range(from, to);
            return new Period(from, to, date(p.get("dueOn")));
        }

        private static Line line(Map<String, Object> l) {
            String code = RequestValues.optionalText(l.get("code"), "code");
            String label = RequestValues.optionalText(l.get("label"), "label");
            if (label == null && code == null) throw new BadRequestException("A budget line needs a label or a code");
            return new Line(code, label != null ? label : code, RequestValues.decimal(l.get("amount")));
        }

        private static Origin origin(Object value) {
            if (value == null) return null;
            if (!(value instanceof Map<?, ?> o)) throw new BadRequestException("origin must be an object");
            String app = RequestValues.text(o.get("app"), "origin.app").toLowerCase(Locale.ROOT);
            if (!app.matches("[a-z][a-z0-9_-]{1,31}")) throw new BadRequestException("Invalid origin.app: " + app);
            String type = RequestValues.text(o.get("type"), "origin.type");
            if (!ORIGIN_TYPES.contains(type)) throw new BadRequestException("Invalid origin.type: use grant_call or application");
            String id = RequestValues.text(o.get("id"), "origin.id");
            if (id.length() > 191) throw new BadRequestException("origin.id is too long");
            return new Origin(app, type, id, RequestValues.optionalText(o.get("code"), "origin.code"),
                    RequestValues.optionalText(o.get("label"), "origin.label"));
        }
    }
}
