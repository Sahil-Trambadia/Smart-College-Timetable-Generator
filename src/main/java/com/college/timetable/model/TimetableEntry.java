package com.college.timetable.model;

/**
 * One scheduled class. Periods are ABSOLUTE indexes 0..11 within a day (period 0 = 9:00 AM, 50 minutes each).
 * A lab entry has periodCount 2 (two consecutive periods). batchId is null for a theory class (whole section).
 */
public record TimetableEntry(Long id, long runId, long sectionId, Long batchId, long subjectId, long professorId,
                             long roomId, int day, int startPeriod, int periodCount, boolean extension,
                             SubjectType type) {

    public int endPeriodExclusive() { return startPeriod + periodCount; }
    public int minutes() { return periodCount * SubjectType.PERIOD_MINUTES; }

    public boolean overlaps(TimetableEntry o) {
        return day == o.day && startPeriod < o.endPeriodExclusive() && o.startPeriod < endPeriodExclusive();
    }
    public TimetableEntry withRoom(long newRoomId) {
        return new TimetableEntry(id, runId, sectionId, batchId, subjectId, professorId, newRoomId, day, startPeriod,
                periodCount, extension, type);
    }
    public TimetableEntry withRun(long newRunId) {
        return new TimetableEntry(null, newRunId, sectionId, batchId, subjectId, professorId, roomId, day, startPeriod,
                periodCount, extension, type);
    }
}
