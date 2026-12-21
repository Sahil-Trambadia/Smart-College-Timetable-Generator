package com.college.timetable.service;

import com.college.timetable.model.Professor;

/** The logged-in user: an administrator (professor == null) or a professor. */
public record Session(boolean admin, String displayName, Professor professor) {
    public static Session administrator(String name) { return new Session(true, name, null); }
    public static Session ofProfessor(Professor p) { return new Session(false, p.name(), p); }
}
