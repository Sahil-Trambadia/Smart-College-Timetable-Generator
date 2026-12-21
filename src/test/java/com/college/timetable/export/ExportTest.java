package com.college.timetable.export;

import com.college.timetable.database.SampleData;
import com.college.timetable.model.ProblemData;
import com.college.timetable.model.TimetableEntry;
import com.college.timetable.scheduler.SchedulerConfig;
import com.college.timetable.scheduler.SchedulingResult;
import com.college.timetable.scheduler.TimetableScheduler;
import com.lowagie.text.pdf.PdfReader;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExportTest {
    private static ProblemData data;
    private static List<TimetableEntry> entries;

    @BeforeAll
    static void generate() {
        data = SampleData.problemData();
        SchedulingResult r = new TimetableScheduler().generate(data, new SchedulerConfig().maxSeconds(30).optimizeSeconds(0), null);
        assertTrue(r.isSolved());
        entries = r.entries();
    }

    private static List<ExportPlanner.Page> plan(TimetableGrid.Scope scope, Long id) {
        return ExportPlanner.plan(data, entries, new ExportPlanner.Request(scope, id), "Test Institute", LocalDate.of(2026, 12, 14));
    }

    @Test void excelSectionExportContainsHeaderGridAndMergedLabCells() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new ExcelExporter().export(out, plan(TimetableGrid.Scope.SECTION, 1L));
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(out.toByteArray()))) {
            assertEquals(1, wb.getNumberOfSheets());
            Sheet sheet = wb.getSheetAt(0);
            assertEquals("Test Institute", sheet.getRow(0).getCell(0).getStringCellValue());
            String all = dump(sheet);
            assertTrue(all.contains("Section: H3"), all);
            assertTrue(all.contains("Morning"), all);
            assertTrue(all.contains("2026-12-14"), all);
            assertTrue(all.contains("Monday") && all.contains("Friday"));
            assertTrue(all.contains("9:00-9:50"));
            assertTrue(all.contains("CSL301 (Lab)") || all.contains("CSL302 (Lab)"));
            assertTrue(sheet.getNumMergedRegions() >= 2);
        }
    }

    @Test void excelCompleteExportHasOneSheetPerSectionProfessorAndRoom() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new ExcelExporter().export(out, plan(TimetableGrid.Scope.ALL, null));
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(out.toByteArray()))) {
            assertEquals(4 + 10 + 8, wb.getNumberOfSheets());
        }
    }

    @Test void excelProfessorBatchAndRoomExports() throws Exception {
        for (ExportPlanner.Request r : List.of(new ExportPlanner.Request(TimetableGrid.Scope.PROFESSOR, 1L),
                new ExportPlanner.Request(TimetableGrid.Scope.BATCH, 1L), new ExportPlanner.Request(TimetableGrid.Scope.ROOM, 5L))) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            new ExcelExporter().export(out, ExportPlanner.plan(data, entries, r, "Test Institute", LocalDate.now()));
            try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(out.toByteArray()))) {
                assertEquals(1, wb.getNumberOfSheets());
                assertTrue(dump(wb.getSheetAt(0)).length() > 100);
            }
        }
    }

    @Test void pdfSectionExportIsAValidPdf() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new PdfExporter().export(out, plan(TimetableGrid.Scope.SECTION, 3L));
        byte[] bytes = out.toByteArray();
        assertEquals("%PDF", new String(bytes, 0, 4, StandardCharsets.ISO_8859_1));
        assertTrue(bytes.length > 2000);
        PdfReader reader = new PdfReader(bytes);
        assertEquals(1, reader.getNumberOfPages());
        reader.close();
    }

    @Test void pdfCompleteExportHasOnePagePerTimetable() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new PdfExporter().export(out, plan(TimetableGrid.Scope.ALL, null));
        PdfReader reader = new PdfReader(out.toByteArray());
        assertEquals(4 + 10 + 8, reader.getNumberOfPages());
        reader.close();
    }

    @Test void gridMergesPairedLabsIntoOneTwoPeriodCell() {
        TimetableGrid g = plan(TimetableGrid.Scope.SECTION, 1L).get(0).grid();
        long labCells = g.cells().stream().filter(c -> c.isLab()).count();
        assertEquals(2, labCells);
        g.cells().stream().filter(c -> c.isLab()).forEach(c -> { assertEquals(2, c.length()); assertEquals(2, c.items().size()); });
    }

    private static String dump(Sheet sheet) {
        StringBuilder sb = new StringBuilder();
        for (org.apache.poi.ss.usermodel.Row row : sheet)
            for (org.apache.poi.ss.usermodel.Cell c : row)
                if (c.getCellType() == org.apache.poi.ss.usermodel.CellType.STRING) sb.append(c.getStringCellValue()).append('\n');
        return sb.toString();
    }
}
