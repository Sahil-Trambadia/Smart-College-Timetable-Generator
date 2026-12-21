package com.college.timetable.controller;

import com.college.timetable.model.Subject;
import com.college.timetable.model.SubjectType;
import com.college.timetable.service.AppContext;
import com.college.timetable.utility.Validators;
import javafx.scene.control.*;

import java.util.List;

final class SubjectsTab extends Tab implements Refreshable {
    private final AppContext ctx;
    private final CrudPanel<Subject> panel;

    SubjectsTab(AppContext ctx) {
        super("Subjects");
        this.ctx = ctx;
        setClosable(false);
        panel = new CrudPanel<>("Subjects (theory: 1 credit = one 50-min class; lab: 1 credit = one 100-min session)", Ui.columns(
                Ui.<Subject>column("Code", Subject::code, 90),
                Ui.<Subject>column("Name", Subject::name, 280),
                Ui.<Subject>column("Semester", s -> String.valueOf(s.semester()), 80),
                Ui.<Subject>column("Credits", s -> String.valueOf(s.credits()), 70),
                Ui.<Subject>column("Type", s -> s.type().name(), 90),
                Ui.<Subject>column("Minutes/week per class group", s -> String.valueOf(s.weeklyMinutes()), 180)),
                ctx.data::subjects, s -> s.code() + " " + s.name() + " " + s.type() + " sem" + s.semester(), s -> "subject " + s.code(),
                () -> form(null), this::form, s -> ctx.data.deleteSubject(s.id()));
        setContent(panel);
    }

    private void form(Subject existing) {
        boolean add = existing == null;
        FormDialog f = new FormDialog(add ? "Add subject" : "Edit subject");
        TextField code = f.text("Subject code", add ? "" : existing.code());
        TextField name = f.text("Subject name", add ? "" : existing.name());
        ComboBox<Integer> sem = f.combo("Semester", List.of(1, 2, 3, 4, 5, 6, 7, 8), add ? 3 : existing.semester());
        TextField credits = f.text("Credits (1-8)", add ? "3" : String.valueOf(existing.credits()));
        ComboBox<SubjectType> type = f.combo("Type", List.of(SubjectType.values()), add ? SubjectType.THEORY : existing.type());
        if (f.show(() -> {
            Subject s = new Subject(add ? null : existing.id(), code.getText().trim(), name.getText().trim(), sem.getValue() == null ? 0 : sem.getValue(),
                    Validators.parseInt(credits.getText(), "Credits"), type.getValue());
            if (add) ctx.data.addSubject(s); else ctx.data.updateSubject(s);
        })) panel.refresh();
    }

    @Override public void refresh() { panel.refresh(); }
}
