import type { Order } from "@/shared/api/generated/model";

// "28/11/2026 22:13", in the browser's time zone. The date and the time are
// formatted apart: together, pt-BR puts a comma between them.
const dateFormat = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short" });
const timeFormat = new Intl.DateTimeFormat("pt-BR", { timeStyle: "short" });

function dateAndTime(instant: string): string {
	const registeredAt = new Date(instant);
	return `${dateFormat.format(registeredAt)} ${timeFormat.format(registeredAt)}`;
}

export function OrderCard({ order }: { order: Order }) {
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
					<time dateTime={order.registeredAt}>
						{dateAndTime(order.registeredAt)}
					</time>
				</dd>
			</div>
			<div>
				<dt className="text-sm text-slate-600">Registrado por</dt>
				<dd className="break-words">{order.registeredBy.name}</dd>
			</div>
		</dl>
	);
}
