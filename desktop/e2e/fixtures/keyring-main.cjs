const { app } = require('electron');
// Override Playwright's basic password store with the isolated Secret Service used by this test.
app.commandLine.appendSwitch('password-store', 'gnome-libsecret');
require('../../electron/main.cjs');
