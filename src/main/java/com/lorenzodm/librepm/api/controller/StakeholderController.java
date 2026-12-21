package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.core.entity.GrantVocabulary.*;
import com.lorenzodm.librepm.repository.*;
import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/**
 * Stakeholders, sponsors with their commitments, donors with their donations, and partner organisations of a project.
 * A sponsor or donor registered by another project is listed when this project records a commitment or donation of
 * theirs, and can be changed only by the project that registered it.
 */
@RestController
@Transactional
@ChecksOwnPermissions(reads = true)
@RequestMapping("/api/projects/{projectId}/stakeholders")
public class StakeholderController {

    private static final String STAKEHOLDER_READ = "STAKEHOLDER_READ";
    private static final String STAKEHOLDER_WRITE = "STAKEHOLDER_WRITE";

    private final StakeholderRepository stakeholderRepo;
    private final SponsorRepository sponsorRepo;
    private final SponsorCommitmentRepository commitRepo;
    private final DonorRepository donorRepo;
    private final DonationRepository donationRepo;
    private final PartnerOrganisationRepository partnerRepo;
    private final ProjectAccess access;

    public StakeholderController(StakeholderRepository stakeholderRepo, SponsorRepository sponsorRepo,
                                 SponsorCommitmentRepository commitRepo, DonorRepository donorRepo,
                                 DonationRepository donationRepo, PartnerOrganisationRepository partnerRepo,
                                 ProjectAccess access) {
        this.stakeholderRepo = stakeholderRepo;
        this.sponsorRepo = sponsorRepo;
        this.commitRepo = commitRepo;
        this.donorRepo = donorRepo;
        this.donationRepo = donationRepo;
        this.partnerRepo = partnerRepo;
        this.access = access;
    }

