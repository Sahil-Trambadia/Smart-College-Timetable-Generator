package com.college.timetable.database;

import com.college.timetable.model.*;
import com.college.timetable.utility.PasswordHasher;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.*;

/**
 * The H3 / I3 / H4 / I4 sample dataset. This class is the single source of truth: the SQL file
 * {@code sample_data.sql} is generated from it by {@link SampleSqlGenerator}, and the automated tests use it directly.
 *
 * <p>Capacity check (verified again by SampleDataTest):
 * <pre>
 *  per section: theory (4+3+3+3 = 13 credits x 50) = 650 min  +  labs (2 labs x 2 batches x 100) = 400 min  = 1050 min
 *  4 sections x 1050 = 4200 min = 70 h required
 *  10 professors: 12+12+10+10+10+8+8+8+6+6 = 90 h available (no limit above 12 h)
 * </pre>
 */
public final class SampleData {
    public static final String ADMIN_USERNAME = "admin";
    public static final String ADMIN_PASSWORD = "Admin@123";
    public static final String PROFESSOR_PASSWORD = "Prof@123";
    public static final String ADMIN_FULL_NAME = "System Administrator";

    private static List<Professor> professorCache;
    private static String adminHashCache;

    private SampleData() { }

    public static synchronized String adminHash() {
        if (adminHashCache == null) adminHashCache = PasswordHasher.hashWithSalt(ADMIN_PASSWORD, salt("admin"));
        return adminHashCache;
    }

