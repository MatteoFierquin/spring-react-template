import type * as React from "react"
import { cn } from "./utils"

const tones = {
  default: "bg-card text-card-foreground",
  destructive: "border-destructive/30 bg-destructive/5 text-destructive",
  success: "border-green-600/30 bg-green-50 text-green-800",
}

export function Alert({
  className,
  tone = "default",
  ...props
}: React.ComponentProps<"div"> & { tone?: keyof typeof tones }) {
  return (
    <div
      role="alert"
      className={cn("rounded-lg border px-4 py-3 text-sm", tones[tone], className)}
      {...props}
    />
  )
}
