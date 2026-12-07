import { applyToForm } from "@app/api-client"
import { RegisterBody } from "@app/api-client/zod"
import { zodResolver } from "@hookform/resolvers/zod"
import { Link } from "expo-router"
import { useForm } from "react-hook-form"
import { useTranslation } from "react-i18next"
import { KeyboardAvoidingView, Platform, ScrollView, Text } from "react-native"
import { Button, FormError, FormField, ScreenWrapper } from "@/components/ui"
import { clientInfo, useSignUp } from "@/hooks/use-auth"
import { errorMessage } from "@/utils/errors"

const schema = RegisterBody.pick({ name: true, email: true, password: true })
type Values = { name: string; email: string; password: string }

export default function RegisterScreen() {
  const { t, i18n } = useTranslation()
  const signUp = useSignUp()
  const form = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { name: "", email: "", password: "" },
  })

  const onSubmit = form.handleSubmit((values) =>
    signUp.mutate(
      {
        data: {
          ...values,
          ...clientInfo,
          locale: i18n.language,
          timezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
        },
      },
      { onError: (e) => applyToForm(e, form.setError) },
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
          <Text className="mb-4 text-3xl font-bold text-zinc-900">{t("auth.register")}</Text>
          <FormError
            message={
              signUp.error && !Object.keys(form.formState.errors).length
                ? errorMessage(signUp.error, t)
                : null
            }
          />
          <FormField
            control={form.control}
            name="name"
            label={t("auth.name")}
            autoComplete="name"
          />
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
            autoComplete="new-password"
          />
          <Button
            title={t("auth.register")}
            onPress={() => onSubmit()}
            loading={signUp.isPending}
          />
          <Link href="/login" className="text-center text-sm text-zinc-900">
            {t("auth.haveAccount")}
          </Link>
        </ScrollView>
      </KeyboardAvoidingView>
    </ScreenWrapper>
  )
}
