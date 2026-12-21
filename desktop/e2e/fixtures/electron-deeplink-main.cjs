// Electron main for the deep-link e2e: the real preload, renderer and link parser, with the backend of the test run.
// It mirrors the hand-off of electron/main.cjs: the validated link waits until the signed-in shell takes it.
const { app, BrowserWindow, ipcMain } = require('electron');
const path = require('node:path');
const { parseDeepLink, findDeepLink } = require('../../electron/deep-link.cjs');
app.setPath('userData', process.env.LIBREPM_E2E_PROFILE_DIR);
let pending = parseDeepLink(findDeepLink(process.argv));
let window = null;
ipcMain.handle('deep-link:take', () => { const link = pending; pending = null; return link; });
// The other suite app: "installed" and whether opening it works come from the test, and the opened link is recorded.
global.openedPeer = [];
ipcMain.handle('suite:peer-installed', () => process.env.LIBREPM_E2E_PEER !== undefined);
ipcMain.handle('suite:open-peer', () => { global.openedPeer.push('associago://open'); return process.env.LIBREPM_E2E_PEER === 'opens'; });
ipcMain.handle('backend:getPort', () => 8080);
ipcMain.handle('app:getPath', (_event, name) => app.getPath(name));
for (const event of ['lpm:force-focus-sync', 'lpm:ensure-webcontent-focus']) {
    ipcMain.on(event, message => { message.returnValue = true; });
}
// Called by the test through electronApp.evaluate, like a link opened while LibrePM runs.
global.deliverDeepLink = (raw) => {
    const link = parseDeepLink(raw);
    if (!link) return false;
    pending = link;
    window.webContents.send('app:deep-link');
    return true;
};
app.whenReady().then(() => {
    window = new BrowserWindow({ show: false, width: 1280, height: 900,
        webPreferences: { preload: path.resolve(__dirname, '../../electron/preload.cjs'), nodeIntegration: false, contextIsolation: true, sandbox: false } });
    window.loadFile(path.resolve(__dirname, '../../dist/index.html'));
});
app.on('window-all-closed', () => app.quit());
