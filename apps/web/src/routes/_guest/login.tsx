import { applyToForm } from "@app/api-client"
import { LoginBody } from "@app/api-client/zod"
import { Alert } from "@app/ui/alert"
import { Button } from "@app/ui/button"
import { Input } from "@app/ui/input"
import { zodResolver } from "@hookform/resolvers/zod"
import { createFileRoute, Link, useNavigate } from "@tanstack/react-router"
import { useForm } from "react-hook-form"
import { useTranslation } from "react-i18next"
import { z } from "zod"
import { AuthCard } from "@/components/auth-card"
import { Field } from "@/components/ui/field"
import { clientInfo, useSignIn } from "@/hooks/use-auth"
import { errorMessage } from "@/lib/errors"

export const Route = createFileRoute("/_guest/login")({
  validateSearch: z.object({ redirect: z.string().optional() }),
  component: LoginPage,
})

const schema = LoginBody.pick({ email: true, password: true })
type Values = z.infer<typeof schema>

/** Only same-app paths: never redirect to another site after login. */
export function safeRedirect(target: string | undefined): string {
  return target?.startsWith("/") && !target.startsWith("//") ? target : "/notes"
}

function LoginPage() {
  const { t } = useTranslation()
  const { redirect } = Route.useSearch()
  const navigate = useNavigate()
  const signIn = useSignIn()
  const form = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { email: "", password: "" },
  })
  const { errors } = form.formState

  const onSubmit = form.handleSubmit((values) =>
    signIn.mutate(
      { data: { ...values, ...clientInfo } },
      {
        onSuccess: (res) => {
          if (res.twoFactorRequired && res.challengeToken) {
            navigate({ to: "/two-factor", search: { challenge: res.challengeToken, redirect } })
          } else {
            navigate({ to: safeRedirect(redirect) })
          }
        },
        onError: (e) => applyToForm(e, form.setError),
      },
    ),
  )

  return (
    <AuthCard
      title={t("auth.loginTitle")}
      footer={
        <>
          {t("auth.noAccount")}{" "}
          <Link to="/register" className="text-foreground underline underline-offset-4">
            {t("auth.register")}
          </Link>
        </>
      }
    >
      <form onSubmit={onSubmit} className="grid gap-4" noValidate>
        {signIn.error ? <Alert tone="destructive">{errorMessage(signIn.error, t)}</Alert> : null}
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
            autoComplete="current-password"
            aria-invalid={!!errors.password}
            {...form.register("password")}
          />
        </Field>
        <Button type="submit" loading={signIn.isPending}>
          {t("auth.login")}
        </Button>
        <Link
          to="/forgot-password"
          className="text-center text-sm text-muted-foreground hover:underline"
        >
          {t("auth.forgotPassword")}
        </Link>
      </form>
    </AuthCard>
  )
}
