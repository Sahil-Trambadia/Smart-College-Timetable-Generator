package com.college.timetable.controller;

import com.college.timetable.exception.TimetableException;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.Region;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/** Small JavaFX helpers shared by all screens (dialogs, buttons, table columns, safe action wrapper). */
final class Ui {
    private Ui() { }

    static void info(String title, String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(title);
        a.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        a.showAndWait();
    }

    static void error(String message) {
        Alert a = new Alert(Alert.AlertType.ERROR, message == null ? "Unknown error" : message, ButtonType.OK);
        a.setTitle("Problem");
        a.setHeaderText("Something went wrong");
        a.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        a.showAndWait();
    }

    /** Asks before a destructive action. */
    static boolean confirm(String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        a.setTitle("Please confirm");
        a.setHeaderText("Are you sure?");
        a.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return a.showAndWait().filter(b -> b == ButtonType.YES).isPresent();
    }

    /** Runs an action; application errors become friendly dialogs instead of crashes. */
    static void guard(Runnable action) {
        try {
            action.run();
        } catch (TimetableException e) {
            error(e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            error("Unexpected error: " + e);
        }
    }

    static Button button(String text, Runnable action) {
        Button b = new Button(text);
        b.setOnAction(ev -> guard(action));
        return b;
    }

    static <T> TableColumn<T, String> column(String title, Function<T, String> value, double width) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new javafx.beans.property.ReadOnlyStringWrapper(value.apply(cd.getValue())));
        c.setPrefWidth(width);
        return c;
    }

    @SafeVarargs
    static <T> List<TableColumn<T, ?>> columns(TableColumn<T, String>... cols) {
        return new ArrayList<TableColumn<T, ?>>(Arrays.asList(cols));
    }

    static void runLater(Runnable r) { Platform.runLater(r); }
}
