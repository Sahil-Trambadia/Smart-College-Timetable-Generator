package com.college.timetable.controller;

import com.college.timetable.model.Designation;
import com.college.timetable.model.Professor;
import com.college.timetable.service.AppContext;
import com.college.timetable.utility.Validators;
import javafx.scene.control.*;

import java.time.LocalDate;
import java.util.List;

final class ProfessorsTab extends Tab implements Refreshable {
    private final AppContext ctx;
    private final CrudPanel<Professor> panel;

    ProfessorsTab(AppContext ctx) {
        super("Professors");
        this.ctx = ctx;
        setClosable(false);
        panel = new CrudPanel<>("Professors", Ui.columns(
                Ui.<Professor>column("ID", Professor::code, 70),
                Ui.<Professor>column("Name", Professor::name, 190),
                Ui.<Professor>column("Designation", p -> p.designation().label(), 150),
                Ui.<Professor>column("Department", Professor::department, 190),
                Ui.<Professor>column("Joined", p -> p.dateOfJoining().toString(), 95),
                Ui.<Professor>column("Email", Professor::email, 190),
                Ui.<Professor>column("Max h/week", p -> String.valueOf(p.maxWeeklyHours()), 90)),
                ctx.data::professors,
                p -> p.code() + " " + p.name() + " " + p.designation().label() + " " + p.department() + " " + p.email(),
                p -> "professor " + p.name(),
                () -> form(null), this::form, p -> ctx.data.deleteProfessor(p.id()));
        setContent(panel);
    }

    private void form(Professor existing) {
        boolean add = existing == null;
        FormDialog f = new FormDialog(add ? "Add professor" : "Edit professor");
        TextField code = f.text("Professor ID", add ? "" : existing.code());
        TextField name = f.text("Name", add ? "" : existing.name());
        ComboBox<Designation> designation = f.combo("Designation", List.of(Designation.values()), add ? Designation.ASSISTANT_PROFESSOR : existing.designation());
        TextField dept = f.text("Department", add ? "Computer Science and Engineering" : existing.department());
        DatePicker joined = f.date("Date of joining", add ? LocalDate.now().minusYears(1) : existing.dateOfJoining());
        TextField email = f.text("Email (login)", add ? "" : existing.email());
        TextField hours = f.text("Max weekly workload (1-14 hours)", add ? "12" : String.valueOf(existing.maxWeeklyHours()));
        PasswordField password = f.password(add ? "Password (min 6 characters)" : "New password (blank = keep)");
        if (f.show(() -> {
            Professor p = new Professor(add ? null : existing.id(), code.getText().trim(), name.getText().trim(), designation.getValue(),
                    dept.getText().trim(), joined.getValue(), email.getText().trim(), add ? "" : existing.passwordHash(),
                    Validators.parseInt(hours.getText(), "Weekly workload"));
            if (add) ctx.data.addProfessor(p, password.getText()); else ctx.data.updateProfessor(p, password.getText());
        })) panel.refresh();
    }

    @Override public void refresh() { panel.refresh(); }
}
