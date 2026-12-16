import { ApiResponseError, type ErrorType } from "./call-api";

const URN_UUID = "urn:uuid:";

/**
 * The id of the request a problem answered, read from the problem's
 * `instance`, `urn:uuid:` followed by the id the backend's log lines carry
 * (ADR 0015). It answers the UUID alone, so it reads as the log line does,
 * and nothing for an error that carries no such `instance`.
 */
export function requestIdOf(
	error: ErrorType<unknown> | Error,
): string | undefined {
	if (!(error instanceof ApiResponseError)) {
		return undefined;
	}
	const problem: unknown = error.problem;
	if (
		typeof problem === "object" &&
		problem !== null &&
		"instance" in problem &&
		typeof problem.instance === "string" &&
		problem.instance.startsWith(URN_UUID)
	) {
		return problem.instance.slice(URN_UUID.length);
	}
	return undefined;
}
