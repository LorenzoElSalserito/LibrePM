package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.core.entity.GrantVocabulary.*;
import com.lorenzodm.librepm.repository.*;
import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.GrantProjectService;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.WatcherService;
import com.lorenzodm.librepm.service.events.ActivityEvent;
import org.springframework.context.ApplicationEventPublisher;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Grant calls, their eligibility requirements and submissions, obligations and reporting periods of a project.
 * Every route requires the caller's identity and GRANT_* permission; child resources must belong to the project.
 */
@RestController
@Transactional
@ChecksOwnPermissions(reads = true)
@RequestMapping("/api/projects/{projectId}/grants")
public class GrantsController {

    private static final String GRANT_READ = "GRANT_READ";
    private static final String GRANT_WRITE = "GRANT_WRITE";
    private static final int MAX_REMINDER_DAYS = 365;

    private final GrantCallRepository callRepo;
    private final CallRequirementRepository reqRepo;
    private final SubmissionPackageRepository subRepo;
    private final ObligationRecordRepository oblRepo;
    private final ReportingPeriodRepository rpRepo;
    private final BudgetLineRepository lineRepo;
    private final ProjectBudgetRepository budgetRepo;
    private final GrantProjectService starter;
    private final ProjectAccess access;
    private final WatcherService watchers;
    private final ApplicationEventPublisher events;

    public GrantsController(GrantCallRepository callRepo, CallRequirementRepository reqRepo,
                            SubmissionPackageRepository subRepo, ObligationRecordRepository oblRepo,
                            ReportingPeriodRepository rpRepo, BudgetLineRepository lineRepo,
                            ProjectBudgetRepository budgetRepo, GrantProjectService starter, ProjectAccess access,
                            WatcherService watchers, ApplicationEventPublisher events) {
        this.watchers = watchers;
        this.events = events;
        this.callRepo = callRepo;
        this.reqRepo = reqRepo;
        this.subRepo = subRepo;
        this.oblRepo = oblRepo;
        this.rpRepo = rpRepo;
        this.lineRepo = lineRepo;
        this.budgetRepo = budgetRepo;
        this.starter = starter;
        this.access = access;
    }

    private GrantCall call(String projectId, String callId) {
        return access.owned(callRepo.findById(callId), GrantCall::getProjectId, projectId, "Grant call");
    }

    private CallRequirement requirement(String projectId, String callId, String reqId) {
        call(projectId, callId);
        return access.owned(reqRepo.findById(reqId), CallRequirement::getCallId, callId, "Requirement");
    }

    private SubmissionPackage submission(String projectId, String callId, String subId) {
        call(projectId, callId);
        return access.owned(subRepo.findById(subId), SubmissionPackage::getCallId, callId, "Submission");
    }

    private ObligationRecord obligation(String projectId, String oblId) {
        return access.owned(oblRepo.findById(oblId), ObligationRecord::getProjectId, projectId, "Obligation");
    }

    private ReportingPeriod period(String projectId, String rpId) {
        return access.owned(rpRepo.findById(rpId), ReportingPeriod::getProjectId, projectId, "Reporting period");
    }

    /** A budget line id stored on an obligation: empty clears it, otherwise the line must be in a budget of the project. */
    private String budgetLineId(Object id, String projectId) {
        String value = RequestValues.optionalText(id, "linkedBudgetLineId");
        if (value == null) return null;
        access.owned(lineRepo.findById(value),
                l -> budgetRepo.findById(l.getBudgetId()).map(ProjectBudget::getProjectId).orElse(null), projectId, "Budget line");
        return value;
    }

    // =========== GRANT CALLS ===========

