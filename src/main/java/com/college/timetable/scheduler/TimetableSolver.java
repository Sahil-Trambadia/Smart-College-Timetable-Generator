package com.college.timetable.scheduler;

import com.college.timetable.scheduler.SolverModel.Unit;
import com.college.timetable.scheduler.SolverModel.Var;
import com.college.timetable.model.Shift;
import com.college.timetable.utility.TimeGrid;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Constraint-based search engine (depth-first backtracking with branch-and-bound).
 *
 * <h3>Techniques</h3>
 * <ul>
 *   <li><b>Most-constrained-variable-first (MRV):</b> at every node the variable with the FEWEST remaining
 *       legal options is placed next (paired lab blocks win ties because they are the hardest to place).</li>
 *   <li><b>Forward checking:</b> after every placement the options of ALL unplaced variables are recounted.
 *       If any variable has no option left the branch is abandoned immediately.</li>
 *   <li><b>Candidate slot ordering:</b> the options of the chosen variable are tried best-first
 *       (professor preference and seniority, fewer gaps, balanced days, normal slots before extension slots).</li>
 *   <li><b>Workload tracking:</b> a professor's whole weekly load for a unit is reserved when the unit's professor
 *       is chosen, so the hard limit can never be exceeded.</li>
 *   <li><b>Resource tracking:</b> bit-masks per section and per professor and per-period counters for classrooms
 *       and laboratories. Rooms of the same type are interchangeable, so a counter is an exact test; real rooms are
 *       assigned afterwards by {@link RoomAllocator}.</li>
 *   <li><b>Paired lab blocks:</b> one variable holds the lab sessions of ALL batches of a section, so both batches
 *       always get the same start time, separate laboratories and different professors.</li>
 *   <li><b>Symmetry breaking:</b> the identical sessions of one theory subject are placed in increasing time order.</li>
 *   <li><b>Completeness:</b> if the search finishes without a solution, no timetable exists for the model
 *       (proof of infeasibility). If a limit stops it first the result is "limit reached", never "infeasible".</li>
 * </ul>
 */
final class TimetableSolver {
    enum Outcome { SOLVED, INFEASIBLE, LIMIT }

    static final class Solution {
        int[] slot;       // per variable: day * 12 + startPeriod
        int[] unitProf;   // per unit: professor index
        double cost;
    }

    private static final class Option {
        int slot;
        int[] prof;       // session: [p or -1 if unit already has a professor]; block: one per batch (-1 = already decided)
        double mono;      // monotone cost added by this option
        double key;       // ordering key (lower = tried first)
    }

    private static final class StopSearch extends RuntimeException {
        StopSearch() { super(null, null, false, false); }
    }

    private static final double EXT_COST = 500;
    private static final double SAME_SUBJECT_DAY_COST = 30;
    private static final double LAB_DAY_THEORY_COST = 30;
    private static final double LATE_START_COST = 10;
    private static final double MATCHING_LAB_PROFESSOR_COST = 3500;

    private final SolverModel m;
    private final boolean ext;
    private final long nodeLimit;
    private final long deadlineNanos;
    private final int optimizeSeconds;
    private final AtomicBoolean cancel;

    // ---- search state
    private final int[][] secBusy, profBusy, classUse, labUse;
    private final boolean[][] secLab;
    private final int[] profLoad, unitProf, varSlot, unitAssigned;
    private final int[][] unitDayCount, secDayPeriods;
    private final int[][] choiceBuf;
    private final int[] choiceCnt;
    private double mono;
    private int assigned;

    // ---- results / statistics
    private long nodes;
    private long nodeStop;
    private long activeDeadline;
    private boolean polishing;
    private Solution best;
    private boolean exhausted;
    private boolean cancelled;
    private int failDepth = -1;
    private List<String> failLines = List.of();

