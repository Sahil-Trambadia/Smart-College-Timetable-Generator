package com.college.timetable.model;

/** A subject taught in one semester. Credits translate to weekly minutes per the subject type. */
public record Subject(Long id, String code, String name, int semester, int credits, SubjectType type) {

    /** Weekly minutes needed for ONE class group (a section for theory, a batch for lab). */
    public int weeklyMinutes() { return credits * type.minutesPerCredit(); }
    /** Number of weekly sessions (theory: credits x 50-min classes, lab: credits x 100-min blocks). */
    public int sessionsPerWeek() { return credits; }
    public boolean isLab() { return type == SubjectType.LAB; }
    public Subject withId(Long newId) { return new Subject(newId, code, name, semester, credits, type); }
    @Override public String toString() { return code + " - " + name; }
}
