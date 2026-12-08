/** The picked files' names, each with what the API said of it. */
export function PickedFiles({
	files,
	refusals,
}: {
	files: File[];
	refusals: Record<number, string>;
}) {
	if (files.length === 0) {
		return null;
	}
	return (
		<ul aria-label="Arquivos selecionados" className="space-y-1 text-sm">
			{files.map((file, position) => (
				// A file has no id, and the list changes only as a whole, when
				// the files are picked again.
				<li key={position}>
					<span className="break-words">{file.name}</span>
					{refusals[position] !== undefined && (
						<span className="block text-red-700">{refusals[position]}</span>
					)}
				</li>
			))}
		</ul>
	);
}
