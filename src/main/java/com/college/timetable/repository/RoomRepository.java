package com.college.timetable.repository;

import com.college.timetable.database.Jdbc;
import com.college.timetable.model.Room;
import com.college.timetable.model.RoomType;

import java.util.List;

public final class RoomRepository {
    private final Jdbc db;

    public RoomRepository(Jdbc db) { this.db = db; }

    private static Room map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Room(rs.getLong("id"), rs.getString("name"), RoomType.valueOf(rs.getString("room_type")), rs.getInt("capacity"));
    }

    public List<Room> findAll() { return db.query("SELECT id, name, room_type, capacity FROM room ORDER BY room_type, name", RoomRepository::map); }

    public long insert(Room r) {
        return db.insertReturningId("INSERT INTO room (name, room_type, capacity) VALUES (?, ?, ?) RETURNING id", r.name(), r.type(), r.capacity());
    }

    public void update(Room r) { db.update("UPDATE room SET name = ?, room_type = ?, capacity = ? WHERE id = ?", r.name(), r.type(), r.capacity(), r.id()); }

    public void delete(long id) { db.update("DELETE FROM room WHERE id = ?", id); }
}