    TimetableSolver(SolverModel model, boolean allowExtension, long nodeLimit, long deadlineNanos,
                    int optimizeSeconds, AtomicBoolean cancel) {
        this.m = model;
        this.ext = allowExtension;
        this.nodeLimit = nodeLimit;
        this.deadlineNanos = deadlineNanos;
        this.optimizeSeconds = optimizeSeconds;
        this.cancel = cancel;
        secBusy = new int[m.S][TimeGrid.DAYS];
        profBusy = new int[m.P][TimeGrid.DAYS];
        classUse = new int[TimeGrid.DAYS][TimeGrid.PERIODS_PER_DAY];
        labUse = new int[TimeGrid.DAYS][TimeGrid.PERIODS_PER_DAY];
        secLab = new boolean[m.S][TimeGrid.DAYS];
        profLoad = new int[m.P];
        unitProf = new int[m.units.length];
        Arrays.fill(unitProf, -1);
        unitAssigned = new int[m.units.length];
        nodeStop = nodeLimit;
        activeDeadline = deadlineNanos;
        varSlot = new int[m.vars.length];
        Arrays.fill(varSlot, -1);
        unitDayCount = new int[m.units.length][TimeGrid.DAYS];
        secDayPeriods = new int[m.S][TimeGrid.DAYS];
        choiceBuf = new int[Math.max(1, m.maxBatches)][Math.max(1, m.P)];
        choiceCnt = new int[Math.max(1, m.maxBatches)];
    }

    // =========================================================================================== public API

    Outcome run() {
        try {
            search(0);
            exhausted = true;
        } catch (StopSearch stop) {
            exhausted = false;
        }
        // First valid timetable found: improve its soft-constraint cost with large-neighbourhood search.
        if (best != null && !exhausted && !cancelled && optimizeSeconds > 0) polish();
        if (best != null) return Outcome.SOLVED;
        return exhausted ? Outcome.INFEASIBLE : Outcome.LIMIT;
    }

    Solution best() { return best; }
    boolean searchCompleted() { return exhausted; }
    boolean wasCancelled() { return cancelled; }
    long nodes() { return nodes; }
    List<String> failureLines() { return failLines; }

    // =========================================================================================== search

    private void search(int depth) {
        if (assigned == m.vars.length) {
            recordSolution();
            return;
        }
        tick();
        if (!workloadLookahead(depth)) return;

        // Most-constrained-variable-first with forward checking.
        Var chosen = null;
        int bestCount = Integer.MAX_VALUE;
        for (Var v : m.vars) {
            if (varSlot[v.id] >= 0) continue;
            int c = enumerate(v, null);
            if (c == 0) {
                noteFailure(v, depth);
                return;                               // forward check: a variable has no option left
            }
            if (c < bestCount || (c == bestCount && preferTie(v, chosen))) {
                bestCount = c;
                chosen = v;
            }
        }
        List<Option> options = new ArrayList<>(bestCount);
        enumerate(chosen, options);
        options.sort(Comparator.comparingDouble(o -> o.key));
        for (Option o : options) {
            double bound = best == null ? Double.MAX_VALUE : best.cost;
            if (mono + o.mono >= bound - 1e-9) continue;        // cannot beat the best solution so far
            apply(chosen, o);
            search(depth + 1);
            undo(chosen, o);
        }
    }

    private boolean preferTie(Var candidate, Var current) {
        if (current == null) return true;
        if (candidate.kind != current.kind) return candidate.kind == SolverModel.BLOCK;
        int a = candidate.kind == SolverModel.SESSION ? m.units[candidate.unit].minutes : 0;
        int b = current.kind == SolverModel.SESSION ? m.units[current.unit].minutes : 0;
        return a > b;
    }

    private void tick() {
        nodes++;
        if ((nodes & 127) == 0) {
            if (cancel != null && cancel.get()) { cancelled = true; throw new StopSearch(); }
            if (System.nanoTime() > activeDeadline) throw new StopSearch();
        }
        if (nodes > nodeStop) throw new StopSearch();
    }

    /** Cheap necessary condition: the unallocated units must fit into the remaining professor capacity. */
    private boolean workloadLookahead(int depth) {
        long need = 0, free = 0;
        for (Unit u : m.units) if (unitProf[u.id] < 0) need += u.minutes;
        if (need == 0) return true;
        for (int p = 0; p < m.P; p++) free += m.profCap[p] - profLoad[p];
        if (need > free) {
            noteFailure(null, depth);
            return false;
        }
        return true;
    }

    private void recordSolution() {
        double c = fullCost();
        if (best == null || c < best.cost - 1e-9) {
            Solution sol = new Solution();
            sol.slot = varSlot.clone();
            sol.unitProf = unitProf.clone();
            sol.cost = c;
            best = sol;
        }
        // In the main search the first solution ends the search (then polish() improves it).
        if (!polishing) throw new StopSearch();
    }

