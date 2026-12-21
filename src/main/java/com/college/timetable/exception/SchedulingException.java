package com.college.timetable.exception;

/** Thrown for unexpected scheduler failures (not for "no timetable exists", which is a normal result). */
public class SchedulingException extends TimetableException {
    public SchedulingException(String message) { super(message); }
    public SchedulingException(String message, Throwable cause) { super(message, cause); }
}
