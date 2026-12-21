package com.college.timetable.service;

import com.college.timetable.exception.ValidationException;
import com.college.timetable.model.*;
import com.college.timetable.repository.*;
import com.college.timetable.utility.PasswordHasher;
import com.college.timetable.utility.Validators;

import java.util.*;

/** Validated create / update / delete for all master data. The UI calls only this class, never the repositories. */
public final class MasterDataService {
    private final ProfessorRepository professors;
    private final SubjectRepository subjects;
    private final RoomRepository rooms;
    private final SemesterRepository semesters;
    private final SectionRepository sections;
    private final PreferenceRepository preferences;
    private final AssignmentRepository assignments;

    public MasterDataService(ProfessorRepository professors, SubjectRepository subjects, RoomRepository rooms, SemesterRepository semesters,
                             SectionRepository sections, PreferenceRepository preferences, AssignmentRepository assignments) {
        this.professors = professors;
        this.subjects = subjects;
        this.rooms = rooms;
        this.semesters = semesters;
        this.sections = sections;
        this.preferences = preferences;
        this.assignments = assignments;
    }

    // ------------------------------------------------------------------ loading
    public List<Professor> professors() { return professors.findAll(); }
    public List<Subject> subjects() { return subjects.findAll(); }
    public List<Room> rooms() { return rooms.findAll(); }
    public List<Semester> semesters() { return semesters.findAll(); }
    public List<Section> sections() { return sections.findAll(); }
    public List<Batch> batches() { return sections.findAllBatches(); }
    public List<Preference> preferences() { return preferences.findAll(); }
    public List<Preference> preferencesOf(long professorId) { return preferences.findByProfessor(professorId); }
    public List<TeachingAssignment> assignments() { return assignments.findAll(); }

    public ProblemData loadProblemData() {
        return new ProblemData(professors(), subjects(), rooms(), sections(), batches(), preferences(), assignments());
    }

    // ------------------------------------------------------------------ professors
    /** Creates a professor; the plain password is hashed here and never stored. */
    public long addProfessor(Professor p, String plainPassword) {
        validate(p);
        Validators.password(plainPassword);
        return professors.insert(p.withPasswordHash(PasswordHasher.hash(plainPassword)));
    }

    public void updateProfessor(Professor p, String newPasswordOrBlank) {
        validate(p);
        professors.update(p);
        if (newPasswordOrBlank != null && !newPasswordOrBlank.isBlank())
            professors.updatePassword(p.id(), PasswordHasher.hash(Validators.password(newPasswordOrBlank)));
    }

    public void deleteProfessor(long id) { professors.delete(id); }

    private void validate(Professor p) {
        Validators.maxLength(Validators.required(p.code(), "Professor ID"), 20, "Professor ID");
        Validators.maxLength(Validators.required(p.name(), "Name"), 120, "Name");
        Validators.required(p.department(), "Department");
        Validators.email(p.email());
        if (p.designation() == null) throw new ValidationException("Designation is required.");
        if (p.dateOfJoining() == null) throw new ValidationException("Date of joining is required.");
        if (p.dateOfJoining().isAfter(java.time.LocalDate.now())) throw new ValidationException("Date of joining cannot be in the future.");
        Validators.intInRange(p.maxWeeklyHours(), 1, Professor.ABSOLUTE_MAX_WEEKLY_HOURS, "Maximum weekly workload (hours)");
    }

    // ------------------------------------------------------------------ subjects
    public long addSubject(Subject s) { validate(s); return subjects.insert(s); }
    public void updateSubject(Subject s) { validate(s); subjects.update(s); }
    public void deleteSubject(long id) { subjects.delete(id); }

    private void validate(Subject s) {
        Validators.maxLength(Validators.required(s.code(), "Subject code"), 20, "Subject code");
        Validators.maxLength(Validators.required(s.name(), "Subject name"), 160, "Subject name");
        Validators.intInRange(s.credits(), 1, 8, "Credits");
        Validators.intInRange(s.semester(), 1, 8, "Semester");
        if (s.type() == null) throw new ValidationException("Subject type is required.");
    }

