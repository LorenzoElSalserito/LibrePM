// The installed renderer with the real preload and the real remote storage channels of the main process.
const { app, BrowserWindow, ipcMain, dialog, safeStorage } = require('electron');
const path = require('node:path');
const { registerRemoteStorage } = require('../../electron/remote-storage.cjs');
app.setPath('userData', process.env.LIBREPM_E2E_PROFILE_DIR);
ipcMain.handle('backend:getPort', () => 8080);
ipcMain.handle('app:getPath', (_event, name) => app.getPath(name));
for (const event of ['lpm:force-focus-sync', 'lpm:ensure-webcontent-focus']) {
    ipcMain.on(event, message => { message.returnValue = true; });
}
let window = null;
registerRemoteStorage({ ipcMain, dialog, safeStorage, directory: () => process.env.LIBREPM_E2E_PROFILE_DIR, window: () => window,
    trusted: (event) => event.sender === window?.webContents && event.senderFrame === window?.webContents.mainFrame });
app.whenReady().then(() => {
    window = new BrowserWindow({ show: false, width: 1280, height: 900,
        webPreferences: { preload: path.resolve(__dirname, '../../electron/preload.cjs'), nodeIntegration: false, contextIsolation: true, sandbox: false } });
    window.loadFile(path.resolve(__dirname, '../../dist/index.html'));
});
app.on('window-all-closed', () => app.quit());
