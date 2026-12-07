import { Alert } from "@app/ui/alert"
import { Button } from "@app/ui/button"
import { Input } from "@app/ui/input"
import { Label } from "@app/ui/label"
import { createFileRoute, Link, redirect as redirectTo, useNavigate } from "@tanstack/react-router"
import { useState } from "react"
import { useTranslation } from "react-i18next"
import { z } from "zod"
import { AuthCard } from "@/components/auth-card"
import { useSignInTwoFactor } from "@/hooks/use-auth"
import { errorMessage } from "@/lib/errors"
import { safeRedirect } from "./login"

export const Route = createFileRoute("/_guest/two-factor")({
  validateSearch: z.object({ challenge: z.string().optional(), redirect: z.string().optional() }),
  beforeLoad: ({ search }) => {
    if (!search.challenge) throw redirectTo({ to: "/login" })
  },
  component: TwoFactorPage,
})

function TwoFactorPage() {
  const { t } = useTranslation()
  const { challenge, redirect } = Route.useSearch()
  const navigate = useNavigate()
  const verify = useSignInTwoFactor()
  const [recovery, setRecovery] = useState(false)
  const [value, setValue] = useState("")

  const onSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    const challengeToken = challenge ?? ""
    verify.mutate(
      {
        data: recovery
          ? { challengeToken, recoveryCode: value.trim() }
          : { challengeToken, code: value.trim() },
      },
      { onSuccess: () => navigate({ to: safeRedirect(redirect) }) },
    )
  }

  return (
    <AuthCard
      title={t("auth.twoFactorTitle")}
      description={t("auth.twoFactorHelp")}
      footer={
        <Link to="/login" className="underline underline-offset-4">
          {t("auth.login")}
        </Link>
      }
    >
      <form onSubmit={onSubmit} className="grid gap-4">
        {verify.error ? <Alert tone="destructive">{errorMessage(verify.error, t)}</Alert> : null}
        <div className="grid gap-2">
          <Label htmlFor="code">
            {recovery ? t("auth.recoveryCode") : t("auth.twoFactorCode")}
          </Label>
          <Input
            id="code"
            value={value}
            onChange={(e) => setValue(e.target.value)}
            autoComplete="one-time-code"
            inputMode={recovery ? "text" : "numeric"}
            maxLength={recovery ? 11 : 6}
            autoFocus
          />
        </div>
        <Button type="submit" loading={verify.isPending} disabled={!value}>
          {t("auth.verify")}
        </Button>
        <Button
          type="button"
          variant="link"
          onClick={() => {
            setRecovery(!recovery)
            setValue("")
          }}
        >
          {recovery ? t("auth.useTotpCode") : t("auth.useRecoveryCode")}
        </Button>
      </form>
    </AuthCard>
  )
}
