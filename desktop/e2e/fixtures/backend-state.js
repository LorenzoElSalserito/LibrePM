const LOST_ANSWER = 'Resulting promise was garbage collected';

/**
 * The port and the number of starts of the backend owned by electron-transfer-main.cjs. It only reads, so it asks again
 * when the inspector of Electron loses the answer to a garbage collection; any other error fails the test.
 */
export async function backendState(app) {
    for (let attempt = 1; ; attempt++) {
        try {
            return await app.evaluate(() => global.__lpmBackend);
        } catch (error) {
            if (attempt === 5 || !String(error?.message).includes(LOST_ANSWER)) throw error;
        }
    }
}
