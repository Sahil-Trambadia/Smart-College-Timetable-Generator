package com.college.timetable.database;

import com.college.timetable.model.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Produces sample_data.sql from {@link SampleData}. Run it with:
 * {@code java -cp target/classes com.college.timetable.database.SampleSqlGenerator sql/03_sample_data.sql}
 * The script only INSERTs into smart_timetable_app tables (ON CONFLICT DO NOTHING) and never touches the public schema.
 */
public final class SampleSqlGenerator {
    private static final String S = "smart_timetable_app.";

    private SampleSqlGenerator() { }

    public static String generate() {
        StringBuilder sb = new StringBuilder();
        sb.append("-- Smart College Timetable Generator - sample data (H3, I3, H4, I4)\n");
        sb.append("-- Run AFTER 01_create_schema.sql and 02_create_tables.sql. Only touches schema smart_timetable_app.\n");
        sb.append("-- Safe to run more than once (ON CONFLICT DO NOTHING).\n");
        sb.append("-- Logins are listed in README.md (passwords are stored only as PBKDF2 hashes below).\n\nBEGIN;\n\n");

        for (Semester s : SampleData.semesters())
            sb.append("INSERT INTO ").append(S).append("semester (semester_no, name, shift) VALUES (").append(s.number()).append(", ")
              .append(q(s.name())).append(", ").append(q(s.shift().name())).append(") ON CONFLICT DO NOTHING;\n");

        sb.append("\nINSERT INTO ").append(S).append("administrator (id, username, full_name, password_hash) OVERRIDING SYSTEM VALUE VALUES (1, ")
          .append(q(SampleData.ADMIN_USERNAME)).append(", ").append(q(SampleData.ADMIN_FULL_NAME)).append(", ")
          .append(q(SampleData.adminHash())).append(") ON CONFLICT DO NOTHING;\n\n");

        for (Professor p : SampleData.professors())
            sb.append("INSERT INTO ").append(S).append("professor (id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) ")
              .append("OVERRIDING SYSTEM VALUE VALUES (").append(p.id()).append(", ").append(q(p.code())).append(", ").append(q(p.name())).append(", ")
              .append(q(p.designation().name())).append(", ").append(q(p.department())).append(", DATE '").append(p.dateOfJoining()).append("', ")
              .append(q(p.email())).append(", ").append(q(p.passwordHash())).append(", ").append(p.maxWeeklyHours()).append(") ON CONFLICT DO NOTHING;\n");

        sb.append('\n');
        for (Subject s : SampleData.subjects())
            sb.append("INSERT INTO ").append(S).append("subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (")
              .append(s.id()).append(", ").append(q(s.code())).append(", ").append(q(s.name())).append(", ").append(s.semester()).append(", ")
              .append(s.credits()).append(", ").append(q(s.type().name())).append(") ON CONFLICT DO NOTHING;\n");

        sb.append('\n');
        for (Room r : SampleData.rooms())
            sb.append("INSERT INTO ").append(S).append("room (id, name, room_type, capacity) OVERRIDING SYSTEM VALUE VALUES (").append(r.id()).append(", ")
              .append(q(r.name())).append(", ").append(q(r.type().name())).append(", ").append(r.capacity()).append(") ON CONFLICT DO NOTHING;\n");

        sb.append('\n');
        for (Section s : SampleData.sections())
            sb.append("INSERT INTO ").append(S).append("section (id, name, semester_no, shift, batch_count) OVERRIDING SYSTEM VALUE VALUES (").append(s.id()).append(", ")
              .append(q(s.name())).append(", ").append(s.semester()).append(", ").append(q(s.shift().name())).append(", ").append(s.batchCount()).append(") ON CONFLICT DO NOTHING;\n");
        for (Batch b : SampleData.batches())
            sb.append("INSERT INTO ").append(S).append("batch (id, section_id, batch_number, name) OVERRIDING SYSTEM VALUE VALUES (").append(b.id()).append(", ")
              .append(b.sectionId()).append(", ").append(b.number()).append(", ").append(q(b.name())).append(") ON CONFLICT DO NOTHING;\n");

        sb.append('\n');
        for (Preference p : SampleData.preferences())
            sb.append("INSERT INTO ").append(S).append("professor_preference (professor_id, subject_id, preference_rank) VALUES (").append(p.professorId()).append(", ")
              .append(p.subjectId()).append(", ").append(p.rank()).append(") ON CONFLICT DO NOTHING;\n");

        sb.append('\n');
        for (TeachingAssignment a : SampleData.assignments())
            sb.append("INSERT INTO ").append(S).append("teaching_assignment (id, professor_id, subject_id, section_id, batch_id, assignment_type) OVERRIDING SYSTEM VALUE VALUES (")
              .append(a.id()).append(", ").append(a.professorId()).append(", ").append(a.subjectId()).append(", ").append(a.sectionId()).append(", ")
              .append(a.batchId() == null ? "NULL" : a.batchId().toString()).append(", ")
              .append(q(a.batchId() == null ? "THEORY" : "LAB")).append(") ON CONFLICT DO NOTHING;\n");

        sb.append("\n-- Move the id counters past the sample ids so new rows added in the application never collide.\n");
        for (String t : List.of("administrator", "professor", "subject", "room", "section", "batch", "teaching_assignment"))
            sb.append("SELECT setval(pg_get_serial_sequence('").append(S).append(t).append("', 'id'), (SELECT COALESCE(MAX(id), 1) FROM ")
              .append(S).append(t).append("));\n");
        sb.append("\nCOMMIT;\n");
        return sb.toString();
    }

    private static String q(String s) { return "'" + s.replace("'", "''") + "'"; }

    public static void main(String[] args) throws IOException {
        Path out = Path.of(args.length > 0 ? args[0] : "sample_data.sql");
        Files.writeString(out, generate(), StandardCharsets.UTF_8);
        System.out.println("Wrote " + out.toAbsolutePath());
    }
}
