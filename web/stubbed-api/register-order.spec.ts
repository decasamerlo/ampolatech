import type { Page } from "@playwright/test";
import {
	answer,
	answerProblem,
	answerProblemOnce,
	countRequests,
	expect,
	holdPending,
	test,
} from "./api";
import {
	contentTooLarge,
	noOrders,
	refused,
	registeredOrder,
	registeredPrescription,
	salesAgent,
	serverError,
	serverErrorRequestId,
} from "./stubs";

// The Orders page's form, which registers the prescription the picked
// files make, then the order.

const problemAlert =
	"Não foi possível registrar o pedido: o servidor encontrou um erro. Tente novamente.";
const notReachedAlert =
	"Não foi possível confirmar o registro do pedido: o servidor não respondeu. Confira a lista de pedidos antes de enviar de novo.";

const scan = {
	name: "receita.pdf",
	mimeType: "application/pdf",
	buffer: Buffer.from("%PDF-1.7\n"),
};
const photo = {
	name: "verso.jpg",
	mimeType: "image/jpeg",
	buffer: Buffer.from([0xff, 0xd8, 0xff]),
};

test.beforeEach(async ({ page }) => {
	await answer(page, "GET /api/me", salesAgent);
	await answer(page, "GET /api/orders", noOrders);
});

function form(page: Page) {
	const form = page.getByRole("form", { name: "Novo pedido" });
	return {
		patientName: form.getByLabel("Nome do paciente"),
		doctorName: form.getByLabel("Nome do médico"),
		files: form.getByLabel("Receita (opcional)"),
		pickedFile: (name: string) =>
			form
				.getByRole("list", { name: "Arquivos selecionados" })
				.getByRole("listitem")
				.filter({ hasText: name }),
		alert: form.getByRole("alert"),
		// Hidden from assistive technology, which reaches the labelled input.
		chooseFiles: form.getByText("Escolher arquivos"),
		removeFiles: form.getByRole("button", { name: "Remover arquivos" }),
		register: form.getByRole("button", { name: "Registrar pedido" }),
	};
}

async function fillNames(page: Page) {
	await form(page).patientName.fill("Marina Duarte");
	await form(page).doctorName.fill("Dr. Paulo Reis");
}

for (const { code, field, message } of [
	{ code: "EMPTY", field: "files[0]", message: "O arquivo está vazio." },
	{
		code: "BLANK_NAME",
		field: "files[0]",
		message: "O arquivo está sem nome.",
	},
	{
		code: "TOO_LARGE",
		field: "files[0]",
		message: "O arquivo tem mais de 10 MB.",
	},
	{
		code: "UNSUPPORTED_TYPE",
		field: "files[0]",
		message: "O arquivo não é JPEG, PNG nem PDF.",
	},
] as const) {
	test(`the form shows ${code} beside the file it names`, async ({ page }) => {
		await answerProblem(
			page,
			"POST /api/prescriptions",
			refused({ field, code }),
		);
		await page.goto("/orders");
		await fillNames(page);
		await form(page).files.setInputFiles([scan]);

		await form(page).register.click();

		await expect(form(page).pickedFile("receita.pdf")).toContainText(message);
	});
}

test("the form shows a file's refusal beside the file it names by its position", async ({
	page,
}) => {
	await answerProblem(
		page,
		"POST /api/prescriptions",
		refused({ field: "files[1]", code: "EMPTY" }),
	);
	await page.goto("/orders");
	await fillNames(page);
	await form(page).files.setInputFiles([scan, photo]);

	await form(page).register.click();

	await expect(form(page).pickedFile("verso.jpg")).toContainText(
		"O arquivo está vazio.",
	);
	await expect(form(page).pickedFile("receita.pdf")).toHaveText("receita.pdf");
});

