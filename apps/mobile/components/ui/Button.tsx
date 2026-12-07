import { ActivityIndicator, Pressable, type PressableProps, Text } from "react-native"
import { cn } from "@/utils/cn"

interface ButtonProps extends Omit<PressableProps, "children"> {
  title: string
  variant?: "primary" | "secondary" | "destructive" | "ghost"
  loading?: boolean
  className?: string
}

const variants = {
  primary: { box: "bg-primary", text: "text-primary-foreground" },
  secondary: { box: "bg-muted", text: "text-primary" },
  destructive: { box: "bg-destructive", text: "text-white" },
  ghost: { box: "bg-transparent", text: "text-primary" },
}

export function Button({
  title,
  variant = "primary",
  loading,
  disabled,
  className,
  ...props
}: ButtonProps) {
  const v = variants[variant]
  return (
    <Pressable
      accessibilityRole="button"
      disabled={disabled || loading}
      className={cn(
        "flex-row items-center justify-center rounded-xl px-4 py-3 active:opacity-80",
        v.box,
        (disabled || loading) && "opacity-50",
        className,
      )}
      {...props}
    >
      {loading ? <ActivityIndicator color={variant === "primary" ? "#fff" : "#18181b"} /> : null}
      <Text className={cn("text-base font-semibold", v.text, loading && "ml-2")}>{title}</Text>
    </Pressable>
  )
}
