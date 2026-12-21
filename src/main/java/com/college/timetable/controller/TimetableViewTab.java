package com.college.timetable.controller;

import com.college.timetable.export.TimetableGrid;
import com.college.timetable.model.*;
import com.college.timetable.service.AppContext;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

/** Viewer: all sections, one section, one batch, one professor or one room. */
final class TimetableViewTab extends Tab implements Refreshable {
    private static final String ALL = "All sections", SECTION = "Section", BATCH = "Batch", PROFESSOR = "Professor", ROOM = "Room";

    private final AppContext ctx;
    private final ComboBox<String> kind = new ComboBox<>();
    private final ComboBox<Object> target = new ComboBox<>();
    private final ComboBox<TimetableRun> run = new ComboBox<>();
    private final ScrollPane scroll = new ScrollPane();
    private final Label info = new Label();
    private ProblemData data;

    TimetableViewTab(AppContext ctx) {
        super("Timetable Views");
        this.ctx = ctx;
        setClosable(false);
        kind.getItems().setAll(ALL, SECTION, BATCH, PROFESSOR, ROOM);
        kind.setValue(ALL);
        target.setPrefWidth(280);
        run.setPrefWidth(300);
        kind.valueProperty().addListener((o, a, b) -> Ui.guard(this::fillTargets));
        target.valueProperty().addListener((o, a, b) -> Ui.guard(this::show));
        run.valueProperty().addListener((o, a, b) -> Ui.guard(this::show));
        scroll.setFitToWidth(false);
        scroll.setPadding(new Insets(4));
        HBox top = new HBox(10, new Label("View:"), kind, new Label("Show:"), target, new Label("Run:"), run, Ui.button("Refresh", this::refresh));
        top.setPadding(new Insets(10));
        Label legend = new Label("Blue = theory   |   Green = laboratory (both batches together)   |   Orange = extension slot [EXT]");
        VBox head = new VBox(4, top, legend, info);
        head.setPadding(new Insets(0, 10, 6, 10));
        BorderPane pane = new BorderPane(scroll);
        pane.setTop(head);
        setContent(pane);
    }

    @Override public void refresh() {
        Ui.guard(() -> {
            data = ctx.data.loadProblemData();
            TimetableRun keep = run.getValue();
            run.getItems().setAll(ctx.timetables.runs());
            if (!run.getItems().isEmpty()) run.setValue(keep != null && run.getItems().contains(keep) ? keep : run.getItems().get(0));
            fillTargets();
        });
    }

    private void fillTargets() {
        if (data == null) return;
        target.getItems().clear();
        switch (kind.getValue()) {
            case SECTION -> target.getItems().addAll(data.sections());
            case BATCH -> target.getItems().addAll(data.batches());
            case PROFESSOR -> target.getItems().addAll(data.professors());
            case ROOM -> target.getItems().addAll(data.rooms());
            default -> { }
        }
        target.setDisable(ALL.equals(kind.getValue()));
        if (!target.getItems().isEmpty()) target.setValue(target.getItems().get(0));
        show();
    }

    private void show() {
        if (data == null) return;
        TimetableRun r = run.getValue();
        if (r == null) {
            scroll.setContent(new Label("No timetable has been generated yet. Use the Timetable Generator tab."));
            info.setText("");
            return;
        }
        List<TimetableEntry> entries = ctx.timetables.entries(r.id());
        info.setText("Showing run #" + r.id() + " generated " + r.createdAt() + (r.usedExtension() ? " - extension slots were used" : ""));
        Node node;
        String inst = ctx.config.institutionName();
        switch (kind.getValue()) {
            case SECTION -> node = target.getValue() == null ? new Label("Choose a section.") : TimetableViews.renderOne(data, entries, TimetableGrid.Scope.SECTION, ((Section) target.getValue()).id(), inst);
            case BATCH -> node = target.getValue() == null ? new Label("Choose a batch.") : TimetableViews.renderOne(data, entries, TimetableGrid.Scope.BATCH, ((Batch) target.getValue()).id(), inst);
            case PROFESSOR -> node = target.getValue() == null ? new Label("Choose a professor.") : TimetableViews.renderOne(data, entries, TimetableGrid.Scope.PROFESSOR, ((Professor) target.getValue()).id(), inst);
            case ROOM -> node = target.getValue() == null ? new Label("Choose a room.") : TimetableViews.renderOne(data, entries, TimetableGrid.Scope.ROOM, ((Room) target.getValue()).id(), inst);
            default -> node = TimetableViews.renderAllSections(data, entries, inst);
        }
        scroll.setContent(node);
    }
}
