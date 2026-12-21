// Mentions in Markdown written by people: "@username" names someone who reads the project.

/** The text with {@code mention} added at its end, separated by a space, ready for more writing. */
export function appendMention(text, mention) {
    const current = text ?? "";
    const gap = current && !/\s$/.test(current) ? " " : "";
    return `${current}${gap}${mention} `;
}
