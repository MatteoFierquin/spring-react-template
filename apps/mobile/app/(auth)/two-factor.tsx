import { router, useLocalSearchParams } from "expo-router"
import { useState } from "react"
import { useTranslation } from "react-i18next"
import { Text, View } from "react-native"
import { Button, FormError, ScreenWrapper, TextInput } from "@/components/ui"
import { useSignInTwoFactor } from "@/hooks/use-auth"
import { errorMessage } from "@/utils/errors"

export default function TwoFactorScreen() {
  const { t } = useTranslation()
  const { challenge } = useLocalSearchParams<{ challenge: string }>()
  const verify = useSignInTwoFactor()
  const [useRecovery, setUseRecovery] = useState(false)
  const [value, setValue] = useState("")

  const submit = () =>
    verify.mutate({
      data: useRecovery
        ? { challengeToken: challenge, recoveryCode: value.trim() }
        : { challengeToken: challenge, code: value.trim() },
    })

  return (
    <ScreenWrapper>
      <View className="flex-1 justify-center gap-4 p-6">
        <Text className="text-3xl font-bold text-zinc-900">{t("auth.twoFactorTitle")}</Text>
        <Text className="text-base text-muted-foreground">{t("auth.twoFactorHelp")}</Text>
        <FormError message={verify.error ? errorMessage(verify.error, t) : null} />
        <TextInput
          label={useRecovery ? t("auth.recoveryCode") : t("auth.twoFactorCode")}
          value={value}
          onChangeText={setValue}
          autoCapitalize="none"
          keyboardType={useRecovery ? "default" : "number-pad"}
          autoComplete="one-time-code"
          maxLength={useRecovery ? 11 : 6}
        />
        <Button
          title={t("auth.verify")}
          onPress={submit}
          loading={verify.isPending}
          disabled={!value}
        />
        <Button
          title={useRecovery ? t("auth.useTotpCode") : t("auth.useRecoveryCode")}
          variant="ghost"
          onPress={() => {
            setUseRecovery(!useRecovery)
            setValue("")
          }}
        />
        <Button title={t("common.back")} variant="ghost" onPress={() => router.back()} />
      </View>
    </ScreenWrapper>
  )
}
