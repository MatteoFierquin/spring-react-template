import { type AuthResponse, login, loginTwoFactor, logout } from "@app/api-client"
import { SKIP_AUTH } from "@app/auth-client"
import type { AuthProvider } from "@refinedev/core"
import { isAxiosError } from "axios"
import { signOutLocally, useAuthStore } from "@/lib/api"
import i18n, { errorMessage } from "@/lib/i18n"

export type LoginParams =
  | { email: string; password: string }
  | { challengeToken: string; code?: string; recoveryCode?: string }

const ADMIN_ROLE = "ADMIN"

/** Only ADMIN users may use the admin. Anyone else is signed out immediately. */
async function acceptSession(auth: AuthResponse) {
  useAuthStore.getState().setSession(auth)
  if (auth.user.roles.includes(ADMIN_ROLE)) return { success: true, redirectTo: "/" }
  await logout(SKIP_AUTH_REFRESH).catch(() => {})
  signOutLocally()
  return { success: false, error: { name: "forbidden", message: i18n.t("errors.auth.forbidden") } }
}

// Keep the bearer, never refresh: logout with an expired session is already a success.
const SKIP_AUTH_REFRESH = { ...SKIP_AUTH, _skipAuthInject: false } as typeof SKIP_AUTH

export const authProvider: AuthProvider = {
  login: async (params: LoginParams) => {
    try {
      if ("challengeToken" in params) return await acceptSession(await loginTwoFactor(params))
      const res = await login({ ...params, platform: "WEB", deviceName: "Admin" })
      if (res.twoFactorRequired && res.challengeToken) {
        return {
          success: true,
          redirectTo: `/two-factor?challenge=${encodeURIComponent(res.challengeToken)}`,
        }
      }
      return await acceptSession(res.auth!)
    } catch (error) {
      return { success: false, error: { name: "login", message: errorMessage(error) } }
    }
  },
  logout: async () => {
    await logout(SKIP_AUTH_REFRESH).catch(() => {})
    signOutLocally()
    return { success: true, redirectTo: "/login" }
  },
  check: async () => {
    const { status, user } = useAuthStore.getState()
    return status === "authenticated" && user?.roles.includes(ADMIN_ROLE)
      ? { authenticated: true }
      : { authenticated: false, redirectTo: "/login" }
  },
  onError: async (error) => {
    const status = error?.statusCode ?? (isAxiosError(error) ? error.response?.status : undefined)
    if (status === 401) return { logout: true, redirectTo: "/login" }
    return {}
  },
  getIdentity: async () => useAuthStore.getState().user,
  getPermissions: async () => useAuthStore.getState().user?.permissions ?? [],
}
