package com.college.timetable.scheduler;

import com.college.timetable.model.TimetableEntry;

import java.util.ArrayList;
import java.util.List;

/** Outcome of a generation attempt: either a complete timetable or a diagnostic report. */
public final class SchedulingResult {
    public enum Status { SOLVED, INFEASIBLE, LIMIT_REACHED, INVALID_INPUT }

    private final Status status;
    private final List<TimetableEntry> entries;
    private final double cost;
    private final boolean usedExtension;
    private final long nodes;
    private final long millis;
    private final List<String> report;

    public SchedulingResult(Status status, List<TimetableEntry> entries, double cost, boolean usedExtension,
                            long nodes, long millis, List<String> report) {
        this.status = status;
        this.entries = List.copyOf(entries);
        this.cost = cost;
        this.usedExtension = usedExtension;
        this.nodes = nodes;
        this.millis = millis;
        this.report = new ArrayList<>(report);
    }

    public Status status() { return status; }
    public boolean isSolved() { return status == Status.SOLVED; }
    public List<TimetableEntry> entries() { return entries; }
    public double cost() { return cost; }
    public boolean usedExtension() { return usedExtension; }
    public long nodes() { return nodes; }
    public long millis() { return millis; }
    public List<String> report() { return report; }
    public String reportText() { return String.join(System.lineSeparator(), report); }
}
