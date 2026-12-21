package com.college.timetable.model;

public record Section(Long id, String name, int semester, Shift shift, int batchCount) {
    public Section withId(Long newId) { return new Section(newId, name, semester, shift, batchCount); }
    @Override public String toString() { return name; }
}
