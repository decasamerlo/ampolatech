import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { createRouter, RouterProvider } from "@tanstack/react-router";
import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { ApiUnreachableError } from "@/shared/api/call-api";
import "./index.css";
import { routeTree } from "./routeTree.gen";

const router = createRouter({ routeTree });

declare module "@tanstack/react-router" {
	interface Register {
		router: typeof router;
	}
}

// A failed read is tried up to 3 more times only when the API wasn't
// reached: a problem the API answered shows at once, since the app can't
// tell a 500 a retry clears from one it gets again (docs/conventions/api.md).
// The tries wait 1, 2 and 4 seconds, and an offline browser pauses them.
// A write is never retried, since one that got no response may have landed.
const queryClient = new QueryClient({
	defaultOptions: {
		queries: {
			retry: (failureCount, error) =>
				error instanceof ApiUnreachableError && failureCount < 3,
			retryDelay: (failureCount) => Math.min(1000 * 2 ** failureCount, 30_000),
			networkMode: "online",
		},
		mutations: { retry: 0 },
	},
});

const root = document.getElementById("root");
if (root === null) {
	throw new Error("index.html has no element with the id root");
}
createRoot(root).render(
	<StrictMode>
		<QueryClientProvider client={queryClient}>
			<RouterProvider router={router} />
		</QueryClientProvider>
	</StrictMode>,
);
