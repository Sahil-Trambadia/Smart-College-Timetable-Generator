package com.college.timetable.exception;

/** Thrown when user input is invalid (shown to the user as a plain message). */
public class ValidationException extends TimetableException {
    public ValidationException(String message) { super(message); }
}
