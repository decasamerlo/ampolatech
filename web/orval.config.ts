import { defineConfig } from "orval";

// The client the web app calls the API through, generated from the spec
// (ADR 0006).
export default defineConfig({
	ampolatech: {
		input: { target: "../api/openapi.yaml" },
		output: {
			client: "react-query",
			httpClient: "fetch",
			// A folder per tag, as the backend has an interface per tag.
			mode: "tags-split",
			target: "src/shared/api/generated/endpoints.ts",
			schemas: "src/shared/api/generated/model",
			clean: true,
			override: {
				// The mutator resolves with a 2xx's body and throws for every other
				// answer, so the hooks' data is the success's body alone.
				fetch: { includeHttpResponseReturnType: false },
				mutator: { path: "src/shared/api/call-api.ts", name: "callApi" },
			},
		},
	},
	// The spec's schemas as zod schemas, which check a value at run time
	// where the client's types check it at compile time.
	ampolatechZod: {
		input: { target: "../api/openapi.yaml" },
		output: {
			client: "zod",
			mode: "tags-split",
			target: "src/shared/api/generated-zod/endpoints.ts",
			clean: true,
		},
	},
});
