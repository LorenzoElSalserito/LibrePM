package com.lorenzodm.librepm.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

/**
 * The fonts of every PDF the app makes, embedded so a document looks the same on any computer: Outfit, the app's own
 * font, and Noto Sans only for the letters Outfit does not have (Greek and Cyrillic), so names and titles in those
 * alphabets print instead of turning into placeholders.
 */
public final class PdfFonts {

    /** The CSS font-family to give the body of a document. */
    public static final String FAMILY = "Outfit, 'Noto Sans'";

    private PdfFonts() {
    }

    public static void register(PdfRendererBuilder builder) {
        add(builder, "fonts/Outfit-400.ttf", "Outfit", 400);
        add(builder, "fonts/Outfit-600.ttf", "Outfit", 600);
        // Plain "bold" in a style sheet asks for 700: Outfit's heaviest weight here answers for it.
        add(builder, "fonts/Outfit-600.ttf", "Outfit", 700);
        add(builder, "fonts/NotoSans-400.ttf", "Noto Sans", 400);
        add(builder, "fonts/NotoSans-700.ttf", "Noto Sans", 600);
        add(builder, "fonts/NotoSans-700.ttf", "Noto Sans", 700);
    }

    private static void add(PdfRendererBuilder builder, String path, String family, int weight) {
        builder.useFont(() -> open(path), family, weight, PdfRendererBuilder.FontStyle.NORMAL, true);
    }

    private static InputStream open(String path) {
        try {
            return new ClassPathResource(path).getInputStream();
        } catch (IOException e) {
            throw new UncheckedIOException("Font missing: " + path, e);
        }
    }
}
