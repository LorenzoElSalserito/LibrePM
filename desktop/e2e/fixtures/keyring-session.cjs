const fs = require('node:fs');
const path = require('node:path');
const { spawn } = require('node:child_process');

const directory = process.argv[2];
const environment = { ...process.env, XDG_DATA_HOME: path.join(directory, 'share'),
    XDG_CONFIG_HOME: path.join(directory, 'settings'), XDG_RUNTIME_DIR: path.join(directory, 'run') };
for (const name of ['share', 'settings', 'run', 'control']) fs.mkdirSync(path.join(directory, name), { recursive: true, mode: 0o700 });
const daemon = spawn('gnome-keyring-daemon', ['--unlock', '--components=secrets', '--control-directory=' + path.join(directory, 'control')],
    { env: environment, stdio: ['pipe', 'inherit', 'inherit'] });
daemon.stdin.end('qa-isolated-keyring-password-491');
daemon.once('error', error => { console.error(error.message); process.exit(1); });
daemon.once('exit', code => {
    if (code !== 0) process.exit(1);
    const publicEnvironment = Object.fromEntries(['DBUS_SESSION_BUS_ADDRESS', 'XDG_DATA_HOME', 'XDG_CONFIG_HOME', 'XDG_RUNTIME_DIR'].map(key => [key, environment[key]]));
    fs.writeFileSync(path.join(directory, 'ready.tmp'), JSON.stringify(publicEnvironment));
    fs.renameSync(path.join(directory, 'ready.tmp'), path.join(directory, 'ready.json'));
});
// Keeping stdin open keeps this isolated D-Bus session and its Secret Service alive.
process.stdin.resume();
process.stdin.once('end', () => process.exit(0));
