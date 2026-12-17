import {
	answer,
	answerProblem,
	answerProblemOnce,
	countRequests,
	expect,
	test,
} from "./api";
import { openSkippingRetryWaits } from "./retry-waits";
import {
	oneOrder,
	salesAgent,
	serverError,
	serverErrorRequestId,
} from "./stubs";

// The Orders page's failed state, reached each way a read fails in
// src/shared/api/call-api.ts.

const notReachedAlert =
	"Não foi possível carregar os pedidos: o servidor não respondeu. Verifique sua conexão.";
const problemAlert =
	"Não foi possível carregar os pedidos: o servidor encontrou um erro.";

test("the orders page says the server didn't answer when the read gets no response", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await page.route("/api/orders", (route) => route.abort("connectionrefused"));
	const alert = page.getByRole("main").getByRole("alert");

	await openSkippingRetryWaits(page, "/orders", alert);

	await expect(alert).toHaveText(notReachedAlert);
});

test("the orders page says the server found an error when the API answers with a problem", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await answerProblem(page, "GET /api/orders", serverError);
	const alert = page.getByRole("main").getByRole("alert");

	await page.goto("/orders");

	await expect(alert).toHaveText(problemAlert);
});

test("the orders page shows the request's id beside its problem text", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await answerProblem(page, "GET /api/orders", serverError);
	const main = page.getByRole("main");

	await page.goto("/orders");

	await expect(
		main.getByText(`Código do erro: ${serverErrorRequestId}`, { exact: true }),
	).toBeVisible();
	await expect(main).not.toContainText("urn:uuid:");
});

// A status the spec doesn't declare for the read, sent as a problem, words
// the alert as the 500 does.
test("the orders page says the server found an error when the API answers a 404 problem", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await page.route("/api/orders", (route) =>
		route.fulfill({
			status: 404,
			contentType: "application/problem+json",
			body: JSON.stringify({
				title: "Not Found",
				status: 404,
				instance: "urn:uuid:4d7a1c9e-2b6f-4e03-8f5d-1a9c7e3b5d62",
			}),
		}),
	);
	const alert = page.getByRole("main").getByRole("alert");

	await page.goto("/orders");

	await expect(alert).toHaveText(problemAlert);
});

// What a proxy with no backend behind it answers, such as nginx while the
// backend is down.
test("the orders page says the server didn't answer when the answer is one the spec doesn't declare", async ({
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

	await expect(alert).toHaveText(notReachedAlert);
});

test("a read the API answers with a problem is requested once", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	const ordersReads = countRequests(page, "GET /api/orders");
	await answerProblem(page, "GET /api/orders", serverError);
	const alert = page.getByRole("main").getByRole("alert");

	await page.goto("/orders");

	await expect(alert).toHaveText(problemAlert);
	expect(ordersReads()).toBe(1);
});

test("a read the API wasn't reached for is requested 4 times before its alert", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	const ordersReads = countRequests(page, "GET /api/orders");
	await page.route("/api/orders", (route) => route.abort("connectionrefused"));
	const alert = page.getByRole("main").getByRole("alert");

	await openSkippingRetryWaits(page, "/orders", alert);

	await expect(alert).toHaveText(notReachedAlert);
	expect(ordersReads()).toBe(4);
});

test("the orders page reads the orders again when asked to try again", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await answerProblemOnce(page, "GET /api/orders", serverError, oneOrder);
	const ordersReads = countRequests(page, "GET /api/orders");
	const main = page.getByRole("main");
	await page.goto("/orders");
	await expect(main.getByRole("alert")).toHaveText(problemAlert);

	await main.getByRole("button", { name: "Tentar novamente" }).click();

	await expect(main.getByText("Maria Paciente")).toBeVisible();
	expect(ordersReads()).toBe(2);
});
