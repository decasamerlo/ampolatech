/**
 * The id of the request a problem answered, shown beside the problem's text
 * so the person can select it and report it (ADR 0015).
 */
export function RequestId({ id }: { id: string }) {
	return (
		<p className="text-sm text-gray-600">
			Código do erro: <span className="font-mono select-all">{id}</span>
		</p>
	);
}
