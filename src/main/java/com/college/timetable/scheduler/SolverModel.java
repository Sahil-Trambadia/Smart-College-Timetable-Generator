package com.college.timetable.scheduler;

import com.college.timetable.model.*;
import com.college.timetable.utility.TimeGrid;

import java.util.*;

/**
 * Converts {@link ProblemData} into the compact structures used by the solver.
 *
 * <ul>
 *   <li><b>Unit</b> = something that gets exactly ONE professor for the whole week:
 *       a theory subject of a section, or a lab subject of ONE batch of a section.</li>
 *   <li><b>Variable</b> = something that must be placed on the timetable:
 *       one theory session (a 50-minute class) or one PAIRED LAB BLOCK of a section.</li>
 * </ul>
 *
 * A lab block holds one lab session for EVERY batch of the section at the same start time
 * (two consecutive periods). Block j gives batch b the lab number (j+b) mod T, where T is the
 * total number of lab credits of the section, so every batch attends every lab exactly as many
 * times as its credits require, and different batches run different (or the same) labs together.
 */
final class SolverModel {
    static final int SESSION = 0;
    static final int BLOCK = 1;
    static final int UNRANKED = 12;

    static final class Unit {
        int id, sec, subj, batchNo;           // batchNo = -1 for theory
        int linkedTheoryUnit = -1;             // matching theory unit in the same section, for lab alignment
        boolean lab, manual;
        int minutes, sessions;
        int[] cand = new int[0];              // professor indexes, best first
        double[] candCost = new double[0];
        int[] vars = new int[0];              // theory: the session variables in order
        String label;

        double costOf(int prof) {
            for (int i = 0; i < cand.length; i++) if (cand[i] == prof) return candCost[i];
            return 0;
        }
    }

    static final class Var {
        int id, kind, sec, unit, idx;         // SESSION: unit + idx (session number)
        int[] units = new int[0];             // BLOCK: one lab unit per batch
        int blockNo;
        String label;
    }

    final ProblemData data;
    final SchedulerConfig cfg;
    final List<String> issues = new ArrayList<>();
    final List<String> warnings = new ArrayList<>();

    final int P, S;
    final Professor[] profs;
    final int[] profCap;
    final double[] profWeight;
    final Section[] sections;
    final int[] secBatches;
    final long[][] batchIds;
    final Subject[] subjects;
    final List<Unit> unitList = new ArrayList<>();
    final List<Var> varList = new ArrayList<>();
    Unit[] units;
    Var[] vars;
    int numClassrooms, numLabs, maxBatches;

    private final Map<Long, Integer> profIndex = new HashMap<>();
    private final Map<Long, Integer> subjIndex = new HashMap<>();
    private final Map<String, Integer> unitIndex = new HashMap<>();

    SolverModel(ProblemData data, SchedulerConfig cfg) {
        this.data = data;
        this.cfg = cfg;
        P = data.professors().size();
        S = data.sections().size();
        profs = data.professors().toArray(new Professor[0]);
        profCap = new int[P];
        profWeight = new double[P];
        sections = data.sections().toArray(new Section[0]);
        subjects = data.subjects().toArray(new Subject[0]);
        secBatches = new int[S];
        batchIds = new long[S][];

        indexProfessors();
        for (int i = 0; i < subjects.length; i++) subjIndex.put(subjects[i].id(), i);
        countRooms();
        for (int s = 0; s < S; s++) buildSection(s);
        units = unitList.toArray(new Unit[0]);
        vars = varList.toArray(new Var[0]);
        validateManualAssignments();
        if (units.length == 0) issues.add("There is nothing to schedule: no section has subjects for its semester.");
    }

    // ---------------------------------------------------------------- professors

