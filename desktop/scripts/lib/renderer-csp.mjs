export function apiConnectSource(value = "") {
  if (!value) return "http://localhost:*";
  let url;
  try {
    url = new URL(value);
  } catch {
    throw new Error("VITE_API_BASE_URL must be a valid HTTPS API URL.");
  }
  const localHttp = url.protocol === "http:" && ["localhost", "127.0.0.1"].includes(url.hostname);
  if (
    (url.protocol !== "https:" && !localHttp) ||
    url.username ||
    url.password ||
    url.search ||
    url.hash ||
    !/^(?:[a-z0-9._-]+|\[[a-f0-9:.]+\])$/i.test(url.hostname)
  ) {
    throw new Error(
      "VITE_API_BASE_URL requires an explicit HTTPS origin without credentials, query or fragment.",
    );
  }
  return url.origin;
}

export function configureRendererCsp(html, apiUrl = "") {
  const original = "connect-src 'self' http://localhost:*;";
  if (!html.includes(original)) throw new Error("Renderer CSP connect-src template is missing.");
  return html.replace(original, `connect-src 'self' ${apiConnectSource(apiUrl)};`);
}
