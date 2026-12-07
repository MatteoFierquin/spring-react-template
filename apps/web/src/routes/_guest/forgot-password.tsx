import { useForgotPassword } from "@app/api-client"
import { ForgotPasswordBody } from "@app/api-client/zod"
import { Alert } from "@app/ui/alert"
import { Button } from "@app/ui/button"
import { Input } from "@app/ui/input"
import { zodResolver } from "@hookform/resolvers/zod"
import { createFileRoute, Link } from "@tanstack/react-router"
import { useForm } from "react-hook-form"
import { useTranslation } from "react-i18next"
import type { z } from "zod"
import { AuthCard } from "@/components/auth-card"
import { Field } from "@/components/ui/field"
import { errorMessage } from "@/lib/errors"

export const Route = createFileRoute("/_guest/forgot-password")({ component: ForgotPasswordPage })

function ForgotPasswordPage() {
  const { t } = useTranslation()
  const forgot = useForgotPassword()
  const form = useForm<z.infer<typeof ForgotPasswordBody>>({
    resolver: zodResolver(ForgotPasswordBody),
    defaultValues: { email: "" },
  })

  return (
    <AuthCard
      title={t("auth.forgotTitle")}
      description={t("auth.forgotHelp")}
      footer={
        <Link to="/login" search={{}} className="underline underline-offset-4">
          {t("auth.login")}
        </Link>
      }
    >
      {forgot.isSuccess ? (
        <Alert tone="success">{t("auth.forgotSent")}</Alert>
      ) : (
        <form
          onSubmit={form.handleSubmit((data) => forgot.mutate({ data }))}
          className="grid gap-4"
          noValidate
        >
          {forgot.error ? <Alert tone="destructive">{errorMessage(forgot.error, t)}</Alert> : null}
          <Field label={t("auth.email")} htmlFor="email" error={form.formState.errors.email}>
            <Input id="email" type="email" autoComplete="email" {...form.register("email")} />
          </Field>
          <Button type="submit" loading={forgot.isPending}>
            {t("auth.forgotSend")}
          </Button>
        </form>
      )}
    </AuthCard>
  )
}