    private void indexProfessors() {
        Integer[] order = new Integer[P];
        for (int i = 0; i < P; i++) { order[i] = i; profIndex.put(profs[i].id(), i); profCap[i] = profs[i].maxWeeklyMinutes(); }
        // Seniority order: designation priority first, earlier joining date as tie-breaker.
        Arrays.sort(order, Comparator.<Integer>comparingInt(i -> profs[i].designation().priority())
                .thenComparing(i -> profs[i].dateOfJoining()));
        for (int rank = 0; rank < P; rank++) {
            int p = order[rank];
            // Weight multiplies "how much a professor's preference is NOT satisfied".
            // HOD ... Lecturer -> 50..10 plus a small seniority tie-break bonus.
            profWeight[p] = 10.0 * (6 - profs[p].designation().priority()) + 5.0 * (P - rank) / P;
            if (profs[p].maxWeeklyHours() > Professor.ABSOLUTE_MAX_WEEKLY_HOURS)
                issues.add("Professor " + profs[p].name() + " has a workload limit above 14 hours.");
        }
    }

    private void countRooms() {
        for (Room r : data.rooms()) {
            if (r.type() == RoomType.CLASSROOM) numClassrooms++; else numLabs++;
        }
    }

    // ---------------------------------------------------------------- sections, units, variables

    private void buildSection(int s) {
        Section sec = sections[s];
        List<Batch> batches = data.batchesOf(sec.id());
        secBatches[s] = batches.size();
        batchIds[s] = batches.stream().mapToLong(Batch::id).toArray();
        maxBatches = Math.max(maxBatches, batches.size());
        if (batches.isEmpty()) { issues.add("Section " + sec.name() + " has no batches."); return; }
        List<Subject> semSubjects = data.subjectsOfSemester(sec.semester());
        if (semSubjects.isEmpty()) {
            issues.add("Section " + sec.name() + " has no subjects defined for semester " + sec.semester() + ".");
            return;
        }
        List<Subject> labs = new ArrayList<>();
        for (Subject sub : semSubjects) {
            if (sub.isLab()) { labs.add(sub); continue; }
            Unit u = newUnit(s, sub, -1);
            u.vars = new int[sub.credits()];
            for (int i = 0; i < sub.credits(); i++) {
                Var v = newVar(SESSION, s);
                v.unit = u.id; v.idx = i;
                v.label = u.label + " (class " + (i + 1) + " of " + sub.credits() + ")";
                u.vars[i] = v.id;
            }
        }
        // One lab unit per (lab subject, batch); one paired block per lab credit.
        // If a matching theory subject exists in this section, keep its unit linked so the solver
        // can favor the same professor for the lab.
        for (Subject sub : labs) {
            Subject theory = matchingTheorySubject(sub, semSubjects);
            int theoryUnit = theory == null ? -1
                    : unitIndex.getOrDefault(key(s, subjIndex.get(theory.id()), -1), -1);
            for (int b = 0; b < batches.size(); b++) newUnit(s, sub, b, theoryUnit);
        }
        List<Subject> occurrences = new ArrayList<>();
        for (Subject sub : labs) for (int i = 0; i < sub.credits(); i++) occurrences.add(sub);
        int t = occurrences.size();
        if (t > TimeGrid.DAYS)
            issues.add("Section " + sec.name() + " needs " + t + " lab blocks per week but only one lab block per day is "
                    + "allowed (" + TimeGrid.DAYS + " days).");
        for (int j = 0; j < t; j++) {
            Var v = newVar(BLOCK, s);
            v.blockNo = j;
            v.units = new int[batches.size()];
            StringBuilder lbl = new StringBuilder("Paired lab block " + (j + 1) + " of " + sec.name() + " [");
            for (int b = 0; b < batches.size(); b++) {
                Subject sub = occurrences.get((j + b) % t);
                v.units[b] = unitIndex.get(key(s, subjIndex.get(sub.id()), b));
                lbl.append(b > 0 ? ", " : "").append(batches.get(b).name()).append(": ").append(sub.code());
            }
            v.label = lbl.append("]").toString();
        }
    }

    private Unit newUnit(int s, Subject sub, int batchNo) {
        return newUnit(s, sub, batchNo, -1);
    }

