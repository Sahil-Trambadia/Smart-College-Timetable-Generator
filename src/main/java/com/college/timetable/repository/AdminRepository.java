package com.college.timetable.repository;

import com.college.timetable.database.Jdbc;

import java.util.Optional;

public final class AdminRepository {
    public record Admin(long id, String username, String fullName, String passwordHash) { }

    private final Jdbc db;

    public AdminRepository(Jdbc db) { this.db = db; }

    public Optional<Admin> findByUsername(String username) {
        return db.query("SELECT id, username, full_name, password_hash FROM administrator WHERE lower(username) = lower(?)",
                rs -> new Admin(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)), username).stream().findFirst();
    }

    public long count() { return db.query("SELECT count(*) FROM administrator", rs -> rs.getLong(1)).get(0); }

    public void insert(String username, String fullName, String hash) {
        db.update("INSERT INTO administrator (username, full_name, password_hash) VALUES (?, ?, ?)", username, fullName, hash);
    }
}
