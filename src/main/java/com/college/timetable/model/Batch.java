package com.college.timetable.model;

public record Batch(Long id, long sectionId, int number, String name) {
    public Batch withId(Long newId) { return new Batch(newId, sectionId, number, name); }
    @Override public String toString() { return name; }
}
