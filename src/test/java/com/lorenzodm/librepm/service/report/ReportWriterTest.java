package com.lorenzodm.librepm.service.report;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.service.TableReader;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The report writers: typed cells that come back as written, no formulas, clean text and the limits. */
class ReportWriterTest {

    private final ReportWriter writer = new ReportWriter();
    private static final LocalDate DAY = LocalDate.of(2026, 12, 18);

    private static Report sample() {
        List<Report.Column> columns = List.of(Report.Column.text("Voce"), Report.Column.of("Righe", Report.Kind.INTEGER),
                Report.Column.of("Ore", Report.Kind.HOURS), Report.Column.money("Importo", "EUR"),
                Report.Column.of("Uso", Report.Kind.PERCENT), Report.Column.of("Giorno", Report.Kind.DATE));
        List<List<Object>> rows = new ArrayList<>();
        rows.add(List.of("Trasferte", 3, 12.5, new BigDecimal("1234.50"), 85.5, DAY));
        rows.add(java.util.Arrays.asList("=SUM(A1:A9)", null, null, null, null, null));
        rows.add(java.util.Arrays.asList("+39 055", 0, 0.0, -20.0, 0, null));
        rows.add(java.util.Arrays.asList("-2 giorni", null, null, null, null, null));
        rows.add(java.util.Arrays.asList("@cmd", null, null, null, null, null));
        rows.add(java.util.Arrays.asList("a\u0000b\u0007c\u0085d￿e\uD800f 😀", null, null, null, null, null));
        rows.add(java.util.Arrays.asList("riga uno\r\nriga due|[link](http://x)<script>", null, null, null, null, null));
        return new Report("Bilancio: festival/2027", List.of(new Report.Fact("Progetto", "Festival"), new Report.Fact("=cmd", "@x")),
                List.of(new Report.Section("Costi [per voce]", columns, rows),
                        new Report.Section("Costi [per voce]", List.of(Report.Column.text("Nota")), List.of(List.of("seconda")))));
    }

    @Test
    void odsAndXlsxKeepTypedCellsAndReadBackAsWritten() {
        for (ReportFormat format : List.of(ReportFormat.ODS, ReportFormat.XLSX)) {
            byte[] file = writer.write(sample(), format, Locale.ITALIAN);
            List<TableReader.Sheet> sheets = TableReader.read("r." + format.extension(), file);
            assertEquals(List.of("Bilancio  festival 2027", "Costi  per voce", "Costi  per voce (2)"),
                    sheets.stream().map(TableReader.Sheet::name).toList(), format.name());
            assertEquals(List.of("Bilancio: festival/2027"), sheets.get(0).rows().get(0));
            assertEquals(List.of("=cmd", "@x"), sheets.get(0).rows().get(2), "facts are strings, never formulas");
            List<List<String>> table = sheets.get(1).rows();
            assertEquals(List.of("Voce", "Righe", "Ore", "Importo", "Uso", "Giorno"), table.get(0));
            assertEquals(List.of("Trasferte", "3", "12.5", "1234.5", "0.855", "2026-12-18"), table.get(1), format.name());
            assertEquals("=SUM(A1:A9)", table.get(2).get(0), "kept as text: a string cell is never evaluated");
            assertEquals(List.of("+39 055", "0", "0", "-20", "0"), table.get(3).subList(0, 5));
            assertEquals("abcdef 😀", table.get(6).get(0), "control characters, lone surrogates and non-characters go");
            assertEquals("riga uno\nriga due|[link](http://x)<script>", table.get(7).get(0));
        }
    }