    // ------------------------------------------------------------------ rooms
    public long addRoom(Room r) { validate(r); return rooms.insert(r); }
    public void updateRoom(Room r) { validate(r); rooms.update(r); }
    public void deleteRoom(long id) { rooms.delete(id); }

    private void validate(Room r) {
        Validators.maxLength(Validators.required(r.name(), "Room name"), 40, "Room name");
        if (r.type() == null) throw new ValidationException("Room type is required.");
        Validators.intInRange(r.capacity(), 1, 1000, "Capacity");
    }

    // ------------------------------------------------------------------ semesters
    public void addSemester(Semester s) { validate(s); semesters.insert(s); }
    public void updateSemester(Semester s) { validate(s); semesters.update(s); }
    public void deleteSemester(int number) { semesters.delete(number); }

    private void validate(Semester s) {
        Validators.intInRange(s.number(), 1, 8, "Semester number");
        Validators.required(s.name(), "Semester name");
        if (s.shift() == null) throw new ValidationException("Shift is required.");
    }

    // ------------------------------------------------------------------ sections / batches
    public long addSection(Section s) { validate(s); return sections.insert(s); }
    public void updateSection(Section s) { validate(s); sections.update(s); }
    public void deleteSection(long id) { sections.delete(id); }
    public void renameBatch(long id, String name) { sections.renameBatch(id, Validators.maxLength(Validators.required(name, "Batch name"), 80, "Batch name")); }

    private void validate(Section s) {
        Validators.maxLength(Validators.required(s.name(), "Section name"), 40, "Section name");
        Validators.intInRange(s.semester(), 1, 8, "Semester");
        Validators.intInRange(s.batchCount(), 1, 6, "Number of batches");
        if (s.shift() == null) throw new ValidationException("Shift is required.");
    }

    // ------------------------------------------------------------------ preferences
    /** Saves a professor's ordered subject list; rank = position in the list (1 = most preferred). */
    public void savePreferences(long professorId, List<Long> subjectIdsInOrder) {
        if (new HashSet<>(subjectIdsInOrder).size() != subjectIdsInOrder.size())
            throw new ValidationException("A subject can appear only once in the preference list.");
        List<Preference> ranked = new ArrayList<>();
        for (int i = 0; i < subjectIdsInOrder.size(); i++) ranked.add(new Preference(professorId, subjectIdsInOrder.get(i), i + 1));
        preferences.replaceForProfessor(professorId, ranked);
    }

    // ------------------------------------------------------------------ assignments
    public long addAssignment(TeachingAssignment a) { validate(a); return assignments.insert(a); }
    public void updateAssignment(TeachingAssignment a) { validate(a); assignments.update(a); }
    public void deleteAssignment(long id) { assignments.delete(id); }

    private void validate(TeachingAssignment a) {
        Subject sub = subjects.findAll().stream().filter(s -> s.id() == a.subjectId()).findFirst()
                .orElseThrow(() -> new ValidationException("Choose a subject."));
        Section sec = sections.findAll().stream().filter(s -> s.id() == a.sectionId()).findFirst()
                .orElseThrow(() -> new ValidationException("Choose a section."));
        if (sub.semester() != sec.semester())
            throw new ValidationException("Subject " + sub.code() + " belongs to semester " + sub.semester() + ", but section " + sec.name()
                    + " is in semester " + sec.semester() + ".");
        if (sub.isLab()) {
            if (a.batchId() == null) throw new ValidationException("A lab assignment needs a batch (each batch has its own professor).");
            boolean ok = sections.findAllBatches().stream().anyMatch(b -> b.id().equals(a.batchId()) && b.sectionId() == sec.id());
            if (!ok) throw new ValidationException("The chosen batch does not belong to section " + sec.name() + ".");
        } else if (a.batchId() != null) {
            throw new ValidationException("A theory subject is assigned to the whole section, not to one batch.");
        }
    }
}
