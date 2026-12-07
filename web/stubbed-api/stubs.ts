import type {
	InternalServerErrorResponse,
	Order,
	SignedInUser,
} from "../src/shared/api/generated/model";

// The answers the tests give the app's reads, each typed with `satisfies`
// against a model Orval generates: "Typed stubs" in
// docs/conventions/testing.md says why.

export const salesAgent = {
	name: "Joana Exemplo",
	roles: ["SALES_AGENT"],
	pharmacy: { name: "Farmácia Exemplo" },
} satisfies SignedInUser;

export const pharmacistAndSalesAgent = {
	name: "Ana Lima",
	roles: ["PHARMACIST", "SALES_AGENT"],
	pharmacy: { name: "Farmácia Exemplo" },
} satisfies SignedInUser;

export const pharmacist = {
	name: "Ana Lima",
	roles: ["PHARMACIST"],
	pharmacy: { name: "Farmácia Exemplo" },
} satisfies SignedInUser;

export const noRole = {
	name: "Carlos Souza",
	roles: [],
	pharmacy: { name: "Farmácia Exemplo" },
} satisfies SignedInUser;

export const noOrders = [] satisfies Order[];

export const oneOrder = [
	{
		id: "5f0c7a2e-3b1d-4c8a-9e6f-2a7b8c9d0e1f",
		patientName: "Maria Paciente",
		doctorName: "Dr. Paulo Médico",
		registeredAt: "2026-11-28T22:13:00Z",
		registeredBy: { name: "Joana Exemplo" },
	},
] satisfies Order[];

export const serverError = {
	title: "Internal Server Error",
	status: 500,
} satisfies InternalServerErrorResponse;
