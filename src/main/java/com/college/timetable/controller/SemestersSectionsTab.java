package com.college.timetable.controller;

import com.college.timetable.model.Section;
import com.college.timetable.model.Semester;
import com.college.timetable.model.Shift;
import com.college.timetable.service.AppContext;
import com.college.timetable.utility.Validators;
import javafx.geometry.Orientation;
import javafx.scene.control.*;

import java.util.List;
import java.util.stream.Collectors;

final class SemestersSectionsTab extends Tab implements Refreshable {
    private final AppContext ctx;
    private final CrudPanel<Semester> semesters;
    private final CrudPanel<Section> sections;

    SemestersSectionsTab(AppContext ctx) {
        super("Semesters & Sections");
        this.ctx = ctx;
        setClosable(false);
        semesters = new CrudPanel<>("Choose a shift for each semester; sections can use either shift", Ui.columns(
                Ui.<Semester>column("No.", s -> String.valueOf(s.number()), 60),
                Ui.<Semester>column("Name", Semester::name, 200),
                Ui.<Semester>column("Shift", s -> s.shift().label(), 260)),
                ctx.data::semesters, s -> s.name() + " " + s.shift(), s -> s.name(),
                () -> semesterForm(null), this::semesterForm, s -> ctx.data.deleteSemester(s.number()));
        sections = new CrudPanel<>("Sections (each section has its batches)", Ui.columns(
                Ui.<Section>column("Section", Section::name, 120),
                Ui.<Section>column("Semester", s -> String.valueOf(s.semester()), 90),
                Ui.<Section>column("Shift", s -> s.shift().label(), 240),
                Ui.<Section>column("Batches", s -> String.valueOf(s.batchCount()), 80)),
                ctx.data::sections, s -> s.name() + " sem" + s.semester() + " " + s.shift(), s -> "section " + s.name() + " and its batches",
                () -> sectionForm(null), this::sectionForm, s -> ctx.data.deleteSection(s.id()));
        SplitPane split = new SplitPane(semesters, sections);
        split.setOrientation(Orientation.VERTICAL);
        split.setDividerPositions(0.4);
        setContent(split);
    }

    private void semesterForm(Semester existing) {
        boolean add = existing == null;
        FormDialog f = new FormDialog(add ? "Add semester" : "Edit semester");
        ComboBox<Integer> no = f.combo("Semester number", List.of(1, 2, 3, 4, 5, 6, 7, 8), add ? 1 : existing.number());
        no.setDisable(!add);
        TextField name = f.text("Name", add ? "Semester 1" : existing.name());
        ComboBox<Shift> shift = f.combo("Shift", List.of(Shift.values()), add ? Shift.forSemester(no.getValue()) : existing.shift());
        f.note("Choose when this semester meets. The number-based morning/evening pattern is only a default.");
        if (f.show(() -> {
            int n = no.getValue() == null ? 0 : no.getValue();
            Semester s = new Semester(n, name.getText().trim(), shift.getValue());
            if (add) ctx.data.addSemester(s); else ctx.data.updateSemester(s);
        })) semesters.refresh();
    }

    private void sectionForm(Section existing) {
        boolean add = existing == null;
        List<Integer> numbers = ctx.data.semesters().stream().map(Semester::number).collect(Collectors.toList());
        FormDialog f = new FormDialog(add ? "Add section" : "Edit section");
        TextField name = f.text("Section name (e.g. H3)", add ? "" : existing.name());
        ComboBox<Integer> sem = f.combo("Semester", numbers, add ? (numbers.isEmpty() ? null : numbers.get(0)) : Integer.valueOf(existing.semester()));
        Shift defaultShift = add && !numbers.isEmpty()
                ? ctx.data.semesters().stream().filter(x -> x.number() == numbers.get(0)).map(Semester::shift).findFirst().orElse(Shift.forSemester(numbers.get(0)))
                : (add ? Shift.MORNING : existing.shift());
        ComboBox<Shift> shift = f.combo("Shift", List.of(Shift.values()), defaultShift);
        TextField batches = f.text("Number of batches", add ? "2" : String.valueOf(existing.batchCount()));
        sem.valueProperty().addListener((o, before, selected) -> {
            if (add && selected != null) {
                Shift semesterShift = ctx.data.semesters().stream().filter(x -> x.number() == selected)
                        .map(Semester::shift).findFirst().orElse(Shift.forSemester(selected));
                shift.setValue(semesterShift);
            }
        });
        f.note("The section starts with its semester's shift, but you can choose either shift here. Reducing batches removes extra batches.");
        if (f.show(() -> {
            int n = sem.getValue() == null ? 0 : sem.getValue();
            Section s = new Section(add ? null : existing.id(), name.getText().trim(), n, shift.getValue(), Validators.parseInt(batches.getText(), "Number of batches"));
            if (add) ctx.data.addSection(s); else ctx.data.updateSection(s);
        })) sections.refresh();
    }

    @Override public void refresh() { semesters.refresh(); sections.refresh(); }
}
