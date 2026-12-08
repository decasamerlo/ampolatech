import { expect, test } from "@playwright/test";

// A PDF of 2 MiB: its header, filled with zeros up to its size, as the
// backend's tests build theirs. Over nginx's default 1 MiB limit, so the
// request goes through the limit web/nginx.conf raises for /api/.
const prescriptionPdf = Buffer.concat([
	Buffer.from("%PDF-1.7\n"),
	Buffer.alloc(2 * 1024 * 1024 - 9),
]);

// Both projects register into one run's database, so each names its own
// patient and looks for its order anywhere in the list.
test("a sales agent registers an order with its prescription, and the list shows it", async ({
	page,
}, testInfo) => {
	const patientName = `Paciente ${testInfo.project.name}`;
	await page.goto("/orders");
	const form = page.getByRole("form", { name: "Novo pedido" });

	await form.getByLabel("Nome do paciente").fill(patientName);
	await form.getByLabel("Nome do médico").fill("Dr. Paulo Reis");
	await form.getByLabel("Receita (opcional)").setInputFiles([
		{
			name: "receita.pdf",
			mimeType: "application/pdf",
			buffer: prescriptionPdf,
		},
	]);
	await form.getByRole("button", { name: "Registrar pedido" }).click();

	await expect(form.getByLabel("Nome do paciente")).toHaveValue("");
	const order = page
		.getByRole("main")
		.getByRole("listitem")
		.filter({ hasText: patientName });
	await expect(order).toHaveCount(1);
	await expect(
		order.getByText("Dr. Paulo Reis", { exact: true }),
	).toBeVisible();
});
