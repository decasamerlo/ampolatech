import type { Page } from "@playwright/test";
import { answer, answerProblem, expect, test } from "./api";
import { openSkippingRetryWaits } from "./retry-waits";
import { salesAgent, serverError } from "./stubs";

// The Orders page's failed state, reached each way a read fails in
// src/shared/api/call-api.ts.

const ordersAlert =
	"Não foi possível carregar os pedidos. Recarregue a página.";

test("the orders page says the orders couldn't be read when the read gets no response", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await page.route("/api/orders", (route) => route.abort("connectionrefused"));
	const alert = page.getByRole("main").getByRole("alert");

	await openSkippingRetryWaits(page, "/orders", alert);

	await expect(alert).toHaveText(ordersAlert);
});

test("the orders page says the orders couldn't be read when the API answers with a problem", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await answerProblem(page, "GET /api/orders", serverError);
	const alert = page.getByRole("main").getByRole("alert");

	await page.goto("/orders");

	await expect(alert).toHaveText(ordersAlert);
});

// What a proxy with no backend behind it answers, such as nginx while the
// backend is down.
test("the orders page says the orders couldn't be read when the answer is one the spec doesn't declare", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await page.route("/api/orders", (route) =>
		route.fulfill({
			status: 502,
			contentType: "text/html",
			body: "<html><body><h1>502 Bad Gateway</h1></body></html>",
		}),
	);
	const alert = page.getByRole("main").getByRole("alert");

	await openSkippingRetryWaits(page, "/orders", alert);

	await expect(alert).toHaveText(ordersAlert);
});

function watchOrdersReads(page: Page): () => number {
	let requests = 0;
	page.on("request", (request) => {
		if (new URL(request.url()).pathname === "/api/orders") {
			requests++;
		}
	});
	return () => requests;
}

test("a read the API answers with a problem is requested once", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	const ordersReads = watchOrdersReads(page);
	await answerProblem(page, "GET /api/orders", serverError);
	const alert = page.getByRole("main").getByRole("alert");

	await page.goto("/orders");

	await expect(alert).toHaveText(ordersAlert);
	expect(ordersReads()).toBe(1);
});

test("a read the API wasn't reached for is requested 4 times before its alert", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	const ordersReads = watchOrdersReads(page);
	await page.route("/api/orders", (route) => route.abort("connectionrefused"));
	const alert = page.getByRole("main").getByRole("alert");

	await openSkippingRetryWaits(page, "/orders", alert);

	await expect(alert).toHaveText(ordersAlert);
	expect(ordersReads()).toBe(4);
});
