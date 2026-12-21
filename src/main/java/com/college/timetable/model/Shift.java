package com.college.timetable.model;

/** College shifts; administrators choose the shift for each semester and section. */
public enum Shift {
    MORNING("Morning (9:00 AM - 1:10 PM)", 0),
    EVENING("Evening (1:10 PM - 5:20 PM)", 5);

    private final String label;
    private final int basePeriod;

    Shift(String label, int basePeriod) { this.label = label; this.basePeriod = basePeriod; }

    /** Absolute index (0..11) of the first normal period of this shift. */
    public int basePeriod() { return basePeriod; }
    public String label() { return label; }

    public static Shift forSemester(int semester) {
        return semester % 2 == 1 ? MORNING : EVENING;
    }

    @Override public String toString() { return label; }
}
