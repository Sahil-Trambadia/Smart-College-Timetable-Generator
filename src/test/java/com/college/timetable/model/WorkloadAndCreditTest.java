package com.college.timetable.model;

import com.college.timetable.service.WorkloadService;
import com.college.timetable.utility.TimeGrid;
import com.college.timetable.utility.Validators;
import com.college.timetable.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WorkloadAndCreditTest {
    @Test void theoryCreditIsOneFiftyMinuteClassPerWeek() {
        Subject s3 = new Subject(1L, "T3", "Three", 3, 3, SubjectType.THEORY);
        Subject s4 = new Subject(2L, "T4", "Four", 3, 4, SubjectType.THEORY);
        assertEquals(3, s3.sessionsPerWeek());
        assertEquals(150, s3.weeklyMinutes());
        assertEquals(4, s4.sessionsPerWeek());
        assertEquals(200, s4.weeklyMinutes());
    }

    @Test void labCreditIsOneHundredMinuteConsecutiveSession() {
        Subject lab = new Subject(3L, "L1", "Lab", 3, 1, SubjectType.LAB);
        assertEquals(1, lab.sessionsPerWeek());
        assertEquals(100, lab.weeklyMinutes());
        assertEquals(2, SubjectType.LAB.periodsPerSession());
        assertEquals(100, new TimetableEntry(null, 0, 1, 1L, 3, 1, 1, 0, 0, 2, false, SubjectType.LAB).minutes());
    }

    @Test void workloadUsesActualMinutesNotPeriodCounts() {
        List<TimetableEntry> list = List.of(
                new TimetableEntry(null, 0, 1, null, 1, 7, 1, 0, 0, 1, false, SubjectType.THEORY),
                new TimetableEntry(null, 0, 1, 1L, 3, 7, 5, 1, 0, 2, false, SubjectType.LAB),
                new TimetableEntry(null, 0, 1, 2L, 3, 8, 6, 1, 0, 2, false, SubjectType.LAB));
        assertEquals(150, WorkloadService.minutesOf(7, list));
        assertEquals(100, WorkloadService.minutesOf(8, list));
        assertEquals("2 h 30 min", WorkloadService.hoursText(150));
    }

    @Test void professorLimitIsInMinutesAndCappedAtTwelveHours() {
        Professor p = new Professor(1L, "P", "N", Designation.HOD, "D", java.time.LocalDate.now(), "a@b.co", "h", 12);
        assertEquals(720, p.maxWeeklyMinutes());
        assertEquals(14, Professor.ABSOLUTE_MAX_WEEKLY_HOURS);
    }

    @Test void designationPriorityOrder() {
        assertTrue(Designation.HOD.priority() < Designation.PROFESSOR.priority());
        assertTrue(Designation.PROFESSOR.priority() < Designation.ASSOCIATE_PROFESSOR.priority());
        assertTrue(Designation.ASSOCIATE_PROFESSOR.priority() < Designation.ASSISTANT_PROFESSOR.priority());
        assertTrue(Designation.ASSISTANT_PROFESSOR.priority() < Designation.LECTURER.priority());
    }

    @Test void shiftsAndSlotsMatchTheCollegeTimes() {
        assertEquals(Shift.MORNING, Shift.forSemester(3));
        assertEquals(Shift.EVENING, Shift.forSemester(4));
        assertEquals("9:00 AM", TimeGrid.startLabel(0));
        assertEquals("1:10 PM", TimeGrid.endLabel(4));
        assertEquals("1:10 PM", TimeGrid.startLabel(5));
        assertEquals("5:20 PM", TimeGrid.endLabel(9));
        assertEquals("9:00 AM - 10:40 AM", TimeGrid.range(0, 2));
        assertFalse(TimeGrid.isExtensionPeriod(Shift.MORNING, 4));
        assertTrue(TimeGrid.isExtensionPeriod(Shift.MORNING, 5));
        assertTrue(TimeGrid.isExtensionPeriod(Shift.EVENING, 3));
        assertTrue(TimeGrid.isExtensionPeriod(Shift.EVENING, 4));
        assertFalse(TimeGrid.isExtensionPeriod(Shift.EVENING, 10));
    }

    @Test void validatorsRejectBadInput() {
        assertThrows(ValidationException.class, () -> Validators.email("not-an-email"));
        assertThrows(ValidationException.class, () -> Validators.intInRange(13, 1, 12, "Hours"));
        assertThrows(ValidationException.class, () -> Validators.required("  ", "Name"));
        assertEquals("a@b.co", Validators.email(" a@b.co "));
    }
}
