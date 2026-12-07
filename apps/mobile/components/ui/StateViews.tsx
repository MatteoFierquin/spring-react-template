import { ActivityIndicator, Text, View } from "react-native"
import { Button } from "./Button"

export function LoadingState({ message }: { message?: string }) {
  return (
    <View className="flex-1 items-center justify-center py-16">
      <ActivityIndicator size="large" color="#18181b" />
      {message ? <Text className="mt-3 text-sm text-muted-foreground">{message}</Text> : null}
    </View>
  )
}

export function EmptyState({ title }: { title: string }) {
  return (
    <View className="items-center justify-center px-6 py-16">
      <Text className="text-center text-base text-muted-foreground">{title}</Text>
    </View>
  )
}

export function ErrorState({
  message,
  retryLabel,
  onRetry,
}: {
  message: string
  retryLabel?: string
  onRetry?: () => void
}) {
  return (
    <View className="items-center justify-center gap-4 px-6 py-16">
      <Text className="text-center text-base text-destructive">{message}</Text>
      {retryLabel && onRetry ? (
        <Button title={retryLabel} variant="secondary" onPress={onRetry} />
      ) : null}
    </View>
  )
}

/** Error banner for forms (API error translated by the caller). */
export function FormError({ message }: { message?: string | null }) {
  if (!message) return null
  return (
    <View className="rounded-xl bg-red-50 px-3 py-2">
      <Text className="text-sm text-destructive">{message}</Text>
    </View>
  )
}
