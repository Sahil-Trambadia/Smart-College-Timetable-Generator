package com.college.timetable.export;

import com.college.timetable.exception.ValidationException;
import com.college.timetable.model.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** Turns an export request into printable pages (title, header lines and a grid) shared by Excel and PDF. */
public final class ExportPlanner {
    public record Request(TimetableGrid.Scope scope, Long targetId) { }

    public record Page(String sheetName, String institution, String title, List<String> details, TimetableGrid grid, TimetableGrid.Scope scope) { }

    private ExportPlanner() { }

    public static List<Page> plan(ProblemData data, List<TimetableEntry> entries, Request req, String institution, LocalDate generated) {
        List<Page> pages = new ArrayList<>();
        switch (req.scope()) {
            case SECTION -> pages.add(sectionPage(data, entries, require(data.section(need(req)), "section"), institution, generated));
            case BATCH -> pages.add(batchPage(data, entries, require(data.batch(need(req)), "batch"), institution, generated));
            case PROFESSOR -> pages.add(professorPage(data, entries, require(data.professor(need(req)), "professor"), institution, generated));
            case ROOM -> pages.add(roomPage(data, entries, require(data.room(need(req)), "room"), institution, generated));
            case ALL -> {
                for (Section s : data.sections()) pages.add(sectionPage(data, entries, s, institution, generated));
                for (Professor p : data.professors()) pages.add(professorPage(data, entries, p, institution, generated));
                for (Room r : data.rooms()) pages.add(roomPage(data, entries, r, institution, generated));
            }
        }
        return pages;
    }

    private static long need(Request r) {
        if (r.targetId() == null) throw new ValidationException("Choose what to export first.");
        return r.targetId();
    }

    private static <T> T require(T value, String what) {
        if (value == null) throw new ValidationException("The selected " + what + " no longer exists.");
        return value;
    }

    private static Page sectionPage(ProblemData d, List<TimetableEntry> all, Section s, String inst, LocalDate gen) {
        List<TimetableEntry> mine = all.stream().filter(e -> e.sectionId() == s.id()).collect(Collectors.toList());
        return new Page("Section " + s.name(), inst, "Section " + s.name() + " timetable",
                List.of("Semester: " + s.semester() + "    Section: " + s.name() + "    Shift: " + s.shift().label(), "Generated on: " + gen),
                TimetableGrid.build(d, mine, s.shift()), TimetableGrid.Scope.SECTION);
    }

    private static Page batchPage(ProblemData d, List<TimetableEntry> all, Batch b, String inst, LocalDate gen) {
        Section s = d.section(b.sectionId());
        List<TimetableEntry> mine = all.stream().filter(e -> e.sectionId() == s.id() && (e.batchId() == null || e.batchId().equals(b.id())))
                .collect(Collectors.toList());
        return new Page(b.name(), inst, b.name() + " timetable",
                List.of("Semester: " + s.semester() + "    Section: " + s.name() + "    Batch: " + b.name() + "    Shift: " + s.shift().label(), "Generated on: " + gen),
                TimetableGrid.build(d, mine, s.shift()), TimetableGrid.Scope.BATCH);
    }

    private static Page professorPage(ProblemData d, List<TimetableEntry> all, Professor p, String inst, LocalDate gen) {
        List<TimetableEntry> mine = all.stream().filter(e -> e.professorId() == p.id()).collect(Collectors.toList());
        int minutes = mine.stream().mapToInt(TimetableEntry::minutes).sum();
        String sems = mine.stream().map(e -> d.section(e.sectionId()).semester()).distinct().sorted().map(String::valueOf).collect(Collectors.joining(", "));
        String sections = mine.stream().map(e -> d.section(e.sectionId()).name()).distinct().sorted().collect(Collectors.joining(", "));
        return new Page("Prof " + p.code(), inst, p.name() + " (" + p.designation().label() + ")",
                List.of("Semester(s): " + (sems.isEmpty() ? "-" : sems) + "    Section(s): " + (sections.isEmpty() ? "-" : sections)
                        + "    Shift: morning and/or evening", "Weekly workload: " + minutes + " of " + p.maxWeeklyMinutes() + " minutes    Generated on: " + gen),
                TimetableGrid.build(d, mine, null), TimetableGrid.Scope.PROFESSOR);
    }

    private static Page roomPage(ProblemData d, List<TimetableEntry> all, Room r, String inst, LocalDate gen) {
        List<TimetableEntry> mine = all.stream().filter(e -> e.roomId() == r.id()).collect(Collectors.toList());
        return new Page("Room " + r.name(), inst, "Room " + r.name() + " (" + r.type() + ")",
                List.of("Capacity: " + r.capacity() + "    Shift: morning and/or evening", "Generated on: " + gen),
                TimetableGrid.build(d, mine, null), TimetableGrid.Scope.ROOM);
    }
}
