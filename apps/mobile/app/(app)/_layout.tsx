import { Stack } from "expo-router"
import { useTranslation } from "react-i18next"

export default function AppLayout() {
  const { t } = useTranslation()
  return (
    <Stack screenOptions={{ headerTintColor: "#18181b", headerBackButtonDisplayMode: "minimal" }}>
      <Stack.Screen name="index" options={{ title: t("notes.title") }} />
      <Stack.Screen name="notes/new" options={{ title: t("notes.new"), presentation: "modal" }} />
      <Stack.Screen name="notes/[id]" options={{ title: "" }} />
      <Stack.Screen name="settings" options={{ title: t("settings.title") }} />
    </Stack>
  )
}
