package com.college.timetable.repository;

import com.college.timetable.database.Jdbc;
import com.college.timetable.model.Designation;
import com.college.timetable.model.Professor;

import java.util.List;
import java.util.Optional;

public final class ProfessorRepository {
    private static final String COLS = "id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours";
    private final Jdbc db;

    public ProfessorRepository(Jdbc db) { this.db = db; }

    private static Professor map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Professor(rs.getLong("id"), rs.getString("code"), rs.getString("name"),
                Designation.valueOf(rs.getString("designation")), rs.getString("department"),
                rs.getDate("date_of_joining").toLocalDate(), rs.getString("email"), rs.getString("password_hash"),
                rs.getInt("max_weekly_hours"));
    }

    public List<Professor> findAll() { return db.query("SELECT " + COLS + " FROM professor ORDER BY code", ProfessorRepository::map); }

    public Optional<Professor> findById(long id) {
        return db.query("SELECT " + COLS + " FROM professor WHERE id = ?", ProfessorRepository::map, id).stream().findFirst();
    }

    public Optional<Professor> findByEmail(String email) {
        return db.query("SELECT " + COLS + " FROM professor WHERE lower(email) = lower(?)", ProfessorRepository::map, email).stream().findFirst();
    }

    public long insert(Professor p) {
        return db.insertReturningId("INSERT INTO professor (code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id", p.code(), p.name(), p.designation(), p.department(), p.dateOfJoining(),
                p.email(), p.passwordHash(), p.maxWeeklyHours());
    }

    /** Updates everything except the password hash. */
    public void update(Professor p) {
        db.update("UPDATE professor SET code = ?, name = ?, designation = ?, department = ?, date_of_joining = ?, email = ?, max_weekly_hours = ? WHERE id = ?",
                p.code(), p.name(), p.designation(), p.department(), p.dateOfJoining(), p.email(), p.maxWeeklyHours(), p.id());
    }

    public void updatePassword(long id, String hash) { db.update("UPDATE professor SET password_hash = ? WHERE id = ?", hash, id); }

    public void delete(long id) { db.update("DELETE FROM professor WHERE id = ?", id); }
}
