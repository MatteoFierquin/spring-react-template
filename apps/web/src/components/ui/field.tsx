import { Field as BaseField } from "@app/ui/field"
import type * as React from "react"
import type { FieldError } from "react-hook-form"
import { useTranslation } from "react-i18next"
import { fieldMessage } from "@/lib/errors"

/**
 * Field whose error is a code (zod with installApiValidationCodes, or the API's field errors via
 * applyToForm): both are translated the same way.
 */
export function Field({
  error,
  ...props
}: {
  label: string
  htmlFor: string
  error?: FieldError
  children: React.ReactNode
}) {
  const { t } = useTranslation()
  return (
    <BaseField {...props} message={error?.message ? fieldMessage(error.message, t) : undefined} />
  )
}
