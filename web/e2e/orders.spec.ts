import { expect, test } from "@playwright/test";

// The local profile seeds no order.
test("the orders page says the pharmacy has no orders yet", async ({
	page,
}) => {
	await page.goto("/orders");

	await expect(page.getByRole("heading", { name: "Pedidos" })).toBeVisible();
	await expect(
		page.getByRole("main").getByText("Nenhum pedido registrado ainda.", {
			exact: true,
		}),
	).toBeVisible();
});
