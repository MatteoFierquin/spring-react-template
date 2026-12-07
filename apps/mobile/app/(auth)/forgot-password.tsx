import { useForgotPassword } from "@app/api-client"
import { ForgotPasswordBody } from "@app/api-client/zod"
import { zodResolver } from "@hookform/resolvers/zod"
import { router } from "expo-router"
import { useForm } from "react-hook-form"
import { useTranslation } from "react-i18next"
import { Text, View } from "react-native"
import { Button, FormError, FormField, ScreenWrapper } from "@/components/ui"
import { errorMessage } from "@/utils/errors"

/** Sends the reset email. The link opens apps/web, which offers to come back to the app. */
export default function ForgotPasswordScreen() {
  const { t } = useTranslation()
  const forgot = useForgotPassword()
  const form = useForm<{ email: string }>({
    resolver: zodResolver(ForgotPasswordBody),
    defaultValues: { email: "" },
  })

  const onSubmit = form.handleSubmit((data) => forgot.mutate({ data }))

  return (
    <ScreenWrapper>
      <View className="flex-1 justify-center gap-4 p-6">
        <Text className="text-3xl font-bold text-zinc-900">{t("auth.forgotTitle")}</Text>
        <Text className="text-base text-muted-foreground">{t("auth.forgotHelp")}</Text>
        {forgot.isSuccess ? (
          <Text className="rounded-xl bg-green-50 p-3 text-green-800">{t("auth.forgotSent")}</Text>
        ) : (
          <>
            <FormError message={forgot.error ? errorMessage(forgot.error, t) : null} />
            <FormField
              control={form.control}
              name="email"
              label={t("auth.email")}
              autoCapitalize="none"
              keyboardType="email-address"
            />
            <Button
              title={t("auth.forgotSend")}
              onPress={() => onSubmit()}
              loading={forgot.isPending}
            />
          </>
        )}
        <Button title={t("common.back")} variant="ghost" onPress={() => router.back()} />
      </View>
    </ScreenWrapper>
  )
}
