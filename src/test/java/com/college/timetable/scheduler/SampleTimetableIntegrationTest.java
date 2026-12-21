package com.college.timetable.scheduler;

import com.college.timetable.database.SampleData;
import com.college.timetable.model.*;
import com.college.timetable.utility.TimeGrid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Generates the real H3 / I3 / H4 / I4 sample timetable and verifies every hard constraint independently of the validator. */
class SampleTimetableIntegrationTest {
    private static ProblemData data;
    private static SchedulingResult result;
    private static List<TimetableEntry> entries;

    @BeforeAll
    static void generate() {
        data = SampleData.problemData();
        result = new TimetableScheduler().generate(data, new SchedulerConfig().maxSeconds(60).optimizeSeconds(2), null);
        entries = result.entries();
    }

    @Test void timetableIsGeneratedWithoutExtensionSlots() {
        assertEquals(SchedulingResult.Status.SOLVED, result.status(), result.reportText());
        assertFalse(result.usedExtension());
    }

    @Test void timetableIsComplete() {
        // 4 sections x (13 theory classes + 2 lab blocks x 2 batches) = 4 x 17 = 68 entries.
        assertEquals(68, entries.size());
        for (Section s : data.sections())
            for (Subject sub : data.subjectsOfSemester(s.semester())) {
                if (!sub.isLab()) {
                    long n = entries.stream().filter(e -> e.sectionId() == s.id() && e.subjectId() == sub.id()).count();
                    assertEquals(sub.credits(), n, sub.code() + " in " + s.name());
                } else {
                    for (Batch b : data.batchesOf(s.id())) {
                        long n = entries.stream().filter(e -> e.sectionId() == s.id() && e.subjectId() == sub.id() && b.id().equals(e.batchId())).count();
                        assertEquals(sub.credits(), n, sub.code() + " in " + b.name());
                    }
                }
            }
    }

    @Test void independentValidatorFindsNoViolation() {
        List<ConstraintValidator.Violation> v = ConstraintValidator.validate(data, entries);
        assertTrue(v.isEmpty(), v.toString());
    }

    @Test void noProfessorExceedsHisOrHerWeeklyWorkload() {
        Map<Long, Integer> minutes = new HashMap<>();
        for (TimetableEntry e : entries) minutes.merge(e.professorId(), e.minutes(), Integer::sum);
        for (Professor p : data.professors()) {
            assertTrue(p.maxWeeklyHours() <= 12);
            assertTrue(minutes.getOrDefault(p.id(), 0) <= p.maxWeeklyMinutes(), p.name() + " " + minutes.get(p.id()) + "/" + p.maxWeeklyMinutes());
        }
    }

    @Test void noClashesForProfessorsRoomsSectionsOrBatches() {
        for (int i = 0; i < entries.size(); i++)
            for (int j = i + 1; j < entries.size(); j++) {
                TimetableEntry a = entries.get(i), b = entries.get(j);
                if (!a.overlaps(b)) continue;
                assertNotEquals(a.professorId(), b.professorId(), "professor clash");
                assertNotEquals(a.roomId(), b.roomId(), "room clash");
                if (a.sectionId() == b.sectionId()) {
                    assertNotNull(a.batchId(), "section clash");
                    assertNotNull(b.batchId(), "section clash");
                    assertNotEquals(a.batchId(), b.batchId(), "batch clash");
                }
            }
    }

    @Test void everyLabIsPairedAcrossBothBatchesInSeparateRoomsWithDifferentProfessors() {
        Map<String, List<TimetableEntry>> blocks = entries.stream().filter(e -> e.type() == SubjectType.LAB)
                .collect(Collectors.groupingBy(e -> e.sectionId() + "/" + e.day() + "/" + e.startPeriod()));
        assertEquals(8, blocks.size());
        for (List<TimetableEntry> block : blocks.values()) {
            assertEquals(2, block.size());
            TimetableEntry a = block.get(0), b = block.get(1);
            assertEquals(2, a.periodCount());
            assertEquals(a.startPeriod(), b.startPeriod());
            assertEquals(a.periodCount(), b.periodCount());
            assertNotEquals(a.batchId(), b.batchId());
            assertNotEquals(a.roomId(), b.roomId());
            assertNotEquals(a.professorId(), b.professorId());
            assertEquals(RoomType.LABORATORY, data.room(a.roomId()).type());
            assertEquals(RoomType.LABORATORY, data.room(b.roomId()).type());
        }
    }

    @Test void atMostOneLabBlockPerSectionPerDay() {
        Map<String, Set<Integer>> startsPerSectionDay = new HashMap<>();
        for (TimetableEntry e : entries)
            if (e.type() == SubjectType.LAB) startsPerSectionDay.computeIfAbsent(e.sectionId() + "/" + e.day(), k -> new HashSet<>()).add(e.startPeriod());
        for (Set<Integer> starts : startsPerSectionDay.values()) assertEquals(1, starts.size());
    }

    @Test void shiftsAreRespected() {
        for (TimetableEntry e : entries) {
            Section s = data.section(e.sectionId());
            for (int p = e.startPeriod(); p < e.endPeriodExclusive(); p++) {
                assertTrue(p >= s.shift().basePeriod() && p < s.shift().basePeriod() + TimeGrid.NORMAL_PERIODS, s.name() + " period " + p);
            }
            assertFalse(e.extension());
        }
        // odd semesters morning (9:00 - 1:10), even semesters evening (1:10 - 5:20)
        assertEquals(Shift.MORNING, data.section(1).shift());
        assertEquals(Shift.EVENING, data.section(3).shift());
        assertEquals("1:10 PM", TimeGrid.startLabel(5));
        assertEquals("5:20 PM", TimeGrid.endLabel(9));
    }

    @Test void manualAssignmentsAreRespected() {
        for (TeachingAssignment a : data.assignments())
            for (TimetableEntry e : entries)
                if (e.sectionId() == a.sectionId() && e.subjectId() == a.subjectId() && (a.batchId() == null || a.batchId().equals(e.batchId())))
                    assertEquals(a.professorId(), e.professorId());
    }

    @Test void professorsOnlyTeachSubjectsTheyRankedOrWereAssigned() {
        for (TimetableEntry e : entries) {
            boolean ranked = data.rank(e.professorId(), e.subjectId()).isPresent();
            boolean manual = data.assignments().stream().anyMatch(a -> a.professorId() == e.professorId() && a.subjectId() == e.subjectId());
            assertTrue(ranked || manual);
        }
    }

    @Test void theSolutionIsStableWhenGeneratedAgain() {
        SchedulingResult again = new TimetableScheduler().generate(data, new SchedulerConfig().maxSeconds(60).optimizeSeconds(0), null);
        assertEquals(SchedulingResult.Status.SOLVED, again.status());
        assertTrue(ConstraintValidator.validate(data, again.entries()).isEmpty());
    }
}
