import {
  errorMessage as apiErrorMessage,
  fieldMessage as apiFieldMessage,
  type Translate,
} from "@app/api-client"
import type { TFunction } from "i18next"

// i18next's TFunction has heavy overloads: adapt it once here.
const adapt =
  (t: TFunction): Translate =>
  (key, options) =>
    t(key, options) as string

/** Translated message for any error (API code → `errors.<code>`, network → `errors.network`). */
export const errorMessage = (error: unknown, t: TFunction) => apiErrorMessage(error, adapt(t))

/** Translated message for a field error code (`validation.<code>`). */
export const fieldMessage = (code: string, t: TFunction) => apiFieldMessage(code, adapt(t))
