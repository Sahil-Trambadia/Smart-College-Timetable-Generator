package com.college.timetable.controller;

import com.college.timetable.model.Room;
import com.college.timetable.model.RoomType;
import com.college.timetable.service.AppContext;
import com.college.timetable.utility.Validators;
import javafx.scene.control.*;

import java.util.List;

final class RoomsTab extends Tab implements Refreshable {
    private final AppContext ctx;
    private final CrudPanel<Room> panel;

    RoomsTab(AppContext ctx) {
        super("Rooms");
        this.ctx = ctx;
        setClosable(false);
        panel = new CrudPanel<>("Classrooms and laboratories", Ui.columns(
                Ui.<Room>column("Name", Room::name, 160),
                Ui.<Room>column("Type", r -> r.type().toString(), 140),
                Ui.<Room>column("Capacity", r -> String.valueOf(r.capacity()), 100)),
                ctx.data::rooms, r -> r.name() + " " + r.type(), r -> "room " + r.name(),
                () -> form(null), this::form, r -> ctx.data.deleteRoom(r.id()));
        setContent(panel);
    }

    private void form(Room existing) {
        boolean add = existing == null;
        FormDialog f = new FormDialog(add ? "Add room" : "Edit room");
        TextField name = f.text("Room name", add ? "" : existing.name());
        ComboBox<RoomType> type = f.combo("Type", List.of(RoomType.values()), add ? RoomType.CLASSROOM : existing.type());
        TextField cap = f.text("Capacity", add ? "60" : String.valueOf(existing.capacity()));
        if (f.show(() -> {
            Room r = new Room(add ? null : existing.id(), name.getText().trim(), type.getValue(), Validators.parseInt(cap.getText(), "Capacity"));
            if (add) ctx.data.addRoom(r); else ctx.data.updateRoom(r);
        })) panel.refresh();
    }

    @Override public void refresh() { panel.refresh(); }
}
