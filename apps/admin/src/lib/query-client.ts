import { QueryClient } from "@tanstack/react-query"

/** Shared with Refine (options.reactQuery.clientConfig) and the @app/api-client hooks. */
export const queryClient = new QueryClient({
  defaultOptions: { queries: { staleTime: 10_000, retry: false } },
})
