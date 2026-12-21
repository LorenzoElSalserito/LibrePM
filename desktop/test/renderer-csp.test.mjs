import assert from "node:assert/strict";
import test from "node:test";
import { apiConnectSource, configureRendererCsp } from "../scripts/lib/renderer-csp.mjs";

test("renderer CSP permits only the configured API origin or the managed local backend", () => {
  assert.equal(apiConnectSource(), "http://localhost:*");
  assert.equal(
    apiConnectSource("https://api.example.test:8443/api"),
    "https://api.example.test:8443",
  );
  assert.equal(apiConnectSource("https://api.example.test:443/api/"), "https://api.example.test");
  assert.equal(apiConnectSource("http://127.0.0.1:8080/api"), "http://127.0.0.1:8080");
});

test("renderer CSP rejects unsafe API configurations without reflecting credentials", () => {
  for (const value of [
    "invalid",
    "javascript:alert(1)",
    "http://remote.example/api",
    "http://localhost.evil/api",
    "https://*.example.test/api",
    "https://user:secret@example.test/api",
    "https://api.example.test/api?x=1",
    "https://api.example.test/api#x",
    "https://api.example.test;evil/api",
  ]) {
    assert.throws(
      () => apiConnectSource(value),
      (error) => error.message.includes("VITE_API_BASE_URL") && !error.message.includes("secret"),
    );
  }
});

test("renderer CSP updates connect-src without weakening the other directives", () => {
  const html =
    "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'self'; connect-src 'self' http://localhost:*; img-src 'self' blob:;\">";
  const result = configureRendererCsp(html, "https://api.example.test:8443/api");
  assert.equal(result, html.replace("http://localhost:*", "https://api.example.test:8443"));
  assert.equal(configureRendererCsp(html), html);
  assert.throws(() => configureRendererCsp("<html></html>"), /template is missing/);
});
