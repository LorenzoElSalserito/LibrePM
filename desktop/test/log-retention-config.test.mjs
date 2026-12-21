import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const xml = readFileSync(new URL("../../src/main/resources/logback-spring.xml", import.meta.url), "utf8");

test("backend keeps librepm.log for diagnostics, adds an errors-only file and retains 30 days within 300 MB", () => {
    assert.match(xml, /<file>\$\{LOG_FILE:-\$\{LOG_DIR\}\/librepm\.log\}<\/file>/);
    assert.match(xml, /<file>\$\{LOG_DIR\}\/librepm-errors\.log<\/file>\s*<filter class="ch\.qos\.logback\.classic\.filter\.ThresholdFilter"><level>ERROR<\/level>/);
    assert.equal(xml.match(/<maxHistory>30<\/maxHistory>/g)?.length, 2);
    assert.equal(xml.match(/<totalSizeCap>300MB<\/totalSizeCap>/g)?.length, 2);
    assert.equal(xml.match(/<fileNamePattern>\$\{LOG_DIR\}\/archived\//g)?.length, 2);
});
