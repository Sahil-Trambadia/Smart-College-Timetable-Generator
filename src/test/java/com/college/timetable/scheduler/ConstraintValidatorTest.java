package com.college.timetable.scheduler;

import com.college.timetable.database.SampleData;
import com.college.timetable.model.*;
import com.college.timetable.scheduler.ConstraintValidator.Rule;
import com.college.timetable.scheduler.ConstraintValidator.Violation;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.college.timetable.scheduler.TestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Each test builds a few deliberately wrong entries on the sample data and checks that exactly the intended rule fires.
 * Sample ids: sections H3=1 I3=2 H4=3 I4=4; batches H3=1,2 I3=3,4 H4=5,6 I4=7,8; subjects CS301=1 CSL301=5 CSL302=6 CS401=7;
 * classrooms 1-4, laboratories 5-8; professors 1-10.
 */
class ConstraintValidatorTest {
    private final ProblemData data = SampleData.problemData();

    private List<Violation> check(TimetableEntry... entries) { return ConstraintValidator.validate(data, List.of(entries)); }

    @Test void professorClashIsDetected() {
        List<Violation> v = check(t(1, 1, 3, 1, 0, 0), t(2, 1, 3, 2, 0, 0));
        assertTrue(ConstraintValidator.hasViolation(v, Rule.PROFESSOR_CLASH));
        assertFalse(ConstraintValidator.hasViolation(v, Rule.ROOM_CLASH));
    }

    @Test void roomClashIsDetected() {
        List<Violation> v = check(t(1, 1, 3, 1, 0, 0), t(2, 1, 5, 1, 0, 0));
        assertTrue(ConstraintValidator.hasViolation(v, Rule.ROOM_CLASH));
        assertFalse(ConstraintValidator.hasViolation(v, Rule.PROFESSOR_CLASH));
    }

    @Test void sectionClashIsDetected() {
        List<Violation> v = check(t(1, 1, 3, 1, 0, 0), t(1, 2, 4, 2, 0, 0));
        assertTrue(ConstraintValidator.hasViolation(v, Rule.SECTION_CLASH));
    }

    @Test void theoryDuringLabIsASectionClash() {
        List<Violation> v = check(l(1, 1, 5, 6, 5, 0, 0), l(1, 2, 6, 5, 6, 0, 0), t(1, 1, 3, 1, 0, 1));
        assertTrue(ConstraintValidator.hasViolation(v, Rule.SECTION_CLASH));
    }

    @Test void batchClashIsDetected() {
        List<Violation> v = check(l(1, 1, 5, 6, 5, 0, 0), l(1, 1, 6, 5, 6, 0, 1));
        assertTrue(ConstraintValidator.hasViolation(v, Rule.BATCH_CLASH));
    }

    @Test void shiftRestrictionIsDetected() {
        assertTrue(ConstraintValidator.hasViolation(check(t(1, 1, 3, 1, 0, 8)), Rule.SHIFT_RESTRICTION));      // morning section at 3:40 PM
        assertTrue(ConstraintValidator.hasViolation(check(t(3, 7, 1, 1, 0, 2)), Rule.SHIFT_RESTRICTION));      // evening section at 10:40 AM
        assertFalse(ConstraintValidator.hasViolation(check(t(1, 1, 3, 1, 0, 4)), Rule.SHIFT_RESTRICTION));
    }

    @Test void extensionFlagMustMatchActualUse() {
        TimetableEntry unflagged = entry(1, null, 1, 3, 1, 0, 5, 1, false, SubjectType.THEORY);
        TimetableEntry flagged = entry(1, null, 1, 3, 1, 0, 5, 1, true, SubjectType.THEORY);
        TimetableEntry wrongFlag = entry(1, null, 1, 3, 1, 0, 2, 1, true, SubjectType.THEORY);
        assertTrue(ConstraintValidator.hasViolation(check(unflagged), Rule.EXTENSION_FLAG));
        assertFalse(ConstraintValidator.hasViolation(check(flagged), Rule.EXTENSION_FLAG));
        assertFalse(ConstraintValidator.hasViolation(check(flagged), Rule.SHIFT_RESTRICTION));
        assertTrue(ConstraintValidator.hasViolation(check(wrongFlag), Rule.EXTENSION_FLAG));
    }

    @Test void labMustOccupyTwoConsecutivePeriods() {
        List<Violation> v = check(entry(1, 1L, 5, 6, 5, 0, 0, 1, false, SubjectType.LAB));
        assertTrue(ConstraintValidator.hasViolation(v, Rule.LAB_NOT_CONSECUTIVE));
    }

    @Test void bothBatchesMustHaveTheirLabInTheSameBlock() {
        assertTrue(ConstraintValidator.hasViolation(check(l(1, 1, 5, 6, 5, 0, 0)), Rule.LAB_PAIRING));              // batch 2 missing
        List<Violation> shifted = check(l(1, 1, 5, 6, 5, 0, 0), l(1, 2, 6, 5, 6, 0, 2));                            // different start
        assertTrue(ConstraintValidator.hasViolation(shifted, Rule.LAB_PAIRING));
        List<Violation> paired = check(l(1, 1, 5, 6, 5, 0, 0), l(1, 2, 6, 5, 6, 0, 0));
        assertFalse(ConstraintValidator.hasViolation(paired, Rule.LAB_PAIRING));
    }

