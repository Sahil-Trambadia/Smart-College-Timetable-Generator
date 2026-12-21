package com.college.timetable.model;

import java.time.Instant;

/** Metadata of one timetable generation run stored in the database. */
public record TimetableRun(Long id, Instant createdAt, String status, String note, double cost, boolean usedExtension) {
    @Override public String toString() { return "Run #" + id + " (" + createdAt + ")"; }
}
