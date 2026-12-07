import { beforeEach, describe, expect, test } from "vitest"
import "@/lib/i18n"
import { useAuthStore } from "@/lib/api"
import { authProvider } from "@/providers/auth-provider"
import { fakeApi } from "./fake-api"

const tokens = {
  sessionId: "s",
  accessToken: "at_1",
  accessTokenExpiresAt: "2030-01-01T00:00:00Z",
  refreshTokenExpiresAt: "2030-02-01T00:00:00Z",
}
const user = (roles: string[]) => ({
  id: "u",
  name: "Ada",
  email: "ada@example.com",
  roles,
  permissions: [],
})

describe("authProvider", () => {
  beforeEach(() => useAuthStore.setState({ status: "anonymous", accessToken: null, user: null }))

  test("an ADMIN signs in", async () => {
    fakeApi(() => [
      200,
      { twoFactorRequired: false, auth: { user: user(["USER", "ADMIN"]), tokens } },
    ])
    expect(await authProvider.login({ email: "a@b.c", password: "x" })).toEqual({
      success: true,
      redirectTo: "/",
    })
    expect(await authProvider.check()).toEqual({ authenticated: true })
  })

  test("a non-admin is refused and their new session revoked", async () => {
    const calls = fakeApi((c) =>
      c.url?.endsWith("/login")
        ? [200, { twoFactorRequired: false, auth: { user: user(["USER"]), tokens } }]
        : [204, null],
    )
    const res = await authProvider.login({ email: "a@b.c", password: "x" })
    expect(res.success).toBe(false)
    expect(calls).toEqual(["POST /api/v1/auth/login", "POST /api/v1/auth/logout"])
    expect(useAuthStore.getState().status).toBe("anonymous")
    expect((await authProvider.check()).authenticated).toBe(false)
  })

  test("2FA: redirects to the code page with the challenge", async () => {
    fakeApi(() => [200, { twoFactorRequired: true, challengeToken: "tfc_1" }])
    expect(await authProvider.login({ email: "a@b.c", password: "x" })).toEqual({
      success: true,
      redirectTo: "/two-factor?challenge=tfc_1",
    })
    expect(useAuthStore.getState().status).toBe("anonymous")
  })
})
