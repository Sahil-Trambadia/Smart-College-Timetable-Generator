package com.college.timetable.controller;

import com.college.timetable.service.AppContext;
import com.college.timetable.service.Session;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.nio.file.Path;

/** Start-up sequence: connect -> create schema if needed -> create first administrator -> login -> main window. */
public final class AppScreens {
    private final Stage stage;
    private final AppContext ctx;

    public AppScreens(Stage stage, AppContext ctx) {
        this.stage = stage;
        this.ctx = ctx;
        stage.setTitle("Smart College Timetable Generator");
        stage.setWidth(1320);
        stage.setHeight(820);
    }

    public static void fatal(Stage stage, String message) {
        Label l = new Label(message);
        l.setWrapText(true);
        Button exit = new Button("Exit");
        exit.setOnAction(e -> Platform.exit());
        VBox box = new VBox(16, new Label("Smart College Timetable Generator"), l, exit);
        box.setPadding(new Insets(30));
        Scene scene = new Scene(box, 700, 300);
        applyTheme(scene);
        stage.setScene(scene);
        stage.show();
    }

    public void begin() {
        show(message("Connecting to PostgreSQL and preparing the schema smart_timetable_app ..."));
        stage.show();
        Task<String> task = new Task<>() {
            @Override protected String call() {
                try {
                    String problem = ctx.connections.test();
                    if (problem != null) return problem;
                    ctx.schema.initialize();             // creates the schema/tables if missing, never touches public
                    return null;
                } catch (RuntimeException e) {
                    return e.getMessage();
                }
            }
        };
        task.setOnSucceeded(e -> {
            String problem = task.getValue();
            if (problem != null) showConnectionProblem(problem); else afterConnect();
        });
        task.setOnFailed(e -> showConnectionProblem(String.valueOf(task.getException())));
        Thread t = new Thread(task, "db-connect");
        t.setDaemon(true);
        t.start();
    }

    private void afterConnect() {
        Ui.guard(() -> {
            if (ctx.isEmptyDatabase() && !firstRun()) {
                Platform.exit();
                return;
            }
            showLogin();
        });
    }

    private boolean firstRun() {
        FormDialog f = new FormDialog("Create your administrator account");
        f.note("This database has no administrator yet. Create your account to continue.");
        TextField user = f.text("User name", "admin");
        TextField name = f.text("Full name", "Administrator");
        PasswordField pw = f.password("Password (min 6 characters)");
        return f.show(() -> ctx.auth.createAdministrator(user.getText(), name.getText(), pw.getText()));
    }

    private void showConnectionProblem(String problem) {
        TextArea details = new TextArea(problem);
        details.setEditable(false);
        details.setWrapText(true);
        details.setPrefRowCount(5);
        Label help = new Label("Check that PostgreSQL is running and that config\\db.properties contains your password:\n"
                + "   config file looked for: " + Path.of("config", "db.properties").toAbsolutePath() + "\n"
                + "   database URL: " + ctx.config.url() + "   user: " + ctx.config.user()
                + (ctx.config.hasPassword() ? "" : "\n   NOTE: no password is configured (copy config\\db.properties.example to config\\db.properties)."));
        help.setWrapText(true);
        Button retry = new Button("Try again");
        retry.setOnAction(e -> begin());
        Button exit = new Button("Exit");
        exit.setOnAction(e -> Platform.exit());
        Label title = new Label("Cannot start: database problem");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #b91c1c;");
        VBox box = new VBox(14, title, details, help, new javafx.scene.layout.HBox(10, retry, exit));
        box.setPadding(new Insets(30));
        show(box);
    }

    private void showLogin() {
        LoginView login = new LoginView(ctx, this::openMain);
        show(login.root());
    }

    private void openMain(Session session) {
        Runnable logout = this::showLogin;
        if (session.admin()) show(new AdminShell(ctx, session, logout).root());
        else show(new ProfessorShell(ctx, session, logout).root());
    }

    private static Parent message(String text) {
        VBox box = new VBox(new Label(text));
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(40));
        return box;
    }

    private void show(Parent root) {
        double w = stage.getWidth(), h = stage.getHeight();
        Scene scene = new Scene(root, w > 0 ? w : 1320, h > 0 ? h : 820);
        applyTheme(scene);
        stage.setScene(scene);
    }

    private static void applyTheme(Scene scene) {
        var stylesheet = AppScreens.class.getResource("/styles/app.css");
        if (stylesheet != null) scene.getStylesheets().add(stylesheet.toExternalForm());
    }
}
