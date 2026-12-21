package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.BadRequestException;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Tables from the files people keep them in: CSV (RFC 4180, fields over several lines, comma or semicolon), ODS and
 * XLSX, read with the JDK alone. Every cell comes back as text: numbers without a trailing «.0», dates as ISO
 * («2026-12-16»), booleans as TRUE/FALSE. Spreadsheets are read defensively: a ZIP with a bounded number and size of
 * entries, XML without DTDs or external entities, repeated empty rows and columns never expanded, and one budget of
 * cells and characters for the whole file, all sheets together, checked before a repeated row or column is written
 * out; a cell holds at most {@value #MAX_CELL_CHARS} characters. Trailing empty cells and rows are dropped. Errors are
 * {@code TABLE_*} codes.
 */
public final class TableReader {

    public record Sheet(String name, List<List<String>> rows) { }

    static final int MAX_ROWS = 50_000;
    static final int MAX_COLUMNS = 512;
    /** Cells of the whole file, every sheet together; an empty row counts as one. */
    static final long MAX_CELLS = 1_000_000;
    /** Characters of one cell (the most a spreadsheet program keeps) and of the whole file, every sheet together. */
    static final int MAX_CELL_CHARS = 32_767;
    static final long MAX_CHARS = 20_000_000;
    private static final int MAX_SHEETS = 64;
    /** Longer numbers are kept as written: converting them costs time that grows with the square of their length. */
    private static final int MAX_NUMBER_CHARS = 100;
    static final int MAX_XML_DEPTH = 256;
    private static final String BOM = "\uFEFF";
    private static final int MAX_ENTRIES = 2_000;
    private static final long MAX_ENTRY_BYTES = 40L * 1024 * 1024;
    private static final long MAX_TOTAL_BYTES = 80L * 1024 * 1024;

    private TableReader() { }

    /** What a file may still produce: a few bytes of repetitions must not become gigabytes of cells. */
    private static final class Budget {
        private long left = MAX_CELLS;
        private long chars = MAX_CHARS;

        void take(long cells) {
            left -= Math.max(1, cells);
            if (left < 0) throw new BadRequestException("TABLE_TOO_LARGE");
        }

        /** The text of a cell as it is read: a few bytes of {@code text:s} must not become gigabytes of spaces. */
        void text(long length) {
            chars -= length;
            if (chars < 0) throw new BadRequestException("TABLE_TOO_LARGE");
        }
    }

    /** Appends to a cell being read, refusing a cell longer than any spreadsheet program writes. */
    private static void append(StringBuilder cell, CharSequence text) {
        if (cell.length() + text.length() > MAX_CELL_CHARS) throw new BadRequestException("TABLE_TOO_LARGE");
        cell.append(text);
    }

    /** The sheets of a file, recognised by its content (ZIP spreadsheets) or else read as CSV text. */
    public static List<Sheet> read(String fileName, byte[] data) {
        if (data == null || data.length == 0) throw new BadRequestException("TABLE_EMPTY");
        String name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        boolean zip = data.length > 3 && data[0] == 'P' && data[1] == 'K' && data[2] == 3 && data[3] == 4;
        if (!zip) {
            if (name.endsWith(".ods") || name.endsWith(".xlsx")) throw new BadRequestException("TABLE_UNREADABLE");
            return List.of(new Sheet(baseName(fileName), csv(text(data), new Budget())));
        }
        Map<String, byte[]> entries = unzip(data);
        if (entries.containsKey("content.xml")) return ods(entries.get("content.xml"), new Budget());
        if (entries.containsKey("xl/workbook.xml")) return xlsx(entries, new Budget());
        throw new BadRequestException("TABLE_UNSUPPORTED");
    }

    // ---------- CSV

    /** UTF-8 when the bytes are valid UTF-8; otherwise the Windows code page spreadsheet programs save CSV in. */
    private static String text(byte[] data) {
        try {
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(data)).toString();
        } catch (CharacterCodingException e) {
            Charset windows = Charset.isSupported("windows-1252") ? Charset.forName("windows-1252") : StandardCharsets.ISO_8859_1;
            return new String(data, windows);
        }
    }

    /** RFC 4180 rows: quoted fields may hold separators, quotes («""») and line breaks; «;» when the header has more of it. */
    public static List<List<String>> csv(String text) {
        return csv(text, new Budget());
    }

    private static List<List<String>> csv(String text, Budget budget) {
        String content = text.startsWith(BOM) ? text.substring(1) : text;
        int firstBreak = content.indexOf('\n');
        String header = firstBreak < 0 ? content : content.substring(0, firstBreak);
        char separator = count(header, ';') > count(header, ',') ? ';' : ',';
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    field.append(c);
                }
                if (field.length() > MAX_CELL_CHARS) throw new BadRequestException("TABLE_TOO_LARGE");
            } else if (c == '"' && field.isEmpty()) {
                quoted = true;
            } else if (c == separator) {
                row.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < content.length() && content.charAt(i + 1) == '\n') i++;
                row.add(field.toString());
                field.setLength(0);
                addRow(rows, row, budget);
                row = new ArrayList<>();
            } else {
                field.append(c);
                if (field.length() > MAX_CELL_CHARS) throw new BadRequestException("TABLE_TOO_LARGE");
            }
        }
        if (!field.isEmpty() || !row.isEmpty()) {
            row.add(field.toString());
            addRow(rows, row, budget);
        }
        return trimRows(rows);
    }

    private static void addRow(List<List<String>> rows, List<String> row, Budget budget) {
        if (rows.size() >= MAX_ROWS) throw new BadRequestException("TABLE_TOO_LARGE");
        if (row.size() > MAX_COLUMNS) throw new BadRequestException("TABLE_TOO_LARGE");
        budget.take(row.size());
        rows.add(trimCells(row));
    }

    // ---------- ODS

    private static List<Sheet> ods(byte[] content, Budget budget) {
        List<Sheet> sheets = new ArrayList<>();
        try {
            XMLStreamReader xml = xml(content);
            List<List<String>> rows = null;
            String sheetName = null;
            List<String> row = null;
            int pendingRows = 0;
            while (xml.hasNext()) {
                int event = xml.next();
                if (event == XMLStreamConstants.START_ELEMENT) {
                    switch (xml.getLocalName()) {
                        case "table" -> {
                            if (sheets.size() >= MAX_SHEETS) throw new BadRequestException("TABLE_TOO_LARGE");
                            sheetName = attribute(xml, "name");
                            rows = new ArrayList<>();
                            pendingRows = 0;
                        }
                        case "table-row" -> {
                            if (rows == null) break;
                            int repeated = positive(attribute(xml, "number-rows-repeated"));
                            row = readOdsRow(xml, budget);
                            if (row.isEmpty()) {
                                pendingRows = Math.min(pendingRows + repeated, MAX_ROWS + 1);
                            } else {
                                // Empty rows count only when something follows them. The budget is checked before
                                // anything is written out, the text of every copy included.
                                budget.take(pendingRows + (long) repeated * row.size());
                                budget.text(row.stream().mapToLong(String::length).sum() * (repeated - 1L));
                                if (rows.size() + pendingRows + repeated > MAX_ROWS) throw new BadRequestException("TABLE_TOO_LARGE");
                                for (int i = 0; i < pendingRows; i++) rows.add(new ArrayList<>());
                                pendingRows = 0;
                                if (row.size() > MAX_COLUMNS) throw new BadRequestException("TABLE_TOO_LARGE");
                                List<String> cells = trimCells(row);
                                for (int i = 0; i < repeated; i++) rows.add(new ArrayList<>(cells));
                            }
                        }
                        default -> { }
                    }
                } else if (event == XMLStreamConstants.END_ELEMENT && "table".equals(xml.getLocalName()) && rows != null) {
                    sheets.add(new Sheet(sheetName, trimRows(rows)));
                    rows = null;
                }
            }
        } catch (XMLStreamException e) {
            throw new BadRequestException("TABLE_UNREADABLE");
        }
        return sheets;
    }

    /** One row, the reader positioned on its start; consumes up to its end. */
    private static List<String> readOdsRow(XMLStreamReader xml, Budget budget) throws XMLStreamException {
        List<String> cells = new ArrayList<>();
        int pendingEmpty = 0;
        int depth = 1;
        while (depth > 0) {
            int event = xml.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                String name = xml.getLocalName();
                if ("table-cell".equals(name) || "covered-table-cell".equals(name)) {
                    int repeated = positive(attribute(xml, "number-columns-repeated"));
                    String value = odsCell(xml);
                    // Every copy is paid for: what reads the table writes each one out.
                    budget.text((long) value.length() * repeated);
                    if (value.isEmpty()) {
                        pendingEmpty = Math.min(pendingEmpty + repeated, MAX_COLUMNS + 1);
                    } else {
                        if (cells.size() + pendingEmpty + repeated > MAX_COLUMNS) throw new BadRequestException("TABLE_TOO_LARGE");
                        for (int i = 0; i < pendingEmpty; i++) cells.add("");
                        pendingEmpty = 0;
                        for (int i = 0; i < repeated; i++) cells.add(value);
                    }
                } else {
                    depth++;
                }
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                depth--;
            }
        }
        return cells;
    }

    /** A cell's value, the reader on its start; consumes up to its end. */
    private static String odsCell(XMLStreamReader xml) throws XMLStreamException {
        String type = attribute(xml, "value-type");
        // A typed value is held to the same length as any cell before it is converted.
        for (String name : List.of("value", "date-value")) {
            String raw = attribute(xml, name);
            if (raw != null && raw.length() > MAX_CELL_CHARS) throw new BadRequestException("TABLE_TOO_LARGE");
        }
        String typed = switch (type == null ? "" : type) {
            case "float", "percentage", "currency" -> number(attribute(xml, "value"));
            case "date" -> date(attribute(xml, "date-value"));
            case "boolean" -> "true".equalsIgnoreCase(attribute(xml, "boolean-value")) ? "TRUE" : "FALSE";
            default -> null;
        };
        StringBuilder text = new StringBuilder();
        int paragraphs = 0;
        int depth = 1;
        while (depth > 0) {
            int event = xml.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                depth++;
                switch (xml.getLocalName()) {
                    case "p" -> { if (paragraphs++ > 0) append(text, "\n"); }
                    case "s" -> append(text, " ".repeat(Math.min(positive(attribute(xml, "c")), 1000)));
                    case "tab" -> append(text, "\t");
                    case "line-break" -> append(text, "\n");
                    case "annotation" -> { skip(xml); depth--; }
                    default -> { }
                }
            } else if (event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.CDATA) {
                append(text, xml.getText());
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                depth--;
            }
        }
        return typed != null ? typed : text.toString();
    }

    // ---------- XLSX

    private static List<Sheet> xlsx(Map<String, byte[]> entries, Budget budget) {
        try {
            List<String> shared = sharedStrings(entries.get("xl/sharedStrings.xml"), budget);
            Set<Integer> dateStyles = dateStyles(entries.get("xl/styles.xml"));
            Map<String, String> targets = new HashMap<>();
            byte[] rels = entries.get("xl/_rels/workbook.xml.rels");
            if (rels != null) {
                XMLStreamReader xml = xml(rels);
                while (xml.hasNext()) {
                    if (xml.next() == XMLStreamConstants.START_ELEMENT && "Relationship".equals(xml.getLocalName())) {
                        String target = attribute(xml, "Target");
                        if (target != null) targets.put(attribute(xml, "Id"), target.startsWith("/") ? target.substring(1) : "xl/" + target);
                    }
                }
            }
            List<Sheet> sheets = new ArrayList<>();
            Set<String> read = new HashSet<>();
            XMLStreamReader workbook = xml(entries.get("xl/workbook.xml"));
            while (workbook.hasNext()) {
                if (workbook.next() == XMLStreamConstants.START_ELEMENT && "sheet".equals(workbook.getLocalName())) {
                    if (sheets.size() >= MAX_SHEETS) throw new BadRequestException("TABLE_TOO_LARGE");
                    String target = targets.get(attribute(workbook, "id"));
                    byte[] sheet = target == null ? null : entries.get(target);
                    if (sheet == null) continue;
                    // Two sheets on the same part would read it twice: a spreadsheet program never writes that.
                    if (!read.add(target)) throw new BadRequestException("TABLE_UNREADABLE");
                    sheets.add(new Sheet(attribute(workbook, "name"), xlsxRows(sheet, shared, dateStyles, budget)));
                }
            }
            return sheets;
        } catch (XMLStreamException e) {
            throw new BadRequestException("TABLE_UNREADABLE");
        }
    }

    private static List<List<String>> xlsxRows(byte[] sheet, List<String> shared, Set<Integer> dateStyles, Budget budget) throws XMLStreamException {
        List<List<String>> rows = new ArrayList<>();
        XMLStreamReader xml = xml(sheet);
        List<String> row = null;
        while (xml.hasNext()) {
            int event = xml.next();
            if (event == XMLStreamConstants.START_ELEMENT && "row".equals(xml.getLocalName())) {
                int number = positive(attribute(xml, "r"));
                if (number > MAX_ROWS) throw new BadRequestException("TABLE_TOO_LARGE");
                row = new ArrayList<>();
                // Rows may be skipped in the file: empty rows before this one keep its place.
                if (rows.size() < number - 1) budget.take(number - 1 - rows.size());
                while (rows.size() < number - 1) rows.add(new ArrayList<>());
            } else if (event == XMLStreamConstants.START_ELEMENT && "c".equals(xml.getLocalName()) && row != null) {
                int column = column(attribute(xml, "r"), row.size());
                if (column >= MAX_COLUMNS) throw new BadRequestException("TABLE_TOO_LARGE");
                // A shared string is paid for at every cell that uses it: one string can fill a thousand rows.
                String value = xlsxCell(xml, shared, dateStyles);
                budget.text(value.length());
                if (!value.isEmpty()) {
                    while (row.size() < column) row.add("");
                    if (row.size() == column) row.add(value); else row.set(column, value);
                }
            } else if (event == XMLStreamConstants.END_ELEMENT && "row".equals(xml.getLocalName()) && row != null) {
                addRow(rows, row, budget);
                row = null;
            }
        }
        return trimRows(rows);
    }

    private static String xlsxCell(XMLStreamReader xml, List<String> shared, Set<Integer> dateStyles) throws XMLStreamException {
        String type = attribute(xml, "t");
        String style = attribute(xml, "s");
        String value = null;
        StringBuilder inline = new StringBuilder();
        int depth = 1;
        while (depth > 0) {
            int event = xml.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                depth++;
                if ("v".equals(xml.getLocalName())) {
                    value = xml.getElementText();
                    if (value.length() > MAX_CELL_CHARS) throw new BadRequestException("TABLE_TOO_LARGE");
                    depth--;
                } else if ("t".equals(xml.getLocalName())) {
                    append(inline, xml.getElementText());
                    depth--;
                }
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                depth--;
            }
        }
        if ("inlineStr".equals(type)) return inline.toString();
        if (value == null) return "";
        return switch (type == null ? "n" : type) {
            case "s" -> {
                int at = index(value);
                yield at >= 0 && at < shared.size() ? shared.get(at) : "";
            }
            case "b" -> "1".equals(value.strip()) ? "TRUE" : "FALSE";
            case "str", "e" -> value;
            default -> dateStyles.contains(index(style)) ? serialDate(value) : number(value);
        };
    }

    private static List<String> sharedStrings(byte[] data, Budget budget) throws XMLStreamException {
        List<String> strings = new ArrayList<>();
        if (data == null) return strings;
        XMLStreamReader xml = xml(data);
        StringBuilder current = null;
        while (xml.hasNext()) {
            int event = xml.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                switch (xml.getLocalName()) {
                    case "si" -> current = new StringBuilder();
                    case "t" -> { if (current != null) append(current, xml.getElementText()); }
                    case "rPh" -> skip(xml);
                    default -> { }
                }
            } else if (event == XMLStreamConstants.END_ELEMENT && "si".equals(xml.getLocalName()) && current != null) {
                // Each string counts as a cell and as its text, whether or not a cell uses it.
                budget.take(1);
                budget.text(current.length());
                strings.add(current.toString());
                current = null;
            }
        }
        return strings;
    }

    /** Indexes of the cell styles that show a date: built-in formats 14–22 and 45–47, or a custom format with days or years. */
    private static Set<Integer> dateStyles(byte[] data) throws XMLStreamException {
        Set<Integer> styles = new HashSet<>();
        if (data == null) return styles;
        Set<Integer> dateFormats = new HashSet<>(List.of(14, 15, 16, 17, 18, 19, 20, 21, 22, 45, 46, 47));
        XMLStreamReader xml = xml(data);
        boolean inCellXfs = false;
        int index = 0;
        while (xml.hasNext()) {
            int event = xml.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                switch (xml.getLocalName()) {
                    case "numFmt" -> {
                        String code = formatLetters(attribute(xml, "formatCode"));
                        if (code.contains("d") || code.contains("y")) dateFormats.add(index(attribute(xml, "numFmtId")));
                    }
                    case "cellXfs" -> inCellXfs = true;
                    case "xf" -> {
                        if (inCellXfs) {
                            String id = attribute(xml, "numFmtId");
                            if (dateFormats.contains(index(id))) styles.add(index);
                            index++;
                        }
                    }
                    default -> { }
                }
            } else if (event == XMLStreamConstants.END_ELEMENT && "cellXfs".equals(xml.getLocalName())) {
                inCellXfs = false;
            }
        }
        return styles;
    }

    /** «AB12» → 27; without a reference the next column. */
    private static int column(String reference, int next) {
        if (reference == null) return next;
        int column = 0;
        int i = 0;
        while (i < reference.length() && Character.isLetter(reference.charAt(i))) {
            column = column * 26 + (Character.toUpperCase(reference.charAt(i)) - 'A' + 1);
            if (column > MAX_COLUMNS) return MAX_COLUMNS;
            i++;
        }
        return i == 0 ? next : column - 1;
    }

    // ---------- shared

    private static Map<String, byte[]> unzip(byte[] data) {
        Map<String, byte[]> entries = new HashMap<>();
        long total = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(data))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entries.size() >= MAX_ENTRIES) throw new BadRequestException("TABLE_TOO_LARGE");
                // A folder is never read, but its data would still be inflated to reach the next entry.
                if (entry.isDirectory()) {
                    if (zip.read() != -1) throw new BadRequestException("TABLE_UNREADABLE");
                    continue;
                }
                byte[] bytes = zip.readNBytes((int) MAX_ENTRY_BYTES + 1);
                if (bytes.length > MAX_ENTRY_BYTES || (total += bytes.length) > MAX_TOTAL_BYTES) throw new BadRequestException("TABLE_TOO_LARGE");
                entries.put(entry.getName(), bytes);
            }
        } catch (IOException | IllegalArgumentException e) {
            // IllegalArgumentException: an entry name that is not valid in the archive's encoding.
            throw new BadRequestException("TABLE_UNREADABLE");
        }
        return entries;
    }

    /** A streaming reader that never loads a DTD or resolves an entity. */
    private static XMLStreamReader xml(byte[] data) throws XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        factory.setProperty(XMLInputFactory.IS_REPLACING_ENTITY_REFERENCES, false);
        factory.setProperty(XMLInputFactory.IS_NAMESPACE_AWARE, true);
        factory.setProperty(XMLInputFactory.IS_COALESCING, true);
        // Spreadsheet parts nest a dozen levels; a few KB of nested tags would otherwise cost the parser seconds of CPU
        // and its element stack gigabytes. Deeper files are unreadable.
        factory.setProperty("jdk.xml.maxElementDepth", MAX_XML_DEPTH);
        InputStream in = new ByteArrayInputStream(data);
        return factory.createXMLStreamReader(in);
    }

    private static void skip(XMLStreamReader xml) throws XMLStreamException {
        int depth = 1;
        while (depth > 0) {
            int event = xml.next();
            if (event == XMLStreamConstants.START_ELEMENT) depth++;
            else if (event == XMLStreamConstants.END_ELEMENT) depth--;
        }
    }

    private static String attribute(XMLStreamReader xml, String localName) {
        for (int i = 0; i < xml.getAttributeCount(); i++) {
            if (localName.equals(xml.getAttributeLocalName(i))) return xml.getAttributeValue(i);
        }
        return null;
    }

    /** A repetition count, never more than any limit it is checked against, so sums of them cannot overflow. */
    private static int positive(String value) {
        if (value == null || value.isBlank()) return 1;
        if (value.length() > MAX_NUMBER_CHARS) return MAX_ROWS + 1;
        try {
            return Math.min(Math.max(1, Integer.parseInt(value.strip())), MAX_ROWS + 1);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    /** A zero-based index, or -1 when absent or not a number. */
    private static int index(String value) {
        // No index is that long; parsing one would copy it into the error message.
        if (value == null || value.length() > MAX_NUMBER_CHARS) return -1;
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * The letters of a number format outside quoted text and {@code [...]} sections (colours, locales, conditions),
     * in one pass: a format made of thousands of «[» costs no more than its length.
     */
    static String formatLetters(String code) {
        if (code == null) return "";
        StringBuilder out = new StringBuilder();
        char closing = 0;
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            if (closing != 0) {
                if (c == closing) closing = 0;
            } else if (c == '"') {
                closing = '"';
            } else if (c == '[') {
                closing = ']';
            } else {
                out.append(Character.toLowerCase(c));
            }
        }
        return out.toString();
    }

    private static String number(String value) {
        if (value == null) return "";
        if (value.strip().length() > MAX_NUMBER_CHARS) return value.strip();
        try {
            BigDecimal number = new BigDecimal(value.strip()).stripTrailingZeros();
            // 1E999999999 would be written out digit by digit: such a value stays as it is in the file.
            if (Math.abs(number.scale()) > 64 || number.precision() > 64) return value;
            return number.scale() < 0 ? number.setScale(0).toPlainString() : number.toPlainString();
        } catch (NumberFormatException e) {
            return value;
        }
    }

    private static String date(String value) {
        if (value == null) return "";
        return value.length() >= 10 && value.substring(10).matches("(T00:00(:00(\\.0+)?)?)?") ? value.substring(0, 10) : value;
    }

    /** Excel's day number (1900 system) as an ISO date, or a date and time when it has a fraction. */
    private static String serialDate(String value) {
        if (value.strip().length() > MAX_NUMBER_CHARS) return value.strip();
        try {
            double serial = Double.parseDouble(value.strip());
            LocalDateTime when = LocalDate.of(1899, 12, 30).atStartOfDay().plusSeconds(Math.round(serial * 86_400));
            return when.toLocalTime().toSecondOfDay() == 0 ? when.toLocalDate().toString() : when.toString();
        } catch (NumberFormatException | DateTimeException | ArithmeticException e) {
            return value;
        }
    }

    private static List<String> trimCells(List<String> row) {
        int end = row.size();
        while (end > 0 && row.get(end - 1).isEmpty()) end--;
        return new ArrayList<>(row.subList(0, end));
    }

    private static List<List<String>> trimRows(List<List<String>> rows) {
        int end = rows.size();
        while (end > 0 && rows.get(end - 1).isEmpty()) end--;
        return new ArrayList<>(rows.subList(0, end));
    }

    private static long count(String text, char c) {
        return text.chars().filter(ch -> ch == c).count();
    }

    private static String baseName(String fileName) {
        if (fileName == null || fileName.isBlank()) return "";
        String name = fileName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }
}
