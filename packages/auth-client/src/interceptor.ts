import {
  type AxiosError,
  type AxiosInstance,
  type AxiosRequestConfig,
  type InternalAxiosRequestConfig,
  isAxiosError,
} from "axios"

/**
 * Access token + refresh, shared by mobile and web. Only where the refresh token lives differs:
 * mobile keeps it in secure storage and sends it in the body; web relies on the httpOnly cookie.
 *
 * Guarantees (from Virtualwardrobe):
 * - N simultaneous 401s trigger ONE refresh; the others wait for it and retry;
 * - a request sent while a refresh is in flight waits for it, then uses the new token;
 * - a request that 401s with an already-replaced token is retried with the current one, no refresh;
 * - `onUnauthorized` is only called when the refresh itself is refused (401/403), not on network errors.
 */

export type AuthRequestConfig = InternalAxiosRequestConfig & {
  _retry?: boolean
  _skipAuthInject?: boolean
  _skipAuthRefresh?: boolean
}

/** Pass as request options for calls that must bypass the interceptor (refresh, logout). */
export const SKIP_AUTH = { _skipAuthInject: true, _skipAuthRefresh: true } as AxiosRequestConfig

export interface AuthInterceptorOptions<T extends { accessToken: string }> {
  getAccessToken: () => string | null
  /** False when there is nothing to refresh with (signed out). */
  canRefresh: () => boolean
  /** Performs the refresh call. It must not go through this interceptor (use SKIP_AUTH). */
  refresh: () => Promise<T>
  onRefreshed: (tokens: T) => void
  /** Refresh refused: clear the session. Must be idempotent (several 401s may land together). */
  onUnauthorized: () => void
}

export interface AuthInterceptor<T> {
  /** Refresh now (e.g. app back to foreground). Resolves null if impossible or refused. */
  refresh: () => Promise<T | null>
  eject: () => void
}

export function setupAuthInterceptor<T extends { accessToken: string }>(
  api: AxiosInstance,
  opts: AuthInterceptorOptions<T>,
): AuthInterceptor<T> {
  let inFlight: Promise<T> | null = null

  function doRefresh(): Promise<T> {
    if (!inFlight) {
      inFlight = opts
        .refresh()
        .then((tokens) => {
          opts.onRefreshed(tokens)
          return tokens
        })
        .finally(() => {
          inFlight = null
        })
    }
    return inFlight
  }

  function refusedByServer(error: unknown): boolean {
    return isAxiosError(error) && (error.response?.status === 401 || error.response?.status === 403)
  }

  function bearerOf(config: AuthRequestConfig): string | null {
    const value = config.headers?.get?.("Authorization")
    return typeof value === "string" && value.startsWith("Bearer ") ? value.slice(7) : null
  }

  const requestId = api.interceptors.request.use(async (request) => {
    const config = request as AuthRequestConfig
    if (config._skipAuthInject) return config
    if (inFlight) {
      try {
        await inFlight
      } catch {
        // handled by whoever started the refresh
      }
    }
    const token = opts.getAccessToken()
    if (token) config.headers.set("Authorization", `Bearer ${token}`)
    return config
  })

  const responseId = api.interceptors.response.use(
    (response) => response,
    async (error: AxiosError) => {
      const config = error.config as AuthRequestConfig | undefined
      if (error.response?.status !== 401 || !config || config._retry || config._skipAuthRefresh) {
        throw error
      }

      // Someone else already refreshed since this request left: retry with the current token.
      const current = opts.getAccessToken()
      const sent = bearerOf(config)
      if (current && sent && current !== sent) {
        config._retry = true
        config._skipAuthInject = true
        config.headers.set("Authorization", `Bearer ${current}`)
        return api(config)
      }

      if (!opts.canRefresh()) {
        opts.onUnauthorized()
        throw error
      }

      config._retry = true
      try {
        const tokens = await doRefresh()
        config._skipAuthInject = true
        config.headers.set("Authorization", `Bearer ${tokens.accessToken}`)
        return api(config)
      } catch (refreshError) {
        if (refusedByServer(refreshError)) opts.onUnauthorized()
        throw refreshError
      }
    },
  )

  return {
    refresh: async () => {
      if (!opts.canRefresh()) return null
      try {
        return await doRefresh()
      } catch (error) {
        if (refusedByServer(error)) opts.onUnauthorized()
        return null
      }
    },
    eject: () => {
      api.interceptors.request.eject(requestId)
      api.interceptors.response.eject(responseId)
    },
  }
}
