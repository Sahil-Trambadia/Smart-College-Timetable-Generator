package com.college.timetable.controller;

import com.college.timetable.model.Batch;
import com.college.timetable.model.Section;
import com.college.timetable.service.AppContext;
import javafx.scene.control.*;

import java.util.HashMap;
import java.util.Map;

/** Batches are created with their section (set "Number of batches" there); here they can be renamed. */
final class BatchesTab extends Tab implements Refreshable {
    private final AppContext ctx;
    private final CrudPanel<Batch> panel;
    private final Map<Long, String> sectionNames = new HashMap<>();

    BatchesTab(AppContext ctx) {
        super("Batches");
        this.ctx = ctx;
        setClosable(false);
        panel = new CrudPanel<>("Batches", Ui.columns(
                Ui.<Batch>column("Section", b -> sectionNames.getOrDefault(b.sectionId(), "?"), 120),
                Ui.<Batch>column("Batch no.", b -> String.valueOf(b.number()), 90),
                Ui.<Batch>column("Name", Batch::name, 260)),
                this::load, b -> sectionNames.getOrDefault(b.sectionId(), "") + " " + b.name(), b -> "batch " + b.name(),
                () -> Ui.info("Adding batches", "Batches belong to a section. Open 'Semesters & Sections', edit the section and change 'Number of batches'."),
                this::rename,
                b -> Ui.info("Deleting batches", "To remove a batch, edit its section and reduce 'Number of batches'."));
        setContent(panel);
    }

    private java.util.List<Batch> load() {
        sectionNames.clear();
        for (Section s : ctx.data.sections()) sectionNames.put(s.id(), s.name());
        return ctx.data.batches();
    }

    private void rename(Batch b) {
        FormDialog f = new FormDialog("Rename batch");
        TextField name = f.text("Batch name", b.name());
        if (f.show(() -> ctx.data.renameBatch(b.id(), name.getText()))) panel.refresh();
    }

    @Override public void refresh() { panel.refresh(); }
}
