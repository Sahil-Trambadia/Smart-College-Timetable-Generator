package com.college.timetable.scheduler;

import com.college.timetable.exception.SchedulingException;
import com.college.timetable.model.*;
import com.college.timetable.utility.TimeGrid;

import java.util.*;

/**
 * Assigns real rooms to a solved timetable.
 *
 * <p>The solver guarantees that at no moment more classrooms (or laboratories) are needed than exist. Because every
 * class is an interval on one day, the classic "interval partitioning" greedy (process classes by start time and give
 * each a free room) always succeeds when that guarantee holds. Where possible a section keeps the same classroom
 * and a lab batch keeps the same laboratory.
 */
public final class RoomAllocator {
    private RoomAllocator() { }

    public static List<TimetableEntry> allocate(ProblemData data, List<TimetableEntry> entries) {
        List<Room> classrooms = new ArrayList<>(), labs = new ArrayList<>();
        for (Room r : data.rooms()) (r.type() == RoomType.CLASSROOM ? classrooms : labs).add(r);
        classrooms.sort(Comparator.comparing(Room::name));
        labs.sort(Comparator.comparing(Room::name));

        List<TimetableEntry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparingInt(TimetableEntry::day).thenComparingInt(TimetableEntry::startPeriod)
                .thenComparingLong(TimetableEntry::sectionId)
                .thenComparingLong(e -> e.batchId() == null ? 0 : e.batchId()));

        Map<Long, int[]> lastEnd = new HashMap<>();             // roomId -> end period per day
        Map<Long, Long> homeRoom = new HashMap<>();             // sectionId -> classroom
        Map<String, Long> batchLab = new HashMap<>();           // section:batch -> lab
        List<TimetableEntry> result = new ArrayList<>();
        for (TimetableEntry e : sorted) {
            boolean lab = e.type() == SubjectType.LAB;
            List<Room> pool = lab ? labs : classrooms;
            long preferred = lab ? batchLab.getOrDefault(e.sectionId() + ":" + e.batchId(), -1L)
                                 : homeRoom.getOrDefault(e.sectionId(), -1L);
            Room chosen = null;
            for (Room r : pool) {
                if (!isFree(lastEnd, r.id(), e)) continue;
                if (r.id() == preferred) { chosen = r; break; }
                if (chosen == null) chosen = r;
            }
            if (chosen == null)
                throw new SchedulingException("Internal error: no free " + (lab ? "laboratory" : "classroom") + " on "
                        + TimeGrid.dayName(e.day()) + " at " + TimeGrid.startLabel(e.startPeriod())
                        + ". The solver's room-count check and the allocator disagree.");
            lastEnd.computeIfAbsent(chosen.id(), k -> new int[TimeGrid.DAYS])[e.day()] = e.endPeriodExclusive();
            if (lab) batchLab.putIfAbsent(e.sectionId() + ":" + e.batchId(), chosen.id());
            else homeRoom.putIfAbsent(e.sectionId(), chosen.id());
            result.add(e.withRoom(chosen.id()));
        }
        return result;
    }

    private static boolean isFree(Map<Long, int[]> lastEnd, long roomId, TimetableEntry e) {
        int[] ends = lastEnd.get(roomId);
        return ends == null || ends[e.day()] <= e.startPeriod();
    }
}
