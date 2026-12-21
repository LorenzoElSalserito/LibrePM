package com.lorenzodm.librepm.core.entity;

/**
 * The closed sets of values for grant calls, obligations, reporting periods, stakeholders, sponsors, donors and
 * partners. The columns keep text; writes accept only these names.
 */
public final class GrantVocabulary {

    private GrantVocabulary() {
    }

    public enum CallStatus { IDENTIFIED, EVALUATING, PREPARING, SUBMITTED, AWARDED, REJECTED, CLOSED }

    public enum RequirementType { DOCUMENT, ELIGIBILITY, BUDGET, PARTNER, TECHNICAL }

    /** A submission is a draft until it is sent; a sent one can only be withdrawn. */
    public enum SubmissionStatus { DRAFT, SUBMITTED, WITHDRAWN }

    public enum ObligationType { CONTRACTUAL, GRANT, REGULATORY, REPORTING }

    /** Overdue is not stored: it is worked out from the deadline. */
    public enum ObligationStatus { PENDING, IN_PROGRESS, COMPLETED }

    public enum ReportingStatus { UPCOMING, OPEN, SUBMITTED, ACCEPTED }

    public enum InfluenceLevel { LOW, MEDIUM, HIGH, CRITICAL }

    public enum InterestLevel { LOW, MEDIUM, HIGH }

    public enum Channel { EMAIL, PHONE, MEETING, PORTAL }

    public enum SupporterType { CORPORATE, INDIVIDUAL, FOUNDATION, GOVERNMENT, OTHER }

    public enum CommitmentStatus { PROPOSED, AGREED, ACTIVE, COMPLETED, WITHDRAWN }

    public enum PartnerRole { COORDINATOR, PARTNER, ASSOCIATE, SUBCONTRACTOR }
}
