import { test } from "node:test";
import assert from "node:assert/strict";
import { baselineDates, dayRanges, draggedDates, lagDays } from "../src/utils/gantt-dates.js";
import { exportFileName, pdfWithImage } from "../src/utils/chart-export.js";

test("a moved bar keeps the times of day the task had", () => {
    const saved = { plannedStart: "2027-03-01T08:30:00", plannedFinish: "2027-03-03T18:15:00" };
    // The chart reports the last second of the bar's last day.
    assert.deepEqual(draggedDates(saved, new Date(2027, 2, 8), new Date(2027, 2, 10, 23, 59, 59)),
        { plannedStart: "2027-03-08T08:30:00", plannedFinish: "2027-03-10T18:15:00" });
});

test("a bar drawn from inferred dates gets the working day's hours", () => {
    assert.deepEqual(draggedDates({ plannedStart: null, plannedFinish: null }, new Date(2027, 2, 8), new Date(2027, 2, 8, 23, 59, 59)),
        { plannedStart: "2027-03-08T09:00:00", plannedFinish: "2027-03-08T17:00:00" });
    assert.deepEqual(draggedDates({ plannedStart: "2027-03-01T10:00" }, new Date(2027, 2, 9), new Date(2027, 2, 8)),
        { plannedStart: "2027-03-09T10:00:00", plannedFinish: "2027-03-09T17:00:00" });
});

test("a baseline gives the approved dates of each task", () => {
    const dates = baselineDates({ taskSnapshots: [
        { taskId: "a", plannedStart: "2027-03-01T09:00:00", plannedFinish: "2027-03-03T17:00:00" },
        { taskId: null, plannedStart: "x", plannedFinish: "y" },
    ] });
    assert.deepEqual([...dates.keys()], ["a"]);
    assert.deepEqual(dates.get("a"), { start: "2027-03-01T09:00:00", finish: "2027-03-03T17:00:00" });
    assert.equal(baselineDates(null).size, 0);
});

test("lag is shown in working days of eight hours, lead as a negative lag", () => {
    assert.equal(lagDays({ lag: 960 }), 2);
    assert.equal(lagDays({ lag: 0, lead: 480 }), -1);
    assert.equal(lagDays({}), 0);
});

test("the PDF holds one landscape A4 page with the image and a valid cross-reference table", () => {
    const jpeg = new Uint8Array([0xff, 0xd8, 0xff, 0xe0, 1, 2, 3, 0xff, 0xd9]);
    const pdf = pdfWithImage(jpeg, 1600, 400);
    const text = new TextDecoder("latin1").decode(pdf);
    assert.ok(text.startsWith("%PDF-1.4\n"));
    assert.ok(text.trimEnd().endsWith("%%EOF"));
    assert.match(text, /\/MediaBox \[0 0 842 595\]/);
    assert.match(text, /\/Width 1600 \/Height 400 .*\/Filter \/DCTDecode \/Length 9/);
    // Every object starts where the table says, and the table where startxref says.
    const startxref = Number(/startxref\n(\d+)/.exec(text)[1]);
    assert.ok(text.startsWith("xref\n0 6\n", startxref));
    const offsets = text.slice(startxref).split("\n").slice(3, 8).map((line) => Number(line.slice(0, 10)));
    offsets.forEach((offset, index) => assert.ok(text.startsWith(`${index + 1} 0 obj`, offset), `object ${index + 1}`));
    // The image keeps its proportions inside the 24 pt margin.
    const [width, height] = /q ([\d.]+) 0 0 ([\d.]+)/.exec(text).slice(1).map(Number);
    assert.equal(width, 794);
    assert.equal(height, 198.5);
});

test("export file names carry the project and the date, without characters a file system refuses", () => {
    const day = new Date(2027, 2, 5);
    assert.equal(exportFileName("Città / Nuova: sede", "gantt", "png", day), "citta-nuova-sede-gantt-2027-03-05.png");
    assert.equal(exportFileName("", "gantt", "pdf", day), "librepm-gantt-2027-03-05.pdf");
});

test("a long chart asks for its days off in ranges the server accepts, none missing and none twice", () => {
    assert.deepEqual(dayRanges("2026-11-15", "2026-12-31"), [["2026-11-15", "2026-12-31"]]);
    const ranges = dayRanges("2026-11-15", "2032-04-12");
    assert.equal(ranges[0][0], "2026-11-15");
    assert.equal(ranges.at(-1)[1], "2032-04-12");
    const day = (value) => Date.parse(value) / 86400000;
    ranges.forEach(([first, last], index) => {
        assert.ok(day(last) - day(first) <= 1100);
        if (index) assert.equal(day(first), day(ranges[index - 1][1]) + 1);
    });
});
