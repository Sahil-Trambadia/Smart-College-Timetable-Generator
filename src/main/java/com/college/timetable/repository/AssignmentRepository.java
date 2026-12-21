package com.college.timetable.repository;

import com.college.timetable.database.Jdbc;
import com.college.timetable.model.TeachingAssignment;

import java.util.List;

public final class AssignmentRepository {
    private final Jdbc db;

    public AssignmentRepository(Jdbc db) { this.db = db; }

    private static TeachingAssignment map(java.sql.ResultSet rs) throws java.sql.SQLException {
        long batch = rs.getLong("batch_id");
        return new TeachingAssignment(rs.getLong("id"), rs.getLong("professor_id"), rs.getLong("subject_id"), rs.getLong("section_id"),
                rs.wasNull() ? null : batch);
    }

    public List<TeachingAssignment> findAll() {
        return db.query("SELECT id, professor_id, subject_id, section_id, batch_id FROM teaching_assignment ORDER BY section_id, subject_id, batch_id", AssignmentRepository::map);
    }

    public long insert(TeachingAssignment a) {
        return db.insertReturningId("INSERT INTO teaching_assignment (professor_id, subject_id, section_id, batch_id, assignment_type) VALUES (?, ?, ?, ?, ?) RETURNING id",
                a.professorId(), a.subjectId(), a.sectionId(), a.batchId(), a.batchId() == null ? "THEORY" : "LAB");
    }

    public void update(TeachingAssignment a) {
        db.update("UPDATE teaching_assignment SET professor_id = ?, subject_id = ?, section_id = ?, batch_id = ?, assignment_type = ? WHERE id = ?",
                a.professorId(), a.subjectId(), a.sectionId(), a.batchId(), a.batchId() == null ? "THEORY" : "LAB", a.id());
    }

    public void delete(long id) { db.update("DELETE FROM teaching_assignment WHERE id = ?", id); }
}
