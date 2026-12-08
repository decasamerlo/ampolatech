import { RegisterOrderForm } from "@/features/register-order";
import { OrderList } from "./order-list";

export function OrdersPage() {
	return (
		<div className="space-y-6">
			<h1 className="text-2xl font-semibold">Pedidos</h1>
			<RegisterOrderForm />
			<OrderList />
		</div>
	);
}
