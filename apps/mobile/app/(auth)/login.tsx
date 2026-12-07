import { applyToForm } from "@app/api-client"
import { LoginBody } from "@app/api-client/zod"
import { zodResolver } from "@hookform/resolvers/zod"
import { Link, router } from "expo-router"
import { useForm } from "react-hook-form"
import { useTranslation } from "react-i18next"
import { KeyboardAvoidingView, Platform, ScrollView, Text } from "react-native"
import { Button, FormError, FormField, ScreenWrapper } from "@/components/ui"
import { clientInfo, useSignIn } from "@/hooks/use-auth"
import { errorMessage } from "@/utils/errors"

const schema = LoginBody.pick({ email: true, password: true })
type Values = { email: string; password: string }

export default function LoginScreen() {
  const { t } = useTranslation()
  const signIn = useSignIn()
  const form = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { email: "", password: "" },
  })

  const onSubmit = form.handleSubmit((values) =>
    signIn.mutate(
      { data: { ...values, ...clientInfo } },
      {
        onSuccess: (res) => {
          if (res.twoFactorRequired && res.challengeToken) {
            router.push({ pathname: "/two-factor", params: { challenge: res.challengeToken } })
          }
        },
        onError: (e) => applyToForm(e, form.setError),
      },
    ),
  )

  return (
    <ScreenWrapper>
      <KeyboardAvoidingView
        behavior={Platform.OS === "ios" ? "padding" : undefined}
        className="flex-1"
      >
        <ScrollView
          contentContainerClassName="flex-grow justify-center gap-4 p-6"
          keyboardShouldPersistTaps="handled"
        >
          <Text className="mb-4 text-3xl font-bold text-zinc-900">{t("auth.login")}</Text>
          <FormError message={signIn.error ? errorMessage(signIn.error, t) : null} />
          <FormField
            control={form.control}
            name="email"
            label={t("auth.email")}
            autoCapitalize="none"
            autoComplete="email"
            keyboardType="email-address"
          />
          <FormField
            control={form.control}
            name="password"
            label={t("auth.password")}
            secureTextEntry
            autoComplete="password"
          />
          <Button title={t("auth.login")} onPress={() => onSubmit()} loading={signIn.isPending} />
          <Link href="/forgot-password" className="text-center text-sm text-muted-foreground">
            {t("auth.forgotPassword")}
          </Link>
          <Link href="/register" className="text-center text-sm text-zinc-900">
            {t("auth.noAccount")}
          </Link>
        </ScrollView>
      </KeyboardAvoidingView>
    </ScreenWrapper>
  )
}