    private Unit newUnit(int s, Subject sub, int batchNo, int linkedTheoryUnit) {
        Unit u = new Unit();
        u.id = unitList.size();
        u.sec = s;
        u.subj = subjIndex.get(sub.id());
        u.batchNo = batchNo;
        u.linkedTheoryUnit = linkedTheoryUnit;
        u.lab = sub.isLab();
        u.minutes = sub.weeklyMinutes();
        u.sessions = sub.sessionsPerWeek();
        u.label = sub.code() + " / " + sections[s].name() + (batchNo >= 0 ? " / Batch " + (batchNo + 1) : "");
        buildCandidates(u, sub, s, batchNo);
        unitList.add(u);
        unitIndex.put(key(s, u.subj, batchNo), u.id);
        return u;
    }

    /** Match a lab only to its corresponding theory subject, using normalized names or course codes. */
    private static Subject matchingTheorySubject(Subject lab, List<Subject> semesterSubjects) {
        String labName = normalizedSubjectName(lab.name());
        List<Subject> nameMatches = semesterSubjects.stream()
                .filter(s -> !s.isLab() && !labName.isEmpty() && labName.equals(normalizedSubjectName(s.name())))
                .toList();
        if (nameMatches.size() == 1) return nameMatches.get(0);

        Set<String> labCodes = normalizedCourseCodes(lab.code(), true);
        List<Subject> codeMatches = semesterSubjects.stream()
                .filter(s -> !s.isLab() && !Collections.disjoint(labCodes, normalizedCourseCodes(s.code(), false)))
                .toList();
        return codeMatches.size() == 1 ? codeMatches.get(0) : null;
    }

    private static String normalizedSubjectName(String name) {
        if (name == null) return "";
        return name.toLowerCase(Locale.ROOT)
                .replaceAll("\\b(laboratory|practical|lab|theory)\\b", " ")
                .replaceAll("[^a-z0-9]", "");
    }

    private static Set<String> normalizedCourseCodes(String code, boolean labCode) {
        if (code == null) return Set.of();
        String normalized = code.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        Set<String> keys = new HashSet<>();
        if (normalized.isEmpty()) return keys;
        keys.add(normalized);
        for (String suffix : List.of("laboratory", "practical", "theory", "lab"))
            if (normalized.endsWith(suffix) && normalized.length() > suffix.length())
                keys.add(normalized.substring(0, normalized.length() - suffix.length()));
        // Common lab-code styles append L (DAAL, CS301L) or insert it before the number (CSL301).
        if (normalized.endsWith("l") && normalized.length() > 1)
            keys.add(normalized.substring(0, normalized.length() - 1));
        if (labCode) {
            int digit = -1;
            for (int i = 0; i < normalized.length(); i++)
                if (Character.isDigit(normalized.charAt(i))) { digit = i; break; }
            if (digit > 1 && normalized.charAt(digit - 1) == 'l')
                keys.add(normalized.substring(0, digit - 1) + normalized.substring(digit));
        }
        return keys;
    }

    private Var newVar(int kind, int s) {
        Var v = new Var();
        v.id = varList.size();
        v.kind = kind;
        v.sec = s;
        varList.add(v);
        return v;
    }

    private static String key(int s, int subj, int batchNo) { return s + ":" + subj + ":" + batchNo; }

    // ---------------------------------------------------------------- candidates

