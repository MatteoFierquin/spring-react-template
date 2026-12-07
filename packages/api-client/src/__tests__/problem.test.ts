import { expect, test } from "bun:test"
import { AxiosError, AxiosHeaders, type InternalAxiosRequestConfig } from "axios"
import fr from "../locales/fr.json"
import { applyToForm, errorMessage, fieldMessage, type Translate } from "../problem"

const t: Translate = (key, { defaultValue }) => {
  const value = key
    .split(".")
    .reduce<unknown>((node, k) => (node as Record<string, unknown>)?.[k], fr)
  return typeof value === "string" ? value : defaultValue
}

function apiError(status: number, data?: unknown) {
  const config = { headers: new AxiosHeaders() } as InternalAxiosRequestConfig
  return new AxiosError("x", "ERR", config, null, {
    status,
    statusText: "",
    headers: {},
    config,
    data,
  })
}

test("errorMessage: API code, unknown code, network failure", () => {
  expect(errorMessage(apiError(401, { status: 401, code: "auth.invalid_credentials" }), t)).toBe(
    "Email ou mot de passe incorrect.",
  )
  expect(errorMessage(apiError(500, { status: 500, code: "something.new" }), t)).toBe(
    fr.errors.unknown,
  )
  expect(errorMessage(apiError(502, "<html>"), t)).toBe(fr.errors.unknown)
  expect(errorMessage(new AxiosError("Network Error", "ERR_NETWORK"), t)).toBe(fr.errors.network)
})

test("fieldMessage and applyToForm", () => {
  expect(fieldMessage("taken", t)).toBe("Déjà utilisé.")
  expect(fieldMessage("brand_new_code", t)).toBe(fr.validation.invalid)

  const set: Record<string, string | undefined> = {}
  const applied = applyToForm(
    apiError(400, { status: 400, code: "validation.failed", errors: { email: ["taken"] } }),
    ((name: string, e: { message?: string }) => {
      set[name] = e.message
    }) as never,
  )
  expect(applied).toBe(true)
  expect(set).toEqual({ email: "taken" })
})
