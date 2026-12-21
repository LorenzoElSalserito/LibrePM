package com.lorenzodm.librepm.service;

import static com.lorenzodm.librepm.service.TransferValues.instant;
import static com.lorenzodm.librepm.service.TransferValues.date;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.core.entity.GrantVocabulary.*;
import com.lorenzodm.librepm.repository.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/**
 * A project's grants and stakeholders in the workspace export: calls with requirements and submissions, obligations,
 * reporting periods, stakeholders, partners, and the sponsors and donors the project sees with its commitments and
 * donations. People, attachments, deliverables and budget lines are not carried on these records, because those of
 * another workspace are not the same. The import is tolerant: what cannot be read is skipped with a warning, and an
 * unknown value falls back to the default.
 */
@Service
public class GrantTransfer {

    private final GrantCallRepository calls;
    private final CallRequirementRepository requirements;
    private final SubmissionPackageRepository submissions;
    private final ObligationRecordRepository obligations;
    private final ReportingPeriodRepository periods;
    private final StakeholderRepository stakeholders;
    private final PartnerOrganisationRepository partners;
    private final SponsorRepository sponsors;
    private final SponsorCommitmentRepository commitments;
    private final DonorRepository donors;
    private final DonationRepository donations;

    public GrantTransfer(GrantCallRepository calls, CallRequirementRepository requirements,
                         SubmissionPackageRepository submissions, ObligationRecordRepository obligations,
                         ReportingPeriodRepository periods, StakeholderRepository stakeholders,
                         PartnerOrganisationRepository partners, SponsorRepository sponsors,
                         SponsorCommitmentRepository commitments, DonorRepository donors, DonationRepository donations) {
        this.calls = calls;
        this.requirements = requirements;
        this.submissions = submissions;
        this.obligations = obligations;
        this.periods = periods;
        this.stakeholders = stakeholders;
        this.partners = partners;
        this.sponsors = sponsors;
        this.commitments = commitments;
        this.donors = donors;
        this.donations = donations;
    }

    // =========== EXPORT ===========

