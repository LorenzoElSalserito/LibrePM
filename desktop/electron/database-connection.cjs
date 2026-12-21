const fs = require("node:fs");
const path = require("node:path");
const { randomUUID } = require("node:crypto");
const { isIP } = require("node:net");

const defaults = { engine: "sqlite", host: "localhost", port: 3306, database: "librepm", username: "", tls: true };
const failure = (code) => Object.assign(new Error(code), { code });
const identity = (c) => JSON.stringify([c.host, c.port, c.database, c.username, c.tls]);

function normalize(input) {
    if (!input || !["sqlite", "mariadb"].includes(input.engine)) throw failure("DB_INVALID_CONFIG");
    if (input.engine === "sqlite") return { ...defaults };
    const config = {
        engine: input.engine,
        host: String(input.host ?? defaults.host).trim().replace(/^\[|\]$/g, ""),
        port: Number(input.port ?? defaults.port),
        database: String(input.database ?? defaults.database).trim(),
        username: String(input.username ?? "").trim(),
        tls: input.tls !== false,
    };
    if (!(isIP(config.host) || /^(?=.{1,253}$)[a-z0-9](?:[a-z0-9.-]*[a-z0-9])?$/i.test(config.host))
        || !Number.isInteger(config.port) || config.port < 1 || config.port > 65535
        || !/^[a-z0-9_$-]{1,64}$/i.test(config.database)
        || config.username.length > 80 || /[\r\n\0]/.test(config.username)
        || (config.engine === "mariadb" && !config.username)) throw failure("DB_INVALID_CONFIG");
    return config;
}

function fromEnvironment(environment) {
    const remote = (environment.SPRING_PROFILES_ACTIVE || "").split(",").includes("mariadb") || environment.LIBREPM_DB_URL;
    if (!remote) return { ...defaults };
    const raw = environment.LIBREPM_DB_URL || `jdbc:mariadb://${environment.LIBREPM_DB_HOST || "localhost"}:${environment.LIBREPM_DB_PORT || 3306}/${environment.LIBREPM_DB_NAME || "librepm"}?sslMode=verify-full`;
    try {
        if (!raw.startsWith("jdbc:mariadb://")) throw failure("DB_INVALID_CONFIG");
        const url = new URL(raw.slice(5));
        if (url.username || url.password) throw failure("DB_INVALID_CONFIG");
        return normalize({ engine: "mariadb", host: url.hostname, port: url.port || 3306,
            database: decodeURIComponent(url.pathname.slice(1)), username: environment.LIBREPM_DB_USERNAME,
            tls: url.searchParams.get("sslMode") !== "disable" });
    } catch { throw failure("DB_INVALID_CONFIG"); }
}

function connectionEnvironment(environment, config, password) {
    const clean = Object.fromEntries(Object.entries(environment).filter(([key]) =>
        !key.startsWith("SPRING_") && !key.startsWith("LIBREPM_DB_") && !key.startsWith("LIBREPM_REMOTE_MIGRATION_")
        && !["JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS"].includes(key)));
    Object.assign(clean, { SPRING_PROFILES_ACTIVE: config.engine === "mariadb" ? "mariadb" : "desktop",
        SPRING_CONFIG_LOCATION: "classpath:/application.yml,classpath:/application.properties",
        LIBREPM_MODE: "desktop", LIBREPM_AUTH_ENABLED: "false", LIBREPM_SERVER_ADDRESS: "127.0.0.1",
        LIBREPM_SERVER_PORT: "0", LIBREPM_REMOTE_MIGRATION_ENABLED: "false" });
    if (config.engine === "mariadb") {
        const host = isIP(config.host) === 6 ? `[${config.host}]` : config.host;
        clean.LIBREPM_DB_URL = `jdbc:mariadb://${host}:${config.port}/${config.database}?sslMode=${config.tls ? "verify-full" : "disable"}&connectTimeout=5000&socketTimeout=10000`;
        clean.LIBREPM_DB_USERNAME = config.username;
        clean.LIBREPM_DB_PASSWORD = password;
    }
    return clean;
}

