import "../global.css"
import "@/lib/i18n"
import "@/lib/api"
import { installApiValidationCodes } from "@app/api-client/zod"
import { QueryClientProvider } from "@tanstack/react-query"
import { Stack } from "expo-router"
import * as SplashScreen from "expo-splash-screen"
import { StatusBar } from "expo-status-bar"
import { useEffect, useRef } from "react"
import { AppState } from "react-native"
import { GestureHandlerRootView } from "react-native-gesture-handler"
import { SafeAreaProvider } from "react-native-safe-area-context"
import { useMe } from "@/hooks/use-auth"
import { silentRefresh } from "@/lib/api"
import { queryClient } from "@/lib/query-client"
import { useAuthHydrated, useAuthStore } from "@/store/auth-store"

// Render errors in any route show expo-router's error screen (with retry) instead of a crash.
export { ErrorBoundary } from "expo-router"

installApiValidationCodes()
SplashScreen.preventAutoHideAsync().catch(() => {})

const REFRESH_MARGIN_MS = 5 * 60 * 1000

/** Keeps the stored user in sync with /auth/me. No navigation: Stack.Protected handles it. */
function UserSync() {
  const { data: user } = useMe()
  useEffect(() => {
    if (user) useAuthStore.getState().setUser(user)
  }, [user])
  return null
}

/** Refreshes ahead of expiry at startup and when the app returns to the foreground. */
function TokenRefreshManager() {
  const token = useAuthStore((s) => s.accessToken)
  const checkedAtStartup = useRef(false)

  useEffect(() => {
    if (!token) {
      checkedAtStartup.current = false
      return
    }
    const refreshIfNeeded = () => {
      const expiresAt = useAuthStore.getState().accessTokenExpiresAt
      if (expiresAt && new Date(expiresAt).getTime() - Date.now() < REFRESH_MARGIN_MS)
        silentRefresh()
    }
    if (!checkedAtStartup.current) {
      checkedAtStartup.current = true
      refreshIfNeeded()
    }
    const sub = AppState.addEventListener("change", (state) => {
      if (state === "active") refreshIfNeeded()
    })
    return () => sub.remove()
  }, [token])

  return null
}

function RootNavigator() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated)
  return (
    <Stack screenOptions={{ headerShown: false }}>
      {/* When a guard flips (login/logout), expo-router redirects to the first available screen. */}
      <Stack.Protected guard={isAuthenticated}>
        <Stack.Screen name="(app)" />
      </Stack.Protected>
      <Stack.Protected guard={!isAuthenticated}>
        <Stack.Screen name="(auth)" />
      </Stack.Protected>
    </Stack>
  )
}

export default function RootLayout() {
  // Rendering the guards before hydration would evaluate isAuthenticated=false and flash-redirect a
  // signed-in user to the login screen.
  const hydrated = useAuthHydrated()

  useEffect(() => {
    if (hydrated) SplashScreen.hideAsync().catch(() => {})
  }, [hydrated])

  if (!hydrated) return null

  return (
    <GestureHandlerRootView style={{ flex: 1 }}>
      <SafeAreaProvider>
        <QueryClientProvider client={queryClient}>
          <UserSync />
          <TokenRefreshManager />
          <StatusBar style="dark" />
          <RootNavigator />
        </QueryClientProvider>
      </SafeAreaProvider>
    </GestureHandlerRootView>
  )
}
