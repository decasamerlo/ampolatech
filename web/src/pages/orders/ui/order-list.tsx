import { OrderCard } from "@/entities/order";
import { useListOrders } from "@/shared/api/generated/orders/orders";

export function OrderList() {
	const query = useListOrders();
	if (query.isPending) {
		return <p className="text-slate-600">Carregando…</p>;
	}
	// TODO(#85): say what went wrong, once the API decides what a problem
	// tells a person.
	if (query.isError) {
		return (
			<p role="alert" className="text-red-700">
				Não foi possível carregar os pedidos. Recarregue a página.
			</p>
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
					<OrderCard order={order} />
				</li>
			))}
		</ul>
	);
}
