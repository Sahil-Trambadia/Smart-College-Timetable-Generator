package com.college.timetable.export;

import com.college.timetable.model.*;
import com.college.timetable.utility.TimeGrid;

import java.util.*;

/**
 * A weekly grid ready for display or export: rows = weekdays, columns = periods. Used by the JavaFX viewer,
 * the Excel exporter and the PDF exporter so all three always show exactly the same thing.
 */
public final class TimetableGrid {
    public enum Scope { SECTION, BATCH, PROFESSOR, ROOM, ALL }

    public record Item(String subjectCode, String subjectName, String professor, String room, String section, String batch,
                       SubjectType type, boolean extension) {
        /** Text lines for one item; what is shown depends on whose timetable it is (no need to repeat the owner). */
        public List<String> lines(Scope scope) {
            List<String> l = new ArrayList<>();
            l.add(subjectCode + (type == SubjectType.LAB ? " (Lab)" : "") + (extension ? " [EXT]" : ""));
            if (scope != Scope.SECTION && scope != Scope.BATCH) l.add("Sec " + section);
            if (batch != null) l.add(batch);
            if (scope != Scope.PROFESSOR) l.add(professor);
            if (scope != Scope.ROOM) l.add(room);
            return l;
        }
    }

    public record Cell(int day, int start, int length, List<Item> items) {
        public boolean isLab() { return items.stream().anyMatch(i -> i.type() == SubjectType.LAB); }
        public boolean isExtension() { return items.stream().anyMatch(Item::extension); }
        public boolean covers(int period) { return period >= start && period < start + length; }
    }

    private final List<Cell> cells;
    private final int firstPeriod;
    private final int endPeriod;

    private TimetableGrid(List<Cell> cells, int firstPeriod, int endPeriod) {
        this.cells = cells;
        this.firstPeriod = firstPeriod;
        this.endPeriod = endPeriod;
    }

    public List<Cell> cells() { return cells; }
    public int firstPeriod() { return firstPeriod; }
    /** One past the last displayed period. */
    public int endPeriod() { return endPeriod; }

    public Optional<Cell> cellStartingAt(int day, int period) {
        return cells.stream().filter(c -> c.day() == day && c.start() == period).findFirst();
    }

    public boolean isCovered(int day, int period) {
        return cells.stream().anyMatch(c -> c.day() == day && c.covers(period));
    }

    /** @param shift the shift whose normal periods are always shown, or null to show 9:00 - 5:20 PM. */
    public static TimetableGrid build(ProblemData data, List<TimetableEntry> entries, Shift shift) {
        Map<String, List<TimetableEntry>> groups = new TreeMap<>();
        int minUsed = Integer.MAX_VALUE, maxUsed = 0;
        for (TimetableEntry e : entries) {
            groups.computeIfAbsent(String.format("%d-%02d-%d", e.day(), e.startPeriod(), e.periodCount()), k -> new ArrayList<>()).add(e);
            minUsed = Math.min(minUsed, e.startPeriod());
            maxUsed = Math.max(maxUsed, e.endPeriodExclusive());
        }
        List<Cell> cells = new ArrayList<>();
        for (List<TimetableEntry> g : groups.values()) {
            g.sort(Comparator.comparingLong(TimetableEntry::sectionId).thenComparingLong(e -> e.batchId() == null ? 0 : e.batchId()));
            List<Item> items = new ArrayList<>();
            for (TimetableEntry e : g) {
                Subject sub = data.subject(e.subjectId());
                items.add(new Item(sub.code(), sub.name(), data.professor(e.professorId()).name(), data.room(e.roomId()).name(),
                        data.section(e.sectionId()).name(), e.batchId() == null ? null : data.batch(e.batchId()).name(), e.type(), e.extension()));
            }
            TimetableEntry f = g.get(0);
            cells.add(new Cell(f.day(), f.startPeriod(), f.periodCount(), items));
        }
        int first, end;
        if (shift != null) {
            first = shift.basePeriod();
            end = shift.basePeriod() + TimeGrid.NORMAL_PERIODS;
            if (!entries.isEmpty()) { first = Math.min(first, minUsed); end = Math.max(end, maxUsed); }
        } else {
            first = 0;
            end = Math.max(TimeGrid.NORMAL_PERIODS * 2, maxUsed);
        }
        return new TimetableGrid(cells, first, end);
    }
}
