import type * as React from "react"
import { Label } from "./label"

/** Label + control + error message (already translated by the app). */
export function Field({
  label,
  htmlFor,
  message,
  children,
}: {
  label: string
  htmlFor: string
  message?: string
  children: React.ReactNode
}) {
  return (
    <div className="grid gap-2">
      <Label htmlFor={htmlFor}>{label}</Label>
      {children}
      {message ? <p className="text-sm text-destructive">{message}</p> : null}
    </div>
  )
}
