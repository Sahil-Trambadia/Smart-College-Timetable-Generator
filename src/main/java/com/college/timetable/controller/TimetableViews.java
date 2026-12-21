package com.college.timetable.controller;

import com.college.timetable.export.ExportPlanner;
import com.college.timetable.export.TimetableGrid;
import com.college.timetable.model.*;
import com.college.timetable.utility.TimeGrid;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Draws weekly timetable grids with JavaFX (blue = theory, green = lab, orange = extension slot). */
final class TimetableViews {
    private static final String THEORY = "-fx-background-color: #dbeafe; -fx-border-color: #93c5fd;";
    private static final String LAB = "-fx-background-color: #bbf7d0; -fx-border-color: #4ade80;";
    private static final String EXT = "-fx-background-color: #fed7aa; -fx-border-color: #f97316; -fx-border-width: 2;";
    private static final String EMPTY = "-fx-background-color: white; -fx-border-color: #e5e7eb;";
    private static final String HEADER = "-fx-background-color: #1e3a8a; -fx-border-color: #1e3a8a;";

    private TimetableViews() { }

    /** All pages of a plan, one below the other. */
    static Node render(List<ExportPlanner.Page> pages) {
        VBox box = new VBox(24);
        box.setPadding(new Insets(12));
        if (pages.isEmpty()) box.getChildren().add(new Label("Nothing to show."));
        for (ExportPlanner.Page page : pages) {
            Label title = new Label(page.title());
            title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
            VBox section = new VBox(6, title);
            for (String d : page.details()) section.getChildren().add(new Label(d));
            section.getChildren().add(grid(page.grid(), page.scope()));
            box.getChildren().add(section);
        }
        return box;
    }

    /** One timetable for every section (used by the "All sections" view). */
    static Node renderAllSections(ProblemData data, List<TimetableEntry> entries, String institution) {
        List<ExportPlanner.Page> pages = new ArrayList<>();
        for (Section s : data.sections())
            pages.addAll(ExportPlanner.plan(data, entries, new ExportPlanner.Request(TimetableGrid.Scope.SECTION, s.id()), institution, LocalDate.now()));
        return render(pages);
    }

    static Node renderOne(ProblemData data, List<TimetableEntry> entries, TimetableGrid.Scope scope, Long id, String institution) {
        return render(ExportPlanner.plan(data, entries, new ExportPlanner.Request(scope, id), institution, LocalDate.now()));
    }

    static Node grid(TimetableGrid grid, TimetableGrid.Scope scope) {
        GridPane gp = new GridPane();
        gp.setHgap(0);
        gp.setVgap(0);
        int first = grid.firstPeriod(), end = grid.endPeriod();
        gp.add(headerCell("Day / Time"), 0, 0);
        for (int p = first; p < end; p++) gp.add(headerCell(TimeGrid.shortRange(p)), 1 + p - first, 0);
        ColumnConstraints dayCol = new ColumnConstraints(90);
        gp.getColumnConstraints().add(dayCol);
        for (int p = first; p < end; p++) {
            ColumnConstraints cc = new ColumnConstraints(118, 118, Double.MAX_VALUE);
            cc.setHgrow(Priority.SOMETIMES);
            gp.getColumnConstraints().add(cc);
        }
        for (int day = 0; day < TimeGrid.DAYS; day++) {
            Label dayLabel = new Label(TimeGrid.dayName(day));
            dayLabel.setStyle("-fx-font-weight: bold;");
            StackPane dayPane = new StackPane(dayLabel);
            dayPane.setStyle("-fx-background-color: #e5e7eb; -fx-border-color: #d1d5db;");
            dayPane.setMinHeight(74);
            gp.add(dayPane, 0, 1 + day);
            int p = first;
            while (p < end) {
                Optional<TimetableGrid.Cell> cell = grid.cellStartingAt(day, p);
                if (cell.isPresent()) {
                    TimetableGrid.Cell c = cell.get();
                    int span = Math.min(c.length(), end - p);
                    gp.add(classCell(c, scope), 1 + p - first, 1 + day, span, 1);
                    p += span;
                } else {
                    Region r = new Region();
                    r.setStyle(EMPTY);
                    r.setMinHeight(74);
                    gp.add(r, 1 + p - first, 1 + day);
                    p++;
                }
            }
        }
        ScrollPaneWrapper.fixWidth(gp);
        return gp;
    }

    private static Node headerCell(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
        StackPane sp = new StackPane(l);
        sp.setStyle(HEADER);
        sp.setMinHeight(28);
        sp.setMaxWidth(Double.MAX_VALUE);
        return sp;
    }

    private static Node classCell(TimetableGrid.Cell cell, TimetableGrid.Scope scope) {
        VBox box = new VBox(2);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(3));
        boolean firstItem = true;
        for (TimetableGrid.Item item : cell.items()) {
            if (!firstItem) {
                Region sep = new Region();
                sep.setMinHeight(1);
                sep.setStyle("-fx-background-color: #9ca3af;");
                box.getChildren().add(sep);
            }
            firstItem = false;
            List<String> lines = item.lines(scope);
            for (int i = 0; i < lines.size(); i++) {
                Label l = new Label(lines.get(i));
                l.setWrapText(true);
                l.setStyle(i == 0 ? "-fx-font-weight: bold; -fx-font-size: 11px;" : "-fx-font-size: 10px;");
                box.getChildren().add(l);
            }
        }
        box.setStyle(cell.isExtension() ? EXT : cell.isLab() ? LAB : THEORY);
        box.setMinHeight(74);
        return box;
    }

    /** Tiny helper so wide grids scroll instead of being squeezed. */
    private static final class ScrollPaneWrapper {
        static void fixWidth(GridPane gp) { gp.setMinWidth(Region.USE_PREF_SIZE); }
    }
}
