import type { Order } from "@/shared/api/generated/model";
import { getGetOrderPrescriptionFileUrl } from "@/shared/api/generated/orders/orders";

// "28/11/2026 22:13", in the browser's time zone. The date and the time are
// formatted apart: together, pt-BR puts a comma between them.
const dateFormat = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short" });
const timeFormat = new Intl.DateTimeFormat("pt-BR", { timeStyle: "short" });

function dateAndTime(instant: string): string {
	const registeredAt = new Date(instant);
	return `${dateFormat.format(registeredAt)} ${timeFormat.format(registeredAt)}`;
}

/**
 * One order. Its prescription's files are links that open them when
 * `canOpenFiles`, and their names alone otherwise.
 */
export function OrderCard({
	order,
	canOpenFiles,
}: {
	order: Order;
	canOpenFiles: boolean;
}) {
	return (
		<dl className="grid grid-cols-2 gap-4 rounded-lg border border-slate-200 bg-white p-4 md:grid-cols-4">
			<div>
				<dt className="text-sm text-slate-600">Paciente</dt>
				<dd className="font-medium break-words">{order.patientName}</dd>
			</div>
			<div>
				<dt className="text-sm text-slate-600">Médico</dt>
				<dd className="break-words">{order.doctorName}</dd>
			</div>
			<div>
				<dt className="text-sm text-slate-600">Registrado em</dt>
				<dd>
					<time dateTime={order.createdAt}>{dateAndTime(order.createdAt)}</time>
				</dd>
			</div>
			<div>
				<dt className="text-sm text-slate-600">Registrado por</dt>
				<dd className="break-words">{order.createdBy.name}</dd>
			</div>
			<div className="col-span-2 md:col-span-4">
				<dt className="text-sm text-slate-600">Receita</dt>
				{order.prescription ? (
					<dd className="flex flex-wrap gap-x-4 gap-y-1">
						{/* A plain link: the browser requests the file in the new tab,
						    and the page fetches nothing. A file's index among the
						    names is its position in the path. */}
						{order.prescription.files.map((file, position) => {
							const href = getGetOrderPrescriptionFileUrl(order.id, position);
							if (!canOpenFiles) {
								return (
									<span key={href} className="break-all">
										{file.name}
									</span>
								);
							}
							return (
								<a
									key={href}
									href={href}
									target="_blank"
									rel="noopener noreferrer"
									className="break-all text-blue-700 underline"
								>
									{file.name}
								</a>
							);
						})}
					</dd>
				) : (
					<dd className="text-slate-600">sem receita</dd>
				)}
			</div>
		</dl>
	);
}
