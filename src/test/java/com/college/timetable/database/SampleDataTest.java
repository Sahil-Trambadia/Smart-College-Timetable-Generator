package com.college.timetable.database;

import com.college.timetable.model.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Proves the sample dataset is not mathematically impossible BEFORE the scheduler even runs. */
class SampleDataTest {
    private final ProblemData data = SampleData.problemData();

    @Test void foursectionsEachWithTwoBatches() {
        assertEquals(List.of("H3", "I3", "H4", "I4"), data.sections().stream().map(Section::name).toList());
        for (Section s : data.sections()) assertEquals(2, data.batchesOf(s.id()).size());
    }

    @Test void atLeastEightProfessorsWithVariedLimitsNeverAbove12Hours() {
        assertTrue(data.professors().size() >= 8);
        Set<Integer> limits = new TreeSet<>();
        for (Professor p : data.professors()) { assertTrue(p.maxWeeklyHours() <= 12); limits.add(p.maxWeeklyHours()); }
        assertEquals(Set.of(6, 8, 10, 12), limits);
        assertEquals(Designation.values().length, data.professors().stream().map(Professor::designation).distinct().count());
    }

    @Test void totalRequiredMinutesFitIntoTotalProfessorCapacity() {
        int required = 0;
        for (Section s : data.sections())
            for (Subject sub : data.subjectsOfSemester(s.semester()))
                required += sub.isLab() ? sub.weeklyMinutes() * data.batchesOf(s.id()).size() : sub.weeklyMinutes();
        int capacity = data.professors().stream().mapToInt(Professor::maxWeeklyMinutes).sum();
        assertEquals(4200, required);
        assertEquals(5400, capacity);
        assertTrue(required <= capacity);
    }

    @Test void everySubjectHasEnoughEligibleCapacityAndLabsHaveTwoProfessors() {
        for (Subject sub : data.subjects()) {
            int sections = (int) data.sections().stream().filter(s -> s.semester() == sub.semester()).count();
            int demand = sub.isLab() ? sub.weeklyMinutes() * 2 * sections : sub.weeklyMinutes() * sections;
            List<Professor> eligible = data.professors().stream().filter(p -> data.rank(p.id(), sub.id()).isPresent()).toList();
            int capacity = eligible.stream().mapToInt(Professor::maxWeeklyMinutes).sum();
            assertTrue(capacity >= demand, sub.code() + " demand " + demand + " capacity " + capacity);
            if (sub.isLab()) assertTrue(eligible.size() >= 2, sub.code() + " needs two professors for the two batches");
        }
    }

    @Test void enoughRoomsForSimultaneousLabs() {
        long labs = data.rooms().stream().filter(r -> r.type() == RoomType.LABORATORY).count();
        long classrooms = data.rooms().stream().filter(r -> r.type() == RoomType.CLASSROOM).count();
        assertTrue(labs >= 4);          // two sections of one shift x two batches may all be in the lab at once
        assertTrue(classrooms >= 2);
    }

    @Test void creditRulesAreConsistent() {
        for (Subject s : data.subjects()) {
            if (s.isLab()) assertEquals(s.credits() * 100, s.weeklyMinutes()); else assertEquals(s.credits() * 50, s.weeklyMinutes());
        }
    }

    @Test void manualAssignmentsAreConsistent() {
        Map<String, Long> seen = new HashMap<>();
        for (TeachingAssignment a : data.assignments()) {
            Subject sub = data.subject(a.subjectId());
            Section sec = data.section(a.sectionId());
            assertEquals(sub.semester(), sec.semester());
            assertEquals(sub.isLab(), a.batchId() != null);
            assertNull(seen.put(a.sectionId() + ":" + a.subjectId() + ":" + a.batchId(), a.professorId()), "duplicate assignment");
        }
    }

    @Test void generatedSqlOnlyTouchesTheApplicationSchema() {
        String sql = SampleSqlGenerator.generate();
        assertFalse(sql.contains("public."));
        assertFalse(sql.toUpperCase().contains("DROP "));
        assertFalse(sql.toUpperCase().contains("TRUNCATE"));
        assertFalse(sql.toUpperCase().contains("DELETE "));
        assertTrue(sql.contains("smart_timetable_app.professor"));
        assertFalse(sql.contains("Prof@123") || sql.contains("Admin@123"), "plain passwords must not appear in the SQL");
    }
}
