package com.lorenzodm.librepm.core.entity;

/** The closed vocabularies of meetings: anything else in a request is refused. */
public final class MeetingVocabulary {

    private MeetingVocabulary() {
    }

    /** Planned, held or cancelled: a cancelled meeting stays on record. */
    public enum MeetingStatus { PLANNED, HELD, CANCELLED }

    /** How a series repeats. */
    public enum Frequency { WEEKLY, MONTHLY }

    /** Whether a participant came. */
    public enum Attendance { INVITED, PRESENT, ABSENT, EXCUSED }

    /** Which meetings of a series a change or a deletion reaches. */
    public enum Scope { THIS, FOLLOWING }
}
