import {
  getListSessionsQueryKey,
  useListSessions,
  useRevokeOtherSessions,
  useRevokeSession,
  useUpdateProfile,
} from "@app/api-client"
import { useQueryClient } from "@tanstack/react-query"
import { useTranslation } from "react-i18next"
import { Pressable, ScrollView, Text, View } from "react-native"
import { Button, LoadingState } from "@/components/ui"
import { useSignOut } from "@/hooks/use-auth"
import { LANGUAGES } from "@/lib/i18n"
import { cn } from "@/utils/cn"

export default function SettingsScreen() {
  const { t, i18n } = useTranslation()
  const queryClient = useQueryClient()
  const sessions = useListSessions()
  const revoke = useRevokeSession()
  const revokeOthers = useRevokeOtherSessions()
  const updateProfile = useUpdateProfile()
  const signOut = useSignOut()
  const refreshSessions = () =>
    queryClient.invalidateQueries({ queryKey: getListSessionsQueryKey() })

  // The API language matters too: it is used for emails.
  const setLanguage = (lng: string) => {
    i18n.changeLanguage(lng)
    updateProfile.mutate({ data: { locale: lng } })
  }

  return (
    <ScrollView contentContainerClassName="gap-8 p-4">
      <View className="gap-3">
        <Text className="text-lg font-semibold text-zinc-900">{t("settings.language")}</Text>
        <View className="flex-row gap-2">
          {LANGUAGES.map((lng) => (
            <Pressable
              key={lng}
              onPress={() => setLanguage(lng)}
              className={cn(
                "rounded-full border border-border px-4 py-2",
                i18n.language === lng && "bg-primary",
              )}
            >
              <Text
                className={cn(
                  "font-medium",
                  i18n.language === lng ? "text-white" : "text-zinc-900",
                )}
              >
                {lng.toUpperCase()}
              </Text>
            </Pressable>
          ))}
        </View>
      </View>

      <View className="gap-3">
        <Text className="text-lg font-semibold text-zinc-900">{t("settings.devices")}</Text>
        {sessions.isPending ? (
          <LoadingState />
        ) : (
          sessions.data?.map((s) => (
            <View
              key={s.id}
              className="flex-row items-center justify-between rounded-xl bg-white p-3"
            >
              <View className="flex-1">
                <Text className="font-medium text-zinc-900">
                  {s.deviceName ?? s.platform} {s.current ? `· ${t("settings.thisDevice")}` : ""}
                </Text>
                <Text className="text-xs text-muted-foreground">
                  {t("settings.lastUsed", {
                    date: new Date(s.lastUsedAt).toLocaleString(i18n.language),
                  })}
                </Text>
              </View>
              {!s.current ? (
                <Button
                  title={t("settings.signOutDevice")}
                  variant="ghost"
                  onPress={() => revoke.mutate({ id: s.id }, { onSuccess: refreshSessions })}
                />
              ) : null}
            </View>
          ))
        )}
        <Button
          title={t("settings.signOutOthers")}
          variant="secondary"
          loading={revokeOthers.isPending}
          onPress={() => revokeOthers.mutate(undefined, { onSuccess: refreshSessions })}
        />
      </View>

      <Button
        title={t("auth.logout")}
        variant="destructive"
        loading={signOut.isPending}
        onPress={() => signOut.mutate()}
      />
    </ScrollView>
  )
}
