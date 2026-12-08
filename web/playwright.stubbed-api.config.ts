import { defineConfig, devices } from "@playwright/test";

// The web app against a stubbed API (docs/conventions/testing.md): the built
// app, served by `vite preview` with no backend, and each test answering
// /api in the browser. No global setup, so no Docker.
const port = 28091;

export default defineConfig({
	testDir: "stubbed-api",
	// On CI, a test.only left in a commit fails the run, rather than skipping
	// every other test.
	forbidOnly: !!process.env.CI,
	// A test that passes on a retry hides a race, as in playwright.config.ts.
	retries: 0,
	timeout: 30_000,
	// Folders of their own, so a browser-test run, which replaces
	// test-results/ and playwright-report/, leaves this run's record alone.
	outputDir: "stubbed-api-results",
	reporter: [
		["list"],
		["html", { open: "never", outputFolder: "stubbed-api-report" }],
	],
	use: {
		baseURL: `http://127.0.0.1:${port}`,
		trace: "retain-on-failure",
	},
	// The build comes first, so a run never serves a dist/ an earlier build
	// left.
	webServer: {
		command: `pnpm exec vite build && pnpm exec vite preview --host 127.0.0.1 --port ${port} --strictPort`,
		url: `http://127.0.0.1:${port}/`,
		reuseExistingServer: false,
	},
	// The two projects playwright.config.ts has, for the reason
	// docs/conventions/testing.md gives there.
	projects: [
		{ name: "Desktop Chrome", use: devices["Desktop Chrome"] },
		{ name: "Galaxy Tab S9", use: devices["Galaxy Tab S9"] },
	],
});
