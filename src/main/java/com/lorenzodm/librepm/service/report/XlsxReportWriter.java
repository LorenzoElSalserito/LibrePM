package com.lorenzodm.librepm.service.report;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipOutputStream;

/**
 * Office Open XML workbook with the same sheets as the ODS: inline strings (never formulas), numbers with number
 * formats, dates as serial days with a date format, percentages as fractions, money with its currency code.
 */
final class XlsxReportWriter {

    private static final String MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final LocalDate EPOCH = LocalDate.of(1899, 12, 30);
    // Cell formats (cellXfs order below): default, header, title, date, decimal, percent, integer, then one per currency.
    private static final int HEAD = 1, TITLE = 2, DATE = 3, DECIMAL = 4, PERCENT = 5, INTEGER = 6, FIRST_MONEY = 7;

    private XlsxReportWriter() {
    }

    static byte[] write(Report report) {
        Map<String, Integer> money = new LinkedHashMap<>();
        report.sections().forEach(s -> s.columns().forEach(c -> {
            if (c.currency() != null) money.putIfAbsent(c.currency(), FIRST_MONEY + money.size());
        }));
        List<String> wanted = new ArrayList<>();
        wanted.add(report.title());
        report.sections().forEach(s -> wanted.add(s.title()));
        List<String> names = ReportText.sheetNames(wanted);
        // The italic format of the notice's clause comes after the money formats, so their indexes stay as they are.
        int note = FIRST_MONEY + money.size();

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            ZipParts.text(zip, "[Content_Types].xml", out -> {
                out.write("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                        + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                        + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                        + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                        + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>");
                for (int i = 1; i <= names.size(); i++) {
                    out.write("<Override PartName=\"/xl/worksheets/sheet" + i + ".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
                }
                out.write("</Types>");
            });
            ZipParts.text(zip, "_rels/.rels", out -> out.write("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"" + REL + "/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>"));
            ZipParts.text(zip, "xl/workbook.xml", out -> {
                out.write("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<workbook xmlns=\"" + MAIN + "\" xmlns:r=\"" + REL + "\"><sheets>");
                for (int i = 0; i < names.size(); i++) {
                    out.write("<sheet name=\"" + ReportText.xml(names.get(i)) + "\" sheetId=\"" + (i + 1) + "\" r:id=\"rId" + (i + 1) + "\"/>");
                }
                out.write("</sheets></workbook>");
            });
            ZipParts.text(zip, "xl/_rels/workbook.xml.rels", out -> {
                out.write("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
                for (int i = 1; i <= names.size(); i++) {
                    out.write("<Relationship Id=\"rId" + i + "\" Type=\"" + REL + "/worksheet\" Target=\"worksheets/sheet" + i + ".xml\"/>");
                }
                out.write("<Relationship Id=\"rId" + (names.size() + 1) + "\" Type=\"" + REL + "/styles\" Target=\"styles.xml\"/></Relationships>");
            });
            ZipParts.text(zip, "xl/styles.xml", out -> styles(out, money));
            ZipParts.text(zip, "xl/worksheets/sheet1.xml", out -> {
                sheetStart(out);
                int r = 1;
                row(out, r++, List.of(cellText("A", r - 1, ReportText.line(report.title()), TITLE)));
                for (Report.Fact fact : report.facts()) {
                    row(out, r, List.of(cellText("A", r, ReportText.clean(fact.label()), HEAD), cellText("B", r, ReportText.clean(fact.value()), 0)));
                    r++;
                }
                Report.Notice notice = report.notice();
                if (notice != null) {
                    r++;
                    row(out, r, List.of(cellText("A", r, ReportText.line(notice.heading()), HEAD)));
                    r++;
                    for (Report.Fact fact : notice.facts()) {
                        row(out, r, List.of(cellText("A", r, ReportText.clean(fact.label()), HEAD), cellText("B", r, ReportText.clean(fact.value()), 0)));
                        r++;
                    }
                    row(out, r, List.of(cellText("A", r, ReportText.clean(notice.clause()), note)));
                }
                out.write("</sheetData></worksheet>");
            });
            for (int s = 0; s < report.sections().size(); s++) {
                Report.Section section = report.sections().get(s);
                ZipParts.text(zip, "xl/worksheets/sheet" + (s + 2) + ".xml", out -> {
                    sheetStart(out);
                    List<String> header = new ArrayList<>();
                    for (int c = 0; c < section.columns().size(); c++) {
                        header.add(cellText(column(c), 1, ReportText.line(section.columns().get(c).header()), HEAD));
                    }
                    row(out, 1, header);
                    int r = 2;
                    for (List<Object> values : section.rows()) {
                        List<String> cells = new ArrayList<>(values.size());
                        for (int c = 0; c < values.size(); c++) {
                            String cell = cell(column(c) + r, section.columns().get(c), values.get(c), money);
                            if (cell != null) cells.add(cell);
                        }
                        row(out, r++, cells);
                    }
                    out.write("</sheetData></worksheet>");
                });
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    private static void styles(Writer out, Map<String, Integer> money) throws IOException {
        out.write("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<styleSheet xmlns=\"" + MAIN + "\">");
        out.write("<numFmts count=\"" + (2 + money.size()) + "\"><numFmt numFmtId=\"164\" formatCode=\"yyyy\\-mm\\-dd\"/><numFmt numFmtId=\"165\" formatCode=\"0.0%\"/>");
        int id = 166;
        for (String currency : money.keySet()) out.write("<numFmt numFmtId=\"" + id++ + "\" formatCode=\"#,##0.00\\ &quot;" + currency + "&quot;\"/>");
        out.write("</numFmts>");
        out.write("<fonts count=\"4\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font><font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"14\"/><name val=\"Calibri\"/></font><font><i/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>");
        out.write("<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill></fills>");
        out.write("<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>");
        out.write("<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>");
        out.write("<cellXfs count=\"" + (FIRST_MONEY + money.size() + 1) + "\">"
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"
                + "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"
                + "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                + "<xf numFmtId=\"4\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                + "<xf numFmtId=\"165\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                + "<xf numFmtId=\"3\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>");
        id = 166;
        for (int i = 0; i < money.size(); i++) out.write("<xf numFmtId=\"" + id++ + "\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>");
        out.write("<xf numFmtId=\"0\" fontId=\"3\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>");
        out.write("</cellXfs><cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles></styleSheet>");
    }

    private static void sheetStart(Writer out) throws IOException {
        out.write("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<worksheet xmlns=\"" + MAIN + "\"><sheetData>");
    }

    private static void row(Writer out, int number, List<String> cells) throws IOException {
        out.write("<row r=\"" + number + "\">");
        for (String cell : cells) out.write(cell);
        out.write("</row>\n");
    }

    private static String cellText(String column, int row, String text, int style) {
        return "<c r=\"" + column + row + "\" t=\"inlineStr\"" + (style == 0 ? "" : " s=\"" + style + "\"") + "><is><t xml:space=\"preserve\">"
                + ReportText.xml(text) + "</t></is></c>";
    }

    private static String cell(String ref, Report.Column column, Object value, Map<String, Integer> money) {
        if (value == null) return null;
        if (value instanceof String text) {
            return "<c r=\"" + ref + "\" t=\"inlineStr\"><is><t xml:space=\"preserve\">" + ReportText.xml(ReportText.clean(text)) + "</t></is></c>";
        }
        if (value instanceof LocalDate date) {
            return "<c r=\"" + ref + "\" s=\"" + DATE + "\"><v>" + ChronoUnit.DAYS.between(EPOCH, date) + "</v></c>";
        }
        String shown = ReportText.plain((Number) value);
        return switch (column.kind()) {
            case PERCENT -> "<c r=\"" + ref + "\" s=\"" + PERCENT + "\"><v>" + ReportText.plain(new BigDecimal(shown).movePointLeft(2)) + "</v></c>";
            case MONEY -> "<c r=\"" + ref + "\" s=\"" + money.get(column.currency()) + "\"><v>" + shown + "</v></c>";
            case INTEGER -> "<c r=\"" + ref + "\" s=\"" + INTEGER + "\"><v>" + shown + "</v></c>";
            default -> "<c r=\"" + ref + "\" s=\"" + DECIMAL + "\"><v>" + shown + "</v></c>";
        };
    }

    /** Spreadsheet column letters: 0 → A, 25 → Z, 26 → AA. */
    static String column(int index) {
        StringBuilder letters = new StringBuilder();
        for (int n = index + 1; n > 0; n = (n - 1) / 26) letters.insert(0, (char) ('A' + (n - 1) % 26));
        return letters.toString();
    }
}
