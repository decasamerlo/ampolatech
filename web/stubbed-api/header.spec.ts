import { answer, answerProblem, expect, holdPending, test } from "./api";
import { openSkippingRetryWaits } from "./retry-waits";
import {
	noOrders,
	noRole,
	pharmacist,
	pharmacistAndSalesAgent,
	serverError,
} from "./stubs";

test("the header joins a user's roles in the order the API sends them", async ({
	page,
}) => {
	await answer(page, "GET /api/me", pharmacistAndSalesAgent);
	await answer(page, "GET /api/orders", noOrders);

	await page.goto("/orders");

	await expect(
		page
			.getByRole("banner")
			.getByText("Farmacêutico, Vendedor", { exact: true }),
	).toBeVisible();
});

test("the header names a pharmacist's role", async ({ page }) => {
	await answer(page, "GET /api/me", pharmacist);
	await answer(page, "GET /api/orders", noOrders);

	await page.goto("/orders");

	await expect(
		page.getByRole("banner").getByText("Farmacêutico", { exact: true }),
	).toBeVisible();
});

test("the header says a user with no role has none", async ({ page }) => {
	await answer(page, "GET /api/me", noRole);
	await answer(page, "GET /api/orders", noOrders);

	await page.goto("/orders");

	await expect(
		page.getByRole("banner").getByText("Sem perfil", { exact: true }),
	).toBeVisible();
});

test("the header says it is loading while the user is read", async ({
	page,
}) => {
	await holdPending(page, "GET /api/me");
	await answer(page, "GET /api/orders", noOrders);

	await page.goto("/orders");

	await expect(
		page.getByRole("banner").getByText("Carregando…", { exact: true }),
	).toBeVisible();
});

test("the header says the user couldn't be read when the read fails", async ({
	page,
}) => {
	await answerProblem(page, "GET /api/me", serverError);
	await answer(page, "GET /api/orders", noOrders);
	const alert = page.getByRole("banner").getByRole("alert");

	await openSkippingRetryWaits(page, "/orders", alert);

	await expect(alert).toHaveText(
		"Não foi possível carregar seus dados. Recarregue a página.",
	);
});
