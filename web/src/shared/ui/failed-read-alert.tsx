import { ApiUnreachableError, type ErrorType } from "@/shared/api/call-api";
import { Button } from "./button";
import { cn } from "./cn";

/**
 * A read's alert: the text for the way the read failed, and a button that
 * asks the read again. One text covers every problem the API answers,
 * whatever its status (docs/conventions/api.md).
 */
export function FailedReadAlert({
	error,
	notReached,
	problem,
	onRetry,
	className,
}: {
	error: ErrorType<unknown>;
	/** What shows when the API wasn't reached. */
	notReached: string;
	/** What shows when the API answered a problem. */
	problem: string;
	onRetry: () => void;
	className?: string;
}) {
	return (
		<div className={cn("flex flex-wrap items-center gap-2", className)}>
			<p role="alert" className="text-red-700">
				{error instanceof ApiUnreachableError ? notReached : problem}
			</p>
			<Button type="button" variant="outline" size="sm" onClick={onRetry}>
				Tentar novamente
			</Button>
		</div>
	);
}
