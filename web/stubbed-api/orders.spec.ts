import { answer, expect, holdPending, test } from "./api";
import { noOrders, oneOrder, orderWithPrescription, salesAgent } from "./stubs";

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

// Each link is checked, not followed: the stubs answer the page that opens
// it, and the new tab's request would leave the browser
// (docs/conventions/testing.md).
test("an order links each file of its prescription, each opening in a new tab", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await answer(page, "GET /api/orders", [orderWithPrescription]);

	await page.goto("/orders");

	const order = page.getByRole("main").getByRole("listitem");
	await expect(order.getByRole("link")).toHaveText([
		"frente.jpg",
		"verso ção.pdf",
	]);
	for (const [position, name] of ["frente.jpg", "verso ção.pdf"].entries()) {
		const link = order.getByRole("link", { name });
		await expect(link).toHaveAttribute(
			"href",
			`/api/orders/a4e2c6b8-1d3f-4a5c-8e7b-9f0d2c4e6a8b/prescription/files/${position}`,
		);
		await expect(link).toHaveAttribute("target", "_blank");
		await expect(link).toHaveAttribute("rel", "noopener noreferrer");
	}
});

test("an order with no prescription says so where its links would be", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await answer(page, "GET /api/orders", oneOrder);

	await page.goto("/orders");

	const order = page.getByRole("main").getByRole("listitem");
	await expect(
		order.getByRole("definition").getByText("sem receita", { exact: true }),
	).toBeVisible();
	await expect(order.getByRole("link")).toHaveCount(0);
});
