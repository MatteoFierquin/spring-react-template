import {
  type AuthResponse,
  getGetCurrentUserQueryKey,
  useLogin,
  useLoginTwoFactor,
  useLogout,
  useRegister,
} from "@app/api-client"
import { SKIP_AUTH } from "@app/auth-client"
import { useQueryClient } from "@tanstack/react-query"
import { useAuthStore } from "@/lib/api"
import { browserName } from "@/lib/device"

/** Sent with login/register: names the session in "signed-in devices". */
export const clientInfo = { platform: "WEB" as const, deviceName: browserName() }

function useOnSignedIn() {
  const queryClient = useQueryClient()
  return (auth: AuthResponse) => {
    useAuthStore.getState().setSession(auth)
    queryClient.setQueryData(getGetCurrentUserQueryKey(), auth.user)
  }
}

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
  return useLoginTwoFactor({ mutation: { onSuccess: useOnSignedIn() } })
}

export function useSignUp() {
  return useRegister({ mutation: { onSuccess: useOnSignedIn() } })
}

export function useSignOut() {
  const queryClient = useQueryClient()
  return useLogout({
    // Keep the bearer (inject) but never refresh: a 401 here means "already signed out".
    request: { ...SKIP_AUTH, _skipAuthInject: false } as typeof SKIP_AUTH,
    mutation: {
      onSettled: () => {
        queryClient.cancelQueries().catch(() => {})
        useAuthStore.getState().clear()
        queryClient.clear()
      },
    },
  })
}
