package com.college.timetable.exception;

/** Base class for all application-specific (checked-style but unchecked) exceptions. */
public class TimetableException extends RuntimeException {
    public TimetableException(String message) { super(message); }
    public TimetableException(String message, Throwable cause) { super(message, cause); }
}
