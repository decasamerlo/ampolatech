import { OrderCard } from "@/entities/order";
import { useListOrders } from "@/shared/api/generated/orders/orders";
import { FailedReadAlert } from "@/shared/ui/failed-read-alert";

/** The pharmacy's orders, each linking its prescription's files when `canOpenFiles`. */
export function OrderList({ canOpenFiles }: { canOpenFiles: boolean }) {
	const query = useListOrders();
	if (query.isPending) {
		return <p className="text-slate-600">Carregando…</p>;
	}
	if (query.isError) {
		return (
			<FailedReadAlert
				error={query.error}
				notReached="Não foi possível carregar os pedidos: o servidor não respondeu. Verifique sua conexão."
				problem="Não foi possível carregar os pedidos: o servidor encontrou um erro."
				permissionDenied="Não foi possível carregar os pedidos: seu perfil não tem permissão para isso."
				onRetry={() => query.refetch()}
			/>
		);
	}
	const orders = query.data;
	if (orders.length === 0) {
		return <p className="text-slate-600">Nenhum pedido registrado ainda.</p>;
	}
	return (
		<ul className="space-y-3">
			{orders.map((order) => (
				<li key={order.id}>
					<OrderCard order={order} canOpenFiles={canOpenFiles} />
				</li>
			))}
		</ul>
	);
}
