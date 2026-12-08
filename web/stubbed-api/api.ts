import { test as base, expect, type Page } from "@playwright/test";
import type { ZodType } from "zod";
import type {
	Order,
	Problem,
	SignedInUser,
} from "../src/shared/api/generated/model";
import {
	GetSignedInUserResponse,
	ListOrdersResponse,
} from "../src/shared/api/generated-zod";

export { expect };

// What each request the app makes answers with when it succeeds, as the
// spec declares it, keyed by its method and path.
type Answers = {
	"GET /api/me": SignedInUser;
	"GET /api/orders": Order[];
};
type Operation = keyof Answers;

// The spec's schema of each success, which every stub is parsed with before
// the page gets it, so a stub the spec refuses, such as an id that isn't a
// uuid, fails its test (docs/conventions/testing.md).
const successes: { [O in Operation]: ZodType<Answers[O]> } = {
	"GET /api/me": GetSignedInUserResponse,
	"GET /api/orders": ListOrdersResponse,
};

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

/** Answers every request of `operation` with `body`, as a success. */
export async function answer<O extends Operation>(
	page: Page,
	operation: O,
	body: Answers[O],
): Promise<void> {
	const parsed = successes[operation].parse(body);
	await onRequest(page, operation, (route) => route.fulfill({ json: parsed }));
}

/** Answers every request of `operation` with `problem`, a problem details body. */
export async function answerProblem(
	page: Page,
	operation: Operation,
	problem: Problem,
): Promise<void> {
	await onRequest(page, operation, (route) =>
		route.fulfill({
			status: problem.status,
			contentType: "application/problem+json",
			body: JSON.stringify(problem),
		}),
	);
}

/** Never answers a request of `operation`, so the request stays pending. */
export async function holdPending(
	page: Page,
	operation: Operation,
): Promise<void> {
	await onRequest(page, operation, () => {});
}

type Route = Parameters<Parameters<Page["route"]>[1]>[0];

// Routes the requests of `operation` alone to `handle`, and passes a
// request of another method at the same path on to the routes registered
// before, down to the one that fails the test.
async function onRequest(
	page: Page,
	operation: Operation,
	handle: (route: Route) => Promise<void> | void,
): Promise<void> {
	const [method, path] = operation.split(" ") as [string, string];
	await page.route(path, (route) =>
		route.request().method() === method ? handle(route) : route.fallback(),
	);
}
