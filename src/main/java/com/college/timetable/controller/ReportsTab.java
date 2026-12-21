package com.college.timetable.controller;

import com.college.timetable.export.*;
import com.college.timetable.model.*;
import com.college.timetable.service.AppContext;
import com.college.timetable.service.WorkloadService;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Workload report plus PDF / Excel export of section, batch, professor, room and complete timetables. */
final class ReportsTab extends Tab implements Refreshable {
    private static final String SECTION = "Section", BATCH = "Batch", PROFESSOR = "Professor", ROOM = "Room", ALL = "Complete institution timetable";

    private final AppContext ctx;
    private final ComboBox<String> scope = new ComboBox<>();
    private final ComboBox<Object> target = new ComboBox<>();
    private final ComboBox<TimetableRun> run = new ComboBox<>();
    private final TableView<Professor> workload = new TableView<>();
    private final Label message = new Label();
    private ProblemData data;
    private Map<Long, Integer> minutes = Map.of();

    ReportsTab(AppContext ctx) {
        super("Reports & Exports");
        this.ctx = ctx;
        setClosable(false);
        scope.getItems().setAll(SECTION, BATCH, PROFESSOR, ROOM, ALL);
        scope.setValue(SECTION);
        target.setPrefWidth(260);
        run.setPrefWidth(300);
        scope.valueProperty().addListener((o, a, b) -> Ui.guard(this::fillTargets));
        run.valueProperty().addListener((o, a, b) -> Ui.guard(this::loadWorkload));
        workload.getColumns().addAll(Ui.columns(
                Ui.<Professor>column("Professor", Professor::name, 220),
                Ui.<Professor>column("Designation", p -> p.designation().label(), 150),
                Ui.<Professor>column("Scheduled minutes", p -> String.valueOf(minutes.getOrDefault(p.id(), 0)), 130),
                Ui.<Professor>column("Scheduled", p -> WorkloadService.hoursText(minutes.getOrDefault(p.id(), 0)), 100),
                Ui.<Professor>column("Limit (minutes)", p -> String.valueOf(p.maxWeeklyMinutes()), 110),
                Ui.<Professor>column("Free (minutes)", p -> String.valueOf(p.maxWeeklyMinutes() - minutes.getOrDefault(p.id(), 0)), 110)));
        workload.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        Button pdf = Ui.button("Export PDF ...", () -> export(true));
        Button excel = Ui.button("Export Excel ...", () -> export(false));
        HBox row1 = new HBox(10, new Label("Timetable run:"), run);
        HBox row2 = new HBox(10, new Label("Export:"), scope, target, pdf, excel);
        Label wl = new Label("Professor workload (actual scheduled minutes; a 100-minute lab counts 100)");
        wl.setStyle("-fx-font-weight: bold;");
        VBox box = new VBox(10, row1, row2, message, wl, workload);
        box.setPadding(new Insets(14));
        VBox.setVgrow(workload, Priority.ALWAYS);
        setContent(box);
    }

    @Override public void refresh() {
        Ui.guard(() -> {
            data = ctx.data.loadProblemData();
            run.getItems().setAll(ctx.timetables.runs());
            if (!run.getItems().isEmpty()) run.setValue(run.getItems().get(0));
            workload.getItems().setAll(data.professors());
            fillTargets();
            loadWorkload();
        });
    }

    private void loadWorkload() {
        TimetableRun r = run.getValue();
        minutes = r == null ? Map.of() : WorkloadService.minutesByProfessor(ctx.timetables.entries(r.id()));
        workload.refresh();
    }

    private void fillTargets() {
        if (data == null) return;
        target.getItems().clear();
        switch (scope.getValue()) {
            case SECTION -> target.getItems().addAll(data.sections());
            case BATCH -> target.getItems().addAll(data.batches());
            case PROFESSOR -> target.getItems().addAll(data.professors());
            case ROOM -> target.getItems().addAll(data.rooms());
            default -> { }
        }
        target.setDisable(ALL.equals(scope.getValue()));
        if (!target.getItems().isEmpty()) target.setValue(target.getItems().get(0));
    }

    private void export(boolean pdf) {
        TimetableRun r = run.getValue();
        if (r == null) { Ui.info("Export", "There is no generated timetable yet."); return; }
        TimetableGrid.Scope sc;
        Long id = null;
        switch (scope.getValue()) {
            case SECTION -> { sc = TimetableGrid.Scope.SECTION; id = target.getValue() == null ? null : ((Section) target.getValue()).id(); }
            case BATCH -> { sc = TimetableGrid.Scope.BATCH; id = target.getValue() == null ? null : ((Batch) target.getValue()).id(); }
            case PROFESSOR -> { sc = TimetableGrid.Scope.PROFESSOR; id = target.getValue() == null ? null : ((Professor) target.getValue()).id(); }
            case ROOM -> { sc = TimetableGrid.Scope.ROOM; id = target.getValue() == null ? null : ((Room) target.getValue()).id(); }
            default -> sc = TimetableGrid.Scope.ALL;
        }
        List<TimetableEntry> entries = ctx.timetables.entries(r.id());
        List<ExportPlanner.Page> pages = ExportPlanner.plan(data, entries, new ExportPlanner.Request(sc, id), ctx.config.institutionName(), LocalDate.now());
        FileChooser fc = new FileChooser();
        fc.setTitle(pdf ? "Save PDF" : "Save Excel workbook");
        String base = sc == TimetableGrid.Scope.ALL ? "institution-timetable" : (scope.getValue() + "-" + target.getValue()).replaceAll("[^A-Za-z0-9._-]", "_").toLowerCase();
        fc.setInitialFileName(base + (pdf ? ".pdf" : ".xlsx"));
        fc.getExtensionFilters().add(pdf ? new FileChooser.ExtensionFilter("PDF files", "*.pdf") : new FileChooser.ExtensionFilter("Excel workbook", "*.xlsx"));
        File file = fc.showSaveDialog(getTabPane().getScene().getWindow());
        if (file == null) return;
        Path path = file.toPath();
        if (pdf) new PdfExporter().export(path, pages); else new ExcelExporter().export(path, pages);
        message.setText("Saved " + path.toAbsolutePath());
        Ui.info("Export finished", "Saved:\n" + path.toAbsolutePath());
    }
}
