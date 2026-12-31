import { saveOnClose } from "./window-closing.js";

/**
 * Texts typed in a page with a Save button and not saved yet, by record. They outlive the page: leaving it saves them,
 * and one that could not be saved is still there when its record opens again. `send(id, text)` saves one.
 */
export function typedTexts(send) {
    const texts = new Map();
    const sending = new Map();

    /** Saves a text, after any request still running for it. Null when nothing is left to save. */
    const save = async (id) => {
        while (sending.has(id)) await sending.get(id).catch(() => {});
        const text = texts.get(id);
        if (!text) return null;
        const request = send(id, text);
        sending.set(id, request);
        try {
            const saved = await request;
            // What was typed during the request is not saved yet.
            if (texts.get(id) === text) texts.delete(id);
            return saved;
        } finally {
            sending.delete(id);
        }
    };

    saveOnClose(() => Promise.all([...texts.keys()].map(save)));

    return {
        get: (id) => texts.get(id),
        set: (id, text) => { texts.set(id, text); },
        drop: (id) => { texts.delete(id); },
        save,
        /** Resolves when the requests already sent have their answer: a list read before that would show the old text. */
        sent: () => Promise.allSettled([...sending.values()]),
    };
}
