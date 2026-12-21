package com.lorenzodm.librepm.service.report;

import java.io.BufferedWriter;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Entries of the ZIP packages behind ODS and XLSX, written as text straight into the archive. */
final class ZipParts {

    interface Body {
        void write(Writer out) throws IOException;
    }

    private ZipParts() {
    }

    static void text(ZipOutputStream zip, String name, Body body) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        Writer out = new BufferedWriter(new OutputStreamWriter(new FilterOutputStream(zip) {
            @Override public void write(byte[] b, int off, int len) throws IOException { zip.write(b, off, len); }
            @Override public void close() { }
        }, StandardCharsets.UTF_8));
        body.write(out);
        out.flush();
        zip.closeEntry();
    }

    /** An entry kept uncompressed, as the OpenDocument {@code mimetype} must be. */
    static void stored(ZipOutputStream zip, String name, String content) throws IOException {
        byte[] bytes = content.getBytes(StandardCharsets.US_ASCII);
        ZipEntry entry = new ZipEntry(name);
        entry.setMethod(ZipEntry.STORED);
        entry.setSize(bytes.length);
        entry.setCompressedSize(bytes.length);
        CRC32 crc = new CRC32();
        crc.update(bytes);
        entry.setCrc(crc.getValue());
        zip.putNextEntry(entry);
        zip.write(bytes);
        zip.closeEntry();
    }
}
