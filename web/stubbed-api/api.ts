import { test as base, expect, type Page } from "@playwright/test";
import type {
	Order,
	Problem,
	SignedInUser,
} from "../src/shared/api/generated/model";

export { expect };

// What each read the app makes answers with when it succeeds, as the spec
// declares it.
type Answers = {
	"/api/me": SignedInUser;
	"/api/orders": Order[];
};
type Read = keyof Answers;

// A request to /api no stub answers fails the test, with its method and
// path, and stays in the browser (docs/conventions/testing.md says why).
// This route is registered before the test's stubs, and Playwright runs the
// most recently registered matching route first, so it gets only what no
// stub took.
export const test = base.extend({
	page: async ({ page }, use) => {
		const unanswered: string[] = [];
		await page.route("**/api/**", (route) => {
			const request = route.request();
			unanswered.push(`${request.method()} ${new URL(request.url()).pathname}`);
			return route.abort("failed");
		});
		await use(page);
		expect(unanswered, "requests to the API no stub answered").toEqual([]);
	},
});

/** Answers every request to `read` with `body`, as a success. */
export async function answer<R extends Read>(
	page: Page,
	read: R,
	body: Answers[R],
): Promise<void> {
	await page.route(read, (route) => route.fulfill({ json: body }));
}

/** Answers every request to `read` with `problem`, a problem details body. */
export async function answerProblem(
	page: Page,
	read: Read,
	problem: Problem,
): Promise<void> {
	await page.route(read, (route) =>
		route.fulfill({
			status: problem.status,
			contentType: "application/problem+json",
			body: JSON.stringify(problem),
		}),
	);
}

/** Never answers a request to `read`, so the read stays pending. */
export async function holdPending(page: Page, read: Read): Promise<void> {
	await page.route(read, () => {});
}
