package com.college.timetable.repository;

import com.college.timetable.database.Jdbc;
import com.college.timetable.model.Subject;
import com.college.timetable.model.SubjectType;

import java.util.List;

public final class SubjectRepository {
    private final Jdbc db;

    public SubjectRepository(Jdbc db) { this.db = db; }

    private static Subject map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Subject(rs.getLong("id"), rs.getString("code"), rs.getString("name"), rs.getInt("semester_no"),
                rs.getInt("credits"), SubjectType.valueOf(rs.getString("subject_type")));
    }

    public List<Subject> findAll() {
        return db.query("SELECT id, code, name, semester_no, credits, subject_type FROM subject ORDER BY semester_no, code", SubjectRepository::map);
    }

    public long insert(Subject s) {
        return db.insertReturningId("INSERT INTO subject (code, name, semester_no, credits, subject_type) VALUES (?, ?, ?, ?, ?) RETURNING id",
                s.code(), s.name(), s.semester(), s.credits(), s.type());
    }

    public void update(Subject s) {
        db.update("UPDATE subject SET code = ?, name = ?, semester_no = ?, credits = ?, subject_type = ? WHERE id = ?",
                s.code(), s.name(), s.semester(), s.credits(), s.type(), s.id());
    }

    public void delete(long id) { db.update("DELETE FROM subject WHERE id = ?", id); }
}
