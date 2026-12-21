package com.college.timetable.controller;

import com.college.timetable.model.Preference;
import com.college.timetable.model.Professor;
import com.college.timetable.model.Subject;
import com.college.timetable.service.AppContext;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.*;
import java.util.stream.Collectors;

/** Two lists: all subjects on the left, the professor's RANKED subjects on the right (top = most preferred). */
final class PreferenceEditor extends BorderPane {
    private final AppContext ctx;
    private final ListView<Subject> available = new ListView<>();
    private final ListView<Subject> ranked = new ListView<>();
    private final Label title = new Label("Choose a professor");
    private Professor professor;

    PreferenceEditor(AppContext ctx) {
        this.ctx = ctx;
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        available.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Subject s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty || s == null ? null : s.code() + " - " + s.name() + "  (Sem " + s.semester() + ", " + s.type() + ")");
            }
        });
        ranked.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Subject s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty || s == null ? null : (getIndex() + 1) + ".  " + s.code() + " - " + s.name());
            }
        });
        Button add = Ui.button("Add >", this::add);
        Button remove = Ui.button("< Remove", this::remove);
        Button up = Ui.button("Move up", () -> move(-1));
        Button down = Ui.button("Move down", () -> move(1));
        Button save = Ui.button("Save preferences", this::save);
        VBox middle = new VBox(8, add, remove, up, down);
        middle.setAlignment(Pos.CENTER);
        middle.setPadding(new Insets(0, 10, 0, 10));
        VBox left = new VBox(4, new Label("Available subjects"), available);
        VBox right = new VBox(4, new Label("My ranking (1 = most preferred)"), ranked);
        VBox.setVgrow(available, Priority.ALWAYS);
        VBox.setVgrow(ranked, Priority.ALWAYS);
        HBox lists = new HBox(left, middle, right);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        Label hint = new Label("The scheduler prefers higher-ranked subjects but never lets a preference override a hard rule "
                + "(workload limit, clashes, rooms). Only subjects you rank can be allocated to you automatically.");
        hint.setWrapText(true);
        VBox top = new VBox(6, title, hint);
        top.setPadding(new Insets(10));
        HBox bottom = new HBox(10, save);
        bottom.setPadding(new Insets(10));
        setTop(top);
        setCenter(lists);
        setBottom(bottom);
        setPadding(new Insets(6));
    }

    void setProfessor(Professor p) {
        this.professor = p;
        reload();
    }

    void reload() {
        if (professor == null) {
            available.getItems().clear();
            ranked.getItems().clear();
            title.setText("Choose a professor");
            return;
        }
        title.setText("Subject preferences of " + professor.name());
        List<Subject> all = ctx.data.subjects();
        Map<Long, Subject> byId = all.stream().collect(Collectors.toMap(Subject::id, s -> s));
        List<Subject> rankedList = new ArrayList<>();
        for (Preference p : ctx.data.preferencesOf(professor.id())) if (byId.containsKey(p.subjectId())) rankedList.add(byId.get(p.subjectId()));
        Set<Long> rankedIds = rankedList.stream().map(Subject::id).collect(Collectors.toSet());
        ObservableList<Subject> rest = FXCollections.observableArrayList();
        for (Subject s : all) if (!rankedIds.contains(s.id())) rest.add(s);
        ranked.setItems(FXCollections.observableArrayList(rankedList));
        available.setItems(rest);
    }

    private void add() {
        Subject s = available.getSelectionModel().getSelectedItem();
        if (s == null) return;
        available.getItems().remove(s);
        ranked.getItems().add(s);
    }

    private void remove() {
        Subject s = ranked.getSelectionModel().getSelectedItem();
        if (s == null) return;
        ranked.getItems().remove(s);
        available.getItems().add(s);
        available.getItems().sort(Comparator.comparingInt(Subject::semester).thenComparing(Subject::code));
    }

    private void move(int delta) {
        int i = ranked.getSelectionModel().getSelectedIndex();
        int j = i + delta;
        if (i < 0 || j < 0 || j >= ranked.getItems().size()) return;
        Subject s = ranked.getItems().remove(i);
        ranked.getItems().add(j, s);
        ranked.getSelectionModel().select(j);
    }

    private void save() {
        if (professor == null) { Ui.info("Preferences", "Choose a professor first."); return; }
        ctx.data.savePreferences(professor.id(), ranked.getItems().stream().map(Subject::id).collect(Collectors.toList()));
        Ui.info("Saved", "Preferences saved (" + ranked.getItems().size() + " ranked subject(s)).");
    }
}