test("the picker's button opens the file chooser, and the picker says how many files it holds", async ({
	page,
}) => {
	await page.goto("/orders");
	const chooser = page.waitForEvent("filechooser");

	await form(page).chooseFiles.click();
	await (await chooser).setFiles([scan, photo]);

	await expect(form(page).files).toBeFocused();
	await expect(form(page).files).toHaveAccessibleDescription(
		"2 arquivos selecionados",
	);
	await expect(form(page).pickedFile("verso.jpg")).toBeVisible();
});

test("the picker's remove button drops the files, so the order is sent alone", async ({
	page,
}) => {
	await answer(page, "POST /api/orders", registeredOrder);
	const prescriptions = countRequests(page, "POST /api/prescriptions");
	const orders = countRequests(page, "POST /api/orders");
	await page.goto("/orders");
	await fillNames(page);
	await form(page).files.setInputFiles([scan]);

	await form(page).removeFiles.click();

	await expect(form(page).files).toBeFocused();
	// An empty value: the input holds none of the files removed.
	await expect(form(page).files).toHaveValue("");
	await expect(form(page).files).toHaveAccessibleDescription(
		"Nenhum arquivo selecionado",
	);
	await form(page).register.click();
	await expect(form(page).patientName).toHaveValue("");
	expect(prescriptions()).toBe(0);
	expect(orders()).toBe(1);
});

test("the form shows REQUIRED for the files beside the picker", async ({
	page,
}) => {
	await answerProblem(
		page,
		"POST /api/prescriptions",
		refused({ field: "files", code: "REQUIRED" }),
	);
	await page.goto("/orders");
	await fillNames(page);
	await form(page).files.setInputFiles([scan]);

	await form(page).register.click();

	await expect(form(page).files).toHaveAccessibleDescription(
		"1 arquivo selecionado Selecione ao menos um arquivo.",
	);
});

for (const { field, label, message } of [
	{
		field: "patientName",
		label: "Nome do paciente",
		message: "Informe o nome do paciente.",
	},
	{
		field: "doctorName",
		label: "Nome do médico",
		message: "Informe o nome do médico.",
	},
] as const) {
	test(`the form shows BLANK for ${field} beside its input`, async ({
		page,
	}) => {
		await answerProblem(
			page,
			"POST /api/orders",
			refused({ field, code: "BLANK" }),
		);
		await page.goto("/orders");
		await fillNames(page);

		await form(page).register.click();

		await expect(
			page.getByRole("form").getByLabel(label),
		).toHaveAccessibleDescription(message);
	});

	for (const blank of ["", "   ", "\u2003"]) {
		test(`the form refuses a ${field} of ${JSON.stringify(blank)} before any request`, async ({
			page,
		}) => {
			const orders = countRequests(page, "POST /api/orders");
			await page.goto("/orders");
			await fillNames(page);
			await page.getByRole("form").getByLabel(label).fill(blank);

			await form(page).register.click();

			await expect(
				page.getByRole("form").getByLabel(label),
			).toHaveAccessibleDescription(message);
			expect(orders()).toBe(0);
		});
	}
}

// The domain counts as whitespace what Java's String.isBlank does, which
// leaves out a no-break space.
test("the form sends a name of a no-break space alone, which the domain doesn't count as blank", async ({
	page,
}) => {
	await answer(page, "POST /api/orders", registeredOrder);
	const orders = countRequests(page, "POST /api/orders");
	await page.goto("/orders");
	await fillNames(page);
	await form(page).patientName.fill("\u00a0");

	await form(page).register.click();

	await expect(form(page).patientName).toHaveValue("");
	expect(orders()).toBe(1);
});

test("the form disables its button while it is submitting, and a second send sends nothing", async ({
	page,
}) => {
	await holdPending(page, "POST /api/orders");
	const orders = countRequests(page, "POST /api/orders");
	await page.goto("/orders");
	await fillNames(page);

	await form(page).register.click();
	await expect(form(page).register).toBeDisabled();
	// Forced, since Playwright otherwise waits for the button to be enabled.
	await form(page).register.click({ force: true });

	await expect.poll(orders).toBe(1);
	await page.waitForTimeout(200);
	expect(orders()).toBe(1);
});

