package com.college.timetable.controller;

import com.college.timetable.export.TimetableGrid;
import com.college.timetable.model.*;
import com.college.timetable.service.AppContext;
import com.college.timetable.service.Session;
import com.college.timetable.service.WorkloadService;
import com.college.timetable.utility.TimeGrid;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.*;
import java.util.stream.Collectors;

/** What a professor sees: profile, assigned subjects, ranked preferences, own timetable and weekly workload. */
final class ProfessorShell {
    private final BorderPane root = new BorderPane();
    private final AppContext ctx;
    private final Professor me;
    private final ScrollPane timetableScroll = new ScrollPane();
    private final VBox workloadBox = new VBox(10);
    private final TableView<String[]> subjectsTable = new TableView<>();

    ProfessorShell(AppContext ctx, Session session, Runnable onLogout) {
        this.ctx = ctx;
        this.me = session.professor();
        TabPane tabs = new TabPane();
        Tab profile = new Tab("My Profile", profileNode());
        Tab subjects = new Tab("My Subjects", subjectsNode());
        PreferenceEditor editor = new PreferenceEditor(ctx);
        editor.setProfessor(me);
        Tab prefs = new Tab("My Preferences", editor);
        Tab timetable = new Tab("My Timetable", timetableScroll);
        Tab workload = new Tab("My Workload", workloadBox);
        for (Tab t : List.of(profile, subjects, prefs, timetable, workload)) t.setClosable(false);
        tabs.getTabs().addAll(profile, subjects, prefs, timetable, workload);
        tabs.getSelectionModel().selectedItemProperty().addListener((o, a, tab) -> Ui.guard(() -> {
            if (tab == subjects || tab == timetable || tab == workload) reloadTimetableData();
            if (tab == prefs) editor.reload();
        }));

        Label title = new Label(ctx.config.institutionName() + " · Timetable Manager");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label user = new Label(me.name() + " (" + me.designation().label() + ")");
        user.setStyle("-fx-text-fill: white;");
        Button logout = new Button("Log out");
        logout.setOnAction(e -> onLogout.run());
        HBox top = new HBox(14, title, spacer, user, logout);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(10, 14, 10, 14));
        top.setStyle("-fx-background-color: #1e3a8a;");
        root.setTop(top);
        root.setCenter(tabs);
        Ui.guard(this::reloadTimetableData);
    }

    private Node profileNode() {
        GridPane g = new GridPane();
        g.setHgap(16);
        g.setVgap(10);
        g.setPadding(new Insets(20));
        String[][] rows = {{"Professor ID", me.code()}, {"Name", me.name()}, {"Designation", me.designation().label()}, {"Department", me.department()},
                {"Date of joining", me.dateOfJoining().toString()}, {"Email", me.email()}, {"Maximum weekly workload", me.maxWeeklyHours() + " hours (" + me.maxWeeklyMinutes() + " minutes)"}};
        for (int i = 0; i < rows.length; i++) {
            Label k = new Label(rows[i][0]);
            k.setStyle("-fx-font-weight: bold;");
            g.add(k, 0, i);
            g.add(new Label(rows[i][1]), 1, i);
        }
        Button change = Ui.button("Change password ...", () -> {
            FormDialog f = new FormDialog("Change password");
            PasswordField oldPw = f.password("Current password");
            PasswordField newPw = f.password("New password (min 6 characters)");
            f.show(() -> {
                ctx.auth.changeProfessorPassword(me, oldPw.getText(), newPw.getText());
                Ui.info("Password", "Your password was changed. It will apply the next time you log in.");
            });
        });
        g.add(change, 0, rows.length + 1, 2, 1);
        return g;
    }

    private Node subjectsNode() {
        subjectsTable.getColumns().addAll(List.of(col("Subject", 0, 280), col("Type", 1, 80), col("Section", 2, 90), col("Batch", 3, 150),
                col("Minutes per week", 4, 130), col("Source", 5, 200)));
        subjectsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        subjectsTable.setPlaceholder(new Label("No timetable has been generated yet."));
        return subjectsTable;
    }

    private static TableColumn<String[], String> col(String title, int index, double width) {
        TableColumn<String[], String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new javafx.beans.property.ReadOnlyStringWrapper(cd.getValue()[index]));
        c.setPrefWidth(width);
        return c;
    }

    private void reloadTimetableData() {
        ProblemData data = ctx.data.loadProblemData();
        List<TimetableEntry> all = ctx.timetables.latestEntries();
        List<TimetableEntry> mine = all.stream().filter(e -> e.professorId() == me.id()).collect(Collectors.toList());

        // assigned subjects: from the latest timetable, plus manual assignments
        Map<String, String[]> rows = new TreeMap<>();
        for (TimetableEntry e : mine) {
            Subject s = data.subject(e.subjectId());
            String batch = e.batchId() == null ? "whole section" : data.batch(e.batchId()).name();
            String key = s.code() + "|" + data.section(e.sectionId()).name() + "|" + batch;
            String[] row = rows.computeIfAbsent(key, k -> new String[]{s.toString(), s.type().name(), data.section(e.sectionId()).name(), batch, "0", "Latest timetable"});
            row[4] = String.valueOf(Integer.parseInt(row[4]) + e.minutes());
        }
        for (TeachingAssignment a : data.assignments()) {
            if (a.professorId() != me.id()) continue;
            Subject s = data.subject(a.subjectId());
            String batch = a.batchId() == null ? "whole section" : data.batch(a.batchId()).name();
            String key = s.code() + "|" + data.section(a.sectionId()).name() + "|" + batch;
            String[] existing = rows.get(key);
            if (existing != null) existing[5] = "Manual assignment + timetable";
            else rows.put(key, new String[]{s.toString(), s.type().name(), data.section(a.sectionId()).name(), batch, "-", "Manual assignment"});
        }
        subjectsTable.getItems().setAll(rows.values());

        // timetable
        timetableScroll.setContent(all.isEmpty() ? new Label("No timetable has been generated yet.")
                : TimetableViews.renderOne(data, all, TimetableGrid.Scope.PROFESSOR, me.id(), ctx.config.institutionName()));

        // workload
        int used = WorkloadService.minutesOf(me.id(), all);
        ProgressBar bar = new ProgressBar(Math.min(1.0, used / (double) me.maxWeeklyMinutes()));
        bar.setPrefWidth(420);
        workloadBox.getChildren().clear();
        workloadBox.setPadding(new Insets(20));
        Label head = new Label("Weekly teaching workload");
        head.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        workloadBox.getChildren().addAll(head, new Label("Scheduled: " + used + " minutes (" + WorkloadService.hoursText(used) + ") of " + me.maxWeeklyMinutes()
                + " minutes allowed (" + me.maxWeeklyHours() + " hours)."), bar);
        int[] perDay = new int[TimeGrid.DAYS];
        for (TimetableEntry e : mine) perDay[e.day()] += e.minutes();
        for (int d = 0; d < TimeGrid.DAYS; d++) workloadBox.getChildren().add(new Label(String.format("%-10s %d minutes", TimeGrid.dayName(d), perDay[d])));
    }

    Parent root() { return root; }
}