    @GetMapping("/calls")
    public ResponseEntity<List<Map<String, Object>>> listCalls(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, GRANT_READ);
        List<GrantCall> calls = callRepo.findByProjectIdOrderByDeadlineAsc(projectId);
        Map<String, String> started = startedProjects(actor, calls.stream().map(GrantCall::getId).toList());
        return ResponseEntity.ok(calls.stream().map(c -> callToMap(c, started.get(c.getId()))).toList());
    }

    /** For each call, the project started from it, when the reader may see that project. */
    private Map<String, String> startedProjects(String actor, List<String> callIds) {
        return callRepo.findByOriginAppAndOriginTypeAndOriginIdIn(GrantProjectService.LOCAL_APP,
                        GrantProjectService.LOCAL_TYPE, callIds).stream()
                .filter(c -> access.reads(actor, c.getProjectId()))
                .collect(Collectors.toMap(GrantCall::getOriginId, GrantCall::getProjectId, (a, b) -> a));
    }

    @PostMapping("/calls")
    public ResponseEntity<Map<String, Object>> createCall(@CurrentUser String actor,
            @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GRANT_WRITE);
        GrantCall c = new GrantCall();
        c.setProjectId(projectId);
        c.setTitle(RequestValues.text(body.get("title"), "title"));
        c.setStatus(CallStatus.IDENTIFIED.name());
        c.setCurrency("EUR");
        applyCall(c, body);
        return ResponseEntity.ok(callToMap(callRepo.save(c), null));
    }

    @PutMapping("/calls/{callId}")
    public ResponseEntity<Map<String, Object>> updateCall(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String callId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GRANT_WRITE);
        GrantCall c = call(projectId, callId);
        if (body.containsKey("title")) c.setTitle(RequestValues.text(body.get("title"), "title"));
        applyCall(c, body);
        c.setUpdatedAt(Instant.now());
        GrantCall saved = callRepo.save(c);
        watchers.changed(actor, projectId, Watcher.Kind.GRANT_CALL, saved.getId(), saved.getTitle());
        return ResponseEntity.ok(callToMap(saved, startedProjects(actor, List.of(c.getId())).get(c.getId())));
    }

    private void applyCall(GrantCall c, Map<String, Object> body) {
        if (body.containsKey("description")) c.setDescription(RequestValues.optionalText(body.get("description"), "description"));
        if (body.containsKey("issuer")) c.setIssuer(RequestValues.optionalText(body.get("issuer"), "issuer"));
        if (body.containsKey("referenceCode")) c.setReferenceCode(RequestValues.optionalText(body.get("referenceCode"), "referenceCode"));
        if (body.containsKey("status")) c.setStatus(RequestValues.choice(CallStatus.class, body.get("status")).name());
        if (body.containsKey("deadline")) c.setDeadline(optionalDate(body.get("deadline")));
        if (body.containsKey("budgetAvailable")) c.setBudgetAvailable(RequestValues.optionalAmount(body.get("budgetAvailable")));
        if (body.containsKey("awardedAmount")) c.setAwardedAmount(RequestValues.optionalAmount(body.get("awardedAmount")));
        if (body.containsKey("cofinancingAmount")) c.setCofinancingAmount(RequestValues.optionalAmount(body.get("cofinancingAmount")));
        if (body.containsKey("startDate")) c.setStartDate(optionalDate(body.get("startDate")));
        if (body.containsKey("endDate")) c.setEndDate(optionalDate(body.get("endDate")));
        if (body.containsKey("currency")) c.setCurrency(RequestValues.currency(body.get("currency")));
        if (body.containsKey("url")) c.setUrl(RequestValues.optionalText(body.get("url"), "url"));
        if (body.containsKey("notes")) c.setNotes(RequestValues.optionalText(body.get("notes"), "notes"));
        RequestValues.range(c.getStartDate(), c.getEndDate());
    }

    /** A call goes with its requirements and submissions. */
    @DeleteMapping("/calls/{callId}")
    public ResponseEntity<Void> deleteCall(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String callId) {
        access.require(actor, projectId, GRANT_WRITE);
        GrantCall c = call(projectId, callId);
        reqRepo.deleteByCallId(c.getId());
        subRepo.deleteByCallId(c.getId());
        callRepo.delete(c);
        watchers.deleted(Watcher.Kind.GRANT_CALL, c.getId());
        return ResponseEntity.noContent().build();
    }

    /**
     * A new project from an awarded call, made from a template when one is named: it carries the call, its
     * requirements and its awarded amount as funding. Only people who may change grants start it; starting the
     * same call again opens the project already made.
     */
    @PostMapping("/calls/{callId}/start-project")
    public ResponseEntity<Map<String, Object>> startProject(@CurrentUser String actor, @PathVariable String projectId,
            @PathVariable String callId, @RequestBody(required = false) Map<String, Object> body) {
        access.require(actor, projectId, GRANT_WRITE);
        GrantCall c = call(projectId, callId);
        if (!CallStatus.AWARDED.name().equals(c.getStatus())) throw new ConflictException("Only an awarded call can start a project");
        Map<String, Object> options = body == null ? Map.of() : body;
        List<Map<String, Object>> requirements = reqRepo.findByCallIdOrderBySortOrderAsc(c.getId()).stream()
                .map(this::reqToMap).toList();
        String templateId = RequestValues.optionalText(options.get("templateId"), "templateId");
        String projectName = RequestValues.optionalText(options.get("projectName"), "projectName");
        return ResponseEntity.ok(GrantProjectService.once(() -> starter.startFromCall(actor, c, requirements, templateId, projectName)));
    }

    // =========== ELIGIBILITY REQUIREMENTS ===========

    @GetMapping("/calls/{callId}/requirements")
    public ResponseEntity<List<Map<String, Object>>> listRequirements(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String callId) {
        access.require(actor, projectId, GRANT_READ);
        return ResponseEntity.ok(reqRepo.findByCallIdOrderBySortOrderAsc(call(projectId, callId).getId())
                .stream().map(this::reqToMap).toList());
    }

    /** Eligible when every mandatory requirement is met; the missing ones are listed. */
    @GetMapping("/calls/{callId}/eligibility")
    public ResponseEntity<Map<String, Object>> eligibility(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String callId) {
        access.require(actor, projectId, GRANT_READ);
        return ResponseEntity.ok(eligibilityOf(call(projectId, callId).getId()));
    }

    private Map<String, Object> eligibilityOf(String callId) {
        List<CallRequirement> all = reqRepo.findByCallIdOrderBySortOrderAsc(callId);
        List<CallRequirement> mandatory = all.stream().filter(r -> !Boolean.FALSE.equals(r.getMandatory())).toList();
        List<Map<String, Object>> missing = mandatory.stream().filter(r -> !Boolean.TRUE.equals(r.getIsMet()))
                .map(r -> Map.<String, Object>of("id", r.getId(), "description", r.getDescription())).toList();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("eligible", missing.isEmpty());
        m.put("mandatory", mandatory.size());
        m.put("mandatoryMet", mandatory.size() - missing.size());
        m.put("optional", all.size() - mandatory.size());
        m.put("optionalMet", all.stream().filter(r -> Boolean.FALSE.equals(r.getMandatory()) && Boolean.TRUE.equals(r.getIsMet())).count());
        m.put("missing", missing);
        return m;
    }

    @PostMapping("/calls/{callId}/requirements")
    public ResponseEntity<Map<String, Object>> createRequirement(@CurrentUser String actor, @PathVariable String projectId,
            @PathVariable String callId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GRANT_WRITE);
        CallRequirement r = new CallRequirement();
        r.setCallId(call(projectId, callId).getId());
        r.setDescription(RequestValues.text(body.get("description"), "description"));
        r.setSortOrder(body.get("sortOrder") != null ? RequestValues.integer(body.get("sortOrder"), "sortOrder")
                : reqRepo.findByCallIdOrderBySortOrderAsc(callId).size());
        applyRequirement(r, body);
        return ResponseEntity.ok(reqToMap(reqRepo.save(r)));
    }

    @PutMapping("/calls/{callId}/requirements/{reqId}")
    public ResponseEntity<Map<String, Object>> updateRequirement(@CurrentUser String actor, @PathVariable String projectId,
            @PathVariable String callId, @PathVariable String reqId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GRANT_WRITE);
        CallRequirement r = requirement(projectId, callId, reqId);
        if (body.containsKey("description")) r.setDescription(RequestValues.text(body.get("description"), "description"));
        if (body.containsKey("sortOrder")) r.setSortOrder(RequestValues.integer(body.get("sortOrder"), "sortOrder"));
        applyRequirement(r, body);
        return ResponseEntity.ok(reqToMap(reqRepo.save(r)));
    }

    private static void applyRequirement(CallRequirement r, Map<String, Object> body) {
        if (body.containsKey("requirementType")) r.setRequirementType(RequestValues.optionalChoice(RequirementType.class, body.get("requirementType")));
        if (body.containsKey("isMet")) r.setIsMet(RequestValues.flag(body.get("isMet"), "isMet"));
        if (body.containsKey("mandatory")) r.setMandatory(body.get("mandatory") == null || RequestValues.flag(body.get("mandatory"), "mandatory"));
        if (body.containsKey("evidenceNote")) r.setEvidenceNote(RequestValues.optionalText(body.get("evidenceNote"), "evidenceNote"));
    }

    @DeleteMapping("/calls/{callId}/requirements/{reqId}")
    public ResponseEntity<Void> deleteRequirement(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String callId, @PathVariable String reqId) {
        access.require(actor, projectId, GRANT_WRITE);
        reqRepo.delete(requirement(projectId, callId, reqId));
        return ResponseEntity.noContent().build();
    }

    // =========== SUBMISSIONS ===========

    @GetMapping("/calls/{callId}/submissions")
    public ResponseEntity<List<Map<String, Object>>> listSubmissions(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String callId) {
        access.require(actor, projectId, GRANT_READ);
        return ResponseEntity.ok(subRepo.findByCallIdOrderByCreatedAtDesc(call(projectId, callId).getId())
                .stream().map(this::subToMap).toList());
    }

    /** A submission starts as a draft. */
    @PostMapping("/calls/{callId}/submissions")
    public ResponseEntity<Map<String, Object>> createSubmission(@CurrentUser String actor, @PathVariable String projectId,
            @PathVariable String callId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GRANT_WRITE);
        SubmissionPackage s = new SubmissionPackage();
        s.setCallId(call(projectId, callId).getId());
        s.setStatus(SubmissionStatus.DRAFT.name());
        s.setNotes(RequestValues.optionalText(body.get("notes"), "notes"));
        return ResponseEntity.ok(subToMap(subRepo.save(s)));
    }

    /**
     * A draft changes freely and is sent only when the call's mandatory requirements are met: who sends it and when
     * are recorded, and a call still being prepared becomes submitted. A sent submission can only be withdrawn; a
     * withdrawn one no longer changes.
     */
    @PutMapping("/calls/{callId}/submissions/{subId}")
    public ResponseEntity<Map<String, Object>> updateSubmission(@CurrentUser String actor, @PathVariable String projectId,
            @PathVariable String callId, @PathVariable String subId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GRANT_WRITE);
        SubmissionPackage s = submission(projectId, callId, subId);
        SubmissionStatus current = submissionStatus(s);
        SubmissionStatus next = body.containsKey("status") ? RequestValues.choice(SubmissionStatus.class, body.get("status")) : current;
        if (current == SubmissionStatus.WITHDRAWN || current == SubmissionStatus.SUBMITTED
                && (next != SubmissionStatus.WITHDRAWN || body.containsKey("notes"))) {
            throw new ConflictException("A sent submission can only be withdrawn, and a withdrawn one no longer changes");
        }
        if (current == SubmissionStatus.DRAFT && next == SubmissionStatus.WITHDRAWN) {
            throw new ConflictException("Only a sent submission can be withdrawn: delete the draft instead");
        }
        if (body.containsKey("notes")) s.setNotes(RequestValues.optionalText(body.get("notes"), "notes"));
        if (current == SubmissionStatus.DRAFT && next == SubmissionStatus.SUBMITTED) {
            if (!Boolean.TRUE.equals(eligibilityOf(s.getCallId()).get("eligible"))) {
                throw new ConflictException("Mandatory requirements of the call are not met yet");
            }
            s.setSubmittedAt(Instant.now());
            s.setSubmittedBy(actor);
            GrantCall c = call(projectId, callId);
            if (Set.of("IDENTIFIED", "EVALUATING", "PREPARING").contains(c.getStatus())) {
                c.setStatus(CallStatus.SUBMITTED.name());
                c.setUpdatedAt(Instant.now());
                callRepo.save(c);
            }
        }
        s.setStatus(next.name());
        return ResponseEntity.ok(subToMap(subRepo.save(s)));
    }

    /** Submissions saved before the closed set: a sent one counts as sent, any other as a draft. */
    private static SubmissionStatus submissionStatus(SubmissionPackage s) {
        for (SubmissionStatus status : SubmissionStatus.values()) if (status.name().equals(s.getStatus())) return status;
        return s.getSubmittedAt() != null ? SubmissionStatus.SUBMITTED : SubmissionStatus.DRAFT;
    }

    /** Only a submission that was never sent can be deleted. */
    @DeleteMapping("/calls/{callId}/submissions/{subId}")
    public ResponseEntity<Void> deleteSubmission(@CurrentUser String actor, @PathVariable String projectId,
            @PathVariable String callId, @PathVariable String subId) {
        access.require(actor, projectId, GRANT_WRITE);
        SubmissionPackage s = submission(projectId, callId, subId);
        if (s.getSubmittedAt() != null) throw new ConflictException("A sent submission stays on record: withdraw it instead");
        subRepo.delete(s);
        return ResponseEntity.noContent().build();
    }

    // =========== OBLIGATIONS ===========

    @GetMapping("/obligations")
    public ResponseEntity<List<Map<String, Object>>> listObligations(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, GRANT_READ);
        return ResponseEntity.ok(oblRepo.findByProjectIdOrderByDeadlineAsc(projectId)
                .stream().map(this::oblToMap).toList());
    }

    @PostMapping("/obligations")
    public ResponseEntity<Map<String, Object>> createObligation(@CurrentUser String actor,
            @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GRANT_WRITE);
        ObligationRecord o = new ObligationRecord();
        o.setProjectId(projectId);
        o.setTitle(RequestValues.text(body.get("title"), "title"));
        o.setStatus(ObligationStatus.PENDING.name());
        applyObligation(o, body, projectId);
        return ResponseEntity.ok(oblToMap(oblRepo.save(o)));
    }

    @PutMapping("/obligations/{oblId}")
    public ResponseEntity<Map<String, Object>> updateObligation(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String oblId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GRANT_WRITE);
        ObligationRecord o = obligation(projectId, oblId);
        if (body.containsKey("title")) o.setTitle(RequestValues.text(body.get("title"), "title"));
        applyObligation(o, body, projectId);
        return ResponseEntity.ok(oblToMap(oblRepo.save(o)));
    }

    /** A new deadline or a new advance notice makes the reminder due again. */
    private void applyObligation(ObligationRecord o, Map<String, Object> body, String projectId) {
        LocalDate deadline = o.getDeadline();
        Integer days = o.getRemindDaysBefore();
        if (body.containsKey("description")) o.setDescription(RequestValues.optionalText(body.get("description"), "description"));
        if (body.containsKey("type")) o.setType(RequestValues.optionalChoice(ObligationType.class, body.get("type")));
        if (body.containsKey("status")) o.setStatus(RequestValues.choice(ObligationStatus.class, body.get("status")).name());
        if (body.containsKey("deadline")) o.setDeadline(optionalDate(body.get("deadline")));
        if (body.containsKey("remindDaysBefore")) o.setRemindDaysBefore(reminderDays(body.get("remindDaysBefore")));
        if (body.containsKey("responsibleUserId")) o.setResponsibleUserId(access.memberId(body.get("responsibleUserId"), projectId));
        if (body.containsKey("linkedDeliverableId")) o.setLinkedDeliverableId(access.deliverableId(body.get("linkedDeliverableId"), projectId));
        if (body.containsKey("linkedBudgetLineId")) o.setLinkedBudgetLineId(budgetLineId(body.get("linkedBudgetLineId"), projectId));
        if (body.containsKey("notes")) o.setNotes(RequestValues.optionalText(body.get("notes"), "notes"));
        if (!Objects.equals(deadline, o.getDeadline()) || !Objects.equals(days, o.getRemindDaysBefore())) o.setRemindedFor(null);
    }

    private static Integer reminderDays(Object value) {
        if (value == null || value instanceof String text && text.isBlank()) return null;
        int days = RequestValues.integer(value, "remindDaysBefore");
        if (days < 0 || days > MAX_REMINDER_DAYS) throw new BadRequestException(
                "remindDaysBefore must be between 0 and " + MAX_REMINDER_DAYS);
        return days;
    }

    @DeleteMapping("/obligations/{oblId}")
    public ResponseEntity<Void> deleteObligation(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String oblId) {
        access.require(actor, projectId, GRANT_WRITE);
        oblRepo.delete(obligation(projectId, oblId));
        return ResponseEntity.noContent().build();
    }

    // =========== REPORTING PERIODS ===========

    @GetMapping("/reporting-periods")
    public ResponseEntity<List<Map<String, Object>>> listReportingPeriods(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, GRANT_READ);
        return ResponseEntity.ok(rpRepo.findByProjectIdOrderByDueDateAsc(projectId)
                .stream().map(this::rpToMap).toList());
    }

    @PostMapping("/reporting-periods")
    public ResponseEntity<Map<String, Object>> createReportingPeriod(@CurrentUser String actor,
            @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GRANT_WRITE);
        ReportingPeriod rp = new ReportingPeriod();
        rp.setProjectId(projectId);
        rp.setName(RequestValues.text(body.get("name"), "name"));
        rp.setPeriodStart(RequestValues.date(body.get("periodStart")));
        rp.setPeriodEnd(RequestValues.date(body.get("periodEnd")));
        rp.setStatus(ReportingStatus.UPCOMING.name());
        applyPeriod(rp, body, projectId);
        return ResponseEntity.ok(rpToMap(savePeriod(rp, false)));
    }

    @PutMapping("/reporting-periods/{rpId}")
    public ResponseEntity<Map<String, Object>> updateReportingPeriod(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String rpId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GRANT_WRITE);
        ReportingPeriod rp = period(projectId, rpId);
        if (body.containsKey("name")) rp.setName(RequestValues.text(body.get("name"), "name"));
        if (body.containsKey("periodStart")) rp.setPeriodStart(RequestValues.date(body.get("periodStart")));
        if (body.containsKey("periodEnd")) rp.setPeriodEnd(RequestValues.date(body.get("periodEnd")));
        boolean wasSubmitted = submitted(rp);
        applyPeriod(rp, body, projectId);
        return ResponseEntity.ok(rpToMap(savePeriod(rp, wasSubmitted)));
    }

    /** Saves the period; the first time it reaches «submitted» other programs hear of a published report. */
    private ReportingPeriod savePeriod(ReportingPeriod rp, boolean wasSubmitted) {
        ReportingPeriod saved = rpRepo.save(rp);
        if (!wasSubmitted && submitted(saved)) events.publishEvent(new ActivityEvent(ActivityEvent.REPORT_PUBLISHED, saved.getProjectId(), saved.getId()));
        return saved;
    }

    private static boolean submitted(ReportingPeriod rp) {
        return ReportingStatus.SUBMITTED.name().equals(rp.getStatus()) || ReportingStatus.ACCEPTED.name().equals(rp.getStatus());
    }

    private void applyPeriod(ReportingPeriod rp, Map<String, Object> body, String projectId) {
        if (body.containsKey("dueDate")) rp.setDueDate(optionalDate(body.get("dueDate")));
        if (body.containsKey("status")) rp.setStatus(RequestValues.choice(ReportingStatus.class, body.get("status")).name());
        if (body.containsKey("submissionAssetId")) rp.setSubmissionAssetId(access.assetId(body.get("submissionAssetId"), projectId));
        if (body.containsKey("notes")) rp.setNotes(RequestValues.optionalText(body.get("notes"), "notes"));
        RequestValues.range(rp.getPeriodStart(), rp.getPeriodEnd());
    }

    @DeleteMapping("/reporting-periods/{rpId}")
    public ResponseEntity<Void> deleteReportingPeriod(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String rpId) {
        access.require(actor, projectId, GRANT_WRITE);
        rpRepo.delete(period(projectId, rpId));
        return ResponseEntity.noContent().build();
    }

    /** An empty date field clears the date. */
    private static LocalDate optionalDate(Object value) {
        return value instanceof String text && text.isBlank() ? null : RequestValues.optionalDate(value);
    }

    // =========== MAPPERS ===========

    private Map<String, Object> callToMap(GrantCall c, String startedProjectId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("projectId", c.getProjectId());
        m.put("title", c.getTitle());
        m.put("description", c.getDescription());
        m.put("issuer", c.getIssuer());
        m.put("referenceCode", c.getReferenceCode());
        m.put("status", c.getStatus());
        m.put("deadline", c.getDeadline());
        m.put("budgetAvailable", c.getBudgetAvailable());
        m.put("awardedAmount", c.getAwardedAmount());
        m.put("cofinancingAmount", c.getCofinancingAmount());
        m.put("startDate", c.getStartDate());
        m.put("endDate", c.getEndDate());
        m.put("currency", c.getCurrency());
        m.put("url", c.getUrl());
        m.put("notes", c.getNotes());
        m.put("origin", GrantProjectService.origin(c));
        m.put("startedProjectId", startedProjectId);
        m.put("createdAt", c.getCreatedAt());
        m.put("updatedAt", c.getUpdatedAt());
        return m;
    }

    private Map<String, Object> reqToMap(CallRequirement r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("callId", r.getCallId());
        m.put("description", r.getDescription());
        m.put("requirementType", r.getRequirementType());
        m.put("mandatory", !Boolean.FALSE.equals(r.getMandatory()));
        m.put("isMet", Boolean.TRUE.equals(r.getIsMet()));
        m.put("evidenceNote", r.getEvidenceNote());
        m.put("sortOrder", r.getSortOrder());
        return m;
    }

    private Map<String, Object> subToMap(SubmissionPackage s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("callId", s.getCallId());
        m.put("status", s.getStatus());
        m.put("submittedAt", s.getSubmittedAt());
        m.put("submittedBy", s.getSubmittedBy());
        m.put("notes", s.getNotes());
        m.put("createdAt", s.getCreatedAt());
        return m;
    }

    private Map<String, Object> oblToMap(ObligationRecord o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("projectId", o.getProjectId());
        m.put("title", o.getTitle());
        m.put("description", o.getDescription());
        m.put("type", o.getType());
        m.put("deadline", o.getDeadline());
        m.put("remindDaysBefore", o.getRemindDaysBefore());
        m.put("responsibleUserId", o.getResponsibleUserId());
        m.put("status", o.getStatus());
        m.put("overdue", overdue(o));
        m.put("linkedDeliverableId", o.getLinkedDeliverableId());
        m.put("linkedBudgetLineId", o.getLinkedBudgetLineId());
        m.put("notes", o.getNotes());
        m.put("createdAt", o.getCreatedAt());
        return m;
    }

    /** Past its deadline and not completed. */
    public static boolean overdue(ObligationRecord o) {
        return o.getDeadline() != null && o.getDeadline().isBefore(LocalDate.now())
                && !ObligationStatus.COMPLETED.name().equals(o.getStatus());
    }

    private Map<String, Object> rpToMap(ReportingPeriod rp) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rp.getId());
        m.put("projectId", rp.getProjectId());
        m.put("name", rp.getName());
        m.put("periodStart", rp.getPeriodStart());
        m.put("periodEnd", rp.getPeriodEnd());
        m.put("dueDate", rp.getDueDate());
        m.put("status", rp.getStatus());
        m.put("submissionAssetId", rp.getSubmissionAssetId());
        m.put("notes", rp.getNotes());
        return m;
    }
}
