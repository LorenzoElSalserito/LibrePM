package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/** Tables from CSV, ODS and XLSX: what LibreOffice saves, and what a hostile file tries. */
class TableReaderTest {

    private static final List<String> HEADER = List.of("username", "displayName", "email", "active", "accountType");

    @Test
    void csvFieldsMayHoldSeparatorsQuotesAndLineBreaks() {
        List<List<String>> rows = TableReader.csv("﻿a;b;c\r\n1;\"due; tre\";\"riga\nnuova\"\n\"con \"\"virgolette\"\"\";;\n\n");
        assertEquals(List.of(List.of("a", "b", "c"), List.of("1", "due; tre", "riga\nnuova"), List.of("con \"virgolette\"")), rows);
        assertEquals(List.of(List.of("x", "y")), TableReader.csv("x,y"));
    }

    @Test
    void spreadsheetsSavedByLibreOfficeReadTheSame() throws IOException {
        for (String file : List.of("members.ods", "members.xlsx")) {
            List<TableReader.Sheet> sheets = TableReader.read(file, resource("/imports/" + file));
            assertEquals(1, sheets.size(), file);
            List<List<String>> rows = sheets.get(0).rows();
            assertEquals(HEADER, rows.get(0), file);
            assertEquals(List.of("anna.verdi", "Anna Verdi", "anna.verdi@example.org", "SI", "PLACEHOLDER"), rows.get(2), file);
            assertEquals(List.of("bruno.neri", "Bruno \"Bru\" Neri", "", "NO", "UTENTE_DA_ATTIVARE"), rows.get(3), file);
            assertEquals(List.of(), rows.get(4), file);
            assertEquals(List.of("città.ü", "Città Ü", "citta@example.org", "SI", "PLACEHOLDER"), rows.get(5), file);
            assertEquals(6, rows.size(), file);
        }
    }

    @Test
    void theUserTemplatesHaveTheirThreeSheetsAndNoMembers() throws IOException {
        for (String file : List.of("librepm-users.ods", "librepm-users.xlsx")) {
            List<TableReader.Sheet> sheets = TableReader.read(file, resource("/user-import/" + file));
            assertEquals(List.of("members", "examples", "instructions"), sheets.stream().map(TableReader.Sheet::name).toList(), file);
            List<List<String>> members = sheets.get(0).rows();
            assertEquals(HEADER, members.get(0), file);
            assertEquals(2, members.size(), file + ": 500 empty rows are not expanded");
            assertEquals(5, sheets.get(1).rows().size(), file);
        }
    }

    @Test
    void typedCellsRepetitionsAndHostileFilesAreHandled() throws IOException {
        String ods = "<?xml version=\"1.0\"?><office:document-content xmlns:office=\"urn:oasis:names:tc:opendocument:xmlns:office:1.0\""
                + " xmlns:table=\"urn:oasis:names:tc:opendocument:xmlns:table:1.0\" xmlns:text=\"urn:oasis:names:tc:opendocument:xmlns:text:1.0\">"
                + "<office:body><office:spreadsheet><table:table table:name=\"Foglio\">"
                + "<table:table-row><table:table-cell office:value-type=\"float\" office:value=\"12\"/>"
                + "<table:table-cell office:value-type=\"date\" office:date-value=\"2026-12-16\"/>"
                + "<table:table-cell office:value-type=\"boolean\" office:boolean-value=\"true\"/>"
                + "<table:table-cell table:number-columns-repeated=\"16000\"/>"
                + "<table:table-cell office:value-type=\"string\"><text:p>a<text:s text:c=\"2\"/>b</text:p><text:p>c</text:p></table:table-cell>"
                + "<table:table-cell table:number-columns-repeated=\"1000000\"/></table:table-row>"
                + "<table:table-row table:number-rows-repeated=\"1048000\"><table:table-cell/></table:table-row>"
                + "</table:table></office:spreadsheet></office:body></office:document-content>";
        assertThrows(BadRequestException.class, () -> TableReader.read("x.ods", zip(Map.of("content.xml", ods))),
                "16000 empty columns before a value exceed the column limit");
        String small = ods.replace("16000", "2");
        List<List<String>> rows = TableReader.read("x.ods", zip(Map.of("content.xml", small))).get(0).rows();
        assertEquals(List.of(List.of("12", "2026-12-16", "TRUE", "", "", "a  b\nc")), rows, "trailing repetitions are dropped");

        String entity = "<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]>"
                + "<office:document-content xmlns:office=\"urn:oasis:names:tc:opendocument:xmlns:office:1.0\"><x>&e;</x></office:document-content>";
        BadRequestException refused = assertThrows(BadRequestException.class, () -> TableReader.read("x.ods", zip(Map.of("content.xml", entity))));
        assertEquals("TABLE_UNREADABLE", refused.getMessage());
        assertEquals("TABLE_EMPTY", assertThrows(BadRequestException.class, () -> TableReader.read("x.csv", new byte[0])).getMessage());
        assertEquals("TABLE_UNREADABLE", assertThrows(BadRequestException.class,
                () -> TableReader.read("x.xlsx", "a,b".getBytes(StandardCharsets.UTF_8))).getMessage());
    }

