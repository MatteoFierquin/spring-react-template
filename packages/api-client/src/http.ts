import type { AxiosError, AxiosInstance, AxiosRequestConfig } from "axios"
import type { ProblemDetail } from "./generated/model"

/**
 * Axios mutator used by every generated function. Each app creates its own axios instance (base URL,
 * auth interceptor) and registers it once at startup with {@link setHttpInstance}.
 */
let instance: AxiosInstance | null = null

export function setHttpInstance(axios: AxiosInstance): void {
  instance = axios
}

export function getHttpInstance(): AxiosInstance {
  if (!instance) throw new Error("API client not configured: call setHttpInstance() at startup")
  return instance
}

export const http = <T>(config: AxiosRequestConfig, options?: AxiosRequestConfig): Promise<T> =>
  getHttpInstance()({ ...config, ...options }).then(({ data }) => data as T)

/** Error type of every generated hook: the API always answers errors with a ProblemDetail. */
export type ErrorType<E> = AxiosError<E>
export type BodyType<B> = B

export type ApiError = AxiosError<ProblemDetail>
