/**
 * Storage location depends on both the database engine and the API endpoint.
 * Unknown metadata must never be presented as a local database.
 * @param {unknown} engine
 * @param {string | null} baseUrl
 */
export function storageLabel(engine, baseUrl) {
  if (engine !== "sqlite" && engine !== "mariadb") return "Storage status unavailable";
  if (!baseUrl) return "Storage status unavailable";
  let host;
  try {
    host = new URL(baseUrl).hostname;
  } catch {
    return "Storage status unavailable";
  }
  const loopback =
    host === "localhost" || host === "[::1]" || /^127\.(\d{1,3}\.){2}\d{1,3}$/.test(host);
  return engine === "sqlite" && loopback ? "Local database" : "Shared or remote database";
}
