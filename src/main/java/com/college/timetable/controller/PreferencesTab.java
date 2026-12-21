package com.college.timetable.controller;

import com.college.timetable.model.Professor;
import com.college.timetable.service.AppContext;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Administrator view: pick any professor and edit the ranked subject list. */
final class PreferencesTab extends Tab implements Refreshable {
    private final AppContext ctx;
    private final ComboBox<Professor> professor = new ComboBox<>();
    private final PreferenceEditor editor;

    PreferencesTab(AppContext ctx) {
        super("Preferences");
        this.ctx = ctx;
        setClosable(false);
        editor = new PreferenceEditor(ctx);
        professor.setPrefWidth(320);
        professor.valueProperty().addListener((o, a, b) -> Ui.guard(() -> editor.setProfessor(b)));
        HBox top = new HBox(10, new Label("Professor:"), professor);
        top.setPadding(new Insets(10));
        BorderPane pane = new BorderPane(editor);
        pane.setTop(top);
        setContent(pane);
    }

    @Override public void refresh() {
        Ui.guard(() -> {
            Professor keep = professor.getValue();
            professor.getItems().setAll(ctx.data.professors());
            if (keep != null) professor.getItems().stream().filter(p -> p.id().equals(keep.id())).findFirst().ifPresent(professor::setValue);
            if (professor.getValue() == null && !professor.getItems().isEmpty()) professor.setValue(professor.getItems().get(0));
            editor.reload();
        });
    }
}
