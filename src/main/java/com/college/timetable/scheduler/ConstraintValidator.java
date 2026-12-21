package com.college.timetable.scheduler;

import com.college.timetable.model.*;
import com.college.timetable.utility.TimeGrid;

import java.util.*;

/**
 * Independent referee: checks a finished timetable against EVERY hard constraint.
 * It shares no code with the solver, so it catches solver bugs. The application runs it after every generation
 * and the automated tests use it to verify the H3/H4/I3/I4 sample timetable.
 */
public final class ConstraintValidator {
    public enum Rule {
        UNKNOWN_REFERENCE, PROFESSOR_CLASH, ROOM_CLASH, SECTION_CLASH, BATCH_CLASH, SHIFT_RESTRICTION, EXTENSION_FLAG,
        THEORY_CREDITS, LAB_CREDITS, LAB_NOT_CONSECUTIVE, LAB_PAIRING, LAB_PER_DAY, WORKLOAD, MANUAL_ASSIGNMENT,
        ROOM_TYPE, SUBJECT_SEMESTER, UNIT_PROFESSOR
    }

    public record Violation(Rule rule, String message) {
        @Override public String toString() { return rule + ": " + message; }
    }

    private ConstraintValidator() { }

    public static List<Violation> validate(ProblemData data, List<TimetableEntry> entries) {
        List<Violation> v = new ArrayList<>();
        checkEntries(data, entries, v);
        checkClashes(data, entries, v);
        checkCredits(data, entries, v);
        checkLabBlocks(data, entries, v);
        checkWorkload(data, entries, v);
        checkAssignments(data, entries, v);
        return v;
    }

    public static boolean hasViolation(List<Violation> list, Rule rule) {
        return list.stream().anyMatch(x -> x.rule() == rule);
    }

    // ------------------------------------------------------------ single-entry rules

    private static void checkEntries(ProblemData data, List<TimetableEntry> entries, List<Violation> v) {
        for (TimetableEntry e : entries) {
            Section sec = data.section(e.sectionId());
            Subject sub = data.subject(e.subjectId());
            Room room = data.room(e.roomId());
            Professor prof = data.professor(e.professorId());
            if (sec == null || sub == null || room == null || prof == null) {
                v.add(new Violation(Rule.UNKNOWN_REFERENCE, "Entry refers to a missing section, subject, room or professor: " + e));
                continue;
            }
            String what = sub.code() + " " + sec.name() + " " + TimeGrid.dayName(Math.max(0, Math.min(4, e.day()))) + " period " + e.startPeriod();
            if (e.day() < 0 || e.day() >= TimeGrid.DAYS) v.add(new Violation(Rule.SHIFT_RESTRICTION, "Invalid weekday for " + what));
            if (sub.semester() != sec.semester())
                v.add(new Violation(Rule.SUBJECT_SEMESTER, sub.code() + " (semester " + sub.semester() + ") is scheduled for section "
                        + sec.name() + " (semester " + sec.semester() + ")."));
            if (e.type() != sub.type())
                v.add(new Violation(Rule.ROOM_TYPE, "Entry type does not match subject type for " + what));
            boolean lab = sub.isLab();
            if ((lab && room.type() != RoomType.LABORATORY) || (!lab && room.type() != RoomType.CLASSROOM))
                v.add(new Violation(Rule.ROOM_TYPE, sub.code() + " (" + sub.type() + ") is in " + room.name() + " (" + room.type() + ")."));
            if (lab && e.periodCount() != 2)
                v.add(new Violation(Rule.LAB_NOT_CONSECUTIVE, "Lab " + what + " does not occupy exactly two consecutive periods."));
            if (!lab && e.periodCount() != 1)
                v.add(new Violation(Rule.THEORY_CREDITS, "Theory class " + what + " must be exactly one 50-minute period."));
            if (lab && e.batchId() == null)
                v.add(new Violation(Rule.LAB_PAIRING, "Lab " + what + " has no batch."));
            if (!lab && e.batchId() != null)
                v.add(new Violation(Rule.BATCH_CLASH, "Theory class " + what + " must belong to the whole section, not one batch."));
            // Shift restriction + extension flag
            boolean usesExt = false;
            for (int p = e.startPeriod(); p < e.endPeriodExclusive(); p++) {
                if (!TimeGrid.isAllowedPeriod(sec.shift(), p))
                    v.add(new Violation(Rule.SHIFT_RESTRICTION, what + " uses period " + p + " (" + TimeGrid.startLabel(p)
                            + ") which is outside the " + sec.shift().name() + " shift."));
                else if (TimeGrid.isExtensionPeriod(sec.shift(), p)) usesExt = true;
            }
            if (usesExt != e.extension())
                v.add(new Violation(Rule.EXTENSION_FLAG, what + (usesExt ? " uses an extension period but is not flagged as an extension class."
                        : " is flagged as an extension class but uses only normal periods.")));
        }
    }

