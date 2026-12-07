import { beforeEach, describe, expect, mock, test } from "bun:test"
import axios, { AxiosError, type AxiosInstance, type InternalAxiosRequestConfig } from "axios"
import { SKIP_AUTH, setupAuthInterceptor } from "../interceptor"

type Tokens = { accessToken: string }

/** Fake server: answers 401 unless the bearer is the current valid token. */
function fakeApi(state: { valid: string }) {
  const seen: string[] = []
  const api: AxiosInstance = axios.create({
    adapter: async (config: InternalAxiosRequestConfig) => {
      const auth = config.headers.get("Authorization") as string | undefined
      seen.push(`${config.url} ${auth ?? "-"}`)
      const ok = auth === `Bearer ${state.valid}`
      const response = {
        data: { url: config.url },
        status: ok ? 200 : 401,
        statusText: "",
        headers: {},
        config,
      }
      if (!ok) throw new AxiosError("401", "ERR_BAD_REQUEST", config, null, response)
      return response
    },
  })
  return { api, seen }
}

describe("setupAuthInterceptor", () => {
  let state: { valid: string; access: string | null }
  let refresh: ReturnType<typeof mock<() => Promise<Tokens>>>
  let onUnauthorized: ReturnType<typeof mock<() => void>>

  beforeEach(() => {
    state = { valid: "new", access: "old" }
    refresh = mock(async () => {
      await new Promise((r) => setTimeout(r, 10))
      return { accessToken: "new" }
    })
    onUnauthorized = mock(() => {})
  })

  function setup(api: AxiosInstance, canRefresh = () => true) {
    return setupAuthInterceptor<Tokens>(api, {
      getAccessToken: () => state.access,
      canRefresh,
      refresh,
      onRefreshed: (t) => {
        state.access = t.accessToken
      },
      onUnauthorized,
    })
  }

  test("injects the bearer token", async () => {
    state.access = "new"
    const { api, seen } = fakeApi(state)
    setup(api)
    await api.get("/me")
    expect(seen).toEqual(["/me Bearer new"])
  })

  test("concurrent 401s trigger a single refresh, then every request is retried", async () => {
    const { api } = fakeApi(state)
    setup(api)
    const results = await Promise.all([api.get("/a"), api.get("/b"), api.get("/c")])
    expect(results.map((r) => r.status)).toEqual([200, 200, 200])
    expect(refresh).toHaveBeenCalledTimes(1)
    expect(state.access).toBe("new")
  })

  test("a request sent during a refresh waits for it", async () => {
    const { api, seen } = fakeApi(state)
    const interceptor = setup(api)
    const pending = interceptor.refresh()
    await api.get("/later")
    await pending
    expect(seen).toEqual(["/later Bearer new"])
  })

  test("refused refresh signs out once and rejects", async () => {
    const { api } = fakeApi(state)
    refresh.mockImplementation(async () => {
      const config = { headers: new axios.AxiosHeaders() } as InternalAxiosRequestConfig
      throw new AxiosError("401", "ERR_BAD_REQUEST", config, null, {
        data: {},
        status: 401,
        statusText: "",
        headers: {},
        config,
      })
    })
    setup(api)
    await expect(api.get("/a")).rejects.toBeInstanceOf(AxiosError)
    expect(onUnauthorized).toHaveBeenCalledTimes(1)
  })

  test("network failure during refresh does not sign out", async () => {
    const { api } = fakeApi(state)
    refresh.mockImplementation(async () => {
      throw new Error("offline")
    })
    setup(api)
    await expect(api.get("/a")).rejects.toThrow("offline")
    expect(onUnauthorized).not.toHaveBeenCalled()
  })

  test("signed out: no refresh, onUnauthorized", async () => {
    const { api } = fakeApi(state)
    setup(api, () => false)
    await expect(api.get("/a")).rejects.toBeInstanceOf(AxiosError)
    expect(refresh).not.toHaveBeenCalled()
    expect(onUnauthorized).toHaveBeenCalledTimes(1)
  })

  test("SKIP_AUTH requests are left alone (logout never loops)", async () => {
    const { api, seen } = fakeApi(state)
    setup(api)
    await expect(api.post("/logout", null, SKIP_AUTH)).rejects.toBeInstanceOf(AxiosError)
    expect(seen).toEqual(["/logout -"])
    expect(refresh).not.toHaveBeenCalled()
  })

  test("token already replaced by another request: retry without refreshing", async () => {
    const { api, seen } = fakeApi(state)
    setup(api)
    // The first request leaves with "old"; before it fails, the token was replaced.
    state.access = "old"
    const first = api.get("/slow")
    state.access = "new"
    await first
    expect(refresh).not.toHaveBeenCalled()
    expect(seen.at(-1)).toBe("/slow Bearer new")
  })
})
