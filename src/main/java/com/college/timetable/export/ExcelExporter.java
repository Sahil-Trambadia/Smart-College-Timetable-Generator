package com.college.timetable.export;

import com.college.timetable.exception.TimetableException;
import com.college.timetable.utility.TimeGrid;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Writes timetable pages to an .xlsx workbook (one sheet per page) with merged lab cells and colour coding. */
public final class ExcelExporter {

    public void export(Path file, List<ExportPlanner.Page> pages) {
        try (OutputStream out = Files.newOutputStream(file)) {
            export(out, pages);
        } catch (IOException e) {
            throw new TimetableException("Cannot write the Excel file " + file + ": " + e.getMessage(), e);
        }
    }

    public void export(OutputStream out, List<ExportPlanner.Page> pages) {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Styles st = new Styles(wb);
            Set<String> used = new HashSet<>();
            for (ExportPlanner.Page page : pages) writeSheet(wb, st, page, uniqueName(page.sheetName(), used));
            if (pages.isEmpty()) wb.createSheet("Empty");
            wb.write(out);
        } catch (IOException e) {
            throw new TimetableException("Excel export failed: " + e.getMessage(), e);
        }
    }

    private static String uniqueName(String raw, Set<String> used) {
        String base = raw.replaceAll("[\\\\/?*\\[\\]:]", "-");
        if (base.length() > 28) base = base.substring(0, 28);
        String name = base;
        int i = 2;
        while (!used.add(name.toLowerCase())) name = base + "~" + i++;
        return name;
    }

    private void writeSheet(Workbook wb, Styles st, ExportPlanner.Page page, String sheetName) {
        Sheet sheet = wb.createSheet(sheetName);
        TimetableGrid grid = page.grid();
        int cols = grid.endPeriod() - grid.firstPeriod();
        int lastCol = Math.max(cols, 3);
        int r = 0;
        r = textRow(sheet, r, page.institution(), st.title, lastCol);
        r = textRow(sheet, r, page.title(), st.subtitle, lastCol);
        for (String d : page.details()) r = textRow(sheet, r, d, st.plain, lastCol);
        r++;
        Row header = sheet.createRow(r++);
        header.setHeightInPoints(24);
        Cell h0 = header.createCell(0);
        h0.setCellValue("Day / Time");
        h0.setCellStyle(st.header);
        for (int p = grid.firstPeriod(); p < grid.endPeriod(); p++) {
            Cell c = header.createCell(1 + p - grid.firstPeriod());
            c.setCellValue(TimeGrid.shortRange(p));
            c.setCellStyle(st.header);
        }
        for (int day = 0; day < TimeGrid.DAYS; day++) {
            Row row = sheet.createRow(r++);
            row.setHeightInPoints(66);
            Cell dayCell = row.createCell(0);
            dayCell.setCellValue(TimeGrid.dayName(day));
            dayCell.setCellStyle(st.day);
            for (int p = grid.firstPeriod(); p < grid.endPeriod(); p++) {
                int col = 1 + p - grid.firstPeriod();
                Optional<TimetableGrid.Cell> cell = grid.cellStartingAt(day, p);
                if (cell.isPresent()) {
                    TimetableGrid.Cell tc = cell.get();
                    int span = Math.min(tc.length(), grid.endPeriod() - p);
                    CellStyle style = tc.isExtension() ? st.ext : tc.isLab() ? st.lab : st.theory;
                    for (int k = 0; k < span; k++) {
                        Cell c = row.createCell(col + k);
                        c.setCellStyle(style);
                        if (k == 0) c.setCellValue(text(tc, page.scope()));
                    }
                    if (span > 1) sheet.addMergedRegion(new CellRangeAddress(r - 1, r - 1, col, col + span - 1));
                } else if (!grid.isCovered(day, p)) {
                    row.createCell(col).setCellStyle(st.empty);
                }
            }
        }
        r++;
        Row legend = sheet.createRow(r);
        Cell lc = legend.createCell(0);
        lc.setCellValue("Blue = theory class, green = laboratory (100 min, both batches together), orange = extension slot [EXT].");
        lc.setCellStyle(st.plain);
        sheet.setColumnWidth(0, 14 * 256);
        for (int c = 1; c <= cols; c++) sheet.setColumnWidth(c, 24 * 256);
        sheet.getPrintSetup().setLandscape(true);
        sheet.setFitToPage(true);
        sheet.getPrintSetup().setFitWidth((short) 1);
        sheet.getPrintSetup().setFitHeight((short) 0);
    }

    private static String text(TimetableGrid.Cell cell, TimetableGrid.Scope scope) {
        StringBuilder sb = new StringBuilder();
        for (TimetableGrid.Item item : cell.items()) {
            if (sb.length() > 0) sb.append("\n----------\n");
            sb.append(String.join("\n", item.lines(scope)));
        }
        return sb.toString();
    }

    private int textRow(Sheet sheet, int r, String text, CellStyle style, int lastCol) {
        Row row = sheet.createRow(r);
        Cell c = row.createCell(0);
        c.setCellValue(text);
        c.setCellStyle(style);
        if (lastCol > 0) sheet.addMergedRegion(new CellRangeAddress(r, r, 0, lastCol));
        return r + 1;
    }

    private static final class Styles {
        final CellStyle title, subtitle, plain, header, day, theory, lab, ext, empty;

        Styles(Workbook wb) {
            Font big = wb.createFont();
            big.setBold(true);
            big.setFontHeightInPoints((short) 16);
            Font bold = wb.createFont();
            bold.setBold(true);
            bold.setFontHeightInPoints((short) 12);
            Font white = wb.createFont();
            white.setBold(true);
            white.setColor(IndexedColors.WHITE.getIndex());
            title = wb.createCellStyle();
            title.setFont(big);
            subtitle = wb.createCellStyle();
            subtitle.setFont(bold);
            plain = wb.createCellStyle();
            header = grid(wb, IndexedColors.DARK_BLUE, white);
            day = grid(wb, IndexedColors.GREY_25_PERCENT, bold);
            theory = grid(wb, IndexedColors.PALE_BLUE, null);
            lab = grid(wb, IndexedColors.LIGHT_GREEN, null);
            ext = grid(wb, IndexedColors.LIGHT_ORANGE, null);
            empty = grid(wb, IndexedColors.WHITE, null);
        }

        private static CellStyle grid(Workbook wb, IndexedColors color, Font font) {
            CellStyle s = wb.createCellStyle();
            s.setFillForegroundColor(color.getIndex());
            s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            s.setBorderTop(BorderStyle.THIN);
            s.setBorderBottom(BorderStyle.THIN);
            s.setBorderLeft(BorderStyle.THIN);
            s.setBorderRight(BorderStyle.THIN);
            s.setAlignment(HorizontalAlignment.CENTER);
            s.setVerticalAlignment(VerticalAlignment.CENTER);
            s.setWrapText(true);
            if (font != null) s.setFont(font);
            return s;
        }
    }
}