test("the form shows an unknown prescription as the alert, and registers the files again on the next send", async ({
	page,
}) => {
	await answer(page, "POST /api/prescriptions", registeredPrescription);
	await answerProblemOnce(
		page,
		"POST /api/orders",
		refused({ field: "prescriptionId", code: "UNKNOWN" }),
		registeredOrder,
	);
	const prescriptions = countRequests(page, "POST /api/prescriptions");
	await page.goto("/orders");
	await fillNames(page);
	await form(page).files.setInputFiles([scan]);

	await form(page).register.click();
	await expect(form(page).alert).toHaveText(
		"A receita enviada não foi encontrada. Registre o pedido de novo.",
	);
	await form(page).register.click();

	await expect(form(page).patientName).toHaveValue("");
	expect(prescriptions()).toBe(2);
});

for (const { request, fail, alert } of [
	{
		request: "the prescription's request answers 413",
		fail: (page: Page) =>
			answerProblem(page, "POST /api/prescriptions", contentTooLarge),
		alert: problemAlert,
	},
	{
		request: "the prescription's request answers 500",
		fail: (page: Page) =>
			answerProblem(page, "POST /api/prescriptions", serverError),
		alert: problemAlert,
	},
	{
		// Spring's own 400, which the spec's BadRequest leaves out, so a test
		// writes it inline (docs/conventions/testing.md).
		request: "the prescription's request answers a 400 with no entry",
		fail: (page: Page) =>
			page.route("/api/prescriptions", (route) =>
				route.fulfill({
					status: 400,
					contentType: "application/problem+json",
					body: JSON.stringify({
						title: "Bad Request",
						status: 400,
						instance: "urn:uuid:9b2e6f1a-4c8d-4a75-b3e0-6d1f9a2c4e87",
					}),
				}),
			),
		alert: problemAlert,
	},
	{
		request: "the prescription's request gets no answer",
		fail: (page: Page) =>
			page.route("/api/prescriptions", (route) =>
				route.abort("connectionrefused"),
			),
		alert: notReachedAlert,
	},
	{
		request: "the order's request answers 500",
		fail: async (page: Page) => {
			await answer(page, "POST /api/prescriptions", registeredPrescription);
			await answerProblem(page, "POST /api/orders", serverError);
		},
		alert: problemAlert,
	},
	{
		request: "the order's request answers an entry the form has no place for",
		fail: async (page: Page) => {
			await answer(page, "POST /api/prescriptions", registeredPrescription);
			await answerProblem(
				page,
				"POST /api/orders",
				refused({ field: "patientName", code: "UNKNOWN" }),
			);
		},
		alert: problemAlert,
	},
	{
		request: "the order's request gets no answer",
		fail: async (page: Page) => {
			await answer(page, "POST /api/prescriptions", registeredPrescription);
			await page.route("/api/orders", (route) =>
				route.request().method() === "POST"
					? route.abort("connectionrefused")
					: route.fallback(),
			);
		},
		alert: notReachedAlert,
	},
]) {
	test(`the form shows its alert when ${request}`, async ({ page }) => {
		await fail(page);
		await page.goto("/orders");
		await fillNames(page);
		await form(page).files.setInputFiles([scan]);

		await form(page).register.click();

		await expect(form(page).alert).toHaveText(alert);
	});
}

test("the form shows the request's id beside its problem text", async ({
	page,
}) => {
	await answerProblem(page, "POST /api/orders", serverError);
	await page.goto("/orders");
	await fillNames(page);

	await form(page).register.click();

	await expect(form(page).alert).toHaveText(problemAlert);
	await expect(
		page
			.getByRole("form", { name: "Novo pedido" })
			.getByText(`Código do erro: ${serverErrorRequestId}`, { exact: true }),
	).toBeVisible();
});