    private String visibleSponsor(String projectId, String sponsorId) {
        return sponsorRepo.findVisibleInProject(projectId).stream().map(Sponsor::getId).filter(id -> id.equals(sponsorId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Sponsor not found in project"));
    }

    private String visibleDonor(String projectId, String donorId) {
        return donorRepo.findVisibleInProject(projectId).stream().map(Donor::getId).filter(id -> id.equals(donorId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Donor not found in project"));
    }

    private static String name(Object value) {
        return RequestValues.text(value, "name");
    }

    private static String text(Map<String, Object> body, String field) {
        return RequestValues.optionalText(body.get(field), field);
    }

    /** An empty date field clears the date. */
    private static LocalDate date(Object value) {
        return value instanceof String text && text.isBlank() ? null : RequestValues.optionalDate(value);
    }

    // =========== STAKEHOLDERS ===========

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listStakeholders(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, STAKEHOLDER_READ);
        return ResponseEntity.ok(stakeholderRepo.findByProjectIdOrderByNameAsc(projectId)
                .stream().map(this::stakeholderToMap).toList());
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createStakeholder(@CurrentUser String actor,
            @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        Stakeholder s = new Stakeholder();
        s.setProjectId(projectId);
        s.setName(name(body.get("name")));
        s.setInfluenceLevel(InfluenceLevel.MEDIUM.name());
        s.setInterestLevel(InterestLevel.MEDIUM.name());
        applyStakeholder(s, body);
        return ResponseEntity.ok(stakeholderToMap(stakeholderRepo.save(s)));
    }

    @PutMapping("/{stakeholderId}")
    public ResponseEntity<Map<String, Object>> updateStakeholder(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String stakeholderId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        Stakeholder s = access.owned(stakeholderRepo.findById(stakeholderId), Stakeholder::getProjectId, projectId, "Stakeholder");
        if (body.containsKey("name")) s.setName(name(body.get("name")));
        applyStakeholder(s, body);
        return ResponseEntity.ok(stakeholderToMap(stakeholderRepo.save(s)));
    }

    private static void applyStakeholder(Stakeholder s, Map<String, Object> body) {
        if (body.containsKey("organization")) s.setOrganization(text(body, "organization"));
        if (body.containsKey("roleDescription")) s.setRoleDescription(text(body, "roleDescription"));
        if (body.containsKey("influenceLevel")) s.setInfluenceLevel(RequestValues.choice(InfluenceLevel.class, body.get("influenceLevel")).name());
        if (body.containsKey("interestLevel")) s.setInterestLevel(RequestValues.choice(InterestLevel.class, body.get("interestLevel")).name());
        if (body.containsKey("engagementStrategy")) s.setEngagementStrategy(text(body, "engagementStrategy"));
        if (body.containsKey("channel")) s.setChannel(RequestValues.optionalChoice(Channel.class, body.get("channel")));
        if (body.containsKey("notes")) s.setNotes(text(body, "notes"));
    }

    @DeleteMapping("/{stakeholderId}")
    public ResponseEntity<Void> deleteStakeholder(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String stakeholderId) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        stakeholderRepo.delete(access.owned(stakeholderRepo.findById(stakeholderId), Stakeholder::getProjectId, projectId, "Stakeholder"));
        return ResponseEntity.noContent().build();
    }

    // =========== SPONSORS ===========

    @GetMapping("/sponsors")
    public ResponseEntity<List<Map<String, Object>>> listSponsors(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, STAKEHOLDER_READ);
        return ResponseEntity.ok(sponsorRepo.findVisibleInProject(projectId)
                .stream().map(s -> sponsorToMap(s, projectId)).toList());
    }

    @PostMapping("/sponsors")
    public ResponseEntity<Map<String, Object>> createSponsor(@CurrentUser String actor,
            @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        Sponsor s = new Sponsor();
        s.setProjectId(projectId);
        s.setName(name(body.get("name")));
        s.setType(SupporterType.CORPORATE.name());
        applySponsor(s, body);
        return ResponseEntity.ok(sponsorToMap(sponsorRepo.save(s), projectId));
    }

    @PutMapping("/sponsors/{sponsorId}")
    public ResponseEntity<Map<String, Object>> updateSponsor(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String sponsorId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        Sponsor s = access.owned(sponsorRepo.findById(sponsorId), Sponsor::getProjectId, projectId, "Sponsor");
        if (body.containsKey("name")) s.setName(name(body.get("name")));
        applySponsor(s, body);
        return ResponseEntity.ok(sponsorToMap(sponsorRepo.save(s), projectId));
    }

    private static void applySponsor(Sponsor s, Map<String, Object> body) {
        if (body.containsKey("organization")) s.setOrganization(text(body, "organization"));
        if (body.containsKey("email")) s.setEmail(text(body, "email"));
        if (body.containsKey("contactPerson")) s.setContactPerson(text(body, "contactPerson"));
        if (body.containsKey("type")) s.setType(RequestValues.choice(SupporterType.class, body.get("type")).name());
        if (body.containsKey("notes")) s.setNotes(text(body, "notes"));
    }

    /** A sponsor goes with its commitments to this project; one that also supports other projects stays. */
    @DeleteMapping("/sponsors/{sponsorId}")
    public ResponseEntity<Void> deleteSponsor(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String sponsorId) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        Sponsor s = access.owned(sponsorRepo.findById(sponsorId), Sponsor::getProjectId, projectId, "Sponsor");
        List<SponsorCommitment> commitments = commitRepo.findBySponsorId(s.getId());
        if (commitments.stream().anyMatch(c -> !projectId.equals(c.getProjectId()))) {
            throw new ConflictException("This sponsor also has commitments in other projects");
        }
        commitRepo.deleteAll(commitments);
        sponsorRepo.delete(s);
        return ResponseEntity.noContent().build();
    }

    // =========== SPONSOR COMMITMENTS ===========

    @GetMapping("/commitments")
    public ResponseEntity<List<Map<String, Object>>> listCommitments(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, STAKEHOLDER_READ);
        return ResponseEntity.ok(commitRepo.findByProjectIdOrderBySponsorIdAsc(projectId)
                .stream().map(this::commitToMap).toList());
    }

