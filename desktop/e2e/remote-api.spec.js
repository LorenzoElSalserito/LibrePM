import { test, expect } from "@playwright/test";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import http from "node:http";
import https from "node:https";
import { execFileSync } from "node:child_process";
import { preview } from "vite";

const desktop = path.resolve(import.meta.dirname, "..");
const api = "http://127.0.0.1:8080/api";
let temporary, gateway, other, renderer, origin, rendererUrl, user;
let otherRequests = 0;

const listen = (server) => new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
async function close(server) {
  if (!server) return;
  server.closeAllConnections?.();
  await new Promise((resolve) => server.close(resolve));
}

test.beforeAll(async ({ request }) => {
  test.setTimeout(180000);
  temporary = fs.mkdtempSync(path.join(os.tmpdir(), "librepm-https-e2e-"));
  const key = path.join(temporary, "key.pem"),
    cert = path.join(temporary, "cert.pem");
  execFileSync(
    "openssl",
    [
      "req",
      "-x509",
      "-newkey",
      "rsa:2048",
      "-nodes",
      "-days",
      "1",
      "-subj",
      "/CN=localhost",
      "-addext",
      "subjectAltName=IP:127.0.0.1,DNS:localhost",
      "-keyout",
      key,
      "-out",
      cert,
    ],
    { stdio: "ignore" },
  );
  const tls = { key: fs.readFileSync(key), cert: fs.readFileSync(cert) };
  gateway = https.createServer(tls, (incoming, outgoing) => {
    const upstream = http.request(
      {
        hostname: "127.0.0.1",
        port: 8080,
        path: incoming.url,
        method: incoming.method,
        headers: { ...incoming.headers, host: "127.0.0.1:8080" },
      },
      (response) => {
        outgoing.writeHead(response.statusCode, response.headers);
        response.pipe(outgoing);
      },
    );
    upstream.on("error", () => {
      outgoing.writeHead(502);
      outgoing.end();
    });
    incoming.pipe(upstream);
  });
  other = https.createServer(tls, (_, response) => {
    otherRequests++;
    response.end("not allowed");
  });
  await listen(gateway);
  await listen(other);
  origin = `https://127.0.0.1:${gateway.address().port}`;
  const variant = path.join(temporary, "renderer");
  const log = fs.openSync(path.join(temporary, "build.log"), "w");
  try {
    execFileSync(
      process.execPath,
      [
        path.join(desktop, "node_modules/vite/bin/vite.js"),
        "build",
        "--outDir",
        variant,
        "--emptyOutDir",
      ],
      {
        cwd: desktop,
        env: { ...process.env, VITE_API_BASE_URL: `${origin}/api` },
        stdio: ["ignore", log, log],
        timeout: 120000,
      },
    );
  } finally {
    fs.closeSync(log);
  }
  renderer = await preview({
    configFile: false,
    root: desktop,
    base: "./",
    build: { outDir: variant },
    preview: { host: "127.0.0.1", port: 0, strictPort: true },
  });
  rendererUrl = `http://127.0.0.1:${renderer.httpServer.address().port}`;
  const created = await request.post(`${api}/users`, {
    data: {
      username: `https-${Date.now()}`,
      displayName: "HTTPS verification",
      password: "Https123!",
    },
  });
  expect(created.status()).toBe(201);
  user = await created.json();
  expect(
    (
      await request.post(`${api}/users/${user.id}/projects`, { data: { name: "HTTPS project" } })
    ).status(),
  ).toBe(201);
});

test.afterAll(async () => {
  await close(renderer?.httpServer);
  await close(gateway);
  await close(other);
  if (temporary) fs.rmSync(temporary, { recursive: true, force: true });
});

test("configured HTTPS API works against the real backend and CSP blocks other HTTPS origins", async ({
  browser,
  request,
}) => {
  // Trust only this test context's self-signed QA certificate; production TLS policy stays unchanged.
  const context = await browser.newContext({ ignoreHTTPSErrors: true });
  try {
    const page = await context.newPage();
    await page.addInitScript((id) => {
      localStorage.setItem("librepm_autologin_enabled", "true");
      localStorage.setItem("librepm_last_user_id", id);
      localStorage.setItem("librepm_lastPage", "planner");
      localStorage.setItem("librepm_language", "it");
    }, user.id);
    const crashes = [];
    page.on("pageerror", (error) => crashes.push(error.message));
    await page.goto(rendererUrl);
    await expect(page.locator('[data-page="planner"]')).toBeVisible();
    const policy = await page
      .locator('meta[http-equiv="Content-Security-Policy"]')
      .getAttribute("content");
    expect(policy).toContain(`connect-src 'self' ${origin};`);
    expect(policy).not.toContain("https:;");
    const support = page.getByRole("dialog", { name: "Dai futuro al tuo spazio di lavoro." });
    await expect(support).toBeVisible();
    await support.getByRole("button", { name: "Continua a lavorare", exact: true }).click();
    await page.locator(".jl-header-actions .btn-primary").click();
    const dialog = page.locator(".modal-content").last();
    const title = `HTTPS task ${Date.now()}`;
    await dialog.locator('input[type="text"]').first().fill(title);
    const saved = page.waitForResponse(
      (response) =>
        response.url().startsWith(`${origin}/api/`) &&
        response.url().endsWith("/tasks") &&
        response.request().method() === "POST",
    );
    await dialog.getByRole("button", { name: /Crea task|Create Task|Crea attività/i }).click();
    expect((await saved).status()).toBe(201);
    await expect(page.getByText(title, { exact: true }).first()).toBeVisible();
    const projects = await request.get(`${api}/users/${user.id}/projects`);
    const project = (await projects.json()).find((item) => item.name === "HTTPS project");
    const stored = await request.get(`${api}/users/${user.id}/projects/${project.id}/tasks`);
    expect((await stored.json()).some((task) => task.title === title)).toBe(true);
    const forbidden = `https://127.0.0.1:${other.address().port}`;
    const result = await page.evaluate(async (url) => {
      try {
        await fetch(url);
        return "allowed";
      } catch {
        return "blocked";
      }
    }, forbidden);
    expect(result).toBe("blocked");
    expect(otherRequests).toBe(0);
    expect(crashes).toEqual([]);
  } finally {
    await context.close();
  }
});

test("the default TLS policy still rejects an untrusted HTTPS API certificate", async ({
  browser,
}) => {
  const context = await browser.newContext();
  try {
    const page = await context.newPage();
    const failures = [];
    page.on("requestfailed", (request) => {
      if (request.url().startsWith(origin)) failures.push(request.failure()?.errorText);
    });
    await page.goto(rendererUrl);
    await expect(page.locator(".jl-error")).toBeVisible();
    expect(failures.some((message) => /CERT_AUTHORITY_INVALID/.test(message))).toBe(true);
    await expect(page.locator('[data-page="planner"]')).toHaveCount(0);
  } finally {
    await context.close();
  }
});
