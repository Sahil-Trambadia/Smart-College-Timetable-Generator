package com.college.timetable.service;

import com.college.timetable.model.TimetableEntry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Workload is always calculated from the ACTUAL scheduled minutes (a 100-minute lab counts as 100). */
public final class WorkloadService {
    private WorkloadService() { }

    public static Map<Long, Integer> minutesByProfessor(List<TimetableEntry> entries) {
        Map<Long, Integer> map = new HashMap<>();
        for (TimetableEntry e : entries) map.merge(e.professorId(), e.minutes(), Integer::sum);
        return map;
    }

    public static int minutesOf(long professorId, List<TimetableEntry> entries) {
        return entries.stream().filter(e -> e.professorId() == professorId).mapToInt(TimetableEntry::minutes).sum();
    }

    public static String hoursText(int minutes) {
        return String.format("%d h %02d min", minutes / 60, minutes % 60);
    }
}
