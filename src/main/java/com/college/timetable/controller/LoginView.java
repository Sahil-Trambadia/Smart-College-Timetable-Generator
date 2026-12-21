package com.college.timetable.controller;

import com.college.timetable.service.AppContext;
import com.college.timetable.service.Session;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.function.Consumer;

/** Login screen for administrators (user name) and professors (e-mail). */
public final class LoginView {
    private final StackPane root = new StackPane();

    public LoginView(AppContext ctx, Consumer<Session> onLogin) {
        Label title = new Label("Smart College Timetable Generator");
        title.getStyleClass().add("login-title");
        Label sub = new Label("Sign in to " + ctx.config.institutionName());
        sub.getStyleClass().add("login-subtitle");
        TextField user = new TextField();
        user.setPromptText("User name or e-mail");
        user.setMaxWidth(Double.MAX_VALUE);
        PasswordField password = new PasswordField();
        password.setPromptText("Password");
        password.setMaxWidth(Double.MAX_VALUE);
        Label message = new Label();
        message.getStyleClass().add("form-error");
        message.setWrapText(true);
        message.setMaxWidth(420);
        Button login = new Button("Log in");
        login.getStyleClass().add("primary-button");
        login.setDefaultButton(true);
        login.setMaxWidth(Double.MAX_VALUE);
        Runnable attempt = () -> {
            try {
                Session s = ctx.auth.login(user.getText(), password.getText());
                password.clear();
                onLogin.accept(s);
            } catch (RuntimeException ex) {
                message.setText(ex.getMessage());
            }
        };
        login.setOnAction(e -> attempt.run());
        Label db = new Label();
        String problem = ctx.connections.test();
        db.setText(problem == null ? "Connected to " + ctx.config.databaseName() + " · " + ctx.config.schema() : "Database not connected: " + problem);
        db.getStyleClass().add(problem == null ? "connection-ok" : "connection-error");
        db.setWrapText(true);
        db.setMaxWidth(420);
        VBox card = new VBox(16, title, sub, user, password, login, message, db);
        card.getStyleClass().add("login-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(500);
        card.setPadding(new Insets(36));
        root.getStyleClass().add("login-screen");
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(24));
        root.getChildren().add(card);
    }

    public Parent root() { return root; }
}
