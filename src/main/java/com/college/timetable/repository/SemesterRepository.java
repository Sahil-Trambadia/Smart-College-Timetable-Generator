package com.college.timetable.repository;

import com.college.timetable.database.Jdbc;
import com.college.timetable.model.Semester;
import com.college.timetable.model.Shift;

import java.util.List;

public final class SemesterRepository {
    private final Jdbc db;

    public SemesterRepository(Jdbc db) { this.db = db; }

    public List<Semester> findAll() {
        return db.query("SELECT semester_no, name, shift FROM semester ORDER BY semester_no",
                rs -> new Semester(rs.getInt(1), rs.getString(2), Shift.valueOf(rs.getString(3))));
    }

    public void insert(Semester s) { db.update("INSERT INTO semester (semester_no, name, shift) VALUES (?, ?, ?)", s.number(), s.name(), s.shift()); }

    public void update(Semester s) { db.update("UPDATE semester SET name = ?, shift = ? WHERE semester_no = ?", s.name(), s.shift(), s.number()); }

    public void delete(int number) { db.update("DELETE FROM semester WHERE semester_no = ?", number); }
}
