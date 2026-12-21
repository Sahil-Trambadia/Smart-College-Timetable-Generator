package com.college.timetable.repository;

import com.college.timetable.database.Jdbc;
import com.college.timetable.model.SubjectType;
import com.college.timetable.model.TimetableEntry;
import com.college.timetable.model.TimetableRun;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

public final class TimetableRepository {
    private final Jdbc db;

    public TimetableRepository(Jdbc db) { this.db = db; }

    private static TimetableRun mapRun(java.sql.ResultSet rs) throws java.sql.SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new TimetableRun(rs.getLong("id"), ts.toInstant(), rs.getString("status"), rs.getString("note"), rs.getDouble("cost"), rs.getBoolean("used_extension"));
    }

    private static TimetableEntry mapEntry(java.sql.ResultSet rs) throws java.sql.SQLException {
        long batch = rs.getLong("batch_id");
        Long batchId = rs.wasNull() ? null : batch;
        return new TimetableEntry(rs.getLong("id"), rs.getLong("run_id"), rs.getLong("section_id"), batchId, rs.getLong("subject_id"),
                rs.getLong("professor_id"), rs.getLong("room_id"), rs.getInt("day_of_week"), rs.getInt("start_period"),
                rs.getInt("period_count"), rs.getBoolean("is_extension"), SubjectType.valueOf(rs.getString("entry_type")));
    }

    public List<TimetableRun> findRuns() {
        return db.query("SELECT id, created_at, status, note, cost, used_extension FROM timetable_run ORDER BY id DESC", TimetableRepository::mapRun);
    }

    public Optional<TimetableRun> findLatestRun() {
        return db.query("SELECT id, created_at, status, note, cost, used_extension FROM timetable_run ORDER BY id DESC LIMIT 1", TimetableRepository::mapRun).stream().findFirst();
    }

    public List<TimetableEntry> findEntries(long runId) {
        return db.query("SELECT id, run_id, section_id, batch_id, subject_id, professor_id, room_id, day_of_week, start_period, period_count, is_extension, entry_type "
                + "FROM timetable_entry WHERE run_id = ? ORDER BY day_of_week, start_period, section_id", TimetableRepository::mapEntry, runId);
    }

    /** Saves a run and all its entries in ONE transaction: either the whole timetable is stored or nothing. */
    public long saveRun(String status, String note, double cost, boolean usedExtension, List<TimetableEntry> entries) {
        return db.inTransaction(c -> {
            long runId = Jdbc.insertReturningId(c, "INSERT INTO timetable_run (status, note, cost, used_extension) VALUES (?, ?, ?, ?) RETURNING id",
                    status, note, cost, usedExtension);
            try (var ps = c.prepareStatement("INSERT INTO timetable_entry (run_id, section_id, batch_id, subject_id, professor_id, room_id, day_of_week, "
                    + "start_period, period_count, is_extension, entry_type) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                for (TimetableEntry e : entries) {
                    Jdbc.bind(ps, runId, e.sectionId(), e.batchId(), e.subjectId(), e.professorId(), e.roomId(), e.day(), e.startPeriod(),
                            e.periodCount(), e.extension(), e.type());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            return runId;
        });
    }

    public void deleteRun(long runId) { db.update("DELETE FROM timetable_run WHERE id = ?", runId); }
}
