import { createBrowserSession } from "@app/auth-client/browser"
import { queryClient } from "./query-client"

export const { api, useAuthStore, bootstrap, keepFresh, signOutLocally } = createBrowserSession({
  baseURL: import.meta.env.VITE_API_URL ?? "",
  queryClient,
})