    private void noteFailure(Var v, int depth) {
        if (depth <= failDepth) return;
        failDepth = depth;
        failLines = v == null ? List.of("The remaining classes need more professor minutes than the remaining workload allows.")
                : explain(v);
    }

    // =========================================================================================== options

    /**
     * Counts (out == null) or lists (out != null) every legal option of a variable in the current state.
     * Hard constraints are checked here; soft costs are only computed when options are listed.
     */
    private int enumerate(Var v, List<Option> out) {
        return v.kind == SolverModel.SESSION ? enumSession(v, out) : enumBlock(v, out);
    }

    private int enumSession(Var v, List<Option> out) {
        Unit u = m.units[v.unit];
        int s = v.sec;
        Shift shift = m.sections[s].shift();
        int base = TimeGrid.firstPeriod(shift, ext);
        int end = TimeGrid.endExclusive(shift, ext);
        int lo = -1, hi = Integer.MAX_VALUE;
        for (int j = 0; j < u.vars.length; j++) {            // symmetry breaking: increasing time order
            if (j == v.idx) continue;
            int sl = varSlot[u.vars[j]];
            if (sl < 0) continue;
            if (j < v.idx) lo = Math.max(lo, sl + (v.idx - j)); else hi = Math.min(hi, sl - (j - v.idx));
        }
        int decided = unitProf[u.id];
        int count = 0;
        for (int d = 0; d < TimeGrid.DAYS; d++) {
            for (int k = base; k < end; k++) {
                int slot = d * TimeGrid.PERIODS_PER_DAY + k;
                if (slot < lo || slot > hi) continue;
                int bit = 1 << k;
                if ((secBusy[s][d] & bit) != 0) continue;
                if (classUse[d][k] >= m.numClassrooms) continue;
                if (decided >= 0) {
                    if ((profBusy[decided][d] & bit) != 0) continue;
                    count++;
                    if (out != null) out.add(sessionOption(v, u, slot, d, k, -1));
                } else {
                    for (int p : u.cand) {
                        if (m.profCap[p] - profLoad[p] < u.minutes) continue;
                        if ((profBusy[p][d] & bit) != 0) continue;
                        count++;
                        if (out != null) out.add(sessionOption(v, u, slot, d, k, p));
                    }
                }
            }
        }
        return count;
    }

    private Option sessionOption(Var v, Unit u, int slot, int d, int k, int newProf) {
        int s = v.sec;
        int p = newProf >= 0 ? newProf : unitProf[u.id];
        Option o = new Option();
        o.slot = slot;
        o.prof = new int[]{newProf};
        double decision = newProf >= 0 ? decisionCost(u, newProf) : 0;
        boolean isExt = TimeGrid.isExtensionPeriod(m.sections[s].shift(), k);
        double labDayCost = secLab[s][d] ? LAB_DAY_THEORY_COST : 0;
        o.mono = decision + (isExt ? EXT_COST : 0) + unitDayCount[u.id][d] * SAME_SUBJECT_DAY_COST + labDayCost;
        int bit = 1 << k;
        double slotHeur = 8.0 * (gaps(secBusy[s][d] | bit) - gaps(secBusy[s][d]))
                + 3.0 * secDayPeriods[s][d]
                + 4.0 * (gaps(profBusy[p][d] | bit) - gaps(profBusy[p][d]))
                + LATE_START_COST * (leadingIdle(secBusy[s][d] | bit,
                        TimeGrid.firstPeriod(m.sections[s].shift(), ext), TimeGrid.endExclusive(m.sections[s].shift(), ext))
                        - leadingIdle(secBusy[s][d], TimeGrid.firstPeriod(m.sections[s].shift(), ext),
                        TimeGrid.endExclusive(m.sections[s].shift(), ext)))
                + (maxRun(secBusy[s][d] | bit) > 3 ? 10 : 0);
        o.key = o.mono + slotHeur;
        return o;
    }

