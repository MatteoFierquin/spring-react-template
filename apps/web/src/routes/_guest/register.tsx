import { applyToForm } from "@app/api-client"
import { RegisterBody } from "@app/api-client/zod"
import { Alert } from "@app/ui/alert"
import { Button } from "@app/ui/button"
import { Input } from "@app/ui/input"
import { zodResolver } from "@hookform/resolvers/zod"
import { createFileRoute, Link, useNavigate } from "@tanstack/react-router"
import { useForm } from "react-hook-form"
import { useTranslation } from "react-i18next"
import type { z } from "zod"
import { AuthCard } from "@/components/auth-card"
import { Field } from "@/components/ui/field"
import { clientInfo, useSignUp } from "@/hooks/use-auth"
import { errorMessage } from "@/lib/errors"

export const Route = createFileRoute("/_guest/register")({ component: RegisterPage })

const schema = RegisterBody.pick({ name: true, email: true, password: true })
type Values = z.infer<typeof schema>

function RegisterPage() {
  const { t, i18n } = useTranslation()
  const navigate = useNavigate()
  const signUp = useSignUp()
  const form = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { name: "", email: "", password: "" },
  })
  const { errors } = form.formState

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
      {
        onSuccess: () => navigate({ to: "/notes" }),
        onError: (e) => applyToForm(e, form.setError),
      },
    ),
  )
  const showBanner = signUp.error && Object.keys(errors).length === 0

  return (
    <AuthCard
      title={t("auth.registerTitle")}
      footer={
        <>
          {t("auth.haveAccount")}{" "}
          <Link to="/login" search={{}} className="text-foreground underline underline-offset-4">
            {t("auth.login")}
          </Link>
        </>
      }
    >
      <form onSubmit={onSubmit} className="grid gap-4" noValidate>
        {showBanner ? <Alert tone="destructive">{errorMessage(signUp.error, t)}</Alert> : null}
        <Field label={t("auth.name")} htmlFor="name" error={errors.name}>
          <Input
            id="name"
            autoComplete="name"
            aria-invalid={!!errors.name}
            {...form.register("name")}
          />
        </Field>
        <Field label={t("auth.email")} htmlFor="email" error={errors.email}>
          <Input
            id="email"
            type="email"
            autoComplete="email"
            aria-invalid={!!errors.email}
            {...form.register("email")}
          />
        </Field>
        <Field label={t("auth.password")} htmlFor="password" error={errors.password}>
          <Input
            id="password"
            type="password"
            autoComplete="new-password"
            aria-invalid={!!errors.password}
            {...form.register("password")}
          />
        </Field>
        <Button type="submit" loading={signUp.isPending}>
          {t("auth.register")}
        </Button>
      </form>
    </AuthCard>
  )
}
