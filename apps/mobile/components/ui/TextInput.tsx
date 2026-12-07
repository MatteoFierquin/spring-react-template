import { TextInput as RNTextInput, Text, type TextInputProps, View } from "react-native"
import { cn } from "@/utils/cn"

export interface InputProps extends TextInputProps {
  label?: string
  error?: string
  containerClassName?: string
}

export function TextInput({ label, error, containerClassName, className, ...props }: InputProps) {
  return (
    <View className={cn("gap-1", containerClassName)}>
      {label ? <Text className="text-sm font-medium text-zinc-700">{label}</Text> : null}
      <RNTextInput
        className={cn(
          "rounded-xl border border-border bg-white px-3 py-3 text-base text-zinc-900",
          error && "border-destructive",
          className,
        )}
        placeholderTextColor="#a1a1aa"
        {...props}
      />
      {error ? <Text className="text-xs text-destructive">{error}</Text> : null}
    </View>
  )
}
