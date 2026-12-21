package com.college.timetable.model;

public record Semester(int number, String name, Shift shift) {
    @Override public String toString() { return name; }
}
