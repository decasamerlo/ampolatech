import type {
	BadRequestResponse,
	ContentTooLargeResponse,
	FieldError,
	ForbiddenResponse,
	InternalServerErrorResponse,
	Order,
	Permission,
	Prescription,
	SignedInUser,
} from "../src/shared/api/generated/model";

// The answers the tests give the app's reads, each typed with `satisfies`
// against a model Orval generates: "Typed stubs" in
// docs/conventions/testing.md says why.

// Every permission, in the Permission schema's order, as the API sends a
// user's.
const everyPermission = [
	"LIST_ORDERS",
	"OPEN_PRESCRIPTION_FILE",
	"REGISTER_ORDER",
	"REGISTER_PRESCRIPTION",
] satisfies Permission[];

export const salesAgent = {
	name: "Joana Exemplo",
	roles: ["SALES_AGENT"],
	permissions: everyPermission,
	pharmacy: { name: "Farmácia Exemplo" },
} satisfies SignedInUser;

export const pharmacistAndSalesAgent = {
	name: "Ana Lima",
	roles: ["PHARMACIST", "SALES_AGENT"],
	permissions: everyPermission,
	pharmacy: { name: "Farmácia Exemplo" },
} satisfies SignedInUser;

export const pharmacist = {
	name: "Ana Lima",
	roles: ["PHARMACIST"],
	permissions: everyPermission,
	pharmacy: { name: "Farmácia Exemplo" },
} satisfies SignedInUser;

/**
 * A sales agent whose roles grant every permission but `missing`: the web
 * app reads the permissions alone, never the roles, so the stub's roles
 * don't say which it holds.
 */
export function salesAgentWithout(missing: Permission) {
	return {
		...salesAgent,
		permissions: everyPermission.filter((held) => held !== missing),
	} satisfies SignedInUser;
}

export const noRole = {
	name: "Carlos Souza",
	roles: [],
	permissions: [],
	pharmacy: { name: "Farmácia Exemplo" },
} satisfies SignedInUser;

export const noOrders = [] satisfies Order[];

export const oneOrder = [
	{
		id: "5f0c7a2e-3b1d-4c8a-9e6f-2a7b8c9d0e1f",
		patientName: "Maria Paciente",
		doctorName: "Dr. Paulo Médico",
		createdAt: "2026-11-28T22:13:00Z",
		createdBy: { name: "Joana Exemplo" },
	},
] satisfies Order[];

export const orderWithPrescription = {
	id: "a4e2c6b8-1d3f-4a5c-8e7b-9f0d2c4e6a8b",
	patientName: "Marina Duarte",
	doctorName: "Dr. Paulo Reis",
	createdAt: "2026-11-27T14:30:00Z",
	createdBy: { name: "Joana Exemplo" },
	prescription: {
		id: "c9e1a3b5-7d2f-4b6c-a8e0-1f3d5b7c9e2a",
		files: [{ name: "frente.jpg" }, { name: "verso ção.pdf" }],
	},
} satisfies Order;

// The request ids the problem stubs carry, each in its stub's instance as
// urn:uuid: followed by the id (ADR 0015).
export const serverErrorRequestId = "5f0c2a7e-3b9d-4e61-8a2f-7c4d1e9b6a30";
export const permissionDeniedRequestId = "e2d9f4a1-7c3b-4f85-a0d6-9b1e3c5f7a28";

export const serverError = {
	title: "Internal Server Error",
	status: 500,
	instance: `urn:uuid:${serverErrorRequestId}`,
} satisfies InternalServerErrorResponse;

export const registeredOrder = {
	id: "8b1d3f4a-6c2e-4a9b-b7d5-1e3f5a7c9d2b",
	patientName: "Marina Duarte",
	doctorName: "Dr. Paulo Reis",
	createdAt: "2026-12-07T13:45:00Z",
	createdBy: { name: "Joana Exemplo" },
} satisfies Order;

export const registeredPrescription = {
	id: "3c7e9a1b-5d2f-4e8a-9b6c-0d4f2a8e6c1b",
	files: [{ name: "receita.pdf" }],
} satisfies Prescription;

/** A refused input, with an entry for each field refused. */
export function refused(...errors: FieldError[]) {
	return {
		type: "/problems/invalid-input",
		title: "Bad Request",
		status: 400,
		instance: "urn:uuid:a3e8d1c6-0f4b-4b27-9e5a-2d6c8f1b7e94",
		errors,
	} satisfies BadRequestResponse;
}

export const contentTooLarge = {
	title: "Content Too Large",
	status: 413,
	instance: "urn:uuid:c71b4e2d-9a0f-4d38-b6e1-5f2a8c3d9e07",
} satisfies ContentTooLargeResponse;

export const permissionDenied = {
	type: "/problems/permission-denied",
	title: "Forbidden",
	status: 403,
	instance: `urn:uuid:${permissionDeniedRequestId}`,
} satisfies ForbiddenResponse;
