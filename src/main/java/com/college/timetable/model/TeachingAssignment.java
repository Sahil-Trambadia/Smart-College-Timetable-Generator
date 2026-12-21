package com.college.timetable.model;

/**
 * An administrator-made (manual) assignment. {@code batchId} is null for theory.
 * For a lab, a null batch means "every batch of the section".
 * The scheduler never replaces a manual assignment.
 */
public record TeachingAssignment(Long id, long professorId, long subjectId, long sectionId, Long batchId) {
    public TeachingAssignment withId(Long newId) { return new TeachingAssignment(newId, professorId, subjectId, sectionId, batchId); }
}
