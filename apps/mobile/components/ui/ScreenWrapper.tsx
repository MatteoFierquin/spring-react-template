import type { ViewProps } from "react-native"
import { type Edge, SafeAreaView } from "react-native-safe-area-context"
import { cn } from "@/utils/cn"

export interface ScreenWrapperProps extends ViewProps {
  edges?: Edge[]
}

export function ScreenWrapper({
  edges = ["top", "bottom", "left", "right"],
  className,
  children,
  ...props
}: ScreenWrapperProps) {
  return (
    <SafeAreaView edges={edges} className={cn("flex-1 bg-zinc-50", className)} {...props}>
      {children}
    </SafeAreaView>
  )
}
