package com.college.timetable.model;

public enum RoomType {
    CLASSROOM("Classroom"), LABORATORY("Laboratory");

    private final String label;
    RoomType(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
