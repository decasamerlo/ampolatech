import type {
	InternalServerErrorResponse,
	Order,
	SignedInUser,
} from "../src/shared/api/generated/model";

// The answers the tests give the app's reads, each typed with `satisfies`
// against a model Orval generates: "Typed stubs" in
// docs/conventions/testing.md says why.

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

export const serverError = {
	title: "Internal Server Error",
	status: 500,
} satisfies InternalServerErrorResponse;