    @PostMapping("/commitments")
    public ResponseEntity<Map<String, Object>> createCommitment(@CurrentUser String actor,
            @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        SponsorCommitment c = new SponsorCommitment();
        c.setSponsorId(visibleSponsor(projectId, RequestValues.text(body.get("sponsorId"), "sponsorId")));
        c.setProjectId(projectId);
        c.setCurrency("EUR");
        c.setStatus(CommitmentStatus.PROPOSED.name());
        applyCommitment(c, body, projectId);
        return ResponseEntity.ok(commitToMap(commitRepo.save(c)));
    }

    @PutMapping("/commitments/{commitId}")
    public ResponseEntity<Map<String, Object>> updateCommitment(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String commitId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        SponsorCommitment c = access.owned(commitRepo.findById(commitId), SponsorCommitment::getProjectId, projectId, "Commitment");
        applyCommitment(c, body, projectId);
        return ResponseEntity.ok(commitToMap(commitRepo.save(c)));
    }

    private void applyCommitment(SponsorCommitment c, Map<String, Object> body, String projectId) {
        if (body.containsKey("description")) c.setDescription(text(body, "description"));
        if (body.containsKey("committedAmount")) c.setCommittedAmount(RequestValues.optionalAmount(body.get("committedAmount")));
        if (body.containsKey("currency")) c.setCurrency(RequestValues.currency(body.get("currency")));
        if (body.containsKey("status")) c.setStatus(RequestValues.choice(CommitmentStatus.class, body.get("status")).name());
        if (body.containsKey("agreementDate")) c.setAgreementDate(date(body.get("agreementDate")));
        if (body.containsKey("agreementAssetId")) c.setAgreementAssetId(access.assetId(body.get("agreementAssetId"), projectId));
    }

