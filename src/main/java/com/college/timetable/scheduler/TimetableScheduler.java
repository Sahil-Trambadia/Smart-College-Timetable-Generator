package com.college.timetable.scheduler;

import com.college.timetable.exception.SchedulingException;
import com.college.timetable.model.*;
import com.college.timetable.utility.TimeGrid;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Entry point of the scheduling engine.
 *
 * <ol>
 *   <li>Builds the model and rejects invalid input with a precise message.</li>
 *   <li>Runs exact pre-checks (workload max-flow, room and period capacity). A failure is a PROOF of infeasibility.</li>
 *   <li>Phase 1: complete search using NORMAL periods only.</li>
 *   <li>Phase 2 (only if phase 1 found nothing and extension slots are allowed): search with extension periods,
 *       where each extension period carries a heavy penalty.</li>
 *   <li>Assigns real rooms and verifies the result with the independent {@link ConstraintValidator}.</li>
 * </ol>
 */
public final class TimetableScheduler {

    public SchedulingResult generate(ProblemData data, SchedulerConfig cfg, AtomicBoolean cancel) {
        long t0 = System.nanoTime();
        long deadline = t0 + cfg.maxSeconds() * 1_000_000_000L;
        SolverModel model = new SolverModel(data, cfg);

        if (!model.issues.isEmpty()) {
            List<String> r = new ArrayList<>();
            r.add("NO TIMETABLE GENERATED - the input data has problems that must be fixed first:");
            for (String s : model.issues) r.add("  * " + s);
            return new SchedulingResult(SchedulingResult.Status.INVALID_INPUT, List.of(), 0, false, 0, millis(t0), r);
        }

        List<String> proofs = ProblemPreChecker.findProofs(model, cfg.allowExtension());
        if (!proofs.isEmpty()) {
            List<String> r = new ArrayList<>();
            r.add("NO TIMETABLE EXISTS - this was PROVEN before searching (it is genuinely infeasible, not a search limit):");
            for (String s : proofs) r.add(s.startsWith(" ") ? s : "  * " + s);
            addCapacityOverview(model, r);
            return new SchedulingResult(SchedulingResult.Status.INFEASIBLE, List.of(), 0, false, 0, millis(t0), r);
        }

        long phase1Deadline = cfg.allowExtension() ? t0 + (long) ((deadline - t0) * 0.6) : deadline;
        TimetableSolver phase1 = new TimetableSolver(model, false, cfg.maxNodesPerPhase(), phase1Deadline,
                cfg.optimizeSeconds(), cancel);
        // If the cheap exact checks already prove that normal periods alone cannot work, skip straight to phase 2.
        List<String> normalOnlyProofs = ProblemPreChecker.findProofs(model, false);
        TimetableSolver.Outcome o1 = normalOnlyProofs.isEmpty() ? phase1.run() : TimetableSolver.Outcome.INFEASIBLE;
        long nodes = phase1.nodes();
        if (o1 == TimetableSolver.Outcome.SOLVED)
            return finish(model, data, phase1, false, nodes, t0, phase1.searchCompleted(), List.of());

        if (!cfg.allowExtension() || phase1.wasCancelled())
            return failure(model, phase1, o1, false, nodes, t0, cfg, phase1.wasCancelled());

        TimetableSolver phase2 = new TimetableSolver(model, true, cfg.maxNodesPerPhase(), deadline,
                cfg.optimizeSeconds(), cancel);
        TimetableSolver.Outcome o2 = phase2.run();
        nodes += phase2.nodes();
        if (o2 == TimetableSolver.Outcome.SOLVED) {
            String why = o1 == TimetableSolver.Outcome.INFEASIBLE
                    ? "Normal periods alone were proven insufficient"
                      + (normalOnlyProofs.isEmpty() ? "" : " (" + normalOnlyProofs.get(0).trim() + ")")
                      + ", so extension periods were used as a last resort."
                    : "The search with normal periods only reached its time/node limit without a solution, so extension periods were tried.";
            return finish(model, data, phase2, true, nodes, t0, phase2.searchCompleted(), List.of(why));
        }
        return failure(model, phase2, o2, true, nodes, t0, cfg, phase2.wasCancelled());
    }

    // ------------------------------------------------------------------------------- success

