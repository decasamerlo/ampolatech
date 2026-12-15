import { RegisterOrderForm } from "@/features/register-order";
import { useGetSignedInUser } from "@/shared/api/generated/users/users";
import { OrderList } from "./order-list";

/**
 * The form and the pharmacy's orders, each shown by the permissions the
 * signed-in user holds, never by their roles (ADR 0014), and a line that
 * says so when the user holds neither. While the user can't be read, the
 * page shows none of them: the header reads the same user, and its alert
 * words the failure and asks the read again.
 */
export function OrdersPage() {
	const query = useGetSignedInUser();
	const permissions = new Set(query.data?.permissions);
	const holdsNeither =
		query.isSuccess &&
		!permissions.has("REGISTER_ORDER") &&
		!permissions.has("LIST_ORDERS");
	return (
		<div className="space-y-6">
			<h1 className="text-2xl font-semibold">Pedidos</h1>
			{query.isPending && <p className="text-slate-600">Carregando…</p>}
			{holdsNeither && (
				<p className="text-slate-600">
					Seu perfil não permite ver nem registrar pedidos.
				</p>
			)}
			{permissions.has("REGISTER_ORDER") && (
				<RegisterOrderForm
					canRegisterPrescription={permissions.has("REGISTER_PRESCRIPTION")}
				/>
			)}
			{permissions.has("LIST_ORDERS") && (
				<OrderList canOpenFiles={permissions.has("OPEN_PRESCRIPTION_FILE")} />
			)}
		</div>
	);
}
