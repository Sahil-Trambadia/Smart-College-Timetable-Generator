package com.college.timetable.controller;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;
import java.util.List;

/** A simple modal form: add fields, then call {@link #show(Runnable)}; the dialog stays open while validation fails. */
final class FormDialog {
    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final GridPane grid = new GridPane();
    private int row;

    FormDialog(String title) {
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
    }

    private void add(String label, javafx.scene.Node node) {
        grid.add(new Label(label), 0, row);
        grid.add(node, 1, row++);
    }

    TextField text(String label, String value) {
        TextField t = new TextField(value == null ? "" : value);
        t.setPrefColumnCount(24);
        add(label, t);
        return t;
    }

    PasswordField password(String label) {
        PasswordField p = new PasswordField();
        p.setPrefColumnCount(24);
        add(label, p);
        return p;
    }

    DatePicker date(String label, LocalDate value) {
        DatePicker d = new DatePicker(value);
        add(label, d);
        return d;
    }

    <T> ComboBox<T> combo(String label, List<T> items, T selected) {
        ComboBox<T> c = new ComboBox<>();
        c.getItems().setAll(items);
        c.setValue(selected);
        c.setPrefWidth(300);
        add(label, c);
        return c;
    }

    void note(String text) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.setMaxWidth(420);
        grid.add(l, 0, row++, 2, 1);
    }

    /** @param onOk validates and saves; throw a TimetableException to keep the dialog open with a message. */
    boolean show(Runnable onOk) {
        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.addEventFilter(ActionEvent.ACTION, ev -> {
            try {
                onOk.run();
            } catch (RuntimeException ex) {
                Ui.error(ex.getMessage());
                ev.consume();
            }
        });
        return dialog.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }
}
