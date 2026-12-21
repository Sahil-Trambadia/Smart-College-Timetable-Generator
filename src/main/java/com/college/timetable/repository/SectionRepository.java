package com.college.timetable.repository;

import com.college.timetable.database.Jdbc;
import com.college.timetable.model.Batch;
import com.college.timetable.model.Section;
import com.college.timetable.model.Shift;

import java.util.List;

/** Sections and their batches. Creating a section creates its batches in the same transaction. */
public final class SectionRepository {
    private final Jdbc db;

    public SectionRepository(Jdbc db) { this.db = db; }

    private static Section mapSection(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Section(rs.getLong("id"), rs.getString("name"), rs.getInt("semester_no"), Shift.valueOf(rs.getString("shift")), rs.getInt("batch_count"));
    }

    private static Batch mapBatch(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Batch(rs.getLong("id"), rs.getLong("section_id"), rs.getInt("batch_number"), rs.getString("name"));
    }

    public List<Section> findAll() { return db.query("SELECT id, name, semester_no, shift, batch_count FROM section ORDER BY semester_no, name", SectionRepository::mapSection); }

    public List<Batch> findAllBatches() {
        return db.query("SELECT id, section_id, batch_number, name FROM batch ORDER BY section_id, batch_number", SectionRepository::mapBatch);
    }

    public long insert(Section s) {
        return db.inTransaction(c -> {
            long id = Jdbc.insertReturningId(c, "INSERT INTO section (name, semester_no, shift, batch_count) VALUES (?, ?, ?, ?) RETURNING id",
                    s.name(), s.semester(), s.shift(), s.batchCount());
            for (int n = 1; n <= s.batchCount(); n++)
                Jdbc.insertReturningId(c, "INSERT INTO batch (section_id, batch_number, name) VALUES (?, ?, ?) RETURNING id", id, n, s.name() + " - Batch " + n);
            return id;
        });
    }

    /** Updates a section; adds missing batches when the batch count grows, refuses to drop batches that are in use. */
    public void update(Section s) {
        db.inTransaction(c -> {
            try (var ps = c.prepareStatement("UPDATE section SET name = ?, semester_no = ?, shift = ?, batch_count = ? WHERE id = ?")) {
                Jdbc.bind(ps, s.name(), s.semester(), s.shift(), s.batchCount(), s.id());
                ps.executeUpdate();
            }
            try (var ps = c.prepareStatement("DELETE FROM batch WHERE section_id = ? AND batch_number > ?")) {
                Jdbc.bind(ps, s.id(), s.batchCount());
                ps.executeUpdate();
            }
            for (int n = 1; n <= s.batchCount(); n++)
                try (var ps = c.prepareStatement("INSERT INTO batch (section_id, batch_number, name) VALUES (?, ?, ?) ON CONFLICT (section_id, batch_number) DO UPDATE SET name = EXCLUDED.name")) {
                    Jdbc.bind(ps, s.id(), n, s.name() + " - Batch " + n);
                    ps.executeUpdate();
                }
            return null;
        });
    }

    public void delete(long id) { db.update("DELETE FROM section WHERE id = ?", id); }

    public void renameBatch(long batchId, String name) { db.update("UPDATE batch SET name = ? WHERE id = ?", name, batchId); }
}