test("the form resends the order alone after the order's request fails", async ({
	page,
}) => {
	await answer(page, "POST /api/prescriptions", registeredPrescription);
	await answerProblemOnce(
		page,
		"POST /api/orders",
		serverError,
		registeredOrder,
	);
	const prescriptions = countRequests(page, "POST /api/prescriptions");
	const orders = countRequests(page, "POST /api/orders");
	await page.goto("/orders");
	await fillNames(page);
	await form(page).files.setInputFiles([scan]);

	await form(page).register.click();
	await expect(form(page).alert).toHaveText(problemAlert);
	await form(page).register.click();

	await expect(form(page).patientName).toHaveValue("");
	expect(prescriptions()).toBe(1);
	expect(orders()).toBe(2);
});

test("the form registers the new files after the picked files change", async ({
	page,
}) => {
	await answer(page, "POST /api/prescriptions", registeredPrescription);
	await answerProblemOnce(
		page,
		"POST /api/orders",
		serverError,
		registeredOrder,
	);
	const sent: string[] = [];
	page.on("request", (request) => {
		if (new URL(request.url()).pathname === "/api/prescriptions") {
			sent.push(request.postDataBuffer()?.toString("latin1") ?? "");
		}
	});
	await page.goto("/orders");
	await fillNames(page);
	await form(page).files.setInputFiles([scan]);

	await form(page).register.click();
	await expect(form(page).alert).toHaveText(problemAlert);
	await form(page).files.setInputFiles([photo]);
	await form(page).register.click();

	await expect(form(page).patientName).toHaveValue("");
	expect(sent).toHaveLength(2);
	expect(sent[1]).toContain('filename="verso.jpg"');
});

test("the form clears after a registration, and the list shows the new order", async ({
	page,
}) => {
	await answer(page, "POST /api/prescriptions", registeredPrescription);
	await answer(page, "POST /api/orders", registeredOrder);
	await page.goto("/orders");
	await fillNames(page);
	await form(page).files.setInputFiles([scan]);
	await answer(page, "GET /api/orders", [registeredOrder]);

	await form(page).register.click();

	await expect(form(page).patientName).toHaveValue("");
	await expect(form(page).doctorName).toHaveValue("");
	await expect(form(page).files).toHaveValue("");
	await expect(
		page.getByRole("list", { name: "Arquivos selecionados" }),
	).toHaveCount(0);
	await expect(
		page.getByRole("main").getByRole("listitem").getByText("Marina Duarte"),
	).toBeVisible();
});

test("the form reads the order list again after the order's request gets no answer", async ({
	page,
}) => {
	await answer(page, "POST /api/prescriptions", registeredPrescription);
	await page.route("/api/orders", (route) =>
		route.request().method() === "POST"
			? route.abort("connectionrefused")
			: route.fallback(),
	);
	await page.goto("/orders");
	await fillNames(page);
	await form(page).files.setInputFiles([scan]);
	await answer(page, "GET /api/orders", [registeredOrder]);

	await form(page).register.click();

	await expect(form(page).alert).toHaveText(notReachedAlert);
	await expect(
		page.getByRole("main").getByRole("listitem").getByText("Marina Duarte"),
	).toBeVisible();
});

test("the form can send again while the order list's re-read retries", async ({
	page,
}) => {
	await answer(page, "POST /api/prescriptions", registeredPrescription);
	await page.route("/api/orders", (route) =>
		route.request().method() === "POST"
			? route.abort("connectionrefused")
			: route.fallback(),
	);
	await page.goto("/orders");
	await fillNames(page);
	await page.route("/api/orders", (route) =>
		route.request().method() === "GET"
			? route.abort("connectionrefused")
			: route.fallback(),
	);

	await form(page).register.click();

	await expect(form(page).alert).toHaveText(notReachedAlert);
	await expect(form(page).register).toBeEnabled();
});