    // ------------------------------------------------------------ clashes

    private static void checkClashes(ProblemData data, List<TimetableEntry> entries, List<Violation> v) {
        for (int i = 0; i < entries.size(); i++) {
            for (int j = i + 1; j < entries.size(); j++) {
                TimetableEntry a = entries.get(i), b = entries.get(j);
                if (!a.overlaps(b)) continue;
                String when = TimeGrid.dayName(a.day()) + " " + TimeGrid.startLabel(Math.max(a.startPeriod(), b.startPeriod()));
                if (a.professorId() == b.professorId())
                    v.add(new Violation(Rule.PROFESSOR_CLASH, name(data.professor(a.professorId())) + " teaches two classes at " + when + "."));
                if (a.roomId() == b.roomId())
                    v.add(new Violation(Rule.ROOM_CLASH, "Room " + name(data.room(a.roomId())) + " is used twice at " + when + "."));
                if (a.sectionId() == b.sectionId()) {
                    if (a.batchId() == null || b.batchId() == null)
                        v.add(new Violation(Rule.SECTION_CLASH, "Section " + name(data.section(a.sectionId())) + " has two overlapping classes at " + when + "."));
                    else if (a.batchId().equals(b.batchId()))
                        v.add(new Violation(Rule.BATCH_CLASH, "Batch " + name(data.batch(a.batchId())) + " has two overlapping classes at " + when + "."));
                }
            }
        }
    }

    // ------------------------------------------------------------ credits / completeness