    @DeleteMapping("/commitments/{commitId}")
    public ResponseEntity<Void> deleteCommitment(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String commitId) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        commitRepo.delete(access.owned(commitRepo.findById(commitId), SponsorCommitment::getProjectId, projectId, "Commitment"));
        return ResponseEntity.noContent().build();
    }

    // =========== DONORS ===========

    @GetMapping("/donors")
    public ResponseEntity<List<Map<String, Object>>> listDonors(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, STAKEHOLDER_READ);
        return ResponseEntity.ok(donorRepo.findVisibleInProject(projectId)
                .stream().map(d -> donorToMap(d, projectId)).toList());
    }

    @PostMapping("/donors")
    public ResponseEntity<Map<String, Object>> createDonor(@CurrentUser String actor,
            @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        Donor d = new Donor();
        d.setProjectId(projectId);
        d.setName(name(body.get("name")));
        d.setType(SupporterType.INDIVIDUAL.name());
        applyDonor(d, body);
        return ResponseEntity.ok(donorToMap(donorRepo.save(d), projectId));
    }

    @PutMapping("/donors/{donorId}")
    public ResponseEntity<Map<String, Object>> updateDonor(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String donorId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        Donor d = access.owned(donorRepo.findById(donorId), Donor::getProjectId, projectId, "Donor");
        if (body.containsKey("name")) d.setName(name(body.get("name")));
        applyDonor(d, body);
        return ResponseEntity.ok(donorToMap(donorRepo.save(d), projectId));
    }

    private static void applyDonor(Donor d, Map<String, Object> body) {
        if (body.containsKey("organization")) d.setOrganization(text(body, "organization"));
        if (body.containsKey("email")) d.setEmail(text(body, "email"));
        if (body.containsKey("phone")) d.setPhone(text(body, "phone"));
        if (body.containsKey("type")) d.setType(RequestValues.choice(SupporterType.class, body.get("type")).name());
        if (body.containsKey("notes")) d.setNotes(text(body, "notes"));
    }

    /** A donor goes with their donations to this project; one who also gave to other projects stays. */
    @DeleteMapping("/donors/{donorId}")
    public ResponseEntity<Void> deleteDonor(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String donorId) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        Donor d = access.owned(donorRepo.findById(donorId), Donor::getProjectId, projectId, "Donor");
        List<Donation> donations = donationRepo.findByDonorId(d.getId());
        if (donations.stream().anyMatch(x -> x.getProjectId() != null && !projectId.equals(x.getProjectId()))) {
            throw new ConflictException("This donor also gave to other projects");
        }
        donationRepo.deleteAll(donations);
        donorRepo.delete(d);
        return ResponseEntity.noContent().build();
    }

    // =========== DONATIONS ===========

    @GetMapping("/donations")
    public ResponseEntity<List<Map<String, Object>>> listDonations(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, STAKEHOLDER_READ);
        return ResponseEntity.ok(donationRepo.findByProjectIdOrderByDonationDateDesc(projectId)
                .stream().map(this::donationToMap).toList());
    }

    @PostMapping("/donations")
    public ResponseEntity<Map<String, Object>> createDonation(@CurrentUser String actor,
            @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        Donation d = new Donation();
        d.setDonorId(visibleDonor(projectId, RequestValues.text(body.get("donorId"), "donorId")));
        d.setProjectId(projectId);
        d.setAmount(RequestValues.amount(body.get("amount")));
        d.setCurrency("EUR");
        d.setIsRestricted(false);
        applyDonation(d, body, projectId);
        return ResponseEntity.ok(donationToMap(donationRepo.save(d)));
    }

    @PutMapping("/donations/{donationId}")
    public ResponseEntity<Map<String, Object>> updateDonation(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String donationId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        Donation d = access.owned(donationRepo.findById(donationId), Donation::getProjectId, projectId, "Donation");
        if (body.containsKey("amount")) d.setAmount(RequestValues.amount(body.get("amount")));
        applyDonation(d, body, projectId);
        return ResponseEntity.ok(donationToMap(donationRepo.save(d)));
    }

    private void applyDonation(Donation d, Map<String, Object> body, String projectId) {
        if (body.containsKey("currency")) d.setCurrency(RequestValues.currency(body.get("currency")));
        if (body.containsKey("donationDate")) d.setDonationDate(date(body.get("donationDate")));
        if (body.containsKey("isRestricted")) d.setIsRestricted(RequestValues.flag(body.get("isRestricted"), "isRestricted"));
        if (body.containsKey("restrictionDescription")) d.setRestrictionDescription(text(body, "restrictionDescription"));
        if (body.containsKey("receiptAssetId")) d.setReceiptAssetId(access.assetId(body.get("receiptAssetId"), projectId));
        if (body.containsKey("notes")) d.setNotes(text(body, "notes"));
    }

    @DeleteMapping("/donations/{donationId}")
    public ResponseEntity<Void> deleteDonation(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String donationId) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        donationRepo.delete(access.owned(donationRepo.findById(donationId), Donation::getProjectId, projectId, "Donation"));
        return ResponseEntity.noContent().build();
    }

    // =========== PARTNERS ===========

    @GetMapping("/partners")
    public ResponseEntity<List<Map<String, Object>>> listPartners(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, STAKEHOLDER_READ);
        return ResponseEntity.ok(partnerRepo.findByProjectIdOrderByNameAsc(projectId)
                .stream().map(this::partnerToMap).toList());
    }

    @PostMapping("/partners")
    public ResponseEntity<Map<String, Object>> createPartner(@CurrentUser String actor,
            @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        PartnerOrganisation p = new PartnerOrganisation();
        p.setProjectId(projectId);
        p.setName(name(body.get("name")));
        p.setRoleInProject(PartnerRole.PARTNER.name());
        applyPartner(p, body);
        return ResponseEntity.ok(partnerToMap(partnerRepo.save(p)));
    }

    @PutMapping("/partners/{partnerId}")
    public ResponseEntity<Map<String, Object>> updatePartner(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String partnerId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        PartnerOrganisation p = access.owned(partnerRepo.findById(partnerId), PartnerOrganisation::getProjectId, projectId, "Partner");
        if (body.containsKey("name")) p.setName(name(body.get("name")));
        applyPartner(p, body);
        return ResponseEntity.ok(partnerToMap(partnerRepo.save(p)));
    }

    private static void applyPartner(PartnerOrganisation p, Map<String, Object> body) {
        if (body.containsKey("country")) p.setCountry(text(body, "country"));
        if (body.containsKey("roleInProject")) p.setRoleInProject(RequestValues.choice(PartnerRole.class, body.get("roleInProject")).name());
        if (body.containsKey("contactPerson")) p.setContactPerson(text(body, "contactPerson"));
        if (body.containsKey("contactEmail")) p.setContactEmail(text(body, "contactEmail"));
        if (body.containsKey("budgetShare")) p.setBudgetShare(RequestValues.optionalAmount(body.get("budgetShare")));
        if (body.containsKey("notes")) p.setNotes(text(body, "notes"));
    }

    @DeleteMapping("/partners/{partnerId}")
    public ResponseEntity<Void> deletePartner(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String partnerId) {
        access.require(actor, projectId, STAKEHOLDER_WRITE);
        partnerRepo.delete(access.owned(partnerRepo.findById(partnerId), PartnerOrganisation::getProjectId, projectId, "Partner"));
        return ResponseEntity.noContent().build();
    }

    // =========== MAPPERS ===========

    private Map<String, Object> stakeholderToMap(Stakeholder s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("projectId", s.getProjectId());
        m.put("name", s.getName());
        m.put("organization", s.getOrganization());
        m.put("roleDescription", s.getRoleDescription());
        m.put("influenceLevel", s.getInfluenceLevel());
        m.put("interestLevel", s.getInterestLevel());
        m.put("engagementStrategy", s.getEngagementStrategy());
        m.put("channel", s.getChannel());
        m.put("notes", s.getNotes());
        m.put("createdAt", s.getCreatedAt());
        return m;
    }

    private Map<String, Object> sponsorToMap(Sponsor s, String projectId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("registeredHere", projectId.equals(s.getProjectId()));
        m.put("name", s.getName());
        m.put("organization", s.getOrganization());
        m.put("email", s.getEmail());
        m.put("contactPerson", s.getContactPerson());
        m.put("type", s.getType());
        m.put("notes", s.getNotes());
        m.put("createdAt", s.getCreatedAt());
        return m;
    }

    private Map<String, Object> commitToMap(SponsorCommitment c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("sponsorId", c.getSponsorId());
        m.put("projectId", c.getProjectId());
        m.put("description", c.getDescription());
        m.put("committedAmount", c.getCommittedAmount());
        m.put("currency", c.getCurrency());
        m.put("status", c.getStatus());
        m.put("agreementDate", c.getAgreementDate());
        m.put("agreementAssetId", c.getAgreementAssetId());
        return m;
    }

    private Map<String, Object> donorToMap(Donor d, String projectId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("registeredHere", projectId.equals(d.getProjectId()));
        m.put("name", d.getName());
        m.put("organization", d.getOrganization());
        m.put("email", d.getEmail());
        m.put("phone", d.getPhone());
        m.put("type", d.getType());
        m.put("notes", d.getNotes());
        m.put("createdAt", d.getCreatedAt());
        return m;
    }

    private Map<String, Object> donationToMap(Donation d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("donorId", d.getDonorId());
        m.put("projectId", d.getProjectId());
        m.put("amount", d.getAmount());
        m.put("currency", d.getCurrency());
        m.put("donationDate", d.getDonationDate());
        m.put("isRestricted", Boolean.TRUE.equals(d.getIsRestricted()));
        m.put("restrictionDescription", d.getRestrictionDescription());
        m.put("receiptAssetId", d.getReceiptAssetId());
        m.put("notes", d.getNotes());
        m.put("createdAt", d.getCreatedAt());
        return m;
    }

    private Map<String, Object> partnerToMap(PartnerOrganisation p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("projectId", p.getProjectId());
        m.put("name", p.getName());
        m.put("country", p.getCountry());
        m.put("roleInProject", p.getRoleInProject());
        m.put("contactPerson", p.getContactPerson());
        m.put("contactEmail", p.getContactEmail());
        m.put("budgetShare", p.getBudgetShare());
        m.put("notes", p.getNotes());
        m.put("createdAt", p.getCreatedAt());
        return m;
    }
}
