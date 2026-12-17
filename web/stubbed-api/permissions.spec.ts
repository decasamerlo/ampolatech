import {
	answer,
	answerProblem,
	answerProblemOnce,
	expect,
	holdPending,
	test,
} from "./api";
import {
	noOrders,
	noRole,
	orderWithPrescription,
	permissionDenied,
	permissionDeniedRequestId,
	salesAgent,
	salesAgentWithout,
	serverError,
} from "./stubs";

// What the Orders page shows the signed-in user by the permissions their
// roles grant, which /api/me answers, and how it words an operation the API
// refused for want of one.

test("the orders page hides the form from a user without REGISTER_ORDER", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgentWithout("REGISTER_ORDER"));
	await answer(page, "GET /api/orders", noOrders);

	await page.goto("/orders");

	await expect(
		page.getByText("Nenhum pedido registrado ainda.", { exact: true }),
	).toBeVisible();
	await expect(page.getByRole("form", { name: "Novo pedido" })).toHaveCount(0);
});

test("the form leaves the prescription out for a user without REGISTER_PRESCRIPTION", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgentWithout("REGISTER_PRESCRIPTION"));
	await answer(page, "GET /api/orders", noOrders);
	const form = page.getByRole("form", { name: "Novo pedido" });

	await page.goto("/orders");

	await expect(form.getByLabel("Nome do paciente")).toBeVisible();
	await expect(form.getByLabel("Receita (opcional)")).toHaveCount(0);
});

test("an order names its prescription's files without links for a user without OPEN_PRESCRIPTION_FILE", async ({
	page,
}) => {
	await answer(
		page,
		"GET /api/me",
		salesAgentWithout("OPEN_PRESCRIPTION_FILE"),
	);
	await answer(page, "GET /api/orders", [orderWithPrescription]);

	await page.goto("/orders");

	const order = page.getByRole("main").getByRole("listitem");
	await expect(order.getByText("frente.jpg", { exact: true })).toBeVisible();
	await expect(order.getByText("verso ção.pdf", { exact: true })).toBeVisible();
	await expect(order.getByRole("link")).toHaveCount(0);
});

// The test fails on a request no stub answers, so the list's read is
// checked as never sent.
test("the orders page neither shows nor reads the orders for a user without LIST_ORDERS", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgentWithout("LIST_ORDERS"));

	await page.goto("/orders");

	await expect(page.getByRole("form", { name: "Novo pedido" })).toBeVisible();
	await expect(page.getByRole("main").getByRole("list")).toHaveCount(0);
	await expect(
		page.getByText("Seu perfil não permite", { exact: false }),
	).toHaveCount(0);
});

test("the orders page tells a user with no permission that their role allows neither the form nor the orders", async ({
	page,
}) => {
	await answer(page, "GET /api/me", noRole);

	await page.goto("/orders");

	await expect(
		page
			.getByRole("main")
			.getByText("Seu perfil não permite ver nem registrar pedidos.", {
				exact: true,
			}),
	).toBeVisible();
	await expect(page.getByRole("form", { name: "Novo pedido" })).toHaveCount(0);
	await expect(page.getByRole("main").getByRole("list")).toHaveCount(0);
});

test("the orders page says it is loading while the user's permissions are read", async ({
	page,
}) => {
	await holdPending(page, "GET /api/me");

	await page.goto("/orders");

	await expect(
		page.getByRole("main").getByText("Carregando…", { exact: true }),
	).toBeVisible();
	await expect(page.getByRole("form", { name: "Novo pedido" })).toHaveCount(0);
});

// The header's alert words the failure and asks the read again
// (header.spec.ts), so the page adds no second alert.
test("the orders page shows nothing of the orders while the user's permissions can't be read", async ({
	page,
}) => {
	await answerProblem(page, "GET /api/me", serverError);

	await page.goto("/orders");

	await expect(page.getByRole("banner").getByRole("alert")).toBeVisible();
	await expect(page.getByRole("main").getByRole("alert")).toHaveCount(0);
	await expect(page.getByRole("form", { name: "Novo pedido" })).toHaveCount(0);
});

test("the orders page shows the form and the orders once the header reads the user again", async ({
	page,
}) => {
	await answerProblemOnce(page, "GET /api/me", serverError, salesAgent);
	await answer(page, "GET /api/orders", noOrders);
	await page.goto("/orders");
	const banner = page.getByRole("banner");
	await expect(banner.getByRole("alert")).toBeVisible();

	await banner.getByRole("button", { name: "Tentar novamente" }).click();

	await expect(page.getByRole("form", { name: "Novo pedido" })).toBeVisible();
	await expect(
		page.getByText("Nenhum pedido registrado ainda.", { exact: true }),
	).toBeVisible();
});

test("the orders page says the user's role doesn't allow the orders when the API refuses their read", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await answerProblem(page, "GET /api/orders", permissionDenied);

	await page.goto("/orders");

	await expect(page.getByRole("main").getByRole("alert")).toHaveText(
		"Não foi possível carregar os pedidos: seu perfil não tem permissão para isso.",
	);
	await expect(page.getByText(permissionDeniedRequestId)).toHaveCount(0);
});

const permissionDeniedAlert =
	"Não foi possível registrar o pedido: seu perfil não tem permissão para isso.";

test("the form says the user's role doesn't allow it when the API refuses the order", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await answer(page, "GET /api/orders", noOrders);
	await answerProblem(page, "POST /api/orders", permissionDenied);
	const form = page.getByRole("form", { name: "Novo pedido" });
	await page.goto("/orders");
	await form.getByLabel("Nome do paciente").fill("Marina Duarte");
	await form.getByLabel("Nome do médico").fill("Dr. Paulo Reis");

	await form.getByRole("button", { name: "Registrar pedido" }).click();

	await expect(form.getByRole("alert")).toHaveText(permissionDeniedAlert);
	await expect(page.getByText(permissionDeniedRequestId)).toHaveCount(0);
});

test("the form says the user's role doesn't allow it when the API refuses the prescription", async ({
	page,
}) => {
	await answer(page, "GET /api/me", salesAgent);
	await answer(page, "GET /api/orders", noOrders);
	await answerProblem(page, "POST /api/prescriptions", permissionDenied);
	const form = page.getByRole("form", { name: "Novo pedido" });
	await page.goto("/orders");
	await form.getByLabel("Nome do paciente").fill("Marina Duarte");
	await form.getByLabel("Nome do médico").fill("Dr. Paulo Reis");
	await form.getByLabel("Receita (opcional)").setInputFiles({
		name: "receita.pdf",
		mimeType: "application/pdf",
		buffer: Buffer.from("%PDF-1.7\n"),
	});

	await form.getByRole("button", { name: "Registrar pedido" }).click();

	await expect(form.getByRole("alert")).toHaveText(permissionDeniedAlert);
});
