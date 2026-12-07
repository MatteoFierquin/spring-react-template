import { AxiosError, type InternalAxiosRequestConfig } from "axios"
import { api } from "@/lib/api"

type Handler = (config: InternalAxiosRequestConfig) => [number, unknown]

/** Routes axios calls of the admin to `handler`; returns the list of "METHOD url?query" seen. */
export function fakeApi(handler: Handler) {
  const calls: string[] = []
  api.defaults.adapter = async (config) => {
    // Like axios: undefined parameters are not sent.
    const params = Object.entries(config.params ?? {}).filter(([, v]) => v !== undefined)
    const query = new URLSearchParams(params as [string, string][]).toString()
    calls.push(`${config.method?.toUpperCase()} ${config.url}${query ? `?${query}` : ""}`)
    const [status, data] = handler(config)
    const response = { status, data, statusText: "", headers: {}, config }
    if (status >= 400) throw new AxiosError("x", "ERR", config, null, response)
    return response
  }
  return calls
}
