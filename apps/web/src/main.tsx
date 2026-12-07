import "./styles.css"
import "./lib/i18n"
import { installApiValidationCodes } from "@app/api-client/zod"
import { QueryClientProvider } from "@tanstack/react-query"
import { createRouter, RouterProvider } from "@tanstack/react-router"
import { StrictMode } from "react"
import { createRoot } from "react-dom/client"
import { bootstrapSession, keepSessionFresh } from "./lib/api"
import { queryClient } from "./lib/query-client"
import { routeTree } from "./routeTree.gen"

installApiValidationCodes()

export const router = createRouter({
  routeTree,
  context: { queryClient },
  defaultPreload: "intent",
  // React Query owns caching: the router always calls loaders, which read from the query cache.
  defaultPreloadStaleTime: 0,
  scrollRestoration: true,
})

declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router
  }
}

// Restore the session (refresh cookie) before the first render: guards then know the auth status.
bootstrapSession().finally(() => {
  keepSessionFresh()
  createRoot(document.getElementById("root")!).render(
    <StrictMode>
      <QueryClientProvider client={queryClient}>
        <RouterProvider router={router} />
      </QueryClientProvider>
    </StrictMode>,
  )
})
