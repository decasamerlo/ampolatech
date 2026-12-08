import { Upload, X } from "lucide-react";
import { useEffect, useId, useRef } from "react";
import { Button } from "./button";
import { cn } from "./cn";

type FileInputProps = {
	id: string;
	/** Comma-separated media types, as the native input's `accept`. */
	accept: string;
	"aria-invalid"?: boolean;
	"aria-describedby"?: string;
	/** The files picked, held by the form. */
	files: File[];
	/** Called with the files picked, or none when they are removed. */
	onFilesChange: (files: File[]) => void;
};

/**
 * A picker of one or more files, with shadcn's input's border, focus ring
 * and invalid state: shadcn has no file picker. The native input, hidden
 * from sight, is the control the label names and the keyboard reaches; the
 * visible button opens it for a pointer.
 */
export function FileInput({
	id,
	accept,
	files,
	onFilesChange,
	"aria-invalid": invalid,
	"aria-describedby": describedBy,
}: FileInputProps) {
	const summaryId = useId();
	const nativeInput = useRef<HTMLInputElement>(null);
	const hasFiles = files.length > 0;

	// The native input keeps the files it picked, so assistive technology
	// reads them, until the form holds none.
	useEffect(() => {
		if (!hasFiles && nativeInput.current !== null) {
			nativeInput.current.value = "";
		}
	}, [hasFiles]);

	// The input takes the focus the button would, since the button is
	// hidden from assistive technology.
	const choose = () => {
		nativeInput.current?.focus();
		nativeInput.current?.click();
	};

	const remove = () => {
		onFilesChange([]);
		nativeInput.current?.focus();
	};

	return (
		<div
			data-slot="file-input"
			data-invalid={invalid || undefined}
			className={cn(
				"flex h-9 w-full items-center gap-2 rounded-md border border-input px-0.5 shadow-xs transition-[color,box-shadow]",
				"focus-within:border-ring focus-within:ring-[3px] focus-within:ring-ring/50",
				"data-invalid:border-destructive data-invalid:ring-destructive/20",
			)}
		>
			<input
				ref={nativeInput}
				id={id}
				type="file"
				multiple
				accept={accept}
				className="sr-only"
				aria-invalid={invalid}
				aria-describedby={[summaryId, describedBy].join(" ").trim()}
				onChange={(event) =>
					onFilesChange(Array.from(event.target.files ?? []))
				}
			/>
			<Button
				type="button"
				variant="outline"
				size="sm"
				tabIndex={-1}
				aria-hidden
				onClick={choose}
			>
				<Upload />
				{hasFiles ? "Trocar arquivos" : "Escolher arquivos"}
			</Button>
			<span
				id={summaryId}
				className={cn(
					"min-w-0 flex-1 truncate text-sm",
					hasFiles ? "text-foreground" : "text-muted-foreground",
				)}
			>
				{summaryOf(files)}
			</span>
			{hasFiles && (
				<Button
					type="button"
					variant="ghost"
					size="icon-sm"
					aria-label="Remover arquivos"
					onClick={remove}
				>
					<X />
				</Button>
			)}
		</div>
	);
}

function summaryOf(files: File[]) {
	switch (files.length) {
		case 0:
			return "Nenhum arquivo selecionado";
		case 1:
			return "1 arquivo selecionado";
		default:
			return `${files.length} arquivos selecionados`;
	}
}