    private int enumBlock(Var v, List<Option> out) {
        int s = v.sec;
        int nb = v.units.length;
        Shift shift = m.sections[s].shift();
        int base = TimeGrid.firstPeriod(shift, ext);
        int end = TimeGrid.endExclusive(shift, ext);
        int count = 0;
        int[] cur = out != null ? new int[nb] : null;
        for (int d = 0; d < TimeGrid.DAYS; d++) {
            if (secLab[s][d]) continue;                       // at most one lab block per section per day
            for (int k = base; k + 1 < end; k++) {
                int bits = 3 << k;
                if ((secBusy[s][d] & bits) != 0) continue;
                if (labUse[d][k] + nb > m.numLabs || labUse[d][k + 1] + nb > m.numLabs) continue;
                boolean ok = true;
                for (int b = 0; b < nb && ok; b++) {
                    Unit u = m.units[v.units[b]];
                    int n = 0;
                    int decided = unitProf[u.id];
                    if (decided >= 0) {
                        if ((profBusy[decided][d] & bits) == 0) choiceBuf[b][n++] = decided;
                    } else {
                        for (int p : u.cand) {
                            if (m.profCap[p] - profLoad[p] < u.minutes) continue;
                            if ((profBusy[p][d] & bits) != 0) continue;
                            choiceBuf[b][n++] = p;
                        }
                    }
                    choiceCnt[b] = n;
                    if (n == 0) ok = false;
                }
                if (!ok) continue;
                // For MRV, count distinct room/time windows, not the professor tuples for each window.
                // Otherwise a paired lab can look unconstrained just because many professors can teach it,
                // and the solver may pack theory into the scarce windows before placing the lab blocks.
                if (out == null) count++;
                else count += combos(v, 0, nb, d, k, cur, out);
            }
        }
        return count;
    }

    /** Enumerates professor tuples (one per batch) where all professors are different. */
    private int combos(Var v, int b, int nb, int d, int k, int[] cur, List<Option> out) {
        if (b == nb) {
            if (out != null) out.add(blockOption(v, d, k, cur));
            return 1;
        }
        int total = 0;
        outer:
        for (int i = 0; i < choiceCnt[b]; i++) {
            int p = choiceBuf[b][i];
            if (out != null) {
                for (int j = 0; j < b; j++) if (cur[j] == p) continue outer;
            } else {
                // counting mode: re-derive distinctness through a small scan of the chosen prefix
                for (int j = 0; j < b; j++) if (countPrefix[j] == p) continue outer;
                countPrefix[b] = p;
            }
            if (out != null) cur[b] = p;
            total += combos(v, b + 1, nb, d, k, cur, out);
        }
        return total;
    }

    private final int[] countPrefix = new int[16];

    private Option blockOption(Var v, int d, int k, int[] cur) {
        int s = v.sec;
        int nb = v.units.length;
        Option o = new Option();
        o.slot = d * TimeGrid.PERIODS_PER_DAY + k;
        o.prof = new int[nb];
        double decisions = 0, profHeur = 0;
        for (int b = 0; b < nb; b++) {
            Unit u = m.units[v.units[b]];
            boolean isNew = unitProf[u.id] < 0;
            o.prof[b] = isNew ? cur[b] : -1;
            if (isNew) decisions += decisionCost(u, cur[b]);
            profHeur += 4.0 * (gaps(profBusy[cur[b]][d] | (3 << k)) - gaps(profBusy[cur[b]][d]));
        }
        int extPeriods = 0;
        for (int q = k; q <= k + 1; q++) if (TimeGrid.isExtensionPeriod(m.sections[s].shift(), q)) extPeriods++;
        // secDayPeriods contains theory periods here; this block is the section's one lab block for the day.
        o.mono = decisions + extPeriods * EXT_COST + secDayPeriods[s][d] * LAB_DAY_THEORY_COST;
        int bits = 3 << k;
        double slotHeur = 8.0 * (gaps(secBusy[s][d] | bits) - gaps(secBusy[s][d]))
                + 3.0 * secDayPeriods[s][d]
                + LATE_START_COST * (leadingIdle(secBusy[s][d] | bits,
                        TimeGrid.firstPeriod(m.sections[s].shift(), ext), TimeGrid.endExclusive(m.sections[s].shift(), ext))
                        - leadingIdle(secBusy[s][d], TimeGrid.firstPeriod(m.sections[s].shift(), ext),
                        TimeGrid.endExclusive(m.sections[s].shift(), ext))) + profHeur
                + (maxRun(secBusy[s][d] | bits) > 3 ? 10 : 0);
        o.key = o.mono + slotHeur;
        return o;
    }

