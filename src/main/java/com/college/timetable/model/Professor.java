package com.college.timetable.model;

import java.time.LocalDate;

/** A faculty member. {@code passwordHash} is a PBKDF2 hash, never a plain password. */
public record Professor(Long id, String code, String name, Designation designation, String department,
                        LocalDate dateOfJoining, String email, String passwordHash, int maxWeeklyHours) {

    public static final int ABSOLUTE_MAX_WEEKLY_HOURS = 14;

    public int maxWeeklyMinutes() { return maxWeeklyHours * 60; }
    public Professor withId(Long newId) {
        return new Professor(newId, code, name, designation, department, dateOfJoining, email, passwordHash, maxWeeklyHours);
    }
    public Professor withPasswordHash(String hash) {
        return new Professor(id, code, name, designation, department, dateOfJoining, email, hash, maxWeeklyHours);
    }
    @Override public String toString() { return name; }
}
