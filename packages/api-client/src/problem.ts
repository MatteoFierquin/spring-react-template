import { isAxiosError } from "axios"
import type { ProblemDetail } from "./generated/model"
import type { ApiError } from "./http"

/** True if the error is an API error carrying a ProblemDetail body. */
export function isProblem(
  error: unknown,
): error is ApiError & { response: { data: ProblemDetail } } {
  return (
    isAxiosError(error) &&
    typeof error.response?.data === "object" &&
    error.response?.data !== null &&
    typeof (error.response.data as ProblemDetail).code === "string"
  )
}

/** Stable error code (e.g. `auth.invalid_credentials`), or undefined for network errors. */
export function problemCode(error: unknown): string | undefined {
  return isProblem(error) ? error.response.data.code : undefined
}

/** Field errors as `{ field: [codes] }` (validation.failed). */
export function fieldErrors(error: unknown): Record<string, string[]> {
  return isProblem(error) ? (error.response.data.errors ?? {}) : {}
}

type SetError = (name: never, error: { type: string; message?: string }) => void

/**
 * Pushes field errors into react-hook-form. By default the message is the code itself (`not_blank`,
 * `taken`...), like zod's with `installApiValidationCodes()`: the form translates both the same way at
 * display time with `fieldMessage`. Returns true if at least one field error was applied.
 *
 *   onError: (e) => applyToForm(e, form.setError)
 */
export function applyToForm(
  error: unknown,
  setError: SetError,
  translate: (code: string, field: string) => string = (code) => code,
): boolean {
  const errors = fieldErrors(error)
  const entries = Object.entries(errors)
  for (const [field, codes] of entries) {
    const code = codes[0] ?? "invalid"
    ;(setError as (name: string, e: { type: string; message?: string }) => void)(field, {
      type: code,
      message: translate(code, field),
    })
  }
  return entries.length > 0
}

/** Minimal translate signature (i18next's `t` fits). */
export type Translate = (key: string, options: { defaultValue: string }) => string

/**
 * User-facing message for any error: the API's stable code is translated (`errors.<code>`, see
 * `locales/*.json`), network failures get a generic message.
 */
export function errorMessage(error: unknown, t: Translate): string {
  const fallback = t("errors.unknown", { defaultValue: "Something went wrong." })
  if (isProblem(error)) return t(`errors.${error.response.data.code}`, { defaultValue: fallback })
  if (isAxiosError(error) && error.response) return fallback
  return t("errors.network", { defaultValue: fallback })
}

/** Message for one field error code (`validation.<code>`): `not_blank`, `email`, `taken`... */
export function fieldMessage(code: string, t: Translate): string {
  return t(`validation.${code}`, { defaultValue: t("validation.invalid", { defaultValue: code }) })
}
