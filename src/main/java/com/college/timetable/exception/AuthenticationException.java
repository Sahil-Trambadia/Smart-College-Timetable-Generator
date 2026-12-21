package com.college.timetable.exception;

/** Thrown when a login attempt fails. */
public class AuthenticationException extends TimetableException {
    public AuthenticationException(String message) { super(message); }
}
