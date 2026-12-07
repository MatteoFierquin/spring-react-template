import { describe, expect, test } from "bun:test"
import { useAuthStore } from "@/store/auth-store"

const user = {
  id: "u1",
  email: "a@example.com",
  name: "A",
  emailVerified: true,
  twoFactorEnabled: false,
  locale: "fr",
  timezone: "UTC",
  roles: ["USER" as const],
  permissions: [],
  createdAt: "2026-01-01T00:00:00Z",
  updatedAt: "2026-01-01T00:00:00Z",
}
const tokens = {
  sessionId: "s1",
  accessToken: "at_1",
  accessTokenExpiresAt: "2026-01-01T01:00:00Z",
  refreshToken: "rt_1",
  refreshTokenExpiresAt: "2026-02-01T00:00:00Z",
}

describe("auth store", () => {
  test("session, rotation, sign out", () => {
    const store = useAuthStore.getState()
    store.setSession({ user, tokens })
    expect(useAuthStore.getState()).toMatchObject({
      isAuthenticated: true,
      accessToken: "at_1",
      refreshToken: "rt_1",
    })

    useAuthStore.getState().setTokens({ ...tokens, accessToken: "at_2", refreshToken: "rt_2" })
    expect(useAuthStore.getState()).toMatchObject({
      accessToken: "at_2",
      refreshToken: "rt_2",
      user,
    })

    useAuthStore.getState().clearAuth()
    expect(useAuthStore.getState()).toMatchObject({
      isAuthenticated: false,
      accessToken: null,
      user: null,
    })
  })
})
