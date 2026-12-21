package com.college.timetable.scheduler;

import com.college.timetable.model.*;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Collectors;

import static com.college.timetable.scheduler.TestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SchedulerBehaviourTest {
    private static SchedulerConfig fast() { return new SchedulerConfig().maxSeconds(20).optimizeSeconds(1); }

    private static SchedulingResult run(ProblemData d) { return new TimetableScheduler().generate(d, fast(), null); }

    private static void assertValid(ProblemData d, SchedulingResult r) {
        assertTrue(r.isSolved(), r.reportText());
        List<ConstraintValidator.Violation> v = ConstraintValidator.validate(d, r.entries());
        assertTrue(v.isEmpty(), v.toString());
    }

    @Test void higherRankedSubjectWinsOverLowerRank() {
        // Two eligible professors with identical seniority and limits; the one who ranked the subject first must get it.
        Professor a = prof(1, Designation.ASSISTANT_PROFESSOR, "2020-01-01", 12), b = prof(2, Designation.ASSISTANT_PROFESSOR, "2020-01-01", 12);
        Subject x = theory(1, "X1", 1, 3), y = theory(2, "Y1", 1, 3);
        // a ranks X first, Y second. b ranks Y first, X second.
        ProblemData d = problem(1, 1, List.of(a, b), List.of(x, y), rooms(2, 0), all(prefs(1, 1, 2), prefs(2, 2, 1)), List.of());
        SchedulingResult r = run(d);
        assertValid(d, r);
        assertEquals(1L, professorOf(r, 1), "professor a should teach X1");
        assertEquals(2L, professorOf(r, 2), "professor b should teach Y1");
    }

    @Test void designationPriorityDecidesWhoGetsTheContestedSubject() {
        // Each professor can only carry ONE of the two subjects (100 min limit not possible, so 2 h = 120 min vs 100 min subjects).
        Professor hod = prof(1, Designation.HOD, "2005-01-01", 2), lecturer = prof(2, Designation.LECTURER, "2023-01-01", 2);
        Subject x = theory(1, "X1", 1, 2), y = theory(2, "Y1", 1, 2);
        ProblemData d = problem(1, 1, List.of(hod, lecturer), List.of(x, y), rooms(2, 0), all(prefs(1, 1, 2), prefs(2, 1, 2)), List.of());
        SchedulingResult r = new TimetableScheduler().generate(d, new SchedulerConfig().maxSeconds(20).optimizeSeconds(2), null);
        assertValid(d, r);
        assertEquals(1L, professorOf(r, 1), "the HOD must get the commonly preferred subject");
        assertEquals(2L, professorOf(r, 2));
    }

    @Test void manualAssignmentIsNeverReplaced() {
        Professor a = prof(1, Designation.HOD, "2005-01-01", 12), b = prof(2, Designation.LECTURER, "2023-01-01", 12);
        Subject x = theory(1, "X1", 1, 3);
        // Both prefer... a ranks X first, b ranks it last, but the administrator assigned b.
        ProblemData d = problem(1, 1, List.of(a, b), List.of(x), rooms(1, 0), all(prefs(1, 1), prefs(2, 1)),
                List.of(new TeachingAssignment(1L, 2, 1, 1, null)));
        SchedulingResult r = run(d);
        assertValid(d, r);
        assertEquals(2L, professorOf(r, 1));
    }

    @Test void twoDifferentLabsRunSimultaneouslyForTheTwoBatches() {
        List<Professor> ps = List.of(prof(1, Designation.PROFESSOR, "2010-01-01", 12), prof(2, Designation.PROFESSOR, "2011-01-01", 12),
                prof(3, Designation.PROFESSOR, "2012-01-01", 12), prof(4, Designation.PROFESSOR, "2013-01-01", 12));
        List<Subject> subs = List.of(lab(1, "LA", 1, 1), lab(2, "LB", 1, 1));
        List<Preference> pr = new ArrayList<>();
        for (long p = 1; p <= 4; p++) pr.addAll(prefs(p, 1, 2));
        ProblemData d = problem(1, 1, ps, subs, rooms(1, 2), pr, List.of());
        SchedulingResult r = run(d);
        assertValid(d, r);
        assertEquals(4, r.entries().size());
        Map<String, List<TimetableEntry>> blocks = r.entries().stream().collect(Collectors.groupingBy(e -> e.day() + "/" + e.startPeriod()));
        assertEquals(2, blocks.size(), "two lab blocks");
        Set<Integer> days = new HashSet<>();
        for (List<TimetableEntry> b : blocks.values()) {
            assertEquals(2, b.size());
            assertNotEquals(b.get(0).subjectId(), b.get(1).subjectId(), "different labs at the same time");
            assertNotEquals(b.get(0).roomId(), b.get(1).roomId());
            assertNotEquals(b.get(0).professorId(), b.get(1).professorId());
            assertEquals(b.get(0).startPeriod(), b.get(1).startPeriod());
            days.add(b.get(0).day());
        }
        assertEquals(2, days.size(), "at most one lab block per day");
        // Each batch attends each lab once.
        for (long batch = 1; batch <= 2; batch++) {
            final long bb = batch;
            assertEquals(Set.of(1L, 2L), r.entries().stream().filter(e -> e.batchId() == bb).map(TimetableEntry::subjectId).collect(Collectors.toSet()));
        }
    }

    @Test void sameLabForBothBatchesNeedsTwoProfessorsAndTwoLabRooms() {
        List<Professor> ps = List.of(prof(1, Designation.PROFESSOR, "2010-01-01", 12), prof(2, Designation.PROFESSOR, "2011-01-01", 12));
        ProblemData d = problem(1, 1, ps, List.of(lab(1, "LA", 1, 1)), rooms(1, 2), all(prefs(1, 1), prefs(2, 1)), List.of());
        SchedulingResult r = run(d);
        assertValid(d, r);
        assertEquals(2, r.entries().size());
        assertEquals(r.entries().get(0).startPeriod(), r.entries().get(1).startPeriod());
        assertEquals(r.entries().get(0).day(), r.entries().get(1).day());
        assertNotEquals(r.entries().get(0).professorId(), r.entries().get(1).professorId());
    }

    @Test void onlyOneProfessorForTwoSimultaneousBatchLabsIsInfeasible() {
        ProblemData d = problem(1, 1, List.of(prof(1, Designation.PROFESSOR, "2010-01-01", 12)), List.of(lab(1, "LA", 1, 1)), rooms(1, 2),
                prefs(1, 1), List.of());
        SchedulingResult r = run(d);
        assertEquals(SchedulingResult.Status.INFEASIBLE, r.status(), r.reportText());
    }

    @Test void normalSlotsAreUsedWhenTheyAreEnough() {
        List<Professor> ps = List.of(prof(1, Designation.PROFESSOR, "2010-01-01", 12), prof(2, Designation.PROFESSOR, "2011-01-01", 12));
        List<Subject> subs = List.of(theory(1, "T1", 1, 4), theory(2, "T2", 1, 4), theory(3, "T3", 1, 4));
        List<Preference> pr = new ArrayList<>();
        for (long p = 1; p <= 2; p++) pr.addAll(prefs(p, 1, 2, 3));
        ProblemData d = problem(1, 1, ps, subs, rooms(1, 0), pr, List.of());
        SchedulingResult r = run(d);
        assertValid(d, r);
        assertFalse(r.usedExtension());
        assertTrue(r.entries().stream().noneMatch(TimetableEntry::extension));
    }

    @Test void extensionSlotsAreUsedOnlyAsALastResortAndAreFlagged() {
        // 26 periods per week do not fit into the 25 normal morning periods.
        List<Professor> ps = new ArrayList<>();
        for (long i = 1; i <= 4; i++) ps.add(prof(i, Designation.PROFESSOR, "2010-01-0" + i, 12));
        List<Subject> subs = List.of(theory(1, "T1", 1, 7), theory(2, "T2", 1, 7), theory(3, "T3", 1, 6), theory(4, "T4", 1, 6));
        List<Preference> pr = new ArrayList<>();
        for (long p = 1; p <= 4; p++) pr.addAll(prefs(p, 1, 2, 3, 4));
        ProblemData d = problem(1, 1, ps, subs, rooms(1, 0), pr, List.of());
        SchedulingResult r = run(d);
        assertValid(d, r);
        assertTrue(r.usedExtension());
        assertEquals(26, r.entries().size());
        long ext = r.entries().stream().filter(TimetableEntry::extension).count();
        assertEquals(1, ext, "exactly the one period that does not fit may use an extension slot");
        assertTrue(r.reportText().toLowerCase().contains("extension"));
        // With extension slots disallowed the same problem is reported as infeasible.
        SchedulingResult strict = new TimetableScheduler().generate(d, new SchedulerConfig().maxSeconds(20).allowExtension(false), null);
        assertEquals(SchedulingResult.Status.INFEASIBLE, strict.status());
    }

    @Test void workloadShortageIsReportedWithDiagnosticsAndNothingIsSilentlyChanged() {
        // 3 credits = 150 minutes, but the only eligible professor has a 2 hour (120 min) limit.
        ProblemData d = problem(1, 1, List.of(prof(1, Designation.LECTURER, "2020-01-01", 2)), List.of(theory(1, "X1", 1, 3)), rooms(1, 0), prefs(1, 1), List.of());
        SchedulingResult r = run(d);
        assertEquals(SchedulingResult.Status.INFEASIBLE, r.status());
        String text = r.reportText();
        assertTrue(text.contains("WORKLOAD"), text);
        assertTrue(text.contains("Prof 1"), "names the professors considered");
        assertTrue(text.contains("X1"), "names the subject");
        assertTrue(text.contains("PROVED") || text.contains("PROVEN"), "says it is a proof, not a search limit");
        assertTrue(r.entries().isEmpty());
    }

    @Test void missingEligibleProfessorIsExplained() {
        ProblemData d = problem(1, 1, List.of(prof(1, Designation.LECTURER, "2020-01-01", 12)), List.of(theory(1, "X1", 1, 3)), rooms(1, 0), List.of(), List.of());
        SchedulingResult r = run(d);
        assertEquals(SchedulingResult.Status.INVALID_INPUT, r.status());
        assertTrue(r.reportText().contains("X1"));
        // With the relaxed setting unranked professors may teach it.
        SchedulingResult relaxed = new TimetableScheduler().generate(d, new SchedulerConfig().maxSeconds(20).optimizeSeconds(0).strictEligibility(false), null);
        assertValid(d, relaxed);
    }

    @Test void notEnoughClassroomsIsProvenInfeasible() {
        List<Professor> ps = new ArrayList<>();
        for (long i = 1; i <= 8; i++) ps.add(prof(i, Designation.PROFESSOR, "2010-01-0" + i, 12));
        List<Subject> subs = List.of(theory(1, "T1", 1, 8), theory(2, "T2", 1, 8), theory(3, "T3", 1, 4));
        List<Preference> pr = new ArrayList<>();
        for (long p = 1; p <= 8; p++) pr.addAll(prefs(p, 1, 2, 3));
        ProblemData d = problem(1, 2, ps, subs, rooms(1, 0), pr, List.of());     // 2 sections x 20 periods = 40 > 35 with 1 room
        SchedulingResult r = run(d);
        assertEquals(SchedulingResult.Status.INFEASIBLE, r.status());
        assertTrue(r.reportText().contains("CLASSROOMS"), r.reportText());
    }

    @Test void conflictingManualAssignmentsOverloadingAProfessorAreRejected() {
        Professor p = prof(1, Designation.PROFESSOR, "2010-01-01", 2);
        Subject x = theory(1, "X1", 1, 3);
        ProblemData d = problem(1, 1, List.of(p), List.of(x), rooms(1, 0), prefs(1, 1), List.of(new TeachingAssignment(1L, 1, 1, 1, null)));
        SchedulingResult r = run(d);
        assertEquals(SchedulingResult.Status.INVALID_INPUT, r.status());
        assertTrue(r.reportText().contains("120"));
    }

    private static long professorOf(SchedulingResult r, long subjectId) {
        return r.entries().stream().filter(e -> e.subjectId() == subjectId).map(TimetableEntry::professorId).findFirst().orElseThrow();
    }
}
