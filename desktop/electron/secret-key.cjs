// The installation key of the backend's secret store (webhook secrets, access tokens of code repositories).
// It is created once, kept on disk only encrypted by the system keychain (safeStorage), and handed to the backend
// in LIBREPM_SECRET_KEY when it starts. Without a keychain there is no key: the backend then stores no secret.
const fs = require("node:fs");
const path = require("node:path");
const crypto = require("node:crypto");

const FILE = "secret-store.key";

function keychainUsable(storage, platform) {
    try {
        if (!storage?.isEncryptionAvailable()) return false;
        // On Linux without a keyring Electron falls back to a fixed password: that is not a keychain.
        return platform !== "linux" || !["basic_text", "unknown"].includes(storage.getSelectedStorageBackend());
    } catch {
        return false;
    }
}

/**
 * The key as Base64 (32 bytes), or null when the keychain is not usable or does not open the saved key. A key that
 * cannot be opened is left in place: a later start with the keychain back reads it again.
 */
function installationSecretKey({ directory, storage, platform = process.platform }) {
    if (!keychainUsable(storage, platform)) return null;
    const file = path.join(directory, FILE);
    if (fs.existsSync(file)) {
        try {
            const key = storage.decryptString(fs.readFileSync(file));
            return Buffer.from(key, "base64").length === 32 ? key : null;
        } catch {
            return null;
        }
    }
    const key = crypto.randomBytes(32).toString("base64");
    fs.mkdirSync(directory, { recursive: true });
    fs.writeFileSync(file, storage.encryptString(key), { mode: 0o600, flag: "wx" });
    return key;
}

module.exports = { installationSecretKey, SECRET_KEY_FILE: FILE };