function createDatabaseConnection({ directory, storage, execute, restart, confirm = async () => false, environment = process.env, platform = process.platform }) {
    const configDirectory = path.join(directory, "config");
    const file = path.join(configDirectory, "database-connection.json");
    let sessionPassword = "";
    let sessionIdentity = "";
    let busy = false;

    function canRemember() {
        try {
            if (!storage?.isEncryptionAvailable()) return false;
            return platform !== "linux" || !["basic_text", "unknown"].includes(storage.getSelectedStorageBackend());
        } catch { return false; }
    }
    function readRecord() {
        try {
            if (fs.lstatSync(file).isSymbolicLink()) throw failure("DB_PROFILE_INVALID");
            const record = JSON.parse(fs.readFileSync(file, "utf8"));
            if (record.version !== 1) throw failure("DB_PROFILE_INVALID");
            return { ...normalize(record), passwordEncrypted: record.passwordEncrypted || null, rememberPassword: record.rememberPassword === true };
        } catch (error) {
            if (error.code === "ENOENT") return { ...fromEnvironment(environment), inherited: true };
            throw failure("DB_PROFILE_INVALID");
        }
    }
    function passwordFor(record) {
        if (sessionIdentity === identity(record) && sessionPassword) return sessionPassword;
        if (record.inherited && environment.LIBREPM_DB_PASSWORD) return environment.LIBREPM_DB_PASSWORD;
        if (record.passwordEncrypted && canRemember()) {
            try { return storage.decryptString(Buffer.from(record.passwordEncrypted, "base64")); }
            catch { return ""; }
        }
        return "";
    }
    function publicConfiguration() {
        let record;
        let problem = null;
        try { record = readRecord(); } catch { record = { ...defaults }; problem = "DB_PROFILE_INVALID"; }
        const config = normalize(record);
        return { ...config, hasPassword: Boolean(passwordFor(record)), rememberPassword: record.rememberPassword === true,
            canRememberPassword: canRemember(), problem, busy };
    }
    function candidate(input) {
        const config = normalize(input);
        if (config.engine === "sqlite") return { config, password: "", rememberPassword: false };
        let previous;
        try { previous = readRecord(); } catch { previous = { ...defaults }; }
        let password = typeof input.password === "string" ? input.password : "";
        if (!password && input.keepPassword === true && identity(config) === identity(previous)) password = passwordFor(previous);
        if (password.length > 1024 || (config.engine === "mariadb" && !password.trim())) throw failure("DB_PASSWORD_REQUIRED");
        const rememberPassword = input.rememberPassword === true;
        if (rememberPassword && !canRemember()) throw failure("DB_KEYRING_UNAVAILABLE");
        return { config, password, rememberPassword };
    }
    async function serial(action) {
        if (busy) throw failure("DB_BUSY");
        busy = true;
        try { return await action(); } finally { busy = false; }
    }
    async function inspect(next) {
        if (next.config.engine === "sqlite") return { ok: true, engine: "sqlite", needsInitialization: false };
        const result = await execute("--check-database", connectionEnvironment(environment, next.config, next.password));
        if (!result.ok) throw failure(result.code || "DB_CONNECTION_FAILED");
        return result;
    }
    function prepare(record) {
        try {
            fs.mkdirSync(configDirectory, { recursive: true, mode: 0o700 });
            if (fs.lstatSync(configDirectory).isSymbolicLink()) throw failure("DB_SAVE_FAILED");
            if (fs.existsSync(file) && fs.lstatSync(file).isSymbolicLink()) throw failure("DB_SAVE_FAILED");
            const temporary = path.join(configDirectory, `.database-${randomUUID()}.tmp`);
            fs.writeFileSync(temporary, JSON.stringify(record, null, 2) + "\n", { mode: 0o600, flag: "wx" });
            return temporary;
        } catch { throw failure("DB_SAVE_FAILED"); }
    }
    function runtimeEnvironment() {
        const record = readRecord();
        const password = passwordFor(record);
        if (record.engine === "mariadb" && !password) throw failure("DB_PASSWORD_REQUIRED");
        return connectionEnvironment(environment, record, password);
    }
    return {
        read: publicConfiguration,
        runtimeEnvironment,
        test: (input) => serial(() => inspect(candidate(input))),
        initialize: (input) => serial(async () => {
            const next = candidate(input);
            const before = await inspect(next);
            if (next.config.engine !== "mariadb" || !before.needsInitialization) throw failure("DB_NOT_EMPTY");
            if (!await confirm("initialize", next.config, input.language)) throw failure("DB_CANCELLED");
            const result = await execute("--provision-mariadb", connectionEnvironment(environment, next.config, next.password));
            if (!result.ok) throw failure(result.code || "DB_INITIALIZATION_FAILED");
            return inspect(next);
        }),
        apply: (input) => serial(async () => {
            const next = candidate(input);
            const check = await inspect(next);
            if (check.needsInitialization) throw failure("DB_INITIALIZATION_REQUIRED");
            if (!await confirm("apply", next.config, input.language)) throw failure("DB_CANCELLED");
            let previousEnvironment;
            try { previousEnvironment = runtimeEnvironment(); } catch { previousEnvironment = null; }
            const record = { version: 1, ...next.config, rememberPassword: next.rememberPassword,
                passwordEncrypted: next.rememberPassword && next.password ? storage.encryptString(next.password).toString("base64") : null };
            const temporary = prepare(record);
            let changed = false;
            try {
                changed = true;
                await restart(connectionEnvironment(environment, next.config, next.password));
                try { fs.renameSync(temporary, file); } catch { throw failure("DB_SAVE_FAILED"); }
                sessionIdentity = identity(next.config);
                sessionPassword = next.password;
                return { ok: true, configuration: publicConfiguration() };
            } catch (error) {
                let backendRestarted = false;
                if (changed && previousEnvironment) {
                    try { await restart(previousEnvironment); backendRestarted = true; }
                    catch { throw failure("DB_ROLLBACK_FAILED"); }
                }
                throw Object.assign(failure(error.code || "DB_RESTART_FAILED"), { backendRestarted });
            } finally { fs.rmSync(temporary, { force: true }); }
        }),
    };
}

module.exports = { createDatabaseConnection, connectionEnvironment, normalize };
