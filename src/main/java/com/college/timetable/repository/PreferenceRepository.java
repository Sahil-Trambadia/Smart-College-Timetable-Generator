package com.college.timetable.repository;

import com.college.timetable.database.Jdbc;
import com.college.timetable.model.Preference;

import java.util.List;

public final class PreferenceRepository {
    private final Jdbc db;

    public PreferenceRepository(Jdbc db) { this.db = db; }

    public List<Preference> findAll() {
        return db.query("SELECT professor_id, subject_id, preference_rank FROM professor_preference ORDER BY professor_id, preference_rank",
                rs -> new Preference(rs.getLong(1), rs.getLong(2), rs.getInt(3)));
    }

    public List<Preference> findByProfessor(long professorId) {
        return db.query("SELECT professor_id, subject_id, preference_rank FROM professor_preference WHERE professor_id = ? ORDER BY preference_rank",
                rs -> new Preference(rs.getLong(1), rs.getLong(2), rs.getInt(3)), professorId);
    }

    /** Replaces the complete ranked list of one professor atomically. */
    public void replaceForProfessor(long professorId, List<Preference> ranked) {
        db.inTransaction(c -> {
            try (var ps = c.prepareStatement("DELETE FROM professor_preference WHERE professor_id = ?")) {
                Jdbc.bind(ps, professorId);
                ps.executeUpdate();
            }
            for (Preference p : ranked)
                try (var ps = c.prepareStatement("INSERT INTO professor_preference (professor_id, subject_id, preference_rank) VALUES (?, ?, ?)")) {
                    Jdbc.bind(ps, professorId, p.subjectId(), p.rank());
                    ps.executeUpdate();
                }
            return null;
        });
    }
}
