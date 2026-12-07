import { createBrowserSession } from "@app/auth-client/browser"
import { queryClient } from "./query-client"

// Empty base URL: same origin (Vite proxy in dev, Caddy in prod), which the refresh cookie requires.
export const {
  api,
  useAuthStore,
  authInterceptor,
  bootstrap: bootstrapSession,
  keepFresh: keepSessionFresh,
} = createBrowserSession({ baseURL: import.meta.env.VITE_API_URL ?? "", queryClient })
