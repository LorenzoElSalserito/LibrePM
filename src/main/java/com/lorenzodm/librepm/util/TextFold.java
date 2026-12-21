package com.lorenzodm.librepm.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Text as search compares it: lower case and without accents, so «Über», «uber» and «ÜBER» match, as they do under
 * MariaDB's {@code utf8mb4_unicode_ci}. SQLite's own {@code lower()} only knows ASCII. Letters that carry no separable
 * accent are written in Latin letters too ({@link #LETTERS}), so «lodz» finds «Łódź» and «strasse» finds «Straße»;
 * MariaDB's collation does not do that, so there the same replacements run in SQL ({@link #sql}).
 */
public final class TextFold {

    /** The name of the SQL function that folds a column the same way (see {@code SearchTextFunctions}). */
    public static final String SQL_FUNCTION = "librepm_fold";

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");

    /** Lower-case letters without a decomposition, and what they are written as: Polish, Croatian, Nordic, German, Turkish. */
    static final String[][] LETTERS = {
            {"ł", "l"}, {"đ", "d"}, {"ð", "d"}, {"ø", "o"}, {"ħ", "h"}, {"ŧ", "t"}, {"ı", "i"},
            {"ß", "ss"}, {"æ", "ae"}, {"œ", "oe"}, {"þ", "th"},
    };

    private TextFold() {
    }

    public static String fold(String text) {
        if (text == null) return null;
        String folded = MARKS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
        for (String[] letter : LETTERS) folded = folded.replace(letter[0], letter[1]);
        return folded;
    }

    /**
     * SQL that folds {@code column} on a database whose collation already ignores case and accents: lower case, then
     * {@link #LETTERS}. The letters are constants of this class, never user input.
     */
    public static String sql(String column) {
        String folded = "lower(" + column + ")";
        for (String[] letter : LETTERS) folded = "replace(" + folded + ", '" + letter[0] + "', '" + letter[1] + "')";
        return folded;
    }
}
