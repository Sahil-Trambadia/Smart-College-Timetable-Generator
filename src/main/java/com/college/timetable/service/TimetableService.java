package com.college.timetable.service;

import com.college.timetable.model.*;
import com.college.timetable.repository.TimetableRepository;
import com.college.timetable.scheduler.SchedulerConfig;
import com.college.timetable.scheduler.SchedulingResult;
import com.college.timetable.scheduler.TimetableScheduler;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/** Runs the scheduler on the data stored in the database and saves successful timetables. */
public final class TimetableService {
    public record Generation(SchedulingResult result, Long runId) { }

    private final MasterDataService data;
    private final TimetableRepository repository;

    public TimetableService(MasterDataService data, TimetableRepository repository) {
        this.data = data;
        this.repository = repository;
    }

    /** CPU-heavy: call from a background thread. */
    public Generation generate(SchedulerConfig config, AtomicBoolean cancel) {
        ProblemData problem = data.loadProblemData();
        SchedulingResult result = new TimetableScheduler().generate(problem, config, cancel);
        Long runId = null;
        if (result.isSolved()) {
            runId = repository.saveRun("SOLVED", String.join("\n", result.report()), result.cost(), result.usedExtension(), result.entries());
        }
        return new Generation(result, runId);
    }

    public List<TimetableRun> runs() { return repository.findRuns(); }
    public Optional<TimetableRun> latestRun() { return repository.findLatestRun(); }
    public List<TimetableEntry> entries(long runId) { return repository.findEntries(runId); }
    public void deleteRun(long runId) { repository.deleteRun(runId); }

    /** Entries of the newest run, or an empty list if nothing was generated yet. */
    public List<TimetableEntry> latestEntries() {
        return repository.findLatestRun().map(r -> repository.findEntries(r.id())).orElse(List.of());
    }
}
