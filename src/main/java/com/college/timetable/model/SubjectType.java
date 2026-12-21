package com.college.timetable.model;

/** THEORY: 1 credit = one 50-minute class. LAB: 1 credit = one 100-minute (two consecutive periods) session. */
public enum SubjectType {
    THEORY(1), LAB(2);

    public static final int PERIOD_MINUTES = 50;
    private final int periodsPerSession;

    SubjectType(int periodsPerSession) { this.periodsPerSession = periodsPerSession; }

    public int periodsPerSession() { return periodsPerSession; }
    public int minutesPerCredit() { return periodsPerSession * PERIOD_MINUTES; }
}
