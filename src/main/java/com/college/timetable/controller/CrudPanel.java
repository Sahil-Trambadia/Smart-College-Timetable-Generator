package com.college.timetable.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A reusable "table + search + Add / Edit / Delete" screen. Deleting always asks for confirmation and removes ONE
 * selected record; there is deliberately no "delete everything" button anywhere in the application.
 */
final class CrudPanel<T> extends BorderPane {
    private final TableView<T> table = new TableView<>();
    private final Supplier<List<T>> loader;
    private final Function<T, String> searchText;
    private final Function<T, String> describe;
    private final Runnable onAdd;
    private final Consumer<T> onEdit;
    private final Consumer<T> onDelete;
    private FilteredList<T> filtered;
    private final TextField search = new TextField();
    private final Label count = new Label();

    CrudPanel(String title, List<TableColumn<T, ?>> columns, Supplier<List<T>> loader, Function<T, String> searchText,
              Function<T, String> describe, Runnable onAdd, Consumer<T> onEdit, Consumer<T> onDelete) {
        this.loader = loader;
        this.searchText = searchText;
        this.describe = describe;
        this.onAdd = onAdd;
        this.onEdit = onEdit;
        this.onDelete = onDelete;
        table.getColumns().addAll(columns);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No records yet."));
        search.setPromptText("Search ...");
        search.setPrefWidth(260);
        search.textProperty().addListener((o, a, b) -> applyFilter());

        Label heading = new Label(title);
        heading.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(10, heading, spacer, search);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(10));

        Button add = Ui.button("Add", onAdd);
        Button edit = Ui.button("Edit", () -> selected().ifPresent(onEdit));
        Button delete = Ui.button("Delete", this::deleteSelected);
        Button refresh = Ui.button("Refresh", this::refresh);
        edit.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        delete.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        table.setOnMouseClicked(ev -> { if (ev.getClickCount() == 2) selected().ifPresent(item -> Ui.guard(() -> onEdit.accept(item))); });
        HBox bottom = new HBox(10, add, edit, delete, refresh, count);
        bottom.setAlignment(Pos.CENTER_LEFT);
        bottom.setPadding(new Insets(10));

        setTop(top);
        setCenter(table);
        setBottom(bottom);
    }

    private java.util.Optional<T> selected() { return java.util.Optional.ofNullable(table.getSelectionModel().getSelectedItem()); }

    private void deleteSelected() {
        selected().ifPresent(item -> {
            if (Ui.confirm("Delete " + describe.apply(item) + "?\nThis cannot be undone.")) {
                onDelete.accept(item);
                refresh();
            }
        });
    }

    private void applyFilter() {
        if (filtered == null) return;
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
        filtered.setPredicate(item -> q.isEmpty() || searchText.apply(item).toLowerCase().contains(q));
        count.setText(filtered.size() + " record(s)");
    }

    void refresh() {
        Ui.guard(() -> {
            ObservableList<T> items = FXCollections.observableArrayList(loader.get());
            filtered = new FilteredList<>(items, x -> true);
            SortedList<T> sorted = new SortedList<>(filtered);
            sorted.comparatorProperty().bind(table.comparatorProperty());
            table.setItems(sorted);
            applyFilter();
        });
    }
}
