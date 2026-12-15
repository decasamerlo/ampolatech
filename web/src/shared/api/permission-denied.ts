import { ApiResponseError, type ErrorType } from "./call-api";

/**
 * Whether the API refused the request because the signed-in user's roles
 * don't grant the operation's permission: a problem whose `type` is
 * `/problems/permission-denied`, read from the type alone, never from its
 * `title` or `detail` (docs/conventions/api.md).
 */
export function isPermissionDenied(error: ErrorType<unknown> | Error): boolean {
	if (!(error instanceof ApiResponseError)) {
		return false;
	}
	const problem: unknown = error.problem;
	return (
		typeof problem === "object" &&
		problem !== null &&
		"type" in problem &&
		problem.type === "/problems/permission-denied"
	);
}
