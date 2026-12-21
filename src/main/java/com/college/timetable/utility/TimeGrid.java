package com.college.timetable.utility;

import com.college.timetable.model.Shift;

/**
 * The weekly time grid shared by the scheduler, validators, UI and exports.
 *
 * <p>A day is divided into ABSOLUTE periods of 50 minutes starting at 9:00 AM:
 * <pre>
 *  period : 0    1     2      3      4      | 5    6    7    8    9    | 10    11
 *  time   : 9:00 9:50 10:40  11:30  12:20   | 1:10 2:00 2:50 3:40 4:30 | 5:20  6:10 (-7:00)
 *  morning: normal periods 0-4, extension periods 5-6
 *  evening: extension periods 3-4, normal periods 5-9
 * </pre>
 * Because periods are absolute, a morning extension class (1:10 - 2:50) automatically clashes with
 * evening classes that use the same time, and an evening extension class before 1:10 can clash with
 * morning classes. Professors and rooms are checked against the same clock.
 */
public final class TimeGrid {
    public static final int DAYS = 5;
    public static final int PERIODS_PER_DAY = 12;
    public static final int NORMAL_PERIODS = 5;
    public static final int EXTENSION_PERIODS = 2;
    public static final int DAY_START_MINUTES = 9 * 60;
    public static final String[] DAY_NAMES = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday"};

    private TimeGrid() { }

    /** First period index allowed for the shift. */
    public static int firstPeriod(Shift shift) { return shift.basePeriod(); }

    /** First period considered when extensions are enabled for this shift. */
    public static int firstPeriod(Shift shift, boolean withExtension) {
        return withExtension && shift == Shift.EVENING
                ? shift.basePeriod() - EXTENSION_PERIODS
                : shift.basePeriod();
    }

    /** One past the last period considered; evening extensions are before, never after, the evening shift. */
    public static int endExclusive(Shift shift, boolean withExtension) {
        return shift.basePeriod() + NORMAL_PERIODS
                + (withExtension && shift == Shift.MORNING ? EXTENSION_PERIODS : 0);
    }

    public static boolean isExtensionPeriod(Shift shift, int period) {
        if (shift == Shift.EVENING)
            return period >= shift.basePeriod() - EXTENSION_PERIODS && period < shift.basePeriod();
        return period >= shift.basePeriod() + NORMAL_PERIODS
                && period < shift.basePeriod() + NORMAL_PERIODS + EXTENSION_PERIODS;
    }

    public static boolean isAllowedPeriod(Shift shift, int period) {
        return period >= firstPeriod(shift, true) && period < endExclusive(shift, true);
    }

    public static int startMinutes(int period) { return DAY_START_MINUTES + period * 50; }
    public static int endMinutes(int period) { return startMinutes(period) + 50; }

    /** e.g. "1:10 PM". */
    public static String clock(int minutesFromMidnight) {
        int h = minutesFromMidnight / 60, m = minutesFromMidnight % 60;
        String suffix = h >= 12 ? "PM" : "AM";
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return String.format("%d:%02d %s", h12, m, suffix);
    }

    public static String startLabel(int period) { return clock(startMinutes(period)); }
    public static String endLabel(int period) { return clock(endMinutes(period)); }

    /** e.g. "9:00 AM - 10:40 AM" for a two-period lab starting at period 0. */
    public static String range(int startPeriod, int periodCount) {
        return startLabel(startPeriod) + " - " + endLabel(startPeriod + periodCount - 1);
    }

    /** Compact column header such as "9:00-9:50". */
    public static String shortRange(int period) {
        return shortClock(startMinutes(period)) + "-" + shortClock(endMinutes(period));
    }

    private static String shortClock(int minutes) {
        int h = minutes / 60, m = minutes % 60;
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return String.format("%d:%02d", h12, m);
    }

    public static String dayName(int day) { return DAY_NAMES[day]; }
}
