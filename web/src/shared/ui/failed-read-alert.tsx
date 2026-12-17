import { ApiUnreachableError, type ErrorType } from "@/shared/api/call-api";
import { isPermissionDenied } from "@/shared/api/permission-denied";
import { requestIdOf } from "@/shared/api/request-id";
import { Button } from "./button";
import { cn } from "./cn";
import { RequestId } from "./request-id";

/**
 * A read's alert: the text for the way the read failed, and a button that
 * asks the read again. One text covers every problem the API answers,
 * whatever its status, but a refused permission, which has a text of its
 * own when the read's spec declares one (docs/conventions/api.md). The
 * problem text shows the id of the request beside it, which the backend's
 * log lines carry (ADR 0015).
 */
export function FailedReadAlert({
	error,
	notReached,
	problem,
	permissionDenied,
	onRetry,
	className,
}: {
	error: ErrorType<unknown>;
	/** What shows when the API wasn't reached. */
	notReached: string;
	/**
	 * What shows when the API answered a problem, but a refused permission
	 * when `permissionDenied` is given.
	 */
	problem: string;
	/**
	 * What shows when the API refused the read for want of a permission,
	 * given for a read whose spec declares that problem.
	 */
	permissionDenied?: string;
	onRetry: () => void;
	className?: string;
}) {
	const { text, requestId } = shownFor(error, {
		notReached,
		problem,
		permissionDenied,
	});
	return (
		<div className={cn("flex flex-wrap items-center gap-2", className)}>
			<div>
				<p role="alert" className="text-red-700">
					{text}
				</p>
				{requestId && <RequestId id={requestId} />}
			</div>
			<Button type="button" variant="outline" size="sm" onClick={onRetry}>
				Tentar novamente
			</Button>
		</div>
	);
}

// The text for the way the read failed, and the request's id when the text
// is the problem text.
function shownFor(
	error: ErrorType<unknown>,
	texts: { notReached: string; problem: string; permissionDenied?: string },
): { text: string; requestId?: string } {
	if (error instanceof ApiUnreachableError) {
		return { text: texts.notReached };
	}
	if (texts.permissionDenied !== undefined && isPermissionDenied(error)) {
		return { text: texts.permissionDenied };
	}
	return { text: texts.problem, requestId: requestIdOf(error) };
}
