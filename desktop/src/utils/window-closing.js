/** When closing again leaves without what could not be saved: not at once, because a double click is not a second try. */
const CLOSE_ANYWAY_MS = { from: 1_000, to: 10_000 };

/** Requests that change data and have no answer yet. */
const writes = new Set();

/** Remembers a request that changes data until its answer arrives: the window waits for it before closing. */
export function trackWrite(request) {
    writes.add(request);
    request.catch(() => {}).finally(() => writes.delete(request));
    return request;
}

/** Functions that save the texts typed in the pages with a Save button. */
const texts = [];

/** Calls `save` when the window is about to close. */
export function saveOnClose(save) {
    texts.push(save);
}

/** Fields that save when they lose the focus, and texts with a Save button, save now. False when something could not be saved, undefined when there was nothing to save. */
async function saveNow() {
    document.activeElement?.blur?.();
    let saved;
    const saving = texts.map((save) => save().catch(() => { saved = false; }));
    while (writes.size > 0) {
        const answers = await Promise.allSettled([...writes]);
        saved = saved !== false && answers.every(({ status }) => status === "fulfilled");
    }
    // A text typed while its record was being saved goes in a request of its own, sent after that answer.
    await Promise.all(saving);
    return saved;
}

/** What the page answers when its window is about to close: false keeps it open, and `onNotSaved` says why. */
export function windowClosing(onNotSaved) {
    let toldAt = -Infinity;
    return async () => {
        const askedAt = Date.now();
        const saved = await saveNow();
        if (saved) {
            toldAt = -Infinity;
            return true;
        }
        const sinceTold = askedAt - toldAt;
        // Nothing left to save does not mean saved: the field that failed is no longer being edited.
        if (sinceTold <= CLOSE_ANYWAY_MS.from) return false;
        if (saved === undefined || sinceTold < CLOSE_ANYWAY_MS.to) return true;
        toldAt = Date.now();
        onNotSaved();
        return false;
    };
}