    /** The grants and stakeholders of a project, or an empty map when it has none. */
    public Map<String, Object> export(String projectId) {
        Map<String, Object> out = new LinkedHashMap<>();
        List<Map<String, Object>> callList = new ArrayList<>();
        for (GrantCall c : calls.findByProjectIdOrderByDeadlineAsc(projectId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", c.getTitle());
            m.put("description", c.getDescription());
            m.put("issuer", c.getIssuer());
            m.put("referenceCode", c.getReferenceCode());
            m.put("status", c.getStatus());
            m.put("deadline", string(c.getDeadline()));
            m.put("budgetAvailable", c.getBudgetAvailable());
            m.put("awardedAmount", c.getAwardedAmount());
            m.put("cofinancingAmount", c.getCofinancingAmount());
            m.put("startDate", string(c.getStartDate()));
            m.put("endDate", string(c.getEndDate()));
            m.put("currency", c.getCurrency());
            m.put("url", c.getUrl());
            m.put("notes", c.getNotes());
            m.put("origin", GrantProjectService.origin(c));
            m.put("requirements", requirements.findByCallIdOrderBySortOrderAsc(c.getId()).stream().map(r -> {
                Map<String, Object> rm = new LinkedHashMap<>();
                rm.put("ref", r.getId());
                rm.put("description", r.getDescription());
                rm.put("requirementType", r.getRequirementType());
                rm.put("mandatory", !Boolean.FALSE.equals(r.getMandatory()));
                rm.put("isMet", Boolean.TRUE.equals(r.getIsMet()));
                rm.put("evidenceNote", r.getEvidenceNote());
                return rm;
            }).toList());
            m.put("submissions", submissions.findByCallIdOrderByCreatedAtDesc(c.getId()).stream().map(s -> {
                Map<String, Object> sm = new LinkedHashMap<>();
                sm.put("status", s.getStatus());
                sm.put("submittedAt", s.getSubmittedAt() == null ? null : s.getSubmittedAt().toString());
                sm.put("notes", s.getNotes());
                return sm;
            }).toList());
            callList.add(m);
        }
        put(out, "calls", callList);
        put(out, "obligations", obligations.findByProjectIdOrderByDeadlineAsc(projectId).stream().map(o -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", o.getTitle());
            m.put("description", o.getDescription());
            m.put("type", o.getType());
            m.put("status", o.getStatus());
            m.put("deadline", string(o.getDeadline()));
            m.put("remindDaysBefore", o.getRemindDaysBefore());
            m.put("notes", o.getNotes());
            return m;
        }).toList());
        put(out, "reportingPeriods", periods.findByProjectIdOrderByDueDateAsc(projectId).stream().map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", p.getName());
            m.put("periodStart", string(p.getPeriodStart()));
            m.put("periodEnd", string(p.getPeriodEnd()));
            m.put("dueDate", string(p.getDueDate()));
            m.put("status", p.getStatus());
            m.put("notes", p.getNotes());
            return m;
        }).toList());
        put(out, "stakeholders", stakeholders.findByProjectIdOrderByNameAsc(projectId).stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", s.getName());
            m.put("organization", s.getOrganization());
            m.put("roleDescription", s.getRoleDescription());
            m.put("influenceLevel", s.getInfluenceLevel());
            m.put("interestLevel", s.getInterestLevel());
            m.put("engagementStrategy", s.getEngagementStrategy());
            m.put("channel", s.getChannel());
            m.put("notes", s.getNotes());
            return m;
        }).toList());
        put(out, "partners", partners.findByProjectIdOrderByNameAsc(projectId).stream().map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", p.getName());
            m.put("country", p.getCountry());
            m.put("roleInProject", p.getRoleInProject());
            m.put("contactPerson", p.getContactPerson());
            m.put("contactEmail", p.getContactEmail());
            m.put("budgetShare", p.getBudgetShare());
            m.put("notes", p.getNotes());
            return m;
        }).toList());
        List<SponsorCommitment> projectCommitments = commitments.findByProjectIdOrderBySponsorIdAsc(projectId);
        put(out, "sponsors", sponsors.findVisibleInProject(projectId).stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", s.getName());
            m.put("organization", s.getOrganization());
            m.put("email", s.getEmail());
            m.put("contactPerson", s.getContactPerson());
            m.put("type", s.getType());
            m.put("notes", s.getNotes());
            m.put("commitments", projectCommitments.stream().filter(c -> s.getId().equals(c.getSponsorId())).map(c -> {
                Map<String, Object> cm = new LinkedHashMap<>();
                cm.put("description", c.getDescription());
                cm.put("committedAmount", c.getCommittedAmount());
                cm.put("currency", c.getCurrency());
                cm.put("status", c.getStatus());
                cm.put("agreementDate", string(c.getAgreementDate()));
                return cm;
            }).toList());
            return m;
        }).toList());
        List<Donation> projectDonations = donations.findByProjectIdOrderByDonationDateDesc(projectId);
        put(out, "donors", donors.findVisibleInProject(projectId).stream().map(d -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", d.getName());
            m.put("organization", d.getOrganization());
            m.put("email", d.getEmail());
            m.put("phone", d.getPhone());
            m.put("type", d.getType());
            m.put("notes", d.getNotes());
            m.put("donations", projectDonations.stream().filter(x -> d.getId().equals(x.getDonorId())).map(x -> {
                Map<String, Object> xm = new LinkedHashMap<>();
                xm.put("amount", x.getAmount());
                xm.put("currency", x.getCurrency());
                xm.put("donationDate", string(x.getDonationDate()));
                xm.put("isRestricted", Boolean.TRUE.equals(x.getIsRestricted()));
                xm.put("restrictionDescription", x.getRestrictionDescription());
                xm.put("notes", x.getNotes());
                return xm;
            }).toList());
            return m;
        }).toList());
        return out;
    }

    private static void put(Map<String, Object> out, String key, List<?> list) {
        if (!list.isEmpty()) out.put(key, list);
    }

    private static String string(LocalDate date) {
        return date == null ? null : date.toString();
    }

    // =========== IMPORT ===========

    /** {@code requirementIds} receives, for each requirement brought in, its reference in the file and its new id. */
    public void importInto(String projectId, String projectName, JsonNode grants, Map<String, String> requirementIds, List<String> warnings) {
        if (grants == null || !grants.isObject()) return;
        for (JsonNode cn : iterable(grants.get("calls"))) {
            String title = text(cn, "title");
            if (title == null) {
                warnings.add("A grant call without a title was skipped in project '" + projectName + "'");
                continue;
            }
            GrantCall c = new GrantCall();
            c.setProjectId(projectId);
            c.setTitle(title);
            c.setDescription(text(cn, "description"));
            c.setIssuer(text(cn, "issuer"));
            c.setReferenceCode(text(cn, "referenceCode"));
            c.setStatus(choice(CallStatus.class, text(cn, "status"), CallStatus.IDENTIFIED));
            c.setDeadline(date(text(cn, "deadline")));
            c.setBudgetAvailable(amount(cn, "budgetAvailable"));
            c.setAwardedAmount(amount(cn, "awardedAmount"));
            c.setCofinancingAmount(amount(cn, "cofinancingAmount"));
            c.setStartDate(date(text(cn, "startDate")));
            c.setEndDate(date(text(cn, "endDate")));
            if (c.getStartDate() != null && c.getEndDate() != null && c.getEndDate().isBefore(c.getStartDate())) c.setEndDate(null);
            c.setCurrency(currency(text(cn, "currency")));
            c.setUrl(text(cn, "url"));
            c.setNotes(text(cn, "notes"));
            origin(c, cn.get("origin"), projectName, warnings);
            c = calls.save(c);
            int order = 0;
            for (JsonNode rn : iterable(cn.get("requirements"))) {
                String description = text(rn, "description");
                if (description == null) continue;
                CallRequirement r = new CallRequirement();
                r.setCallId(c.getId());
                r.setDescription(description);
                r.setRequirementType(optionalChoice(RequirementType.class, text(rn, "requirementType")));
                r.setMandatory(rn.path("mandatory").asBoolean(true));
                r.setIsMet(rn.path("isMet").asBoolean(false));
                r.setEvidenceNote(text(rn, "evidenceNote"));
                r.setSortOrder(order++);
                r = requirements.save(r);
                if (text(rn, "ref") != null) requirementIds.put(text(rn, "ref"), r.getId());
            }
            for (JsonNode sn : iterable(cn.get("submissions"))) {
                SubmissionPackage s = new SubmissionPackage();
                s.setCallId(c.getId());
                s.setSubmittedAt(instant(text(sn, "submittedAt")));
                s.setStatus(choice(SubmissionStatus.class, text(sn, "status"),
                        s.getSubmittedAt() != null ? SubmissionStatus.SUBMITTED : SubmissionStatus.DRAFT));
                s.setNotes(text(sn, "notes"));
                submissions.save(s);
            }
        }
        for (JsonNode on : iterable(grants.get("obligations"))) {
            String title = text(on, "title");
            if (title == null) {
                warnings.add("An obligation without a title was skipped in project '" + projectName + "'");
                continue;
            }
            ObligationRecord o = new ObligationRecord();
            o.setProjectId(projectId);
            o.setTitle(title);
            o.setDescription(text(on, "description"));
            o.setType(optionalChoice(ObligationType.class, text(on, "type")));
            o.setStatus(choice(ObligationStatus.class, text(on, "status"), ObligationStatus.PENDING));
            o.setDeadline(date(text(on, "deadline")));
            int days = on.path("remindDaysBefore").asInt(-1);
            o.setRemindDaysBefore(on.hasNonNull("remindDaysBefore") && days >= 0 && days <= 365 ? days : null);
            o.setNotes(text(on, "notes"));
            obligations.save(o);
        }
        for (JsonNode pn : iterable(grants.get("reportingPeriods"))) {
            String name = text(pn, "name");
            LocalDate start = date(text(pn, "periodStart"));
            LocalDate end = date(text(pn, "periodEnd"));
            if (name == null || start == null || end == null || end.isBefore(start)) {
                warnings.add("A reporting period without a name or valid dates was skipped in project '" + projectName + "'");
                continue;
            }
            ReportingPeriod p = new ReportingPeriod();
            p.setProjectId(projectId);
            p.setName(name);
            p.setPeriodStart(start);
            p.setPeriodEnd(end);
            p.setDueDate(date(text(pn, "dueDate")));
            p.setStatus(choice(ReportingStatus.class, text(pn, "status"), ReportingStatus.UPCOMING));
            p.setNotes(text(pn, "notes"));
            periods.save(p);
        }
        for (JsonNode sn : iterable(grants.get("stakeholders"))) {
            String name = text(sn, "name");
            if (name == null) continue;
            Stakeholder s = new Stakeholder();
            s.setProjectId(projectId);
            s.setName(name);
            s.setOrganization(text(sn, "organization"));
            s.setRoleDescription(text(sn, "roleDescription"));
            s.setInfluenceLevel(choice(InfluenceLevel.class, text(sn, "influenceLevel"), InfluenceLevel.MEDIUM));
            s.setInterestLevel(choice(InterestLevel.class, text(sn, "interestLevel"), InterestLevel.MEDIUM));
            s.setEngagementStrategy(text(sn, "engagementStrategy"));
            s.setChannel(optionalChoice(Channel.class, text(sn, "channel")));
            s.setNotes(text(sn, "notes"));
            stakeholders.save(s);
        }
        for (JsonNode pn : iterable(grants.get("partners"))) {
            String name = text(pn, "name");
            if (name == null) continue;
            PartnerOrganisation p = new PartnerOrganisation();
            p.setProjectId(projectId);
            p.setName(name);
            p.setCountry(text(pn, "country"));
            p.setRoleInProject(choice(PartnerRole.class, text(pn, "roleInProject"), PartnerRole.PARTNER));
            p.setContactPerson(text(pn, "contactPerson"));
            p.setContactEmail(text(pn, "contactEmail"));
            p.setBudgetShare(amount(pn, "budgetShare"));
            p.setNotes(text(pn, "notes"));
            partners.save(p);
        }
        for (JsonNode sn : iterable(grants.get("sponsors"))) {
            String name = text(sn, "name");
            if (name == null) continue;
            Sponsor s = new Sponsor();
            s.setProjectId(projectId);
            s.setName(name);
            s.setOrganization(text(sn, "organization"));
            s.setEmail(text(sn, "email"));
            s.setContactPerson(text(sn, "contactPerson"));
            s.setType(choice(SupporterType.class, text(sn, "type"), SupporterType.CORPORATE));
            s.setNotes(text(sn, "notes"));
            s = sponsors.save(s);
            for (JsonNode cn : iterable(sn.get("commitments"))) {
                SponsorCommitment c = new SponsorCommitment();
                c.setSponsorId(s.getId());
                c.setProjectId(projectId);
                c.setDescription(text(cn, "description"));
                c.setCommittedAmount(amount(cn, "committedAmount"));
                c.setCurrency(currency(text(cn, "currency")));
                c.setStatus(choice(CommitmentStatus.class, text(cn, "status"), CommitmentStatus.PROPOSED));
                c.setAgreementDate(date(text(cn, "agreementDate")));
                commitments.save(c);
            }
        }
        for (JsonNode dn : iterable(grants.get("donors"))) {
            String name = text(dn, "name");
            if (name == null) continue;
            Donor d = new Donor();
            d.setProjectId(projectId);
            d.setName(name);
            d.setOrganization(text(dn, "organization"));
            d.setEmail(text(dn, "email"));
            d.setPhone(text(dn, "phone"));
            d.setType(choice(SupporterType.class, text(dn, "type"), SupporterType.INDIVIDUAL));
            d.setNotes(text(dn, "notes"));
            d = donors.save(d);
            for (JsonNode xn : iterable(dn.get("donations"))) {
                Double value = amount(xn, "amount");
                if (value == null) {
                    warnings.add("A donation without an amount was skipped in project '" + projectName + "'");
                    continue;
                }
                Donation x = new Donation();
                x.setDonorId(d.getId());
                x.setProjectId(projectId);
                x.setAmount(value);
                x.setCurrency(currency(text(xn, "currency")));
                x.setDonationDate(date(text(xn, "donationDate")));
                x.setIsRestricted(xn.path("isRestricted").asBoolean(false));
                x.setRestrictionDescription(text(xn, "restrictionDescription"));
                x.setNotes(text(xn, "notes"));
                donations.save(x);
            }
        }
    }

    /**
     * A call that came from another app keeps its origin, unless that origin is already in this workspace. One that
     * came from a call of this workspace loses it: the ids of the file are not those of the new records.
     */
    private void origin(GrantCall c, JsonNode on, String projectName, List<String> warnings) {
        if (on == null || !on.isObject()) return;
        String app = text(on, "app");
        String type = text(on, "type");
        String id = text(on, "id");
        if (app == null || type == null || id == null || GrantProjectService.LOCAL_APP.equals(app)) return;
        if (calls.findByOriginAppAndOriginTypeAndOriginId(app, type, id).isPresent()) {
            warnings.add("Grant call '" + c.getTitle() + "' of project '" + projectName
                    + "' was imported without its origin: another call already comes from it");
            return;
        }
        c.setOriginApp(app);
        c.setOriginType(type);
        c.setOriginId(id);
        c.setOriginCode(text(on, "code"));
        c.setOriginLabel(text(on, "label"));
    }

    private static Iterable<JsonNode> iterable(JsonNode node) {
        return node != null && node.isArray() ? node : List.of();
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() || value.asText().isBlank() ? null : value.asText().trim();
    }

    private static Double amount(JsonNode node, String field) {
        if (!node.hasNonNull(field)) return null;
        double value = node.get(field).asDouble(-1);
        return Double.isFinite(value) && value >= 0 ? value : null;
    }

    private static String currency(String value) {
        return value != null && value.matches("[A-Za-z]{3}") ? value.toUpperCase(Locale.ROOT) : "EUR";
    }

    private static <E extends Enum<E>> String choice(Class<E> type, String value, E fallback) {
        String known = optionalChoice(type, value);
        return known != null ? known : fallback.name();
    }

    private static <E extends Enum<E>> String optionalChoice(Class<E> type, String value) {
        if (value == null) return null;
        for (E constant : type.getEnumConstants()) if (constant.name().equalsIgnoreCase(value)) return constant.name();
        return null;
    }

}
