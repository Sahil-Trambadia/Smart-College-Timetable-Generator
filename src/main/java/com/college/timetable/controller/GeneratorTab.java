package com.college.timetable.controller;

import com.college.timetable.model.TimetableRun;
import com.college.timetable.scheduler.SchedulerConfig;
import com.college.timetable.scheduler.SchedulingResult;
import com.college.timetable.service.AppContext;
import com.college.timetable.service.TimetableService;
import com.college.timetable.utility.Validators;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.concurrent.atomic.AtomicBoolean;

/** Runs the constraint solver on a background thread so the window stays responsive. */
final class GeneratorTab extends Tab implements Refreshable {
    private final AppContext ctx;
    private final StringProperty status = new SimpleStringProperty("Timetable: not generated yet");
    private final TextArea report = new TextArea();
    private final CheckBox strict = new CheckBox("Only professors who ranked a subject (or were assigned) may teach it");
    private final CheckBox extension = new CheckBox("Allow extension slots as a last resort");
    private final TextField maxSeconds = new TextField("60");
    private final TextField optimizeSeconds = new TextField("5");
    private final Button generate = new Button("Generate timetable");
    private final Button cancel = new Button("Cancel");
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Label state = new Label("Ready.");
    private final ComboBox<TimetableRun> runs = new ComboBox<>();
    private AtomicBoolean cancelFlag;

    GeneratorTab(AppContext ctx) {
        super("Timetable Generator");
        this.ctx = ctx;
        setClosable(false);
        strict.setSelected(true);
        extension.setSelected(true);
        maxSeconds.setPrefColumnCount(5);
        optimizeSeconds.setPrefColumnCount(5);
        progress.setVisible(false);
        progress.setPrefSize(26, 26);
        cancel.setDisable(true);
        report.setEditable(false);
        report.setStyle("-fx-font-family: 'Consolas', 'Monospaced'; -fx-font-size: 12px;");
        report.setPromptText("The generation report or the diagnostic explanation appears here.");
        generate.setOnAction(e -> Ui.guard(this::start));
        cancel.setOnAction(e -> { if (cancelFlag != null) cancelFlag.set(true); });
        Button deleteRun = Ui.button("Delete selected run", this::deleteRun);

        HBox limits = new HBox(8, new Label("Time limit (seconds):"), maxSeconds, new Label("Improvement time (seconds):"), optimizeSeconds);
        HBox buttons = new HBox(12, generate, cancel, progress, state);
        HBox history = new HBox(8, new Label("Stored runs:"), runs, deleteRun);
        runs.setPrefWidth(380);
        Label info = new Label("The solver uses backtracking with forward checking and most-constrained-first ordering, schedules both batches' labs as "
                + "one paired block, and never exceeds a professor's workload. If no timetable exists you get a diagnostic report, not a generic error.");
        info.setWrapText(true);
        VBox top = new VBox(10, info, strict, extension, limits, buttons, history);
        top.setPadding(new Insets(12));
        BorderPane pane = new BorderPane(report);
        pane.setTop(top);
        BorderPane.setMargin(report, new Insets(0, 12, 12, 12));
        setContent(pane);
    }

    StringProperty statusProperty() { return status; }

    private void start() {
        SchedulerConfig cfg = new SchedulerConfig()
                .maxSeconds(Validators.intInRange(Validators.parseInt(maxSeconds.getText(), "Time limit"), 1, 3600, "Time limit"))
                .optimizeSeconds(Validators.intInRange(Validators.parseInt(optimizeSeconds.getText(), "Improvement time"), 0, 600, "Improvement time"))
                .strictEligibility(strict.isSelected()).allowExtension(extension.isSelected());
        cancelFlag = new AtomicBoolean(false);
        AtomicBoolean flag = cancelFlag;
        Task<TimetableService.Generation> task = new Task<>() {
            @Override protected TimetableService.Generation call() { return ctx.timetables.generate(cfg, flag); }
        };
        generate.setDisable(true);
        cancel.setDisable(false);
        progress.setVisible(true);
        state.setText("Generating ...");
        status.set("Timetable: generating ...");
        report.setText("Working ... the window stays usable; press Cancel to stop.");
        task.setOnSucceeded(e -> {
            finish();
            TimetableService.Generation g = task.getValue();
            SchedulingResult r = g.result();
            report.setText(r.reportText());
            if (r.isSolved()) {
                status.set("Timetable: generated (run #" + g.runId() + ", " + r.entries().size() + " entries" + (r.usedExtension() ? ", extension slots used" : "") + ")");
                state.setText("Done - saved as run #" + g.runId());
            } else {
                status.set("Timetable: " + r.status().name().toLowerCase().replace('_', ' '));
                state.setText("No timetable - see the report.");
            }
            refresh();
        });
        task.setOnFailed(e -> {
            finish();
            Throwable ex = task.getException();
            state.setText("Failed.");
            status.set("Timetable: generation failed");
            report.setText("Generation failed:\n" + (ex == null ? "unknown error" : ex.getMessage()));
            if (ex != null) ex.printStackTrace();
        });
        Thread t = new Thread(task, "timetable-generator");
        t.setDaemon(true);
        t.start();
    }

    private void finish() {
        generate.setDisable(false);
        cancel.setDisable(true);
        progress.setVisible(false);
    }

    private void deleteRun() {
        TimetableRun r = runs.getValue();
        if (r == null) { Ui.info("Stored runs", "Choose a run first."); return; }
        if (Ui.confirm("Delete " + r + " and all its entries?")) {
            ctx.timetables.deleteRun(r.id());
            refresh();
        }
    }

    @Override public void refresh() {
        Ui.guard(() -> {
            runs.getItems().setAll(ctx.timetables.runs());
            if (!runs.getItems().isEmpty()) runs.setValue(runs.getItems().get(0));
            ctx.timetables.latestRun().ifPresentOrElse(
                    r -> { if (status.get().contains("not generated")) status.set("Timetable: latest run #" + r.id()); },
                    () -> status.set("Timetable: not generated yet"));
        });
    }
}
