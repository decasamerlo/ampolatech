import type { Locator, Page } from "@playwright/test";

// TanStack Query waits between the tries of a read the API wasn't reached
// for on the page's clock, which Playwright takes over here and moves forward
// (docs/conventions/testing.md says why).

// Longer than any of the waits, 1, 2 and 4 seconds for the app's 3 retries,
// so each jump fires the wait that is due.
const jumpMs = 4_000;
// More jumps than the tries need, so an outcome that never shows ends the
// loop, and the test's own assertion then fails.
const maxJumps = 20;

/**
 * Opens `path` with the page's clock under the test's control, and moves the
 * clock forward until `outcome` is visible, so every wait between the
 * retries of a read the API wasn't reached for is skipped.
 */
export async function openSkippingRetryWaits(
	page: Page,
	path: string,
	outcome: Locator,
): Promise<void> {
	await page.clock.install();
	await page.goto(path);
	for (let jump = 0; jump < maxJumps; jump++) {
		if (await outcome.isVisible()) {
			return;
		}
		await page.clock.fastForward(jumpMs);
		// The next try's request runs on the network, not on the clock.
		await page.waitForTimeout(50);
	}
}
