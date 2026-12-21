package com.college.timetable.export;

import com.college.timetable.exception.TimetableException;
import com.college.timetable.utility.TimeGrid;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Writes timetable pages to a landscape A4 PDF, one page per timetable (OpenPDF). */
public final class PdfExporter {
    private static final Color HEADER = new Color(31, 56, 100);
    private static final Color THEORY = new Color(221, 235, 247);
    private static final Color LAB = new Color(198, 239, 206);
    private static final Color EXT = new Color(255, 217, 170);
    private static final Color DAY = new Color(217, 217, 217);

    public void export(Path file, List<ExportPlanner.Page> pages) {
        try (OutputStream out = Files.newOutputStream(file)) {
            export(out, pages);
        } catch (IOException e) {
            throw new TimetableException("Cannot write the PDF file " + file + ": " + e.getMessage(), e);
        }
    }

    public void export(OutputStream out, List<ExportPlanner.Page> pages) {
        Document doc = new Document(PageSize.A4.rotate(), 24, 24, 24, 24);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            boolean first = true;
            for (ExportPlanner.Page page : pages) {
                if (!first) doc.newPage();
                first = false;
                writePage(doc, page);
            }
            if (pages.isEmpty()) doc.add(new Paragraph("No timetable data."));
        } catch (DocumentException e) {
            throw new TimetableException("PDF export failed: " + e.getMessage(), e);
        } finally {
            doc.close();
        }
    }

    private void writePage(Document doc, ExportPlanner.Page page) throws DocumentException {
        Font title = new Font(Font.HELVETICA, 16, Font.BOLD);
        Font sub = new Font(Font.HELVETICA, 12, Font.BOLD);
        Font small = new Font(Font.HELVETICA, 9, Font.NORMAL);
        doc.add(new Paragraph(page.institution(), title));
        doc.add(new Paragraph(page.title(), sub));
        for (String d : page.details()) doc.add(new Paragraph(d, small));
        doc.add(new Paragraph(" ", small));

        TimetableGrid grid = page.grid();
        int cols = grid.endPeriod() - grid.firstPeriod();
        PdfPTable table = new PdfPTable(cols + 1);
        table.setWidthPercentage(100);
        float[] widths = new float[cols + 1];
        widths[0] = 1.1f;
        for (int i = 1; i <= cols; i++) widths[i] = 2f;
        table.setWidths(widths);

        Font hf = new Font(Font.HELVETICA, 8, Font.BOLD, Color.WHITE);
        table.addCell(cell("Day / Time", hf, HEADER, 1, 24));
        for (int p = grid.firstPeriod(); p < grid.endPeriod(); p++) table.addCell(cell(TimeGrid.shortRange(p), hf, HEADER, 1, 24));

        Font df = new Font(Font.HELVETICA, 8, Font.BOLD);
        Font cf = new Font(Font.HELVETICA, 7, Font.NORMAL);
        for (int day = 0; day < TimeGrid.DAYS; day++) {
            table.addCell(cell(TimeGrid.dayName(day), df, DAY, 1, 62));
            int p = grid.firstPeriod();
            while (p < grid.endPeriod()) {
                Optional<TimetableGrid.Cell> c = grid.cellStartingAt(day, p);
                if (c.isPresent()) {
                    TimetableGrid.Cell tc = c.get();
                    int span = Math.min(tc.length(), grid.endPeriod() - p);
                    Color bg = tc.isExtension() ? EXT : tc.isLab() ? LAB : THEORY;
                    table.addCell(cell(text(tc, page.scope()), cf, bg, span, 62));
                    p += span;
                } else {
                    table.addCell(cell("", cf, Color.WHITE, 1, 62));
                    p++;
                }
            }
        }
        doc.add(table);
        doc.add(new Paragraph("Blue = theory, green = laboratory (100 min, both batches at the same time), orange = extension slot [EXT].", small));
    }

    private static String text(TimetableGrid.Cell cell, TimetableGrid.Scope scope) {
        StringBuilder sb = new StringBuilder();
        for (TimetableGrid.Item item : cell.items()) {
            if (sb.length() > 0) sb.append("\n- - - - -\n");
            sb.append(String.join("\n", item.lines(scope)));
        }
        return sb.toString();
    }

    private static PdfPCell cell(String text, Font font, Color bg, int colspan, float height) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBackgroundColor(bg);
        c.setColspan(colspan);
        c.setMinimumHeight(height);
        c.setHorizontalAlignment(Element.ALIGN_CENTER);
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        c.setPadding(2);
        return c;
    }
}
