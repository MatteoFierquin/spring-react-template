import {
  type Platform as ApiPlatform,
  type AuthResponse,
  getGetCurrentUserQueryKey,
  useGetCurrentUser,
  useLogin,
  useLoginTwoFactor,
  useLogout,
  useRegister,
} from "@app/api-client"
import { useQueryClient } from "@tanstack/react-query"
import type { AxiosRequestConfig } from "axios"
import * as Device from "expo-device"
import { Platform } from "react-native"
import { registerForPush, unregisterFromPush } from "@/lib/push"
import { useAuthStore } from "@/store/auth-store"

/** Sent with login/register: names the session in "signed-in devices". */
export const clientInfo = {
  platform: (Platform.OS === "ios" ? "IOS" : "ANDROID") as ApiPlatform,
  deviceName: Device.deviceName ?? Device.modelName ?? undefined,
}

function useOnSignedIn() {
  const setSession = useAuthStore((s) => s.setSession)
  const queryClient = useQueryClient()
  return (auth: AuthResponse) => {
    setSession(auth)
    queryClient.setQueryData(getGetCurrentUserQueryKey(), auth.user)
    registerForPush()
  }
}

/** `mutate({ data: { email, password, ...clientInfo } })`; may answer `twoFactorRequired`. */
export function useSignIn() {
  const onSignedIn = useOnSignedIn()
  return useLogin({
    mutation: {
      onSuccess: (res) => {
        if (res.auth) onSignedIn(res.auth)
      },
    },
  })
}

export function useSignInTwoFactor() {
  const onSignedIn = useOnSignedIn()
  return useLoginTwoFactor({ mutation: { onSuccess: onSignedIn } })
}

export function useSignUp() {
  const onSignedIn = useOnSignedIn()
  return useRegister({ mutation: { onSuccess: onSignedIn } })
}

export function useSignOut() {
  const clearAuth = useAuthStore((s) => s.clearAuth)
  const queryClient = useQueryClient()
  return useLogout({
    // A 401 here just means "already signed out": never refresh (would resurrect the session).
    request: { _skipAuthRefresh: true } as AxiosRequestConfig,
    mutation: {
      onMutate: () => unregisterFromPush(),
      // Clear only once the request settled, so it still carries the access token.
      // Navigation is left to Stack.Protected: flipping isAuthenticated redirects.
      onSettled: async () => {
        await queryClient.cancelQueries().catch(() => {})
        clearAuth()
        queryClient.clear()
      },
    },
  })
}

/** Keeps the stored user in sync with /auth/me. */
export function useMe() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated)
  return useGetCurrentUser({ query: { enabled: isAuthenticated } })
}
