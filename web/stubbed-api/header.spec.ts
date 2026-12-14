import {
	answer,
	answerProblem,
	answerProblemOnce,
	countRequests,
	expect,
	holdPending,
	test,
} from "./api";
import { openSkippingRetryWaits } from "./retry-waits";
import {
	noOrders,
	noRole,
	pharmacist,
	pharmacistAndSalesAgent,
	salesAgent,
	serverError,
} from "./stubs";

const notReachedAlert =
	"Não foi possível carregar seus dados: o servidor não respondeu. Verifique sua conexão.";
const problemAlert =
	"Não foi possível carregar seus dados: o servidor encontrou um erro.";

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

test("the header says the server found an error when the API answers with a problem", async ({
	page,
}) => {
	await answerProblem(page, "GET /api/me", serverError);
	await answer(page, "GET /api/orders", noOrders);
	const alert = page.getByRole("banner").getByRole("alert");

	await page.goto("/orders");

	await expect(alert).toHaveText(problemAlert);
});

test("the header says the server didn't answer when the read gets no response", async ({
	page,
}) => {
	await page.route("/api/me", (route) => route.abort("connectionrefused"));
	await answer(page, "GET /api/orders", noOrders);
	const alert = page.getByRole("banner").getByRole("alert");

	await openSkippingRetryWaits(page, "/orders", alert);

	await expect(alert).toHaveText(notReachedAlert);
});

test("the header reads the user again when asked to try again", async ({
	page,
}) => {
	await answerProblemOnce(page, "GET /api/me", serverError, salesAgent);
	await answer(page, "GET /api/orders", noOrders);
	const userReads = countRequests(page, "GET /api/me");
	const banner = page.getByRole("banner");
	await page.goto("/orders");
	await expect(banner.getByRole("alert")).toHaveText(problemAlert);

	await banner.getByRole("button", { name: "Tentar novamente" }).click();

	await expect(banner.getByText("Joana Exemplo")).toBeVisible();
	expect(userReads()).toBe(2);
});
