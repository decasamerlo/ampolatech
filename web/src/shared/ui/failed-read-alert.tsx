import { ApiUnreachableError, type ErrorType } from "@/shared/api/call-api";
import { isPermissionDenied } from "@/shared/api/permission-denied";
import { Button } from "./button";
import { cn } from "./cn";

/**
 * A read's alert: the text for the way the read failed, and a button that
 * asks the read again. One text covers every problem the API answers,
 * whatever its status, but a refused permission, which has a text of its
 * own when the read's spec declares one (docs/conventions/api.md).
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
	return (
		<div className={cn("flex flex-wrap items-center gap-2", className)}>
			<p role="alert" className="text-red-700">
				{textOf(error, { notReached, problem, permissionDenied })}
			</p>
			<Button type="button" variant="outline" size="sm" onClick={onRetry}>
				Tentar novamente
			</Button>
		</div>
	);
}

function textOf(
	error: ErrorType<unknown>,
	texts: { notReached: string; problem: string; permissionDenied?: string },
): string {
	if (error instanceof ApiUnreachableError) {
		return texts.notReached;
	}
	if (texts.permissionDenied !== undefined && isPermissionDenied(error)) {
		return texts.permissionDenied;
	}
	return texts.problem;
}
