import type { InternalAxiosRequestConfig } from "axios"
import { AxiosError } from "axios"
import { beforeEach, describe, expect, test } from "vitest"
import { api, bootstrapSession, useAuthStore } from "@/lib/api"

const tokens = {
  sessionId: "s",
  accessToken: "at_1",
  accessTokenExpiresAt: "2030-01-01T00:00:00Z",
  refreshTokenExpiresAt: "2030-02-01T00:00:00Z",
}
const user = { id: "u", name: "Ada", email: "ada@example.com", emailVerified: true }

/** Fake backend: `cookie` decides whether the refresh cookie is valid. */
function serve(cookie: boolean) {
  const calls: string[] = []
  api.defaults.adapter = async (config: InternalAxiosRequestConfig) => {
    calls.push(`${config.method?.toUpperCase()} ${config.url} ${config.headers.get("X-Client")}`)
    const reply = (status: number, data: unknown) => {
      const response = { status, data, statusText: "", headers: {}, config }
      if (status >= 400) throw new AxiosError("x", "ERR", config, null, response)
      return response
    }
    if (config.url === "/api/v1/auth/refresh")
      return cookie ? reply(200, tokens) : reply(401, { code: "auth.refresh_invalid" })
    if (config.url === "/api/v1/auth/me") {
      return config.headers.get("Authorization") === "Bearer at_1"
        ? reply(200, user)
        : reply(401, {})
    }
    return reply(404, {})
  }
  return calls
}

describe("bootstrapSession", () => {
  beforeEach(() => {
    useAuthStore.setState({ status: "loading", accessToken: null, user: null })
    localStorage.setItem("has-session", "1")
  })

  test("never signed in on this browser: no request at all", async () => {
    localStorage.removeItem("has-session")
    const calls = serve(true)
    await bootstrapSession()
    expect(useAuthStore.getState().status).toBe("anonymous")
    expect(calls).toEqual([])
  })

  test("a valid refresh cookie restores the session", async () => {
    const calls = serve(true)
    await bootstrapSession()
    expect(useAuthStore.getState()).toMatchObject({
      status: "authenticated",
      accessToken: "at_1",
      user,
    })
    expect(calls).toEqual(["POST /api/v1/auth/refresh web", "GET /api/v1/auth/me web"])
  })

  test("expired cookie: anonymous, and later 401s never trigger a refresh", async () => {
    const calls = serve(false)
    await bootstrapSession()
    expect(useAuthStore.getState().status).toBe("anonymous")
    expect(localStorage.getItem("has-session")).toBeNull()
    await expect(api.get("/api/v1/auth/me")).rejects.toBeInstanceOf(AxiosError)
    expect(calls).toEqual(["POST /api/v1/auth/refresh web", "GET /api/v1/auth/me web"])
  })
})
