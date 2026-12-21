package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.RateCard;
import com.lorenzodm.librepm.core.entity.TimeEntry;
import com.lorenzodm.librepm.repository.ProjectMemberRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.RateCardRepository;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Hourly rates of a project: one for the project and, where it differs, one per member, each valid over a period.
 * Periods of the same rate never overlap, so a day has at most one rate. The cost of recorded time uses the member's
 * rate on the day of the entry, else the project's.
 */
@Service
@Transactional
public class ProjectRateService {

    private final RateCardRepository rates;
    private final ProjectRepository projects;
    private final ProjectMemberRepository members;

    public ProjectRateService(RateCardRepository rates, ProjectRepository projects, ProjectMemberRepository members) {
        this.rates = rates;
        this.projects = projects;
        this.members = members;
    }

    @Transactional(readOnly = true)
    public List<RateCard> list(String projectId) {
        return rates.findByProjectIdOrderByEffectiveFromDesc(projectId);
    }

    public RateCard create(String projectId, Map<String, Object> body) {
        RateCard rate = new RateCard();
        rate.setProjectId(projectId);
        Object person = body.get("userId");
        if (person == null || (person instanceof String text && text.isBlank())) {
            rate.setScope(RateCard.Scope.PROJECT);
            rate.setScopeEntityId(projectId);
        } else {
            rate.setScope(RateCard.Scope.USER);
            rate.setScopeEntityId(member(projectId, RequestValues.text(person, "userId")));
        }
        apply(rate, body, true);
        return save(rate);
    }

    /**
     * Creates the rate, or says why it cannot be: an import goes on without it. The checks run inside this call, so a
     * refused rate does not mark the caller's transaction for rollback.
     */
    public Optional<String> createIfValid(String projectId, Map<String, Object> body) {
        try {
            create(projectId, body);
            return Optional.empty();
        } catch (BadRequestException | ConflictException e) {
            return Optional.of(e.getMessage());
        }
    }

    /** The fields present in {@code body} change; the others keep their value. */
    public RateCard update(RateCard rate, Map<String, Object> body) {
        apply(rate, body, false);
        return save(rate);
    }

    public void delete(RateCard rate) {
        rates.delete(rate);
    }

    /** A rate of the project, or nothing for a rate of another project or of no project. */
    @Transactional(readOnly = true)
    public Optional<RateCard> find(String projectId, String rateId) {
        return rates.findById(rateId).filter(rate -> projectId.equals(rate.getProjectId()));
    }

    /** Looks rates up for many entries of one project without reading them again. */
    @Transactional(readOnly = true)
    public Rates ratesOf(String projectId) {
        return new Rates(projectId, list(projectId));
    }

    /** The project's rates in memory. */
    public static final class Rates {
        private final String projectId;
        private final List<RateCard> all;

        Rates(String projectId, List<RateCard> all) {
            this.projectId = projectId;
            this.all = all;
        }

        /** The hourly rate of the entry's day: the person's, else the project's; empty when none applies. */
        public Optional<Double> hourly(TimeEntry entry) {
            String userId = entry.getUser() != null ? entry.getUser().getId() : null;
            LocalDate day = entry.getEntryDate();
            Optional<RateCard> own = userId == null ? Optional.empty() : on(RateCard.Scope.USER, userId, day);
            return own.or(() -> on(RateCard.Scope.PROJECT, projectId, day)).map(RateCard::getHourlyRate);
        }

        private Optional<RateCard> on(RateCard.Scope scope, String entityId, LocalDate day) {
            return all.stream().filter(rate -> rate.getScope() == scope && entityId.equals(rate.getScopeEntityId()) && covers(rate, day))
                    .findFirst();
        }
    }

    private void apply(RateCard rate, Map<String, Object> body, boolean creating) {
        if (creating || body.containsKey("hourlyRate")) rate.setHourlyRate(RequestValues.amount(body.get("hourlyRate")));
        if (creating || body.containsKey("effectiveFrom")) rate.setEffectiveFrom(RequestValues.date(body.get("effectiveFrom")));
        if (body.containsKey("effectiveTo")) rate.setEffectiveTo(RequestValues.optionalDate(blankToNull(body.get("effectiveTo"))));
        if (body.containsKey("currency")) rate.setCurrency(RequestValues.currency(body.get("currency")));
        RequestValues.range(rate.getEffectiveFrom(), rate.getEffectiveTo());
    }

    private RateCard save(RateCard rate) {
        boolean overlaps = rates.findByProjectIdOrderByEffectiveFromDesc(rate.getProjectId()).stream()
                .filter(other -> !other.getId().equals(rate.getId()))
                .filter(other -> other.getScope() == rate.getScope() && Objects.equals(other.getScopeEntityId(), rate.getScopeEntityId()))
                .anyMatch(other -> overlap(other, rate));
        if (overlaps) throw new ConflictException("Another rate already covers part of this period: close it first");
        return rates.save(rate);
    }

    private String member(String projectId, String userId) {
        Project project = projects.findById(projectId).orElseThrow(() -> new BadRequestException("Project not found"));
        boolean owner = project.getOwner() != null && userId.equals(project.getOwner().getId());
        if (!owner && !members.existsByProjectIdAndUserId(projectId, userId)) {
            throw new BadRequestException("The person is not a member of the project");
        }
        return userId;
    }

    private static boolean covers(RateCard rate, LocalDate day) {
        return !day.isBefore(rate.getEffectiveFrom()) && (rate.getEffectiveTo() == null || !day.isAfter(rate.getEffectiveTo()));
    }

    private static boolean overlap(RateCard a, RateCard b) {
        LocalDate aEnd = a.getEffectiveTo() == null ? LocalDate.MAX : a.getEffectiveTo();
        LocalDate bEnd = b.getEffectiveTo() == null ? LocalDate.MAX : b.getEffectiveTo();
        return !a.getEffectiveFrom().isAfter(bEnd) && !b.getEffectiveFrom().isAfter(aEnd);
    }

    private static Object blankToNull(Object value) {
        return value instanceof String text && text.isBlank() ? null : value;
    }
}
