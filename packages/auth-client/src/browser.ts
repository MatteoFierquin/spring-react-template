import {
  type AuthResponse,
  type AuthTokens,
  getCurrentUser,
  refreshTokens,
  setHttpInstance,
  type User,
} from "@app/api-client"
import type { QueryClient } from "@tanstack/react-query"
import axios from "axios"
import { create } from "zustand"
import { SKIP_AUTH, setupAuthInterceptor } from "./interceptor"

export type AuthStatus = "loading" | "authenticated" | "anonymous"

export interface BrowserAuthState {
  status: AuthStatus
  /** In memory only, never in localStorage (XSS). The refresh token is an httpOnly cookie. */
  accessToken: string | null
  accessTokenExpiresAt: string | null
  user: User | null
  setSession: (auth: AuthResponse) => void
  setTokens: (tokens: AuthTokens) => void
  setUser: (user: User) => void
  clear: () => void
}

const REFRESH_MARGIN_MS = 2 * 60 * 1000

/**
 * Not a secret: only remembers that this browser signed in, so an anonymous visit does not fire a
 * refresh request that is bound to fail (and log a 401 in the console).
 */
const SESSION_HINT_KEY = "has-session"
const hint = {
  get: () => {
    try {
      return localStorage.getItem(SESSION_HINT_KEY) === "1"
    } catch {
      return true // storage unavailable: just try
    }
  },
  set: (on: boolean) => {
    try {
      if (on) localStorage.setItem(SESSION_HINT_KEY, "1")
      else localStorage.removeItem(SESSION_HINT_KEY)
    } catch {
      // ignore
    }
  },
}

/**
 * Session of a browser app (web, admin): axios instance wired into @app/api-client, in-memory
 * access token, refresh through the httpOnly cookie (`X-Client: web`).
 * The page must be served from the API's origin (Vite proxy in dev, Caddy in prod).
 */
export function createBrowserSession({
  baseURL = "",
  queryClient,
}: {
  baseURL?: string
  queryClient: QueryClient
}) {
  const useAuthStore = create<BrowserAuthState>()((set) => ({
    status: "loading",
    accessToken: null,
    accessTokenExpiresAt: null,
    user: null,
    setSession: ({ user, tokens }) => {
      hint.set(true)
      set({
        status: "authenticated",
        user,
        accessToken: tokens.accessToken,
        accessTokenExpiresAt: tokens.accessTokenExpiresAt,
      })
    },
    setTokens: (tokens) =>
      set({ accessToken: tokens.accessToken, accessTokenExpiresAt: tokens.accessTokenExpiresAt }),
    setUser: (user) => set({ user }),
    clear: () => {
      hint.set(false)
      set({ status: "anonymous", accessToken: null, accessTokenExpiresAt: null, user: null })
    },
  }))

  const api = axios.create({
    baseURL,
    withCredentials: true,
    timeout: 15_000,
    // Tells the API this is a browser: refresh token as an httpOnly cookie, never in the body.
    headers: { Accept: "application/json", "X-Client": "web" },
  })
  setHttpInstance(api)

  /** Local sign out: store + query cache. Idempotent. */
  function signOutLocally() {
    if (useAuthStore.getState().status === "anonymous") return
    queryClient.cancelQueries().catch(() => {})
    useAuthStore.getState().clear()
    queryClient.clear()
  }

  const authInterceptor = setupAuthInterceptor<AuthTokens>(api, {
    getAccessToken: () => useAuthStore.getState().accessToken,
    // The cookie is invisible to JS: try unless we know we are signed out (no resurrection after logout).
    canRefresh: () => useAuthStore.getState().status !== "anonymous",
    refresh: () => refreshTokens(undefined, SKIP_AUTH),
    onRefreshed: (tokens) => useAuthStore.getState().setTokens(tokens),
    onUnauthorized: signOutLocally,
  })

  /** At startup: the refresh cookie (if any) restores the session. */
  async function bootstrap(): Promise<void> {
    if (!hint.get()) {
      useAuthStore.getState().clear()
      return
    }
    const tokens = await authInterceptor.refresh()
    if (!tokens) {
      useAuthStore.getState().clear()
      return
    }
    useAuthStore.getState().setTokens(tokens)
    try {
      const user = await getCurrentUser()
      useAuthStore.getState().setSession({ user, tokens })
    } catch {
      useAuthStore.getState().clear()
    }
  }

  /** Refreshes ahead of expiry when the tab becomes visible again (laptops wake up with stale tokens). */
  function keepFresh(): () => void {
    const onVisible = () => {
      const { status, accessTokenExpiresAt } = useAuthStore.getState()
      if (
        document.visibilityState !== "visible" ||
        status !== "authenticated" ||
        !accessTokenExpiresAt
      )
        return
      if (new Date(accessTokenExpiresAt).getTime() - Date.now() < REFRESH_MARGIN_MS)
        authInterceptor.refresh()
    }
    document.addEventListener("visibilitychange", onVisible)
    return () => document.removeEventListener("visibilitychange", onVisible)
  }

  return { api, useAuthStore, authInterceptor, bootstrap, keepFresh, signOutLocally }
}
