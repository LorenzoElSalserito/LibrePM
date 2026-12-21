import { defineConfig } from '@playwright/test';

// Under the machine-wide heavy-guard no test may use the GPU: Chromium gets --disable-gpu and the
// Electron launches, which inherit this environment, take the app's own LIBREPM_DISABLE_GPU switch.
const noGpu = process.env.HEAVY_GUARD_NO_GPU === '1';
if (noGpu) process.env.LIBREPM_DISABLE_GPU = '1';

export default defineConfig({
    testDir: './e2e',
    forbidOnly: true,
    workers: 1,
    timeout: 45000,
    // A hung Electron teardown must fail the run, not hold the machine-wide heavy-guard lock.
    // A GitHub runner has fewer cores and no shared lock: there the whole suite gets more time.
    globalTimeout: (process.env.GITHUB_ACTIONS ? 90 : 40) * 60 * 1000,
    use: { baseURL: 'http://127.0.0.1:4173', headless: true,
        launchOptions: { ...(process.env.CHROMIUM_PATH ? { executablePath: process.env.CHROMIUM_PATH } : {}), args: ['--no-sandbox', ...(noGpu ? ['--disable-gpu'] : [])] },
        screenshot: 'only-on-failure', trace: 'retain-on-failure' },
    reporter: [['list'], ['json', { outputFile: 'test-results/e2e-results.json' }],
        // On GitHub Actions the failed tests also appear on the page of the run.
        ...(process.env.GITHUB_ACTIONS ? [['github']] : [])],
    webServer: process.env.LIBREPM_E2E_MANAGED_PREVIEW === '1' ? undefined : { command: 'npm run preview -- --host 127.0.0.1 --port 4173', url: 'http://127.0.0.1:4173', reuseExistingServer: false },
});
