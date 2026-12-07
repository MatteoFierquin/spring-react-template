import { defineConfig } from "orval"

/**
 * Generates the API client from apps/api/openapi.json (exported by OpenApiExportTest).
 * The output in src/generated is committed. Regenerate with `bun run api:generate` at the root.
 */
const input = { target: "../../apps/api/openapi.json" }

export default defineConfig({
  api: {
    input,
    output: {
      mode: "tags-split",
      client: "react-query",
      httpClient: "axios",
      target: "src/generated/endpoints",
      schemas: "src/generated/model",
      clean: true,
      override: {
        // ErrorType<E> and BodyType<B> exported by http.ts are picked up as the error/body types.
        mutator: { path: "src/http.ts", name: "http" },
        // GET → useQuery (+ useSuspenseQuery off), everything else → useMutation.
        query: { signal: true },
      },
    },
    hooks: { afterAllFilesWrite: "bun scripts/after-generate.ts" },
  },
  zod: {
    input,
    output: {
      mode: "tags-split",
      client: "zod",
      target: "src/generated/zod",
      fileExtension: ".zod.ts",
      clean: true,
    },
    hooks: { afterAllFilesWrite: "bun scripts/after-generate.ts" },
  },
})
