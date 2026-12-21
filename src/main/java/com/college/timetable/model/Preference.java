package com.college.timetable.model;

/** A professor's ranked wish to teach a subject (rank 1 = most preferred). */
public record Preference(long professorId, long subjectId, int rank) { }
