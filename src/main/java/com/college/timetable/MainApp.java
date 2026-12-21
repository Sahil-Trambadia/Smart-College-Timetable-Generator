package com.college.timetable;

import com.college.timetable.controller.AppScreens;
import com.college.timetable.database.DatabaseConfig;
import com.college.timetable.service.AppContext;
import javafx.application.Application;
import javafx.stage.Stage;

/** JavaFX application entry point; all screen logic lives in the controller package. */
public class MainApp extends Application {
    @Override
    public void start(Stage stage) {
        AppContext ctx;
        try {
            ctx = new AppContext(DatabaseConfig.load());
        } catch (RuntimeException e) {
            AppScreens.fatal(stage, "Cannot read the configuration: " + e.getMessage());
            return;
        }
        new AppScreens(stage, ctx).begin();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