    /** Cost of choosing professor p for unit u: weighted preference rank + fairness of the resulting load. */
    private double decisionCost(Unit u, int p) {
        double before = (double) profLoad[p] / m.profCap[p];
        double after = (double) (profLoad[p] + u.minutes) / m.profCap[p];
        return u.costOf(p) + (after * after - before * before) * 100.0;
    }

    // =========================================================================================== apply / undo

    private void apply(Var v, Option o) {
        int s = v.sec;
        int d = o.slot / TimeGrid.PERIODS_PER_DAY, k = o.slot % TimeGrid.PERIODS_PER_DAY;
        if (v.kind == SolverModel.SESSION) {
            Unit u = m.units[v.unit];
            int p = claimProfessor(u, o.prof[0]);
            secBusy[s][d] |= 1 << k;
            classUse[d][k]++;
            profBusy[p][d] |= 1 << k;
            unitDayCount[u.id][d]++;
            secDayPeriods[s][d]++;
        } else {
            int bits = 3 << k;
            secBusy[s][d] |= bits;
            secLab[s][d] = true;
            secDayPeriods[s][d] += 2;
            for (int b = 0; b < v.units.length; b++) {
                Unit u = m.units[v.units[b]];
                int p = claimProfessor(u, o.prof[b]);
                labUse[d][k]++;
                labUse[d][k + 1]++;
                profBusy[p][d] |= bits;
            }
        }
        varSlot[v.id] = o.slot;
        mono += o.mono;
        assigned++;
    }

    /** The first placed class of a unit fixes the unit's professor and reserves the whole weekly load. */
    private int claimProfessor(Unit u, int proposed) {
        if (unitAssigned[u.id]++ == 0) {
            unitProf[u.id] = proposed;
            profLoad[proposed] += u.minutes;
        }
        return unitProf[u.id];
    }

    private void releaseProfessor(Unit u) {
        if (--unitAssigned[u.id] == 0) {
            profLoad[unitProf[u.id]] -= u.minutes;
            unitProf[u.id] = -1;
        }
    }

    private void undo(Var v, Option o) {
        removeVar(v, o.slot);
        mono -= o.mono;
    }

    /** Removes a placed variable from the state (does not touch the monotone cost). */
    private void removeVar(Var v, int slot) {
        int s = v.sec;
        int d = slot / TimeGrid.PERIODS_PER_DAY, k = slot % TimeGrid.PERIODS_PER_DAY;
        if (v.kind == SolverModel.SESSION) {
            Unit u = m.units[v.unit];
            int p = unitProf[u.id];
            secBusy[s][d] &= ~(1 << k);
            classUse[d][k]--;
            profBusy[p][d] &= ~(1 << k);
            unitDayCount[u.id][d]--;
            secDayPeriods[s][d]--;
            releaseProfessor(u);
        } else {
            int bits = 3 << k;
            secBusy[s][d] &= ~bits;
            secLab[s][d] = false;
            secDayPeriods[s][d] -= 2;
            for (int b = 0; b < v.units.length; b++) {
                Unit u = m.units[v.units[b]];
                int p = unitProf[u.id];
                labUse[d][k]--;
                labUse[d][k + 1]--;
                profBusy[p][d] &= ~bits;
                releaseProfessor(u);
            }
        }
        varSlot[v.id] = -1;
        assigned--;
    }

    // =========================================================================================== polishing (LNS)

    /**
     * Large-neighbourhood search: repeatedly remove a small group of related classes (a section's day, a professor's
     * classes, two subjects ...) from the best timetable and re-solve just that part exactly; keep any improvement.
     * Every candidate still satisfies ALL hard constraints because the same option generator is used.
     */
    private void polish() {
        polishing = true;
        activeDeadline = Math.min(deadlineNanos, System.nanoTime() + optimizeSeconds * 1_000_000_000L);
        Random rnd = new Random(20260101L);
        try {
            int stagnant = 0;
            while (System.nanoTime() < activeDeadline && stagnant < 400) {
                if (cancel != null && cancel.get()) { cancelled = true; break; }
                double before = best.cost;
                loadSolution(best);
                List<Var> destroy = chooseNeighbourhood(rnd);
                for (Var v : destroy) removeVar(v, varSlot[v.id]);
                mono = monoOfState();
                nodeStop = nodes + 1500;
                try {
                    search(0);
                } catch (StopSearch ignored) {
                    // iteration budget used up - fine
                }
                if (best.cost < before - 1e-9) stagnant = 0; else stagnant++;
            }
        } finally {
            polishing = false;
        }
    }

