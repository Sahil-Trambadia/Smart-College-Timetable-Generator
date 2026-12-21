package com.college.timetable.scheduler;

import com.college.timetable.model.Shift;
import com.college.timetable.scheduler.SolverModel.Unit;
import com.college.timetable.scheduler.SolverModel.Var;
import com.college.timetable.utility.TimeGrid;

import java.util.*;

/**
 * Fast, exact necessary-condition checks that run BEFORE the search.
 * Every finding returned here is a mathematical proof that no timetable can exist, with an explanation.
 *
 * <p>The most important check is the workload check: units (a theory subject of a section, or a lab subject of
 * one batch) must be given to professors without exceeding any weekly limit. It is solved as a maximum-flow problem
 * (a relaxation: minutes may be split between professors). If even the relaxation fails, the minimum cut names the
 * exact set of classes and the exact set of professors that cannot cope.
 */
final class ProblemPreChecker {
    private ProblemPreChecker() { }

    static List<String> findProofs(SolverModel m, boolean withExtension) {
        List<String> out = new ArrayList<>();
        workloadFlow(m, out);
        if (out.isEmpty()) workloadPacking(m, out);
        sectionPeriods(m, withExtension, out);
        roomCapacity(m, withExtension, out);
        labPairing(m, out);
        return out;
    }

    // ------------------------------------------------------------------ workload (max-flow / min-cut)

    private static void workloadFlow(SolverModel m, List<String> out) {
        int U = m.units.length, P = m.P;
        int n = U + P + 2, src = U + P, snk = U + P + 1;
        long[][] cap = new long[n][n];
        long total = 0;
        for (Unit u : m.units) {
            cap[src][u.id] = u.minutes;
            total += u.minutes;
            for (int p : u.cand) cap[u.id][U + p] = Long.MAX_VALUE / 4;
        }
        for (int p = 0; p < P; p++) cap[U + p][snk] = usable(m.profCap[p]);
        long flow = 0;
        while (true) {                                           // Edmonds-Karp
            int[] prev = new int[n];
            Arrays.fill(prev, -1);
            prev[src] = src;
            ArrayDeque<Integer> q = new ArrayDeque<>();
            q.add(src);
            while (!q.isEmpty() && prev[snk] < 0) {
                int x = q.poll();
                for (int y = 0; y < n; y++) if (prev[y] < 0 && cap[x][y] > 0) { prev[y] = x; q.add(y); }
            }
            if (prev[snk] < 0) break;
            long push = Long.MAX_VALUE;
            for (int v = snk; v != src; v = prev[v]) push = Math.min(push, cap[prev[v]][v]);
            for (int v = snk; v != src; v = prev[v]) { cap[prev[v]][v] -= push; cap[v][prev[v]] += push; }
            flow += push;
        }
        if (flow >= total) return;
        // Minimum cut: everything still reachable from the source in the residual graph.
        boolean[] reach = new boolean[n];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        reach[src] = true;
        q.add(src);
        while (!q.isEmpty()) {
            int x = q.poll();
            for (int y = 0; y < n; y++) if (!reach[y] && cap[x][y] > 0) { reach[y] = true; q.add(y); }
        }
        long demand = 0, supply = 0;
        List<String> unitNames = new ArrayList<>(), profNames = new ArrayList<>();
        for (Unit u : m.units) if (reach[u.id]) { demand += u.minutes; unitNames.add(u.label); }
        for (int p = 0; p < P; p++) if (reach[U + p]) { supply += usable(m.profCap[p]); profNames.add(m.profName(p)); }
        out.add("WORKLOAD IS IMPOSSIBLE: " + unitNames.size() + " class group(s) need " + demand + " minutes per week, but the only "
                + "professors allowed to teach them (" + profNames.size() + ") can give " + supply + " minutes in total.");
        out.add("  Class groups: " + abbreviate(unitNames, 12));
        out.add("  Professors that could teach them: " + (profNames.isEmpty() ? "NONE" : String.join("; ", profNames)));
        out.add("  Shortfall: " + (demand - supply) + " minutes (each professor limit only counts whole 50-minute periods, e.g. 12 h = 720 min can use 700 min). Increasing the limit is not allowed to hide this - add eligible professors "
                + "(more subject preferences), reassign manual assignments, or reduce the subjects/credits.");
    }

    /** Every class is a whole number of 50-minute periods, so a limit of 720 min can really only be used up to 700 min. */
    private static int usable(int capMinutes) { return capMinutes / 50 * 50; }

    // ------------------------------------------------------------------ workload packing (exact, time ignored)

    private static final long PACKING_NODE_LIMIT = 400_000L;

