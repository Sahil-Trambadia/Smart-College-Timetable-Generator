package com.college.timetable.model;

import java.util.*;
import java.util.stream.Collectors;

/** An immutable snapshot of everything the scheduler needs. All objects must already have ids. */
public final class ProblemData {
    private final List<Professor> professors;
    private final List<Subject> subjects;
    private final List<Room> rooms;
    private final List<Section> sections;
    private final List<Batch> batches;
    private final List<Preference> preferences;
    private final List<TeachingAssignment> assignments;

    private final Map<Long, Professor> professorById = new HashMap<>();
    private final Map<Long, Subject> subjectById = new HashMap<>();
    private final Map<Long, Room> roomById = new HashMap<>();
    private final Map<Long, Section> sectionById = new HashMap<>();
    private final Map<Long, Batch> batchById = new HashMap<>();

    public ProblemData(List<Professor> professors, List<Subject> subjects, List<Room> rooms, List<Section> sections,
                       List<Batch> batches, List<Preference> preferences, List<TeachingAssignment> assignments) {
        this.professors = List.copyOf(professors);
        this.subjects = List.copyOf(subjects);
        this.rooms = List.copyOf(rooms);
        this.sections = List.copyOf(sections);
        this.batches = List.copyOf(batches);
        this.preferences = List.copyOf(preferences);
        this.assignments = List.copyOf(assignments);
        for (Professor p : this.professors) professorById.put(p.id(), p);
        for (Subject s : this.subjects) subjectById.put(s.id(), s);
        for (Room r : this.rooms) roomById.put(r.id(), r);
        for (Section s : this.sections) sectionById.put(s.id(), s);
        for (Batch b : this.batches) batchById.put(b.id(), b);
    }

    public List<Professor> professors() { return professors; }
    public List<Subject> subjects() { return subjects; }
    public List<Room> rooms() { return rooms; }
    public List<Section> sections() { return sections; }
    public List<Batch> batches() { return batches; }
    public List<Preference> preferences() { return preferences; }
    public List<TeachingAssignment> assignments() { return assignments; }

    public Professor professor(long id) { return professorById.get(id); }
    public Subject subject(long id) { return subjectById.get(id); }
    public Room room(long id) { return roomById.get(id); }
    public Section section(long id) { return sectionById.get(id); }
    public Batch batch(long id) { return batchById.get(id); }

    /** Batches of a section ordered by batch number. */
    public List<Batch> batchesOf(long sectionId) {
        return batches.stream().filter(b -> b.sectionId() == sectionId)
                .sorted(Comparator.comparingInt(Batch::number)).collect(Collectors.toList());
    }

    /** Subjects of a semester ordered by code. */
    public List<Subject> subjectsOfSemester(int semester) {
        return subjects.stream().filter(s -> s.semester() == semester)
                .sorted(Comparator.comparing(Subject::code)).collect(Collectors.toList());
    }

    /** Preference rank (1 = best) of a professor for a subject, or empty if not ranked. */
    public OptionalInt rank(long professorId, long subjectId) {
        for (Preference p : preferences)
            if (p.professorId() == professorId && p.subjectId() == subjectId) return OptionalInt.of(p.rank());
        return OptionalInt.empty();
    }

    public List<Preference> preferencesOf(long professorId) {
        return preferences.stream().filter(p -> p.professorId() == professorId)
                .sorted(Comparator.comparingInt(Preference::rank)).collect(Collectors.toList());
    }
}