    private static byte[] salt(String seed) {
        try {
            return Arrays.copyOf(MessageDigest.getInstance("SHA-256").digest(("sample-salt-" + seed).getBytes(StandardCharsets.UTF_8)), 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static List<Semester> semesters() {
        List<Semester> list = new ArrayList<>();
        for (int i = 1; i <= 8; i++) list.add(new Semester(i, "Semester " + i, Shift.forSemester(i)));
        return list;
    }

    public static synchronized List<Professor> professors() {
        if (professorCache != null) return professorCache;
        Object[][] rows = {
            {1, "P01", "Dr. Ramesh Kulkarni", Designation.HOD, "2008-06-15", 12},
            {2, "P02", "Dr. Anita Deshmukh", Designation.PROFESSOR, "2010-07-01", 12},
            {3, "P03", "Dr. Suresh Iyer", Designation.PROFESSOR, "2012-08-10", 10},
            {4, "P04", "Dr. Meena Nair", Designation.ASSOCIATE_PROFESSOR, "2014-01-20", 10},
            {5, "P05", "Mr. Vikram Singh", Designation.ASSOCIATE_PROFESSOR, "2016-07-05", 10},
            {6, "P06", "Ms. Priya Sharma", Designation.ASSISTANT_PROFESSOR, "2018-08-01", 8},
            {7, "P07", "Mr. Arjun Reddy", Designation.ASSISTANT_PROFESSOR, "2019-07-15", 8},
            {8, "P08", "Ms. Kavya Menon", Designation.ASSISTANT_PROFESSOR, "2021-01-11", 8},
            {9, "P09", "Mr. Rahul Verma", Designation.LECTURER, "2022-08-01", 6},
            {10, "P10", "Ms. Sneha Patil", Designation.LECTURER, "2023-07-17", 6},
        };
        List<Professor> list = new ArrayList<>();
        for (Object[] r : rows) {
            String code = (String) r[1];
            list.add(new Professor(((Integer) r[0]).longValue(), code, (String) r[2], (Designation) r[3], "Computer Science and Engineering",
                    LocalDate.parse((String) r[4]), code.toLowerCase() + "@college.edu",
                    PasswordHasher.hashWithSalt(PROFESSOR_PASSWORD, salt(code)), (Integer) r[5]));
        }
        professorCache = List.copyOf(list);
        return professorCache;
    }

    public static List<Subject> subjects() {
        return List.of(
            new Subject(1L, "CS301", "Data Structures", 3, 4, SubjectType.THEORY),
            new Subject(2L, "CS302", "Discrete Mathematics", 3, 3, SubjectType.THEORY),
            new Subject(3L, "CS303", "Digital Logic Design", 3, 3, SubjectType.THEORY),
            new Subject(4L, "CS304", "Object Oriented Programming", 3, 3, SubjectType.THEORY),
            new Subject(5L, "CSL301", "Data Structures Lab", 3, 1, SubjectType.LAB),
            new Subject(6L, "CSL302", "OOP Lab", 3, 1, SubjectType.LAB),
            new Subject(7L, "CS401", "Operating Systems", 4, 4, SubjectType.THEORY),
            new Subject(8L, "CS402", "Database Management Systems", 4, 3, SubjectType.THEORY),
            new Subject(9L, "CS403", "Design and Analysis of Algorithms", 4, 3, SubjectType.THEORY),
            new Subject(10L, "CS404", "Computer Networks", 4, 3, SubjectType.THEORY),
            new Subject(11L, "CSL401", "Database Lab", 4, 1, SubjectType.LAB),
            new Subject(12L, "CSL402", "Operating Systems Lab", 4, 1, SubjectType.LAB));
    }

    public static List<Room> rooms() {
        return List.of(
            new Room(1L, "C-101", RoomType.CLASSROOM, 60), new Room(2L, "C-102", RoomType.CLASSROOM, 60),
            new Room(3L, "C-103", RoomType.CLASSROOM, 60), new Room(4L, "C-104", RoomType.CLASSROOM, 60),
            new Room(5L, "LAB-1", RoomType.LABORATORY, 30), new Room(6L, "LAB-2", RoomType.LABORATORY, 30),
            new Room(7L, "LAB-3", RoomType.LABORATORY, 30), new Room(8L, "LAB-4", RoomType.LABORATORY, 30));
    }

    public static List<Section> sections() {
        return List.of(
            new Section(1L, "H3", 3, Shift.MORNING, 2), new Section(2L, "I3", 3, Shift.MORNING, 2),
            new Section(3L, "H4", 4, Shift.EVENING, 2), new Section(4L, "I4", 4, Shift.EVENING, 2));
    }

    public static List<Batch> batches() {
        List<Batch> list = new ArrayList<>();
        long id = 1;
        for (Section s : sections())
            for (int n = 1; n <= 2; n++) list.add(new Batch(id++, s.id(), n, s.name() + " - Batch " + n));
        return list;
    }

    /** Ranked preferences: {professorId, subjectId...} in rank order. */
    public static List<Preference> preferences() {
        long[][] ranked = {
            {1, 7, 9, 1, 12},
            {2, 8, 11, 7, 2},
            {3, 1, 5, 9, 3},
            {4, 2, 3, 8, 10},
            {5, 4, 6, 1, 5},
            {6, 5, 6, 4, 1},
            {7, 10, 12, 7, 9},
            {8, 11, 12, 8, 10},
            {9, 3, 2, 6},
            {10, 11, 10, 4},
        };
        List<Preference> list = new ArrayList<>();
        for (long[] row : ranked)
            for (int i = 1; i < row.length; i++) list.add(new Preference(row[0], row[i], i));
        return list;
    }

    /** Manual (administrator) assignments; the scheduler must respect them. */
    public static List<TeachingAssignment> assignments() {
        // batch ids: H3 -> 1,2 ; I3 -> 3,4 ; H4 -> 5,6 ; I4 -> 7,8
        return List.of(
            new TeachingAssignment(1L, 3, 1, 1, null),     // P03 teaches CS301 in H3
            new TeachingAssignment(2L, 4, 2, 1, null),     // P04 teaches CS302 in H3
            new TeachingAssignment(3L, 1, 7, 3, null),     // P01 (HOD) teaches CS401 in H4
            new TeachingAssignment(4L, 2, 8, 3, null),     // P02 teaches CS402 in H4
            new TeachingAssignment(5L, 6, 5, 1, 1L),       // P06 teaches CSL301 for H3 Batch 1
            new TeachingAssignment(6L, 5, 5, 1, 2L));      // P05 teaches CSL301 for H3 Batch 2
    }

    public static ProblemData problemData() {
        return new ProblemData(professors(), subjects(), rooms(), sections(), batches(), preferences(), assignments());
    }
}