    @Test
    void extremeValuesStayBoundedAndOldCsvEncodingsAreRead() throws IOException {
        String head = "<?xml version=\"1.0\"?><office:document-content xmlns:office=\"urn:oasis:names:tc:opendocument:xmlns:office:1.0\""
                + " xmlns:table=\"urn:oasis:names:tc:opendocument:xmlns:table:1.0\" xmlns:text=\"urn:oasis:names:tc:opendocument:xmlns:text:1.0\">"
                + "<office:body><office:spreadsheet><table:table table:name=\"Foglio\"><table:table-row>";
        String tail = "</table:table-row></table:table></office:spreadsheet></office:body></office:document-content>";
        String huge = head + "<table:table-cell office:value-type=\"float\" office:value=\"1E999999999\"/>"
                + "<table:table-cell office:value-type=\"float\" office:value=\"1E-999999999\"/>"
                + "<table:table-cell office:value-type=\"float\" office:value=\"1.50\"/>" + tail;
        assertEquals(List.of(List.of("1E999999999", "1E-999999999", "1.5")),
                TableReader.read("x.ods", zip(Map.of("content.xml", huge))).get(0).rows(), "a number that would take a billion digits stays as written");
        String overflow = head + "<table:table-cell table:number-columns-repeated=\"2147483647\"/>"
                + "<table:table-cell table:number-columns-repeated=\"2147483647\"/>"
                + "<table:table-cell office:value-type=\"string\"><text:p>x</text:p></table:table-cell>" + tail;
        assertEquals("TABLE_TOO_LARGE", assertThrows(BadRequestException.class,
                () -> TableReader.read("x.ods", zip(Map.of("content.xml", overflow)))).getMessage(), "repetitions never overflow the limit");

        String workbook = "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"members\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>";
        String rels = "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Target=\"worksheets/sheet1.xml\"/></Relationships>";
        String styles = "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><cellXfs><xf numFmtId=\"14\"/></cellXfs></styleSheet>";
        String sheet = "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData><row r=\"1\">"
                + "<c r=\"A1\" s=\"0\"><v>1E300</v></c><c r=\"B1\" s=\"0\"><v>46372</v></c></row></sheetData></worksheet>";
        List<List<String>> dates = TableReader.read("x.xlsx", zip(Map.of("xl/workbook.xml", workbook, "xl/_rels/workbook.xml.rels", rels,
                "xl/styles.xml", styles, "xl/worksheets/sheet1.xml", sheet))).get(0).rows();
        assertEquals("2026-12-16", dates.get(0).get(1));
        assertEquals("1E300", dates.get(0).get(0), "a date out of any calendar stays as written instead of failing");

        // A few hundred bytes repeating a full row on many sheets: refused before anything is written out.
        StringBuilder tables = new StringBuilder();
        for (int i = 0; i < 20; i++) {
            tables.append("<table:table table:name=\"F").append(i).append("\"><table:table-row table:number-rows-repeated=\"49999\">")
                    .append("<table:table-cell table:number-columns-repeated=\"512\" office:value-type=\"string\"><text:p>x</text:p></table:table-cell>")
                    .append("</table:table-row></table:table>");
        }
        String bombXml = head.substring(0, head.indexOf("<table:table ")) + tables + "</office:spreadsheet></office:body></office:document-content>";
        long started = System.nanoTime();
        assertEquals("TABLE_TOO_LARGE", assertThrows(BadRequestException.class,
                () -> TableReader.read("x.ods", zip(Map.of("content.xml", bombXml)))).getMessage());
        assertTrue(System.nanoTime() - started < 5_000_000_000L, "refused at once, not after filling memory");

        // Text costs too: one cell made of spaces written as «text:s», or many long cells, is refused before it
        // fills memory; a long but ordinary cell is read.
        String spaces = head + "<table:table-cell office:value-type=\"string\"><text:p>" + "<text:s text:c=\"1000\"/>".repeat(40) + "</text:p></table:table-cell>" + tail;
        assertEquals("TABLE_TOO_LARGE", assertThrows(BadRequestException.class,
                () -> TableReader.read("x.ods", zip(Map.of("content.xml", spaces)))).getMessage(), "a cell over 32767 characters");
        String fine = head + "<table:table-cell office:value-type=\"string\"><text:p>" + "<text:s text:c=\"1000\"/>".repeat(30) + "</text:p></table:table-cell>" + tail;
        assertEquals(30_000, TableReader.read("x.ods", zip(Map.of("content.xml", fine))).get(0).rows().get(0).get(0).length());
        StringBuilder many = new StringBuilder(head.substring(0, head.lastIndexOf("<table:table-row>")));
        String full = "<table:table-row><table:table-cell office:value-type=\"string\"><text:p>" + "<text:s text:c=\"1000\"/>".repeat(32) + "</text:p></table:table-cell></table:table-row>";
        many.append(full.repeat(700)).append("</table:table></office:spreadsheet></office:body></office:document-content>");
        assertEquals("TABLE_TOO_LARGE", assertThrows(BadRequestException.class,
                () -> TableReader.read("x.ods", zip(Map.of("content.xml", many.toString())))).getMessage(), "20 million characters per file");
        String strings = "<sst xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">" + "<si><t>a</t></si>".repeat(1_000_001) + "</sst>";
        assertEquals("TABLE_TOO_LARGE", assertThrows(BadRequestException.class, () -> TableReader.read("x.xlsx", zip(Map.of(
                "xl/workbook.xml", workbook, "xl/_rels/workbook.xml.rels", rels, "xl/styles.xml", styles, "xl/worksheets/sheet1.xml", sheet,
                "xl/sharedStrings.xml", strings)))).getMessage(), "shared strings count against the same budget");

        // A long text repeated by the file costs once per copy, since whatever reads the table writes every copy out:
        // a row of long cells repeated, or one shared string used by hundreds of rows, is refused; a few copies are read.
        String longCell = "<table:table-cell office:value-type=\"string\"><text:p>" + "<text:s text:c=\"1000\"/>".repeat(32) + "</text:p></table:table-cell>";
        String fanned = head.substring(0, head.lastIndexOf("<table:table-row>")) + "<table:table-row table:number-rows-repeated=\"100\">"
                + longCell.repeat(8) + tail;
        assertEquals("TABLE_TOO_LARGE", assertThrows(BadRequestException.class,
                () -> TableReader.read("x.ods", zip(Map.of("content.xml", fanned)))).getMessage(), "repeated rows pay for their text");
        String wide = head.substring(0, head.lastIndexOf("<table:table-row>")) + "<table:table-row table:number-rows-repeated=\"2\">"
                + "<table:table-cell table:number-columns-repeated=\"500\" office:value-type=\"string\"><text:p>"
                + "<text:s text:c=\"1000\"/>".repeat(32) + "</text:p></table:table-cell>" + tail;
        assertEquals("TABLE_TOO_LARGE", assertThrows(BadRequestException.class,
                () -> TableReader.read("x.ods", zip(Map.of("content.xml", wide)))).getMessage(), "repeated cells pay for their text");
        String sharedLong = "<sst xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><si><t>" + "x".repeat(32_000) + "</t></si></sst>";
        java.util.function.IntFunction<String> usingIt = n -> {
            StringBuilder rowsXml = new StringBuilder("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
            for (int r = 1; r <= n; r++) rowsXml.append("<row r=\"").append(r).append("\"><c r=\"A").append(r).append("\" t=\"s\"><v>0</v></c></row>");
            return rowsXml.append("</sheetData></worksheet>").toString();
        };
        assertEquals("TABLE_TOO_LARGE", assertThrows(BadRequestException.class, () -> TableReader.read("x.xlsx", zip(Map.of(
                "xl/workbook.xml", workbook, "xl/_rels/workbook.xml.rels", rels, "xl/styles.xml", styles,
                "xl/worksheets/sheet1.xml", usingIt.apply(700), "xl/sharedStrings.xml", sharedLong)))).getMessage(), "each use of a shared string is paid for");
        assertEquals(50, TableReader.read("x.xlsx", zip(Map.of("xl/workbook.xml", workbook, "xl/_rels/workbook.xml.rels", rels, "xl/styles.xml", styles,
                "xl/worksheets/sheet1.xml", usingIt.apply(50), "xl/sharedStrings.xml", sharedLong))).get(0).rows().size());

        // Nesting is bounded: a few KB of nested tags would otherwise cost the parser seconds and its stack gigabytes.
        String nested = head.substring(0, head.lastIndexOf("<table:table-row>")) + "<table:table-row><table:table-cell office:value-type=\"string\"><text:p>"
                + "<text:span>".repeat(200_000) + "x" + "</text:span>".repeat(200_000) + "</text:p></table:table-cell>" + tail;
        long nestedStarted = System.nanoTime();
        assertEquals("TABLE_UNREADABLE", assertThrows(BadRequestException.class,
                () -> TableReader.read("x.ods", zip(Map.of("content.xml", nested)))).getMessage());
        assertTrue(System.nanoTime() - nestedStarted < 3_000_000_000L, "deep nesting is refused at once");
        String someDepth = head + "<table:table-cell office:value-type=\"string\"><text:p>" + "<text:span>".repeat(100) + "ok"
                + "</text:span>".repeat(100) + "</text:p></table:table-cell>" + tail;
        assertEquals("ok", TableReader.read("x.ods", zip(Map.of("content.xml", someDepth))).get(0).rows().get(0).get(0));

        // Numbers and formats cost no more than their length: a value of a hundred thousand digits stays as written
        // and is refused as a cell, a long one is kept, a format of thousands of «[» is scanned once.
        String digits = "1" + "0".repeat(100_000);
        String hugeNumber = head + "<table:table-cell office:value-type=\"float\" office:value=\"" + digits + "\"/>" + tail;
        long numberStarted = System.nanoTime();
        assertEquals("TABLE_TOO_LARGE", assertThrows(BadRequestException.class,
                () -> TableReader.read("x.ods", zip(Map.of("content.xml", hugeNumber)))).getMessage());
        String longNumber = "1" + "0".repeat(30_000);
        assertEquals(longNumber, TableReader.read("x.ods", zip(Map.of("content.xml",
                head + "<table:table-cell office:value-type=\"float\" office:value=\"" + longNumber + "\"/>" + tail))).get(0).rows().get(0).get(0));
        assertTrue(System.nanoTime() - numberStarted < 3_000_000_000L, "long numbers are not converted digit by digit");
        assertEquals("dd/mm/yy", TableReader.formatLetters("[$-410]DD/MM/YY\" giorni\""));
        assertEquals("", TableReader.formatLetters("[".repeat(200_000)));
        String bracketStyles = "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><numFmts><numFmt numFmtId=\"170\" formatCode=\""
                + "[".repeat(200_000) + "\"/></numFmts><cellXfs><xf numFmtId=\"170\"/></cellXfs></styleSheet>";
        long formatStarted = System.nanoTime();
        TableReader.read("x.xlsx", zip(Map.of("xl/workbook.xml", workbook, "xl/_rels/workbook.xml.rels", rels,
                "xl/styles.xml", bracketStyles, "xl/worksheets/sheet1.xml", sheet)));
        assertTrue(System.nanoTime() - formatStarted < 3_000_000_000L, "a format of brackets is read in one pass");

        String twice = workbook.replace("</sheets>", "<sheet name=\"copia\" sheetId=\"2\" r:id=\"rId1\"/></sheets>");
        assertEquals("TABLE_UNREADABLE", assertThrows(BadRequestException.class, () -> TableReader.read("x.xlsx", zip(Map.of(
                "xl/workbook.xml", twice, "xl/_rels/workbook.xml.rels", rels, "xl/styles.xml", styles, "xl/worksheets/sheet1.xml", sheet))))
                .getMessage(), "two sheets on one part are not read twice");

        byte[] windows = "username;displayName\nnicolo;Nicol\u00f2 F\u00e8\n".getBytes("windows-1252");
        assertEquals(List.of(List.of("username", "displayName"), List.of("nicolo", "Nicol\u00f2 F\u00e8")),
                TableReader.read("soci.csv", windows).get(0).rows(), "a CSV saved by a spreadsheet in the Windows code page keeps its accents");
    }

    @Test
    void aFolderEntryCarryingDataIsRefusedNotInflated() throws Exception {
        String content = "<office:document-content xmlns:office=\"urn:oasis:names:tc:opendocument:xmlns:office:1.0\" "
                + "xmlns:table=\"urn:oasis:names:tc:opendocument:xmlns:table:1.0\"><office:body><office:spreadsheet>"
                + "<table:table table:name=\"Foglio\"/></office:spreadsheet></office:body></office:document-content>";
        // A folder is never read; were its data skipped instead, 2 MB of upload would unpack 2 GB.
        assertEquals("TABLE_UNREADABLE", assertThrows(BadRequestException.class,
                () -> TableReader.read("x.ods", zip(Map.of("d/", "0".repeat(1_000_000), "content.xml", content)))).getMessage());
    }

    private static byte[] resource(String path) throws IOException {
        try (InputStream in = TableReaderTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return in.readAllBytes();
        }
    }

    private static byte[] zip(Map<String, String> entries) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Map.Entry<String, String> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }
}
