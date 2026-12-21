package com.college.timetable.exception;

/** Wraps a JDBC failure with a readable message. */
public class DatabaseException extends TimetableException {
    public DatabaseException(String message) { super(message); }
    public DatabaseException(String message, Throwable cause) { super(message, cause); }
}
