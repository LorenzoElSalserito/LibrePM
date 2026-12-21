package com.lorenzodm.librepm.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/** {@code @username} in what people write: the people named hear of it, if they can read where they were named. */
public interface MentionService {

    /** What a username may hold to be named: letters of any alphabet, digits, and . _ - inside it. */
    Pattern NAMEABLE = Pattern.compile("[\\p{L}\\p{N}\\p{M}._-]*[\\p{L}\\p{N}\\p{M}]");

    /** Whether {@code username} can be written as an @mention that names exactly that person. */
    static boolean nameable(String username) {
        return username != null && NAMEABLE.matcher(username).matches();
    }

    /**
     * A username as mentions compare it: one Unicode form and full case folding, so «STRASSE» and «straße», or «İ» and
     * «i̇», give the same key. Two usernames can share a key: then the one written exactly is named, or all of them.
     */
    static String key(String username) {
        String folded = Normalizer.normalize(username, Normalizer.Form.NFC).toUpperCase(Locale.ROOT).toLowerCase(Locale.ROOT);
        return Normalizer.normalize(folded, Normalizer.Form.NFC);
    }

    /** The usernames named in {@code text} as {@link #key} gives them, without the {@code @}; an e-mail address names nobody. */
    Set<String> extractMentions(String text);

    /**
     * Notifies each person named in {@code text} and not already named in {@code previousText} (so an edit warns only
     * the newly named), other than the author, who reads the item ({@code reads} receives their user id).
     * {@code subject} is the item's title, {@code refType}/{@code refId} where the notification leads.
     */
    void notifyMentioned(String text, String previousText, String authorId, String projectId, String refType,
                         String refId, String subject, Predicate<String> reads);
}
