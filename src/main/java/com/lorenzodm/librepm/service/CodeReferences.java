package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.util.TextFold;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How code names a task: {@code #123}, {@code LP#123} or {@code LP-123} in a commit message or a pull request, and the
 * branch name {@code lp-123-short-title} made from the task. The number is the task's register number in the project
 * of the repository.
 */
public final class CodeReferences {

    /** «#123», «LP#123», «LP-123», not inside a word or a URL fragment («abc#12», «/#12»). */
    private static final Pattern REFERENCE = Pattern.compile("(?<![\\p{L}\\p{N}_/&])(?:LP[#-]|#)(\\d{1,9})(?![\\p{L}\\p{N}_])",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern BRANCH = Pattern.compile("(?:^|/)lp-(\\d{1,9})(?:-|$)", Pattern.CASE_INSENSITIVE);
    private static final int MAX_BRANCH = 50;
    /** One text cannot touch the whole register. */
    private static final int MAX_REFERENCES = 20;

    private CodeReferences() {
    }

    /** The task numbers named in {@code text}, in order of first appearance. */
    public static Set<Integer> numbers(String text) {
        Set<Integer> numbers = new LinkedHashSet<>();
        if (text == null || text.isBlank()) return numbers;
        Matcher matcher = REFERENCE.matcher(text);
        while (matcher.find() && numbers.size() < MAX_REFERENCES) numbers.add(Integer.parseInt(matcher.group(1)));
        return numbers;
    }

    /** The task number of a branch made by {@link #branchName}, also under a prefix («feature/lp-12-…»), or null. */
    public static Integer branchNumber(String branch) {
        if (branch == null) return null;
        Matcher matcher = BRANCH.matcher(branch);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : null;
    }

    /** {@code lp-123-short-title}: lower-case ASCII, accents removed, at most 50 characters, never ending in «-». */
    public static String branchName(int number, String title) {
        String prefix = "lp-" + number;
        String slug = TextFold.fold(title == null ? "" : title).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) return prefix;
        String name = prefix + "-" + slug;
        if (name.length() <= MAX_BRANCH) return name;
        name = name.substring(0, MAX_BRANCH);
        int cut = name.lastIndexOf('-');
        return cut > prefix.length() ? name.substring(0, cut) : name.replaceAll("-+$", "");
    }
}
