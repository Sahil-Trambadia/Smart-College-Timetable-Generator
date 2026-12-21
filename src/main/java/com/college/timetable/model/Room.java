package com.college.timetable.model;

public record Room(Long id, String name, RoomType type, int capacity) {
    public Room withId(Long newId) { return new Room(newId, name, type, capacity); }
    @Override public String toString() { return name; }
}