    private void resetState() {
        for (int[] a : secBusy) Arrays.fill(a, 0);
        for (int[] a : profBusy) Arrays.fill(a, 0);
        for (int[] a : classUse) Arrays.fill(a, 0);
        for (int[] a : labUse) Arrays.fill(a, 0);
        for (boolean[] a : secLab) Arrays.fill(a, false);
        for (int[] a : unitDayCount) Arrays.fill(a, 0);
        for (int[] a : secDayPeriods) Arrays.fill(a, 0);
        Arrays.fill(profLoad, 0);
        Arrays.fill(unitProf, -1);
        Arrays.fill(unitAssigned, 0);
        Arrays.fill(varSlot, -1);
        mono = 0;
        assigned = 0;
    }

    private void loadSolution(Solution sol) {
        resetState();
        for (Var v : m.vars) {
            Option o = new Option();
            o.slot = sol.slot[v.id];
            if (v.kind == SolverModel.SESSION) o.prof = new int[]{sol.unitProf[v.unit]};
            else {
                o.prof = new int[v.units.length];
                for (int b = 0; b < o.prof.length; b++) o.prof[b] = sol.unitProf[v.units[b]];
            }
            apply(v, o);
        }
    }

    private List<Var> chooseNeighbourhood(Random rnd) {
        Set<Var> set = new LinkedHashSet<>();
        int mode = rnd.nextInt(4);
        Var seed = m.vars[rnd.nextInt(m.vars.length)];
        if (mode == 0) {                                   // one section, one or two days
            int d1 = rnd.nextInt(TimeGrid.DAYS), d2 = rnd.nextInt(TimeGrid.DAYS);
            for (Var v : m.vars)
                if (v.sec == seed.sec) {
                    int d = varSlot[v.id] / TimeGrid.PERIODS_PER_DAY;
                    if (d == d1 || d == d2) set.add(v);
                }
        } else if (mode == 1) {                            // everything one professor teaches
            int p = unitProf[seed.kind == SolverModel.SESSION ? seed.unit : seed.units[0]];
            for (Var v : m.vars) {
                if (v.kind == SolverModel.SESSION) { if (unitProf[v.unit] == p) set.add(v); }
                else for (int u : v.units) if (unitProf[u] == p) { set.add(v); break; }
            }
        } else if (mode == 2) {                            // two subjects (units) of one section
            int picked = 0;
            List<Var> sameSection = new ArrayList<>();
            for (Var v : m.vars) if (v.sec == seed.sec) sameSection.add(v);
            Collections.shuffle(sameSection, rnd);
            Set<Integer> unitIds = new HashSet<>();
            for (Var v : sameSection) {
                int uid = v.kind == SolverModel.SESSION ? v.unit : v.units[0];
                if (unitIds.contains(uid) || unitIds.size() < 2) { unitIds.add(uid); set.add(v); }
            }
        } else {                                           // a handful of random classes
            int k = 4 + rnd.nextInt(5);
            for (int i = 0; i < k; i++) set.add(m.vars[rnd.nextInt(m.vars.length)]);
        }
        List<Var> list = new ArrayList<>(set);
        if (list.size() > 14) list = list.subList(0, 14);
        if (list.isEmpty()) list.add(seed);
        return list;
    }