    @Test void twoSeparateLabsMayRunSimultaneouslyInDifferentRooms() {
        List<Violation> v = check(l(1, 1, 5, 6, 5, 0, 0), l(1, 2, 6, 5, 6, 0, 0));
        assertFalse(ConstraintValidator.hasViolation(v, Rule.ROOM_CLASH));
        assertFalse(ConstraintValidator.hasViolation(v, Rule.PROFESSOR_CLASH));
        assertFalse(ConstraintValidator.hasViolation(v, Rule.BATCH_CLASH));
    }

    @Test void sameProfessorForBothBatchesAtOnceIsAClash() {
        List<Violation> v = check(l(1, 1, 5, 6, 5, 0, 0), l(1, 2, 6, 6, 6, 0, 0));
        assertTrue(ConstraintValidator.hasViolation(v, Rule.PROFESSOR_CLASH));
    }

    @Test void atMostOneLabBlockPerSectionPerDay() {
        List<Violation> v = check(l(1, 1, 5, 6, 5, 0, 0), l(1, 2, 6, 5, 6, 0, 0), l(1, 1, 6, 5, 5, 0, 2), l(1, 2, 5, 6, 6, 0, 2));
        assertTrue(ConstraintValidator.hasViolation(v, Rule.LAB_PER_DAY));
        List<Violation> otherDay = check(l(1, 1, 5, 6, 5, 0, 0), l(1, 2, 6, 5, 6, 0, 0), l(1, 1, 6, 5, 5, 1, 2), l(1, 2, 5, 6, 6, 1, 2));
        assertFalse(ConstraintValidator.hasViolation(otherDay, Rule.LAB_PER_DAY));
    }

    @Test void professorWorkloadLimitIsEnforcedInActualMinutes() {
        // Professor 9 has a 6 hour (360 min) limit; 8 x 50 min = 400 min.
        List<TimetableEntry> list = new ArrayList<>();
        for (int i = 0; i < 4; i++) list.add(t(1, 1, 9, 1, i, 0));
        for (int i = 0; i < 4; i++) list.add(t(2, 1, 9, 2, i, 1));
        assertTrue(ConstraintValidator.hasViolation(ConstraintValidator.validate(data, list), Rule.WORKLOAD));
        // A 100-minute lab counts as 100 minutes: 3 labs (300) + 2 theory (100) = 400 > 360
        List<TimetableEntry> mixed = List.of(l(1, 1, 5, 9, 5, 0, 0), l(1, 2, 6, 5, 6, 0, 0), l(1, 1, 6, 9, 5, 1, 0), l(1, 2, 5, 5, 6, 1, 0),
                l(2, 3, 5, 9, 5, 2, 0), l(2, 4, 6, 5, 6, 2, 0), t(1, 1, 9, 1, 3, 0), t(2, 1, 9, 2, 3, 1));
        assertTrue(ConstraintValidator.hasViolation(ConstraintValidator.validate(data, mixed), Rule.WORKLOAD));
    }

    @Test void manualAssignmentMustBeRespected() {
        // Sample data: professor 3 is manually assigned to CS301 in H3.
        assertTrue(ConstraintValidator.hasViolation(check(t(1, 1, 1, 1, 0, 0)), Rule.MANUAL_ASSIGNMENT));
        assertFalse(ConstraintValidator.hasViolation(check(t(1, 1, 3, 1, 0, 0)), Rule.MANUAL_ASSIGNMENT));
    }

    @Test void roomTypeAndSemesterCompatibility() {
        assertTrue(ConstraintValidator.hasViolation(check(t(1, 1, 3, 5, 0, 0)), Rule.ROOM_TYPE));                       // theory in a lab room
        assertTrue(ConstraintValidator.hasViolation(check(l(1, 1, 5, 6, 1, 0, 0)), Rule.ROOM_TYPE));                    // lab in a classroom
        assertTrue(ConstraintValidator.hasViolation(check(t(1, 7, 1, 1, 0, 0)), Rule.SUBJECT_SEMESTER));                // semester 4 subject in semester 3 section
    }

    @Test void theoryCreditsMustMatchExactly() {
        List<TimetableEntry> three = List.of(t(1, 1, 3, 1, 0, 0), t(1, 1, 3, 1, 1, 0), t(1, 1, 3, 1, 2, 0));
        assertTrue(ConstraintValidator.validate(data, three).stream().anyMatch(x -> x.rule() == Rule.THEORY_CREDITS && x.message().startsWith("CS301 in H3")));
        List<TimetableEntry> four = List.of(t(1, 1, 3, 1, 0, 0), t(1, 1, 3, 1, 1, 0), t(1, 1, 3, 1, 2, 0), t(1, 1, 3, 1, 3, 0));
        assertFalse(ConstraintValidator.validate(data, four).stream().anyMatch(x -> x.rule() == Rule.THEORY_CREDITS && x.message().startsWith("CS301 in H3")));
    }

    @Test void oneProfessorPerSubjectPerSection() {
        List<Violation> v = check(t(1, 1, 3, 1, 0, 0), t(1, 1, 5, 1, 1, 0));
        assertTrue(ConstraintValidator.hasViolation(v, Rule.UNIT_PROFESSOR));
    }
}
