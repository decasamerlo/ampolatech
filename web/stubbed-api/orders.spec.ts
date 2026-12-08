import { answer, expect, holdPending, test } from "./api";
import { noOrders, oneOrder, salesAgent } from "./stubs";

test("the orders page says it is loading while the orders are read", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await holdPending(page, "GET /api/orders");

	await page.goto("/orders");

	await expect(
		page.getByRole("main").getByText("Carregando…", { exact: true }),
	).toBeVisible();
});

test("the orders page shows each order's patient, doctor and who registered it", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await answer(page, "GET /api/orders", oneOrder);

	await page.goto("/orders");

	const order = page.getByRole("main").getByRole("listitem");
	await expect(order).toHaveCount(1);
	await expect(
		order.getByText("Maria Paciente", { exact: true }),
	).toBeVisible();
	await expect(
		order.getByText("Dr. Paulo Médico", { exact: true }),
	).toBeVisible();
	await expect(order.getByText("Joana Exemplo", { exact: true })).toBeVisible();
});

// oneOrder was registered at 22:13 UTC on 28 November 2026.
for (const { timezoneId, shown } of [
	{ timezoneId: "America/Sao_Paulo", shown: "28/11/2026 19:13" },
	{ timezoneId: "Asia/Tokyo", shown: "29/11/2026 07:13" },
]) {
	test.describe(`in ${timezoneId}`, () => {
		test.use({ timezoneId });

		test(`an order shows when it was registered as ${shown}`, async ({
			page,
		}) => {
			await answer(page, "GET /api/me", salesAgent);
			await answer(page, "GET /api/orders", oneOrder);

			await page.goto("/orders");

			await expect(page.getByRole("main").locator("time")).toHaveText(shown);
		});
	});
}

test("the orders page says the pharmacy has no orders yet", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await answer(page, "GET /api/orders", noOrders);

	await page.goto("/orders");

	await expect(
		page.getByRole("main").getByText("Nenhum pedido registrado ainda.", {
			exact: true,
		}),
	).toBeVisible();
});