    private SchedulingResult finish(SolverModel m, ProblemData data, TimetableSolver solver, boolean extensionPhase,
                                    long nodes, long t0, boolean optimal, List<String> notes) {
        TimetableSolver.Solution sol = solver.best();
        List<TimetableEntry> entries = new ArrayList<>();
        for (SolverModel.Var v : m.vars) {
            int slot = sol.slot[v.id];
            int day = slot / TimeGrid.PERIODS_PER_DAY, k = slot % TimeGrid.PERIODS_PER_DAY;
            Shift shift = m.sections[v.sec].shift();
            if (v.kind == SolverModel.SESSION) {
                SolverModel.Unit u = m.units[v.unit];
                entries.add(new TimetableEntry(null, 0, m.sections[v.sec].id(), null, m.subjects[u.subj].id(),
                        m.profs[sol.unitProf[u.id]].id(), 0, day, k, 1, TimeGrid.isExtensionPeriod(shift, k), SubjectType.THEORY));
            } else {
                for (int b = 0; b < v.units.length; b++) {
                    SolverModel.Unit u = m.units[v.units[b]];
                    boolean ext = TimeGrid.isExtensionPeriod(shift, k) || TimeGrid.isExtensionPeriod(shift, k + 1);
                    entries.add(new TimetableEntry(null, 0, m.sections[v.sec].id(), m.batchIds[v.sec][b], m.subjects[u.subj].id(),
                            m.profs[sol.unitProf[u.id]].id(), 0, day, k, 2, ext, SubjectType.LAB));
                }
            }
        }
        List<TimetableEntry> withRooms = RoomAllocator.allocate(data, entries);
        List<ConstraintValidator.Violation> violations = ConstraintValidator.validate(data, withRooms);
        if (!violations.isEmpty()) {
            StringBuilder sb = new StringBuilder("Internal error: the generated timetable violates hard constraints:");
            for (ConstraintValidator.Violation x : violations) sb.append(System.lineSeparator()).append("  ").append(x);
            throw new SchedulingException(sb.toString());
        }
        long extCount = withRooms.stream().filter(TimetableEntry::extension).count();
        List<String> r = new ArrayList<>();
        r.add("TIMETABLE GENERATED: " + withRooms.size() + " scheduled entries for " + m.S + " section(s).");
        r.add("All hard constraints were verified by an independent validator (clashes, workload, credits, shifts, paired labs, rooms, manual assignments).");
        r.add(extensionPhase ? "Extension slots were used for " + extCount + " class(es) (marked EXT)." : "Only normal slots were used (no extension slots).");
        r.addAll(notes);
        r.add(optimal ? "The search space was fully explored: this is the best timetable under the soft-constraint cost."
                : "Soft constraints (preferences, gaps, day balance, fairness, and lighter theory loads on lab days) were optimised by local search; the timetable is valid "
                  + "and good, but not proven to be the absolute best.");
        r.add(String.format("Soft-constraint cost: %.1f | search nodes: %d | time: %d ms", sol.cost, nodes, millis(t0)));
        return new SchedulingResult(SchedulingResult.Status.SOLVED, withRooms, sol.cost, extCount > 0, nodes, millis(t0), r);
    }

    // ------------------------------------------------------------------------------- failure report

    private SchedulingResult failure(SolverModel m, TimetableSolver solver, TimetableSolver.Outcome outcome,
                                     boolean triedExtension, long nodes, long t0, SchedulerConfig cfg, boolean cancelled) {
        List<String> r = new ArrayList<>();
        boolean proven = outcome == TimetableSolver.Outcome.INFEASIBLE;
        if (cancelled) {
            r.add("GENERATION CANCELLED by the user. No conclusion about feasibility can be drawn.");
        } else if (proven) {
            r.add("NO TIMETABLE EXISTS. The search explored every possible combination"
                    + (triedExtension ? " (normal periods first, then extension periods)" : "")
                    + " and PROVED that the hard constraints cannot all be satisfied.");
        } else {
            r.add("NO TIMETABLE FOUND YET. The search reached its configured limit (" + cfg.maxSeconds() + " s total, "
                    + cfg.maxNodesPerPhase() + " nodes per phase) before finding a timetable or proving that none exists.");
            r.add("This is NOT a proof of infeasibility. Increase the time limit and run again.");
        }
        r.add(String.format("Search nodes explored: %d | time: %d ms", nodes, millis(t0)));
        List<String> lines = solver.failureLines();
        if (!lines.isEmpty()) {
            r.add("");
            r.add("Deepest point the search reached before getting stuck (the class that could not be placed):");
            for (String s : lines) r.add("  " + s);
        }
        addCapacityOverview(m, r);
        r.add("");
        r.add("What you can do (the generator never raises workload limits or removes subjects on its own):");
        r.add("  * Add professors who can teach the problem subject(s) (rank them in Preferences) or enable unranked professors.");
        r.add("  * Review manual assignments - they are fixed and may overload one professor.");
        r.add("  * Add classrooms / laboratories if the room counts above are tight.");
        r.add("  * Review credits: 1 theory credit = 50 min, 1 lab credit = 100 min per week for each class group.");
        return new SchedulingResult(proven ? SchedulingResult.Status.INFEASIBLE : SchedulingResult.Status.LIMIT_REACHED,
                List.of(), 0, false, nodes, millis(t0), r);
    }

    /** Table of demand vs eligible capacity per subject, to show where the pressure is. */
    private void addCapacityOverview(SolverModel m, List<String> r) {
        r.add("");
        r.add("Capacity overview (minutes per week):");
        Map<Integer, int[]> demand = new TreeMap<>();                 // subject -> {demand, units}
        Map<Integer, Set<Integer>> eligible = new HashMap<>();
        for (SolverModel.Unit u : m.units) {
            demand.computeIfAbsent(u.subj, k -> new int[2])[0] += u.minutes;
            demand.get(u.subj)[1]++;
            for (int p : u.cand) eligible.computeIfAbsent(u.subj, k -> new HashSet<>()).add(p);
        }
        for (Map.Entry<Integer, int[]> en : demand.entrySet()) {
            Subject sub = m.subjects[en.getKey()];
            Set<Integer> el = eligible.getOrDefault(en.getKey(), Set.of());
            long cap = 0;
            List<String> names = new ArrayList<>();
            for (int p : el) { cap += m.profCap[p]; names.add(m.profs[p].name()); }
            r.add(String.format("  %s %-30s demand %4d min (%d group(s)); eligible professors: %s (combined limit %d min)%s",
                    sub.code(), sub.name(), en.getValue()[0], en.getValue()[1],
                    names.isEmpty() ? "NONE" : String.join(", ", names), cap, cap < en.getValue()[0] ? "  <-- INSUFFICIENT" : ""));
        }
        long total = 0, cap = 0;
        for (SolverModel.Unit u : m.units) total += u.minutes;
        for (int c : m.profCap) cap += c;
        r.add("  TOTAL demand " + total + " min vs total professor limits " + cap + " min; classrooms: " + m.numClassrooms
                + ", laboratories: " + m.numLabs + ".");
    }

    private static long millis(long t0) { return (System.nanoTime() - t0) / 1_000_000L; }
}