    /** Recomputes the monotone partial cost of the current partial assignment from scratch. */
    private double monoOfState() {
        double c = 0;
        for (Unit u : m.units) if (unitAssigned[u.id] > 0) c += u.costOf(unitProf[u.id]);
        for (int p = 0; p < m.P; p++) {
            double util = (double) profLoad[p] / m.profCap[p];
            c += util * util * 100.0;
        }
        for (Var v : m.vars) {
            if (varSlot[v.id] < 0) continue;
            int k = varSlot[v.id] % TimeGrid.PERIODS_PER_DAY;
            int len = v.kind == SolverModel.BLOCK ? 2 : 1;
            for (int q = k; q < k + len; q++)
                if (TimeGrid.isExtensionPeriod(m.sections[v.sec].shift(), q)) c += EXT_COST;
        }
        for (Unit u : m.units)
            for (int d = 0; d < TimeGrid.DAYS; d++) {
                int n = unitDayCount[u.id][d];
                c += SAME_SUBJECT_DAY_COST * n * (n - 1) / 2.0;
            }
        for (int s = 0; s < m.S; s++)
            for (int d = 0; d < TimeGrid.DAYS; d++)
                if (secLab[s][d]) c += Math.max(0, secDayPeriods[s][d] - 2) * LAB_DAY_THEORY_COST;
        return c;
    }

    // =========================================================================================== cost

    /** Full soft-constraint cost of the current complete assignment (always >= the monotone partial cost). */
    private double fullCost() {
        double c = 0;
        for (Unit u : m.units) c += u.costOf(unitProf[u.id]);                       // preferences x seniority
        for (Unit u : m.units) {                                                    // same professor for theory + lab
            if (!u.lab || u.manual || u.linkedTheoryUnit < 0) continue;
            int theoryProfessor = unitProf[u.linkedTheoryUnit];
            if (theoryProfessor >= 0 && unitProf[u.id] != theoryProfessor)
                c += MATCHING_LAB_PROFESSOR_COST;
        }
        for (int p = 0; p < m.P; p++) {                                              // fair workload spread
            double util = (double) profLoad[p] / m.profCap[p];
            c += util * util * 100.0;
        }
        for (Var v : m.vars) {                                                       // extension slots
            int k = varSlot[v.id] % TimeGrid.PERIODS_PER_DAY;
            int len = v.kind == SolverModel.BLOCK ? 2 : 1;
            for (int q = k; q < k + len; q++)
                if (TimeGrid.isExtensionPeriod(m.sections[v.sec].shift(), q)) c += EXT_COST;
        }
        for (Unit u : m.units)                                                       // same subject twice a day
            for (int d = 0; d < TimeGrid.DAYS; d++) {
                int n = unitDayCount[u.id][d];
                c += SAME_SUBJECT_DAY_COST * n * (n - 1) / 2.0;
            }
        for (int s = 0; s < m.S; s++)                                               // keep lab days lighter in theory
            for (int d = 0; d < TimeGrid.DAYS; d++)
                if (secLab[s][d]) c += Math.max(0, secDayPeriods[s][d] - 2) * LAB_DAY_THEORY_COST;
        for (int s = 0; s < m.S; s++) {                                              // gaps, long runs, day balance
            int total = 0;
            for (int d = 0; d < TimeGrid.DAYS; d++) total += secDayPeriods[s][d];
            double avg = total / (double) TimeGrid.DAYS;
            for (int d = 0; d < TimeGrid.DAYS; d++) {
                c += 8.0 * gaps(secBusy[s][d]) + 10.0 * Math.max(0, maxRun(secBusy[s][d]) - 3);
                c += LATE_START_COST * leadingIdle(secBusy[s][d],
                        TimeGrid.firstPeriod(m.sections[s].shift(), ext), TimeGrid.endExclusive(m.sections[s].shift(), ext));
                double diff = secDayPeriods[s][d] - avg;
                c += 2.0 * diff * diff;
            }
        }
        for (int p = 0; p < m.P; p++)
            for (int d = 0; d < TimeGrid.DAYS; d++)
                c += 4.0 * gaps(profBusy[p][d]) + 6.0 * Math.max(0, maxRun(profBusy[p][d]) - 3);
        return c;
    }

    static int gaps(int mask) {
        if (mask == 0) return 0;
        int lo = Integer.numberOfTrailingZeros(mask);
        int hi = 31 - Integer.numberOfLeadingZeros(mask);
        return (hi - lo + 1) - Integer.bitCount(mask);
    }

    /** Empty section periods before the first class of a day; shift-relative so both shifts prefer their first slot. */
    static int leadingIdle(int mask, int first, int end) {
        for (int p = first; p < end; p++)
            if ((mask & (1 << p)) != 0) return p - first;
        return 0;
    }