    /**
     * Can the class groups be divided among their eligible professors without exceeding any limit at all
     * (ignoring timetable times)? Exact depth-first search; if it finishes without a solution that is a proof.
     * If it hits its node limit nothing is claimed.
     */
    private static void workloadPacking(SolverModel m, List<String> out) {
        int U = m.units.length;
        Integer[] order = new Integer[U];
        for (int i = 0; i < U; i++) order[i] = i;
        Arrays.sort(order, Comparator.<Integer>comparingInt(i -> m.units[i].cand.length)
                .thenComparing(i -> -m.units[i].minutes).thenComparing(i -> m.units[i].subj));
        int[] rem = new int[m.P];
        for (int p = 0; p < m.P; p++) rem[p] = usable(m.profCap[p]);
        int[] chosenPos = new int[U];
        String[] keys = new String[U];
        for (int k = 0; k < U; k++) keys[k] = m.units[order[k]].subj + ":" + m.units[order[k]].minutes + ":" + Arrays.toString(m.units[order[k]].cand);
        long[] nodes = {0};
        int result = pack(m, order, keys, rem, chosenPos, 0, nodes);
        if (result == 0)
            out.add("WORKLOAD CANNOT BE DIVIDED: even ignoring timetable times, the " + U + " class groups cannot be shared among their eligible "
                    + "professors without exceeding some weekly limit (limits count whole 50-minute periods). Every combination was checked.");
    }

    /** @return 1 found, 0 proven impossible, -1 inconclusive (node limit). */
    private static int pack(SolverModel m, Integer[] order, String[] keys, int[] rem, int[] chosenPos, int k, long[] nodes) {
        if (k == order.length) return 1;
        if (++nodes[0] > PACKING_NODE_LIMIT) return -1;
        Unit u = m.units[order[k]];
        int startPos = (k > 0 && keys[k].equals(keys[k - 1])) ? chosenPos[k - 1] : 0;   // identical groups: break symmetry
        boolean inconclusive = false;
        for (int pos = startPos; pos < u.cand.length; pos++) {
            int p = u.cand[pos];
            if (rem[p] < u.minutes) continue;
            rem[p] -= u.minutes;
            chosenPos[k] = pos;
            int r = pack(m, order, keys, rem, chosenPos, k + 1, nodes);
            rem[p] += u.minutes;
            if (r == 1) return 1;
            if (r == -1) { inconclusive = true; break; }
        }
        return inconclusive ? -1 : 0;
    }

    private static String abbreviate(List<String> items, int max) {
        if (items.size() <= max) return String.join(", ", items);
        return String.join(", ", items.subList(0, max)) + " ... (+" + (items.size() - max) + " more)";
    }

    // ------------------------------------------------------------------ section periods

    private static void sectionPeriods(SolverModel m, boolean ext, List<String> out) {
        int avail = TimeGrid.DAYS * (TimeGrid.NORMAL_PERIODS + (ext ? TimeGrid.EXTENSION_PERIODS : 0));
        for (int s = 0; s < m.S; s++) {
            int need = 0;
            for (Var v : m.vars) {
                if (v.sec != s) continue;
                need += v.kind == SolverModel.SESSION ? 1 : 2;
            }
            if (need > avail)
                out.add("SECTION OVERLOADED: " + m.sections[s].name() + " needs " + need + " periods per week but its shift offers "
                        + "only " + avail + (ext ? " (including extension periods)." : "."));
        }
    }

    // ------------------------------------------------------------------ rooms

    private static void roomCapacity(SolverModel m, boolean ext, List<String> out) {
        for (Shift shift : Shift.values()) {
            int theory = 0, labPeriods = 0;
            for (Var v : m.vars) {
                if (m.sections[v.sec].shift() != shift) continue;
                if (v.kind == SolverModel.SESSION) theory++; else labPeriods += 2 * v.units.length;
            }
            int periods = TimeGrid.DAYS * (TimeGrid.NORMAL_PERIODS + (ext ? TimeGrid.EXTENSION_PERIODS : 0));
            if (theory > (long) m.numClassrooms * periods)
                out.add("NOT ENOUGH CLASSROOMS: the " + shift.name().toLowerCase() + " shift needs " + theory + " classroom-periods per week "
                        + "but " + m.numClassrooms + " classroom(s) provide only " + (m.numClassrooms * periods) + ".");
            if (labPeriods > (long) m.numLabs * periods)
                out.add("NOT ENOUGH LABORATORIES: the " + shift.name().toLowerCase() + " shift needs " + labPeriods + " laboratory-periods per week "
                        + "but " + m.numLabs + " laboratory(ies) provide only " + (m.numLabs * periods) + ".");
        }
    }

    // ------------------------------------------------------------------ paired labs

    private static void labPairing(SolverModel m, List<String> out) {
        for (Var v : m.vars) {
            if (v.kind != SolverModel.BLOCK) continue;
            int nb = v.units.length;
            if (m.numLabs < nb)
                out.add("NOT ENOUGH LABORATORIES FOR PAIRING: " + m.sections[v.sec].name() + " has " + nb + " batches that must run their "
                        + "labs at the same time, but only " + m.numLabs + " laboratory(ies) exist.");
            for (int a = 0; a < nb; a++)
                for (int b = a + 1; b < nb; b++) {
                    Unit ua = m.units[v.units[a]], ub = m.units[v.units[b]];
                    if (ua.manual && ub.manual && ua.cand.length == 1 && ub.cand.length == 1 && ua.cand[0] == ub.cand[0])
                        out.add("PAIRED LAB CONFLICT: " + m.profName(ua.cand[0]) + " is manually assigned to both " + ua.label + " and "
                                + ub.label + ", which must run at the same time in " + m.sections[v.sec].name() + ".");
                }
        }
    }
}
