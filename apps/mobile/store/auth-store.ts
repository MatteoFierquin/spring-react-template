import type { AuthResponse, AuthTokens, User } from "@app/api-client"
import * as SecureStore from "expo-secure-store"
import { useEffect, useState } from "react"
import { create } from "zustand"
import { createJSONStorage, persist } from "zustand/middleware"

const secureStorage = {
  getItem: (key: string) => SecureStore.getItemAsync(key),
  setItem: (key: string, value: string) => SecureStore.setItemAsync(key, value),
  removeItem: (key: string) => SecureStore.deleteItemAsync(key),
}

interface AuthState {
  accessToken: string | null
  accessTokenExpiresAt: string | null
  refreshToken: string | null
  user: User | null
  isAuthenticated: boolean
  setSession: (auth: AuthResponse) => void
  setTokens: (tokens: AuthTokens) => void
  setUser: (user: User) => void
  clearAuth: () => void
}

const signedOut = {
  accessToken: null,
  accessTokenExpiresAt: null,
  refreshToken: null,
  user: null,
  isAuthenticated: false,
}

/** Session state, persisted in the device keychain / keystore (expo-secure-store). */
export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      ...signedOut,
      setSession: ({ user, tokens }) =>
        set({
          accessToken: tokens.accessToken,
          accessTokenExpiresAt: tokens.accessTokenExpiresAt,
          refreshToken: tokens.refreshToken ?? null,
          user,
          isAuthenticated: true,
        }),
      setTokens: (tokens) =>
        set({
          accessToken: tokens.accessToken,
          accessTokenExpiresAt: tokens.accessTokenExpiresAt,
          refreshToken: tokens.refreshToken ?? get().refreshToken,
          isAuthenticated: true,
        }),
      setUser: (user) => set({ user }),
      clearAuth: () => set(signedOut),
    }),
    {
      name: "auth-storage",
      storage: createJSONStorage(() => secureStorage),
      partialize: (s) => ({
        accessToken: s.accessToken,
        accessTokenExpiresAt: s.accessTokenExpiresAt,
        refreshToken: s.refreshToken,
        user: s.user,
        isAuthenticated: s.isAuthenticated,
      }),
    },
  ),
)

export function useAuthHydrated() {
  const [hydrated, setHydrated] = useState(() => useAuthStore.persist.hasHydrated())

  useEffect(() => {
    const unsub = useAuthStore.persist.onFinishHydration(() => setHydrated(true))
    // Hydration may have finished between the initial render and this effect.
    if (useAuthStore.persist.hasHydrated()) setHydrated(true)
    // Safety net: if SecureStore rejects, zustand never fires onFinishHydration and the app
    // would stay on the splash forever.
    const timeout = setTimeout(() => setHydrated(true), 5000)
    return () => {
      unsub()
      clearTimeout(timeout)
    }
  }, [])

  return hydrated
}
