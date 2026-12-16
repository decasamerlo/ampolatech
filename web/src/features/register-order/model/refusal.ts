import { ApiUnreachableError, type ErrorType } from "@/shared/api/call-api";
import type { FieldError, FieldErrorCode } from "@/shared/api/generated/model";
import { isPermissionDenied } from "@/shared/api/permission-denied";
import { requestIdOf } from "@/shared/api/request-id";
import { type NameField, nameMessages } from "./names-schema";

const problemAlert =
	"Não foi possível registrar o pedido: o servidor encontrou um erro. Tente novamente.";

const permissionDeniedAlert =
	"Não foi possível registrar o pedido: seu perfil não tem permissão para isso.";

const notReachedAlert =
	"Não foi possível confirmar o registro do pedido: o servidor não respondeu. Confira a lista de pedidos antes de enviar de novo.";

export const unknownPrescriptionAlert =
	"A receita enviada não foi encontrada. Registre o pedido de novo.";

/** Where the form shows what a failed request said. */
export type Refusal = {
	names: Partial<Record<NameField, string>>;
	/** A refusal of the files as a whole, shown beside the picker. */
	files?: string;
	/** A refusal of one file, by its position among the picked files. */
	fileAt: Record<number, string>;
	/** What shows as the form's one alert. */
	alert?: string;
	/**
	 * The id of the request that answered the problem, shown beside the
	 * alert when the alert is the problem text (ADR 0015).
	 */
	requestId?: string;
	/** Whether the held prescription is no longer one to send. */
	forgetPrescription: boolean;
	/** Whether the API wasn't reached, so the write may have landed. */
	mayHaveLanded: boolean;
};

/** Nothing refused: what the form shows before a request fails. */
export const noRefusal: Refusal = {
	names: {},
	fileAt: {},
	forgetPrescription: false,
	mayHaveLanded: false,
};

const fileField = /^files\[(\d+)\]$/;

/**
 * Reads a failed request's error: each entry of a refused input where its
 * field shows, and anything else as the one alert, worded by whether the
 * API was reached and, when it answered, by whether it refused a permission
 * (docs/conventions/api.md).
 */
export function refusalOf(error: ErrorType<unknown> | Error): Refusal {
	const refusal: Refusal = { ...noRefusal, names: {}, fileAt: {} };
	if (error instanceof ApiUnreachableError) {
		return { ...refusal, alert: notReachedAlert, mayHaveLanded: true };
	}
	if (isPermissionDenied(error)) {
		return { ...refusal, alert: permissionDeniedAlert };
	}
	const errors = entriesOf(error);
	if (errors === undefined) {
		return { ...refusal, alert: problemAlert, requestId: requestIdOf(error) };
	}

	for (const entry of errors) {
		if (!place(refusal, entry)) {
			refusal.alert = problemAlert;
		}
	}
	if (refusal.alert === problemAlert) {
		refusal.requestId = requestIdOf(error);
	}
	return refusal;
}

// A 400 of Spring's own is a Problem with no entry, which the spec's
// BadRequest leaves out, so the body is checked for entries before they
// are read (docs/conventions/api.md).
function entriesOf(
	error: ErrorType<unknown> | Error,
): FieldError[] | undefined {
	if (!("problem" in error)) {
		return undefined;
	}
	const problem: unknown = error.problem;
	if (
		typeof problem === "object" &&
		problem !== null &&
		"errors" in problem &&
		Array.isArray(problem.errors) &&
		problem.errors.length > 0
	) {
		return problem.errors as FieldError[];
	}
	return undefined;
}

// Puts an entry where it shows, and answers whether the form has a place
// for it.
function place(refusal: Refusal, { field, code }: FieldError): boolean {
	if (field === "patientName" || field === "doctorName") {
		if (code !== "REQUIRED" && code !== "BLANK") {
			return false;
		}
		refusal.names[field] = nameMessages[field];
		return true;
	}
	if (field === "prescriptionId") {
		if (code !== "UNKNOWN") {
			return false;
		}
		refusal.alert = unknownPrescriptionAlert;
		refusal.forgetPrescription = true;
		return true;
	}
	const message = fileMessage(code);
	if (message === undefined) {
		return false;
	}
	if (field === "files") {
		refusal.files = message;
		return true;
	}
	const position = fileField.exec(field)?.[1];
	if (position === undefined) {
		return false;
	}
	refusal.fileAt[Number(position)] = message;
	return true;
}

function fileMessage(code: FieldErrorCode): string | undefined {
	switch (code) {
		case "REQUIRED":
			return "Selecione ao menos um arquivo.";
		case "EMPTY":
			return "O arquivo está vazio.";
		case "BLANK_NAME":
			return "O arquivo está sem nome.";
		case "TOO_LARGE":
			return "O arquivo tem mais de 10 MB.";
		case "UNSUPPORTED_TYPE":
			return "O arquivo não é JPEG, PNG nem PDF.";
		case "BLANK":
		case "UNKNOWN":
			return undefined;
	}
}
