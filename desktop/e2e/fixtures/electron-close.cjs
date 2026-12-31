const { app } = require('electron');
const { saveBeforeClose } = require('../../electron/close-guard.cjs');
app.on('browser-window-created', (_event, window) => saveBeforeClose(window));
require('./electron-main.cjs');
