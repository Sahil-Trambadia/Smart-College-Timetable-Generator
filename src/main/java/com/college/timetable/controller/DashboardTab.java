package com.college.timetable.controller;

import com.college.timetable.model.*;
import com.college.timetable.service.AppContext;
import com.college.timetable.service.WorkloadService;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;
import java.util.Map;

final class DashboardTab extends Tab implements Refreshable {
    private final AppContext ctx;
    private final Label dbStatus = new Label();
    private final Label counts = new Label();
    private final Label latest = new Label();
    private final Label setupHint = new Label("Getting started: add semesters and sections, professors, subjects, and rooms; then create teaching assignments.");
    private final TableView<Professor> workload = new TableView<>();
    private Map<Long, Integer> minutes = Map.of();

    DashboardTab(AppContext ctx) {
        super("Dashboard");
        this.ctx = ctx;
        setClosable(false);
        Label heading = new Label("Dashboard");
        heading.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        counts.setStyle("-fx-font-size: 14px;");
        latest.setWrapText(true);
        setupHint.getStyleClass().add("empty-state");
        setupHint.setWrapText(true);
        workload.getColumns().addAll(Ui.columns(
                Ui.<Professor>column("Professor", Professor::name, 220),
                Ui.<Professor>column("Designation", p -> p.designation().label(), 150),
                Ui.<Professor>column("Scheduled", p -> WorkloadService.hoursText(minutes.getOrDefault(p.id(), 0)), 110),
                Ui.<Professor>column("Weekly limit", p -> p.maxWeeklyHours() + " h", 90),
                Ui.<Professor>column("Used", p -> String.format("%d %%", p.maxWeeklyMinutes() == 0 ? 0 : minutes.getOrDefault(p.id(), 0) * 100 / p.maxWeeklyMinutes()), 70)));
        workload.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        Label wl = new Label("Weekly workload in the latest timetable");
        wl.setStyle("-fx-font-weight: bold;");
        VBox box = new VBox(12, heading, dbStatus, counts, setupHint, latest, wl, workload);
        box.setPadding(new Insets(16));
        VBox.setVgrow(workload, Priority.ALWAYS);
        setContent(box);
    }

    @Override public void refresh() {
        Ui.guard(() -> {
            String problem = ctx.connections.test();
            dbStatus.setText(problem == null ? "Database: connected to " + ctx.config.databaseName() + "  (schema " + ctx.config.schema() + ")"
                    : "Database: NOT connected - " + problem);
            dbStatus.setStyle(problem == null ? "-fx-text-fill: #166534;" : "-fx-text-fill: #b91c1c;");
            ProblemData d = ctx.data.loadProblemData();
            boolean needsSetup = d.professors().isEmpty() && d.subjects().isEmpty() && d.rooms().isEmpty()
                    && d.sections().isEmpty() && d.batches().isEmpty();
            setupHint.setManaged(needsSetup);
            setupHint.setVisible(needsSetup);
            counts.setText(d.professors().size() + " professors   |   " + d.subjects().size() + " subjects   |   " + d.rooms().size() + " rooms   |   "
                    + d.sections().size() + " sections   |   " + d.batches().size() + " batches   |   " + d.assignments().size() + " manual assignments");
            var run = ctx.timetables.latestRun();
            List<TimetableEntry> entries = run.map(r -> ctx.timetables.entries(r.id())).orElse(List.of());
            minutes = WorkloadService.minutesByProfessor(entries);
            latest.setText(run.map(r -> "Latest timetable: run #" + r.id() + " generated " + r.createdAt() + " with " + entries.size() + " entries"
                    + (r.usedExtension() ? " (extension slots used)" : " (normal slots only)")).orElse("No timetable generated yet. Open the Timetable Generator tab."));
            workload.getItems().setAll(d.professors());
        });
    }
}
