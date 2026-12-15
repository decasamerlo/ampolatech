import { test as base, expect, type Page } from "@playwright/test";
import type { ZodType } from "zod";
import type {
	BadRequestResponse,
	ContentTooLargeResponse,
	ForbiddenResponse,
	InternalServerErrorResponse,
	Order,
	Prescription,
	SignedInUser,
} from "../src/shared/api/generated/model";
import {
	GetSignedInUserResponse,
	ListOrdersResponse,
	RegisterOrderResponse,
	RegisterPrescriptionResponse,
} from "../src/shared/api/generated-zod";

export { expect };

// What each request the app makes answers with when it succeeds, as the
// spec declares it, keyed by its method and path.
type Answers = {
	"GET /api/me": SignedInUser;
	"GET /api/orders": Order[];
	"POST /api/orders": Order;
	"POST /api/prescriptions": Prescription;
};
type Operation = keyof Answers;

// The status of each success, as the spec declares it.
const statuses: { [O in Operation]: number } = {
	"GET /api/me": 200,
	"GET /api/orders": 200,
	"POST /api/orders": 201,
	"POST /api/prescriptions": 201,
};

// The problems each operation answers with, as the spec declares them.
type Problems = {
	"GET /api/me": InternalServerErrorResponse;
	"GET /api/orders": ForbiddenResponse | InternalServerErrorResponse;
	"POST /api/orders":
		| BadRequestResponse
		| ForbiddenResponse
		| InternalServerErrorResponse;
	"POST /api/prescriptions":
		| BadRequestResponse
		| ForbiddenResponse
		| ContentTooLargeResponse
		| InternalServerErrorResponse;
};

// The spec's schema of each success, which every stub is parsed with before
// the page gets it, so a stub the spec refuses, such as an id that isn't a
// uuid, fails its test (docs/conventions/testing.md).
const successes: { [O in Operation]: ZodType<Answers[O]> } = {
	"GET /api/me": GetSignedInUserResponse,
	"GET /api/orders": ListOrdersResponse,
	"POST /api/orders": RegisterOrderResponse,
	"POST /api/prescriptions": RegisterPrescriptionResponse,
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
	const success = successOf(operation, body);
	await onRequest(page, operation, (route) => route.fulfill(success));
}

/** Answers every request of `operation` with `problem`, a problem details body. */
export async function answerProblem<O extends Operation>(
	page: Page,
	operation: O,
	problem: Problems[O],
): Promise<void> {
	await onRequest(page, operation, (route) =>
		route.fulfill(problemOf(problem)),
	);
}

/**
 * Answers the first request of `operation` with `problem`, and every one
 * after it with `body`, as a success.
 */
export async function answerProblemOnce<O extends Operation>(
	page: Page,
	operation: O,
	problem: Problems[O],
	body: Answers[O],
): Promise<void> {
	const success = successOf(operation, body);
	let answered = 0;
	await onRequest(page, operation, (route) =>
		route.fulfill(answered++ === 0 ? problemOf(problem) : success),
	);
}

/** Counts the requests of `operation` the page sends, from now on. */
export function countRequests(page: Page, operation: Operation): () => number {
	const [method, path] = methodAndPath(operation);
	let requests = 0;
	page.on("request", (request) => {
		if (
			request.method() === method &&
			new URL(request.url()).pathname === path
		) {
			requests++;
		}
	});
	return () => requests;
}

/** Never answers a request of `operation`, so the request stays pending. */
export async function holdPending(
	page: Page,
	operation: Operation,
): Promise<void> {
	await onRequest(page, operation, () => {});
}

type Route = Parameters<Parameters<Page["route"]>[1]>[0];
type Fulfilment = Parameters<Route["fulfill"]>[0];

function successOf<O extends Operation>(
	operation: O,
	body: Answers[O],
): Fulfilment {
	return {
		status: statuses[operation],
		json: successes[operation].parse(body),
	};
}

function problemOf(problem: Problems[Operation]): Fulfilment {
	return {
		status: problem.status,
		contentType: "application/problem+json",
		body: JSON.stringify(problem),
	};
}

// Routes the requests of `operation` alone to `handle`, and passes a
// request of another method at the same path on to the routes registered
// before, down to the one that fails the test.
async function onRequest(
	page: Page,
	operation: Operation,
	handle: (route: Route) => Promise<void> | void,
): Promise<void> {
	const [method, path] = methodAndPath(operation);
	await page.route(path, (route) =>
		route.request().method() === method ? handle(route) : route.fallback(),
	);
}

function methodAndPath(operation: Operation): [string, string] {
	return operation.split(" ") as [string, string];
}