    static int maxRun(int mask) {
        int best = 0, run = 0;
        for (int i = 0; i < TimeGrid.PERIODS_PER_DAY; i++) {
            if ((mask & (1 << i)) != 0) { run++; best = Math.max(best, run); } else run = 0;
        }
        return best;
    }

    // =========================================================================================== diagnostics

    /** Explains why a variable has no legal option in the current partial timetable. */
    private List<String> explain(Var v) {
        List<String> lines = new ArrayList<>();
        int s = v.sec;
        lines.add("Could not place: " + v.label);
        Shift shift = m.sections[s].shift();
        int base = TimeGrid.firstPeriod(shift, ext);
        int end = TimeGrid.endExclusive(shift, ext);
        if (v.kind == SolverModel.SESSION) {
            Unit u = m.units[v.unit];
            int sectionFree = 0, roomFree = 0;
            for (int d = 0; d < TimeGrid.DAYS; d++)
                for (int k = base; k < end; k++) {
                    if ((secBusy[s][d] & (1 << k)) != 0) continue;
                    sectionFree++;
                    if (classUse[d][k] < m.numClassrooms) roomFree++;
                }
            lines.add("  Section " + m.sections[s].name() + " still has " + sectionFree + " free period(s) in its shift; "
                    + roomFree + " of them have a free classroom.");
            explainUnit(lines, u, 1, base, end, s, false);
        } else {
            int nb = v.units.length;
            int pairFree = 0, labFree = 0;
            int labDaysUsed = 0;
            for (int d = 0; d < TimeGrid.DAYS; d++) if (secLab[s][d]) labDaysUsed++;
            for (int d = 0; d < TimeGrid.DAYS; d++) {
                if (secLab[s][d]) continue;
                for (int k = base; k + 1 < end; k++) {
                    if ((secBusy[s][d] & (3 << k)) != 0) continue;
                    pairFree++;
                    if (labUse[d][k] + nb <= m.numLabs && labUse[d][k + 1] + nb <= m.numLabs) labFree++;
                }
            }
            lines.add("  Section " + m.sections[s].name() + ": " + labDaysUsed + " of " + TimeGrid.DAYS
                    + " days already have a lab block; " + pairFree + " two-period window(s) are free for the section; "
                    + labFree + " of them have " + nb + " free laboratories (" + m.numLabs + " laboratories exist).");
            for (int b = 0; b < nb; b++) explainUnit(lines, m.units[v.units[b]], 2, base, end, s, true);
        }
        return lines;
    }

    private void explainUnit(List<String> lines, Unit u, int len, int base, int end, int s, boolean lab) {
        lines.add("  " + (lab ? "Lab " : "Subject ") + u.label + " needs " + u.minutes + " min/week. Professors considered:");
        if (u.cand.length == 0) { lines.add("    - nobody is eligible"); return; }
        int decided = unitProf[u.id];
        for (int p : u.cand) {
            String name = m.profName(p);
            if (decided >= 0 && decided != p) { continue; }
            int remaining = m.profCap[p] - profLoad[p];
            if (decided < 0 && remaining < u.minutes) {
                lines.add("    - " + name + ": rejected by WORKLOAD - " + remaining + " min left of " + m.profCap[p]
                        + " min, but " + u.minutes + " min are required" + (u.manual ? " (manual assignment)" : "") + ".");
                continue;
            }
            int bothFree = 0, profFree = 0, secFree = 0;
            int mask = len == 2 ? 3 : 1;
            for (int d = 0; d < TimeGrid.DAYS; d++)
                for (int k = base; k + len <= end; k++) {
                    boolean pf = (profBusy[p][d] & (mask << k)) == 0;
                    boolean sf = (secBusy[m.sectionOfUnit(u)][d] & (mask << k)) == 0;
                    if (pf) profFree++;
                    if (sf) secFree++;
                    if (pf && sf) bothFree++;
                }
            if (bothFree == 0) {
                lines.add("    - " + name + ": rejected by TIME CLASH - free windows: professor " + profFree + ", section "
                        + secFree + ", in common 0.");
            } else {
                lines.add("    - " + name + ": has " + bothFree + " common free window(s); blocked only by a combination "
                        + "of the other constraints (room counts, ordering, one-lab-per-day or another professor "
                        + "in the same paired block).");
            }
        }
    }
}
