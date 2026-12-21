package com.college.timetable.model;

/** Faculty designations; a lower priority number means a more senior designation. */
public enum Designation {
    HOD(1, "HOD"),
    PROFESSOR(2, "Professor"),
    ASSOCIATE_PROFESSOR(3, "Associate Professor"),
    ASSISTANT_PROFESSOR(4, "Assistant Professor"),
    LECTURER(5, "Lecturer");

    private final int priority;
    private final String label;

    Designation(int priority, String label) { this.priority = priority; this.label = label; }

    public int priority() { return priority; }
    public String label() { return label; }
    @Override public String toString() { return label; }
}