    @Test
    void theOdsMimetypeComesFirstUncompressed() throws Exception {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(writer.write(sample(), ReportFormat.ODS, Locale.ITALIAN)))) {
            ZipEntry first = zip.getNextEntry();
            assertEquals("mimetype", first.getName());
            assertEquals(ZipEntry.STORED, first.getMethod());
            assertEquals("application/vnd.oasis.opendocument.spreadsheet", new String(zip.readAllBytes(), StandardCharsets.US_ASCII));
        }
    }

    @Test
    void csvNeutralisesFormulasAndKeepsNumbersPlain() {
        byte[] file = writer.write(sample(), ReportFormat.CSV, Locale.ITALIAN);
        assertEquals((byte) 0xEF, file[0], "UTF-8 byte order mark");
        String text = new String(file, StandardCharsets.UTF_8);
        assertTrue(text.contains("'=SUM(A1:A9)"));
        assertTrue(text.contains("'+39 055"));
        assertTrue(text.contains("'-2 giorni"));
        assertTrue(text.contains("'@cmd"));
        assertTrue(text.contains("'=cmd,'@x"), "facts too");
        assertTrue(text.contains("Trasferte,3,12.5,1234.5,85.5,2026-12-18"), "numbers plain, percentage points, ISO dates");
        assertTrue(text.contains(",-20,"), "a negative number stays a number");
        assertTrue(text.contains("Voce,Righe,Ore (h),Importo (EUR),Uso (%),Giorno"));
        assertTrue(text.contains("\"riga uno\nriga due|[link](http://x)<script>\""));
        List<List<String>> rows = TableReader.csv(text.substring(1));
        assertTrue(rows.stream().anyMatch(r -> r.size() == 6 && r.get(0).equals("Trasferte")));
    }

    @Test
    void markdownEscapesWhatWouldBecomeMarkupAndFormatsInTheLanguage() {
        // The language's own spaces inside numbers (no-break) read as spaces here.
        String text = new String(writer.write(sample(), ReportFormat.MARKDOWN, Locale.ITALIAN), StandardCharsets.UTF_8)
                .replace('\u00A0', ' ').replace('\u202F', ' ');
        assertTrue(text.startsWith("# Bilancio: festival/2027\n"));
        assertTrue(text.contains("## Costi \\[per voce\\]"));
        assertTrue(text.contains("| Voce | Righe | Ore | Importo | Uso | Giorno |"));
        assertTrue(text.contains("| --- | ---: | ---: | ---: | ---: | ---: |"));
        assertTrue(text.contains("| Trasferte | 3 | 12,5 h | 1.234,50 € | 85,5% | 18 dic 2026 |"), text);
        assertTrue(text.contains("riga uno riga due\\|\\[link\\]\\(http://x\\)&lt;script&gt;"));
        assertFalse(text.contains("<script>"));
    }

    @Test
    void pdfIsWrittenAndHoldsFewerRows() {
        byte[] pdf = writer.write(sample(), ReportFormat.PDF, Locale.GERMAN);
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
        List<List<Object>> many = new ArrayList<>(Collections.nCopies(PdfReportWriter.MAX_ROWS + 1, List.<Object>of("x")));
        Report big = new Report("Grande", List.of(), List.of(new Report.Section("S", List.of(Report.Column.text("T")), many)));
        BadRequestException refused = assertThrows(BadRequestException.class, () -> writer.write(big, ReportFormat.PDF, Locale.ITALIAN));
        assertEquals("REPORT_TOO_LARGE_FOR_PDF", refused.getMessage());
        assertTrue(writer.write(big, ReportFormat.ODS, Locale.ITALIAN).length > 0, "the spreadsheets still hold it");
    }

    @Test
    void theModelRefusesWhatNoWriterCouldHold() {
        List<Object> row = List.of("x");
        List<Report.Column> one = List.of(Report.Column.text("T"));
        assertEquals("REPORT_TOO_LARGE", assertThrows(BadRequestException.class, () -> new Report("R", List.of(),
                List.of(new Report.Section("S", one, Collections.nCopies(Report.MAX_ROWS + 1, row))))).getMessage());
        assertThrows(IllegalArgumentException.class, () -> Report.Column.money("Importo", "euro"));
        assertThrows(IllegalArgumentException.class, () -> new Report("R", List.of(),
                List.of(new Report.Section("S", List.of(Report.Column.of("N", Report.Kind.DECIMAL)), List.of(List.of("dieci"))))));
        assertThrows(IllegalArgumentException.class, () -> new Report("R", List.of(),
                List.of(new Report.Section("S", List.of(Report.Column.of("N", Report.Kind.DECIMAL)), List.of(List.of(Double.NaN))))));
        assertThrows(IllegalArgumentException.class, () -> new Report("R", List.of(),
                List.of(new Report.Section("S", one, List.of(List.of("a", "b"))))));
    }

    @Test
    void longTextIsCutWithinTheCellLimitWithoutSplittingAPair() {
        String cut = ReportText.clean("a".repeat(ReportText.MAX_CELL_CHARS - 3) + "😀😀😀");
        assertTrue(cut.length() <= ReportText.MAX_CELL_CHARS);
        assertTrue(cut.endsWith("…"));
        assertFalse(Character.isHighSurrogate(cut.charAt(cut.length() - 2)), "no half of a pair before the ellipsis");
        assertEquals("abc", ReportText.clean("abc"));
        assertEquals(ReportText.MAX_CELL_CHARS - 1, ReportText.clean("b".repeat(5_000_000)).length());
    }

    @Test
    void formatsAndFileNames() {
        assertEquals(ReportFormat.ODS, ReportFormat.parse(null));
        assertEquals(ReportFormat.MARKDOWN, ReportFormat.parse("md"));
        assertEquals(ReportFormat.XLSX, ReportFormat.parse(" xlsx "));
        assertEquals("REPORT_FORMAT_UNKNOWN", assertThrows(BadRequestException.class, () -> ReportFormat.parse("docx")).getMessage());
        assertEquals("bilancio-festival-2027-2026-12-18.ods", ReportWriter.fileName("Bilancio: Festival/2027", DAY, ReportFormat.ODS));
        assertEquals("perche-cosi-2026-12-18.md", ReportWriter.fileName("Perché così?", DAY, ReportFormat.MARKDOWN));
        assertEquals("report-2026-12-18.csv", ReportWriter.fileName("日本語", DAY, ReportFormat.CSV));
        assertEquals("AA", XlsxReportWriter.column(26));
        assertEquals("BA", XlsxReportWriter.column(52));
    }
}
