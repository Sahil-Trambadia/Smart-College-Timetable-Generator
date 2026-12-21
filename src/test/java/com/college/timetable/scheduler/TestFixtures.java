package com.college.timetable.scheduler;

import com.college.timetable.model.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Builds small hand-made problems so each test can focus on one behaviour. */
final class TestFixtures {
    private TestFixtures() { }

    static Professor prof(long id, Designation d, String joined, int hours) {
        return new Professor(id, "T" + id, "Prof " + id + " " + d.label(), d, "CSE", LocalDate.parse(joined), "t" + id + "@x.edu", "hash", hours);
    }

    static Subject theory(long id, String code, int semester, int credits) { return new Subject(id, code, "Subject " + code, semester, credits, SubjectType.THEORY); }

    static Subject lab(long id, String code, int semester, int credits) { return new Subject(id, code, "Lab " + code, semester, credits, SubjectType.LAB); }

    static List<Room> rooms(int classrooms, int labs) {
        List<Room> list = new ArrayList<>();
        long id = 1;
        for (int i = 1; i <= classrooms; i++) list.add(new Room(id++, "C" + i, RoomType.CLASSROOM, 60));
        for (int i = 1; i <= labs; i++) list.add(new Room(id++, "L" + i, RoomType.LABORATORY, 30));
        return list;
    }

    /** sectionCount sections of the given semester (ids 1..n), each with two batches. */
    static ProblemData problem(int semester, int sectionCount, List<Professor> profs, List<Subject> subjects, List<Room> rooms,
                               List<Preference> prefs, List<TeachingAssignment> assignments) {
        List<Section> sections = new ArrayList<>();
        List<Batch> batches = new ArrayList<>();
        long batchId = 1;
        for (int i = 1; i <= sectionCount; i++) {
            sections.add(new Section((long) i, "S" + i, semester, Shift.forSemester(semester), 2));
            for (int b = 1; b <= 2; b++) batches.add(new Batch(batchId++, i, b, "S" + i + " - Batch " + b));
        }
        return new ProblemData(profs, subjects, rooms, sections, batches, prefs, assignments);
    }

    static List<Preference> prefs(long professorId, long... subjectIds) {
        List<Preference> list = new ArrayList<>();
        for (int i = 0; i < subjectIds.length; i++) list.add(new Preference(professorId, subjectIds[i], i + 1));
        return list;
    }

    @SafeVarargs
    static List<Preference> all(List<Preference>... lists) {
        List<Preference> out = new ArrayList<>();
        for (List<Preference> l : lists) out.addAll(l);
        return out;
    }

    static TimetableEntry entry(long section, Long batch, long subject, long prof, long room, int day, int start, int count, boolean ext, SubjectType type) {
        return new TimetableEntry(null, 0, section, batch, subject, prof, room, day, start, count, ext, type);
    }

    /** Theory entry shortcut. */
    static TimetableEntry t(long section, long subject, long prof, long room, int day, int start) {
        return entry(section, null, subject, prof, room, day, start, 1, false, SubjectType.THEORY);
    }

    /** Lab entry shortcut. */
    static TimetableEntry l(long section, long batch, long subject, long prof, long room, int day, int start) {
        return entry(section, batch, subject, prof, room, day, start, 2, false, SubjectType.LAB);
    }
}
