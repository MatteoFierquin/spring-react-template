import { type AuthTokens, refreshTokens, setHttpInstance } from "@app/api-client"
import { SKIP_AUTH, setupAuthInterceptor } from "@app/auth-client"
import axios from "axios"
import { API_URL } from "@/lib/config"
import { queryClient } from "@/lib/query-client"
import { useAuthStore } from "@/store/auth-store"

// Never throw at module load: this file is imported by the root layout, so a throw here crashes the
// app before the first frame. With no URL, requests simply fail like any network error.
if (!API_URL) {
  console.warn("API URL is not configured. Set EXPO_PUBLIC_API_URL before building the app.")
}

export const api = axios.create({
  baseURL: API_URL,
  timeout: 15000,
  headers: { Accept: "application/json" },
})

// Every generated function of @app/api-client goes through this instance.
setHttpInstance(api)

export const authInterceptor = setupAuthInterceptor<AuthTokens>(api, {
  getAccessToken: () => useAuthStore.getState().accessToken,
  canRefresh: () => Boolean(useAuthStore.getState().refreshToken),
  refresh: () => {
    const refreshToken = useAuthStore.getState().refreshToken ?? undefined
    return refreshTokens({ refreshToken }, SKIP_AUTH)
  },
  onRefreshed: (tokens) => useAuthStore.getState().setTokens(tokens),
  onUnauthorized: () => {
    // Guard: clearing + queryClient.clear() re-renders every observer. Without this, N simultaneous
    // 401s (e.g. during logout) fan out into repeated state updates -> "Maximum update depth exceeded".
    // No navigation here: Stack.Protected redirects on clearAuth.
    const { isAuthenticated, accessToken } = useAuthStore.getState()
    if (!isAuthenticated && !accessToken) return
    queryClient.cancelQueries().catch(() => {})
    useAuthStore.getState().clearAuth()
    queryClient.clear()
  },
})

/** Refreshes now if signed in. Never resurrects a session cleared meanwhile. */
export async function silentRefresh(): Promise<boolean> {
  if (!useAuthStore.getState().isAuthenticated) return false
  const tokens = await authInterceptor.refresh()
  return Boolean(tokens && useAuthStore.getState().isAuthenticated)
}