    private static void checkCredits(ProblemData data, List<TimetableEntry> entries, List<Violation> v) {
        for (Section sec : data.sections()) {
            List<Batch> batches = data.batchesOf(sec.id());
            for (Subject sub : data.subjectsOfSemester(sec.semester())) {
                if (!sub.isLab()) {
                    long n = entries.stream().filter(e -> e.sectionId() == sec.id() && e.subjectId() == sub.id()).count();
                    if (n != sub.credits())
                        v.add(new Violation(Rule.THEORY_CREDITS, sub.code() + " in " + sec.name() + " has " + n + " class(es) per week; "
                                + sub.credits() + " required (1 credit = one 50-minute class)."));
                } else {
                    for (Batch b : batches) {
                        long n = entries.stream().filter(e -> e.sectionId() == sec.id() && e.subjectId() == sub.id()
                                && Objects.equals(e.batchId(), b.id())).count();
                        if (n != sub.credits())
                            v.add(new Violation(Rule.LAB_CREDITS, "Lab " + sub.code() + " in " + sec.name() + " / " + b.name() + " has " + n
                                    + " session(s) per week; " + sub.credits() + " required (1 credit = one 100-minute session)."));
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------ paired lab blocks

    private static void checkLabBlocks(ProblemData data, List<TimetableEntry> entries, List<Violation> v) {
        Map<String, List<TimetableEntry>> blocks = new LinkedHashMap<>();
        for (TimetableEntry e : entries)
            if (e.type() == SubjectType.LAB)
                blocks.computeIfAbsent(e.sectionId() + "/" + e.day() + "/" + e.startPeriod(), k -> new ArrayList<>()).add(e);
        Map<String, Integer> blocksPerDay = new HashMap<>();
        for (List<TimetableEntry> block : blocks.values()) {
            TimetableEntry first = block.get(0);
            Section sec = data.section(first.sectionId());
            if (sec == null) continue;
            List<Batch> batches = data.batchesOf(sec.id());
            Set<Long> seen = new HashSet<>();
            for (TimetableEntry e : block) {
                if (e.batchId() != null && !seen.add(e.batchId()))
                    v.add(new Violation(Rule.LAB_PAIRING, "Batch " + name(data.batch(e.batchId())) + " has two labs at the same time."));
                if (e.periodCount() != first.periodCount())
                    v.add(new Violation(Rule.LAB_PAIRING, "Labs of " + sec.name() + " in one block have different lengths."));
            }
            for (Batch b : batches)
                if (!seen.contains(b.id()))
                    v.add(new Violation(Rule.LAB_PAIRING, "Lab block of " + sec.name() + " on " + TimeGrid.dayName(first.day()) + " at "
                            + TimeGrid.startLabel(first.startPeriod()) + " has no session for " + b.name()
                            + " (both batches must have their lab at the same time)."));
            // a lab that starts at a different time than its mate overlaps another block of the same section
            blocksPerDay.merge(sec.id() + "/" + first.day(), 1, Integer::sum);
        }
        for (Map.Entry<String, Integer> en : blocksPerDay.entrySet())
            if (en.getValue() > 1) {
                String[] parts = en.getKey().split("/");
                Section sec = data.section(Long.parseLong(parts[0]));
                v.add(new Violation(Rule.LAB_PER_DAY, "Section " + name(sec) + " has " + en.getValue() + " lab blocks on "
                        + TimeGrid.dayName(Integer.parseInt(parts[1])) + " (maximum 1)."));
            }
    }

    // ------------------------------------------------------------ workload

    private static void checkWorkload(ProblemData data, List<TimetableEntry> entries, List<Violation> v) {
        Map<Long, Integer> minutes = new HashMap<>();
        for (TimetableEntry e : entries) minutes.merge(e.professorId(), e.minutes(), Integer::sum);
        for (Professor p : data.professors()) {
            int used = minutes.getOrDefault(p.id(), 0);
            if (used > p.maxWeeklyMinutes())
                v.add(new Violation(Rule.WORKLOAD, p.name() + " is scheduled for " + used + " min/week; limit is " + p.maxWeeklyMinutes() + " min."));
            if (p.maxWeeklyHours() > Professor.ABSOLUTE_MAX_WEEKLY_HOURS)
                v.add(new Violation(Rule.WORKLOAD, p.name() + " has a workload limit above 14 hours."));
        }
    }

    // ------------------------------------------------------------ assignments

    private static void checkAssignments(ProblemData data, List<TimetableEntry> entries, List<Violation> v) {
        // one professor per theory subject per section / per lab subject per batch
        Map<String, Set<Long>> unitProfs = new HashMap<>();
        for (TimetableEntry e : entries)
            unitProfs.computeIfAbsent(e.sectionId() + ":" + e.subjectId() + ":" + e.batchId(), k -> new HashSet<>()).add(e.professorId());
        for (Map.Entry<String, Set<Long>> en : unitProfs.entrySet())
            if (en.getValue().size() > 1)
                v.add(new Violation(Rule.UNIT_PROFESSOR, "More than one professor teaches the same subject for the same class group: " + en.getKey()));
        for (TeachingAssignment a : data.assignments()) {
            for (TimetableEntry e : entries) {
                if (e.sectionId() != a.sectionId() || e.subjectId() != a.subjectId()) continue;
                if (a.batchId() != null && !a.batchId().equals(e.batchId())) continue;
                if (e.professorId() != a.professorId())
                    v.add(new Violation(Rule.MANUAL_ASSIGNMENT, "Manual assignment of " + name(data.professor(a.professorId())) + " to "
                            + data.subject(a.subjectId()).code() + " in " + name(data.section(a.sectionId())) + " was not respected."));
            }
        }
    }

    private static String name(Object o) {
        return o == null ? "?" : o.toString();
    }
}