    private void buildCandidates(Unit u, Subject sub, int s, int batchNo) {
        Section sec = sections[s];
        Long wantedBatch = batchNo >= 0 ? batchIds[s][batchNo] : null;
        // Manual assignments are hard: the named professor is the ONLY candidate.
        Set<Long> manual = new LinkedHashSet<>();
        for (TeachingAssignment a : data.assignments()) {
            if (a.sectionId() != sec.id() || a.subjectId() != sub.id()) continue;
            if (sub.isLab()) {
                if (a.batchId() == null) {
                    issues.add("Lab assignment for " + sub.code() + " in section " + sec.name() + " has no batch. "
                            + "Lab professors must be assigned per batch (both batches run at the same time, "
                            + "so one professor cannot teach both).");
                    continue;
                }
                if (!a.batchId().equals(wantedBatch)) continue;
            } else if (a.batchId() != null) continue;
            manual.add(a.professorId());
        }
        List<int[]> ranked = new ArrayList<>();   // {profIndex, rank}
        if (!manual.isEmpty()) {
            u.manual = true;
            if (manual.size() > 1)
                issues.add("Conflicting manual assignments for " + u.label + ": more than one professor assigned.");
            for (long pid : manual) {
                Integer pi = profIndex.get(pid);
                if (pi == null) continue;
                int rank = data.rank(pid, sub.id()).orElse(UNRANKED);
                ranked.add(new int[]{pi, rank});
                break;
            }
        } else {
            for (int p = 0; p < P; p++) {
                OptionalInt r = data.rank(profs[p].id(), sub.id());
                if (r.isPresent()) ranked.add(new int[]{p, r.getAsInt()});
                else if (!cfg.strictEligibility()) ranked.add(new int[]{p, UNRANKED});
            }
            // A professor eligible for this section's matching theory subject is also a lab
            // candidate. This lets the same-professor preference work even in strict mode when
            // that professor did not separately rank the lab.
            if (u.lab && u.linkedTheoryUnit >= 0) {
                Unit theory = unitList.get(u.linkedTheoryUnit);
                Set<Integer> existing = new HashSet<>();
                for (int[] candidate : ranked) existing.add(candidate[0]);
                for (int p : theory.cand) if (existing.add(p)) {
                    int rank = data.rank(profs[p].id(), sub.id()).orElse(UNRANKED);
                    ranked.add(new int[]{p, rank});
                }
            }
        }
        // Search matching-theory professors first for linked labs. The final objective still
        // includes the professor's normal preference cost and evaluates the alignment explicitly.
        ranked.sort(Comparator.<int[]>comparingDouble(a -> prefCost(a[0], a[1])
                        + profs[a[0]].designation().priority() * 0.5
                        + (isLinkedTheoryCandidate(u, a[0]) ? 0 : 4000))
                .thenComparingInt(a -> a[0]));
        u.cand = new int[ranked.size()];
        u.candCost = new double[ranked.size()];
        for (int i = 0; i < ranked.size(); i++) {
            u.cand[i] = ranked.get(i)[0];
            u.candCost[i] = prefCost(ranked.get(i)[0], ranked.get(i)[1]);
        }
        if (u.cand.length == 0) {
            issues.add("No eligible professor for " + u.label + ": nobody ranked " + sub.code() + " in their preferences"
                    + " and no manual assignment exists.");
        }
    }

    private boolean isLinkedTheoryCandidate(Unit u, int prof) {
        if (!u.lab || u.linkedTheoryUnit < 0) return false;
        for (int theoryProf : unitList.get(u.linkedTheoryUnit).cand)
            if (theoryProf == prof) return true;
        return false;
    }

    double prefCost(int prof, int rank) { return (rank - 1) * profWeight[prof] * 5.0; }

    private void validateManualAssignments() {
        // The same professor manually assigned to both batches of a lab subject is allowed only if the
        // labs are different; the solver will detect real clashes, this just warns about workload.
        int[] manualLoad = new int[P];
        for (Unit u : units) if (u.manual && u.cand.length == 1) manualLoad[u.cand[0]] += u.minutes;
        for (int p = 0; p < P; p++)
            if (manualLoad[p] > profCap[p])
                issues.add("Manual assignments give " + profs[p].name() + " " + manualLoad[p] + " minutes per week, but the "
                        + "limit is " + profCap[p] + " minutes (" + profs[p].maxWeeklyHours() + " h).");
    }

    // ---------------------------------------------------------------- helpers for reports

    int sectionOfUnit(Unit u) { return u.sec; }

    String profName(int p) { return profs[p].name() + " (" + profs[p].designation().label() + ")"; }
}
