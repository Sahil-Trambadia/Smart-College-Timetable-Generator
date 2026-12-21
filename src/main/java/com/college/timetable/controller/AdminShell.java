package com.college.timetable.controller;

import com.college.timetable.service.AppContext;
import com.college.timetable.service.Session;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Main window of the administrator: ten management tabs, a timetable viewer and a status bar. */
final class AdminShell {
    private final BorderPane root = new BorderPane();

    AdminShell(AppContext ctx, Session session, Runnable onLogout) {
        TabPane tabs = new TabPane();
        GeneratorTab generator = new GeneratorTab(ctx);
        tabs.getTabs().addAll(new DashboardTab(ctx), new ProfessorsTab(ctx), new SubjectsTab(ctx), new RoomsTab(ctx), new SemestersSectionsTab(ctx),
                new BatchesTab(ctx), new PreferencesTab(ctx), new AssignmentsTab(ctx), generator, new TimetableViewTab(ctx), new ReportsTab(ctx));
        tabs.getSelectionModel().selectedItemProperty().addListener((o, a, tab) -> { if (tab instanceof Refreshable r) r.refresh(); });

        Label title = new Label(ctx.config.institutionName() + " · Timetable Manager");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label user = new Label("Administrator: " + session.displayName());
        user.setStyle("-fx-text-fill: white;");
        Button logout = new Button("Log out");
        logout.setOnAction(e -> onLogout.run());
        HBox top = new HBox(14, title, spacer, user, logout);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(10, 14, 10, 14));
        top.setStyle("-fx-background-color: #1e3a8a;");

        Label db = new Label("Database: checking ...");
        Label gen = new Label();
        gen.textProperty().bind(generator.statusProperty());
        Button recheck = new Button("Re-check connection");
        recheck.setOnAction(e -> updateDbLabel(ctx, db));
        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);
        HBox status = new HBox(18, db, recheck, sp2, gen);
        status.setPadding(new Insets(6, 12, 6, 12));
        status.setAlignment(Pos.CENTER_LEFT);
        status.setStyle("-fx-background-color: #f3f4f6; -fx-border-color: #d1d5db; -fx-border-width: 1 0 0 0;");

        root.setTop(top);
        root.setCenter(tabs);
        root.setBottom(status);
        updateDbLabel(ctx, db);
        ((Refreshable) tabs.getTabs().get(0)).refresh();
        generator.refresh();
    }

    private static void updateDbLabel(AppContext ctx, Label label) {
        String problem = ctx.connections.test();
        label.setText(problem == null ? "Database: connected (" + ctx.config.databaseName() + " / " + ctx.config.schema() + ")" : "Database: NOT connected");
        label.setStyle(problem == null ? "-fx-text-fill: #166534;" : "-fx-text-fill: #b91c1c;");
        if (problem != null) label.setTooltip(new Tooltip(problem));
    }

    Parent root() { return root; }
}
