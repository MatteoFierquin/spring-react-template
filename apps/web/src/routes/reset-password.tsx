import { applyToForm, useResetPassword } from "@app/api-client"
import { ResetPasswordBody } from "@app/api-client/zod"
import { Alert } from "@app/ui/alert"
import { Button } from "@app/ui/button"
import { Input } from "@app/ui/input"
import { zodResolver } from "@hookform/resolvers/zod"
import { createFileRoute, Link } from "@tanstack/react-router"
import { useForm } from "react-hook-form"
import { useTranslation } from "react-i18next"
import { z } from "zod"
import { AuthCard } from "@/components/auth-card"
import { Field } from "@/components/ui/field"
import { errorMessage } from "@/lib/errors"

/** Opened from the reset email (mobile users too: the link points to the web app). */
export const Route = createFileRoute("/reset-password")({
  validateSearch: z.object({ token: z.string().optional() }),
  component: ResetPasswordPage,
})

const schema = ResetPasswordBody.pick({ password: true })

function ResetPasswordPage() {
  const { t } = useTranslation()
  const { token } = Route.useSearch()
  const reset = useResetPassword()
  const form = useForm<z.infer<typeof schema>>({
    resolver: zodResolver(schema),
    defaultValues: { password: "" },
  })

  return (
    <AuthCard title={t("auth.resetTitle")}>
      {!token ? (
        <Alert tone="destructive">{t("auth.missingToken")}</Alert>
      ) : reset.isSuccess ? (
        <div className="grid gap-4">
          <Alert tone="success">{t("auth.resetDone")}</Alert>
          <Button asChild>
            <Link to="/login" search={{}}>
              {t("auth.login")}
            </Link>
          </Button>
        </div>
      ) : (
        <form
          onSubmit={form.handleSubmit(({ password }) =>
            reset.mutate(
              { data: { token, password } },
              { onError: (e) => applyToForm(e, form.setError) },
            ),
          )}
          className="grid gap-4"
          noValidate
        >
          {reset.error ? <Alert tone="destructive">{errorMessage(reset.error, t)}</Alert> : null}
          <Field
            label={t("auth.newPassword")}
            htmlFor="password"
            error={form.formState.errors.password}
          >
            <Input
              id="password"
              type="password"
              autoComplete="new-password"
              {...form.register("password")}
            />
          </Field>
          <Button type="submit" loading={reset.isPending}>
            {t("common.save")}
          </Button>
        </form>
      )}
    </AuthCard>
  )
}
