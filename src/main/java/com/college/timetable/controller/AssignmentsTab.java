package com.college.timetable.controller;

import com.college.timetable.model.*;
import com.college.timetable.service.AppContext;
import javafx.scene.control.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Manual teaching assignments. The scheduler never replaces these; it allocates everything else automatically. */
final class AssignmentsTab extends Tab implements Refreshable {
    private final AppContext ctx;
    private final CrudPanel<TeachingAssignment> panel;
    private final Map<Long, Professor> professors = new HashMap<>();
    private final Map<Long, Subject> subjects = new HashMap<>();
    private final Map<Long, Section> sections = new HashMap<>();
    private final Map<Long, Batch> batches = new HashMap<>();

    AssignmentsTab(AppContext ctx) {
        super("Teaching Assignments");
        this.ctx = ctx;
        setClosable(false);
        panel = new CrudPanel<>("Teaching assignments (manual, fixed for the scheduler)", Ui.columns(
                Ui.<TeachingAssignment>column("Section", a -> sections.get(a.sectionId()).name(), 90),
                Ui.<TeachingAssignment>column("Subject", a -> subjects.get(a.subjectId()).toString(), 280),
                Ui.<TeachingAssignment>column("Type", a -> subjects.get(a.subjectId()).type().name(), 80),
                Ui.<TeachingAssignment>column("Batch", a -> a.batchId() == null ? "whole section" : batches.get(a.batchId()).name(), 160),
                Ui.<TeachingAssignment>column("Professor", a -> professors.get(a.professorId()).name(), 200)),
                this::load,
                a -> sections.get(a.sectionId()).name() + " " + subjects.get(a.subjectId()) + " " + professors.get(a.professorId()).name(),
                a -> "the assignment of " + professors.get(a.professorId()).name() + " to " + subjects.get(a.subjectId()).code(),
                () -> form(null), this::form, a -> ctx.data.deleteAssignment(a.id()));
        setContent(panel);
    }

    private List<TeachingAssignment> load() {
        professors.clear(); subjects.clear(); sections.clear(); batches.clear();
        ctx.data.professors().forEach(p -> professors.put(p.id(), p));
        ctx.data.subjects().forEach(s -> subjects.put(s.id(), s));
        ctx.data.sections().forEach(s -> sections.put(s.id(), s));
        ctx.data.batches().forEach(b -> batches.put(b.id(), b));
        return ctx.data.assignments();
    }

    private void form(TeachingAssignment existing) {
        load();
        boolean add = existing == null;
        FormDialog f = new FormDialog(add ? "Add teaching assignment" : "Edit teaching assignment");
        ComboBox<Section> sec = f.combo("Section", List.copyOf(sections.values()).stream().sorted(java.util.Comparator.comparing(Section::name)).collect(Collectors.toList()), null);
        ComboBox<Subject> sub = f.combo("Subject", List.of(), null);
        ComboBox<Batch> bat = f.combo("Batch (labs only)", List.of(), null);
        ComboBox<Professor> prof = f.combo("Professor", professors.values().stream().sorted(java.util.Comparator.comparing(Professor::name)).collect(Collectors.toList()), null);
        f.note("Theory: one professor for the whole section. Lab: choose the batch - each batch of a lab has its own professor "
                + "because both batches run at the same time.");
        sec.valueProperty().addListener((o, a, s) -> {
            sub.getItems().setAll(s == null ? List.of() : subjects.values().stream().filter(x -> x.semester() == s.semester())
                    .sorted(java.util.Comparator.comparing(Subject::code)).collect(Collectors.toList()));
            bat.getItems().setAll(s == null ? List.of() : batches.values().stream().filter(b -> b.sectionId() == s.id())
                    .sorted(java.util.Comparator.comparingInt(Batch::number)).collect(Collectors.toList()));
            sub.setValue(null);
        });
        sub.valueProperty().addListener((o, a, s) -> {
            boolean lab = s != null && s.isLab();
            bat.setDisable(!lab);
            if (!lab) bat.setValue(null);
        });
        bat.setDisable(true);
        if (!add) {
            sec.setValue(sections.get(existing.sectionId()));
            sub.setValue(subjects.get(existing.subjectId()));
            if (existing.batchId() != null) bat.setValue(batches.get(existing.batchId()));
            prof.setValue(professors.get(existing.professorId()));
        }
        if (f.show(() -> {
            if (sec.getValue() == null || sub.getValue() == null || prof.getValue() == null)
                throw new com.college.timetable.exception.ValidationException("Choose a section, a subject and a professor.");
            TeachingAssignment a = new TeachingAssignment(add ? null : existing.id(), prof.getValue().id(), sub.getValue().id(), sec.getValue().id(),
                    bat.getValue() == null ? null : bat.getValue().id());
            if (add) ctx.data.addAssignment(a); else ctx.data.updateAssignment(a);
        })) panel.refresh();
    }

    @Override public void refresh() { panel.refresh(); }
}
