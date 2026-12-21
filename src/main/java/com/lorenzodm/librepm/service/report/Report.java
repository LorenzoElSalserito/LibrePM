package com.lorenzodm.librepm.service.report;

import com.lorenzodm.librepm.api.exception.BadRequestException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A report as every output writes it: a title, facts (label and value) and sections, each a table whose columns
 * declare the kind of their cells. Numbers, money, percentages and dates stay typed until a writer formats them.
 * Limits keep a report within what spreadsheet programs open: rows, sections and cells.
 */
public record Report(String title, List<Fact> facts, List<Section> sections, Notice notice) {

    public static final int MAX_SECTIONS = 32;
    public static final int MAX_COLUMNS = 64;
    public static final int MAX_ROWS = 50_000;
    public static final long MAX_CELLS = 1_000_000;

    /** What a column holds. PERCENT holds percentage points (85 means 85 %); MONEY carries the column's currency. */
    public enum Kind { TEXT, INTEGER, DECIMAL, HOURS, MONEY, PERCENT, DATE }

    /**
     * The notice the spreadsheets carry at the end of their first sheet, as the other app of the suite does: who and what
     * the document is about, when it was made, and the clause that asks to check it before sending it on. Null: none.
     */
    public record Notice(String heading, List<Fact> facts, String clause) {
        public Notice {
            Objects.requireNonNull(heading, "heading");
            Objects.requireNonNull(clause, "clause");
            facts = List.copyOf(facts);
        }
    }

    public Report(String title, List<Fact> facts, List<Section> sections) {
        this(title, facts, sections, null);
    }

    public Report withNotice(Notice added) {
        return new Report(title, facts, sections, added);
    }

    public record Fact(String label, String value) {
    }

    public record Column(String header, Kind kind, String currency) {
        public Column {
            Objects.requireNonNull(header, "header");
            Objects.requireNonNull(kind, "kind");
            if (kind == Kind.MONEY && (currency == null || !currency.matches("[A-Z]{3}"))) {
                throw new IllegalArgumentException("A money column needs an ISO 4217 currency");
            }
        }

        public static Column text(String header) { return new Column(header, Kind.TEXT, null); }
        public static Column of(String header, Kind kind) { return new Column(header, kind, null); }
        public static Column money(String header, String currency) { return new Column(header, Kind.MONEY, currency); }
    }

    /** A table: every row has one cell per column; a cell is null, a String (TEXT), a Number or a LocalDate (DATE). */
    public record Section(String title, List<Column> columns, List<List<Object>> rows) {
        public Section {
            Objects.requireNonNull(title, "title");
            columns = List.copyOf(columns);
            List<List<Object>> copied = new ArrayList<>(rows.size());
            for (List<Object> row : rows) copied.add(Collections.unmodifiableList(new ArrayList<>(row)));
            rows = Collections.unmodifiableList(copied);
        }
    }

    public Report {
        Objects.requireNonNull(title, "title");
        facts = List.copyOf(facts);
        sections = List.copyOf(sections);
        if (sections.size() > MAX_SECTIONS) throw new BadRequestException("REPORT_TOO_LARGE");
        long cells = 0;
        for (Section section : sections) {
            if (section.columns().isEmpty() || section.columns().size() > MAX_COLUMNS) throw new IllegalArgumentException("Columns: 1 to " + MAX_COLUMNS);
            if (section.rows().size() > MAX_ROWS) throw new BadRequestException("REPORT_TOO_LARGE");
            cells += (long) section.rows().size() * section.columns().size();
            if (cells > MAX_CELLS) throw new BadRequestException("REPORT_TOO_LARGE");
            for (List<Object> row : section.rows()) {
                if (row.size() != section.columns().size()) throw new IllegalArgumentException("Every row needs one cell per column");
                for (int i = 0; i < row.size(); i++) check(section.columns().get(i), row.get(i));
            }
        }
    }

    private static void check(Column column, Object cell) {
        if (cell == null) return;
        boolean fits = switch (column.kind()) {
            case TEXT -> cell instanceof String;
            case DATE -> cell instanceof LocalDate;
            default -> cell instanceof Number number && Double.isFinite(number.doubleValue());
        };
        if (!fits) throw new IllegalArgumentException("Cell " + cell.getClass().getSimpleName() + " in a " + column.kind() + " column");
    }
}
