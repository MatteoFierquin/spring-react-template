import { getGetCurrentUserQueryKey, useVerifyEmail } from "@app/api-client"
import { Alert } from "@app/ui/alert"
import { Button } from "@app/ui/button"
import { useQueryClient } from "@tanstack/react-query"
import { createFileRoute, Link } from "@tanstack/react-router"
import { useEffect, useRef } from "react"
import { useTranslation } from "react-i18next"
import { z } from "zod"
import { AuthCard } from "@/components/auth-card"
import { useAuthStore } from "@/lib/api"
import { errorMessage } from "@/lib/errors"

/** Opened from the verification email: verifies on load. */
export const Route = createFileRoute("/verify-email")({
  validateSearch: z.object({ token: z.string().optional() }),
  component: VerifyEmailPage,
})

function VerifyEmailPage() {
  const { t } = useTranslation()
  const { token } = Route.useSearch()
  const queryClient = useQueryClient()
  const signedIn = useAuthStore((s) => s.status === "authenticated")
  const verify = useVerifyEmail()
  const sent = useRef(false)

  useEffect(() => {
    // StrictMode mounts twice: the token is single-use, send it once.
    if (!token || sent.current) return
    sent.current = true
    verify.mutate(
      { data: { token } },
      { onSuccess: () => queryClient.invalidateQueries({ queryKey: getGetCurrentUserQueryKey() }) },
    )
  }, [token, verify, queryClient])

  return (
    <AuthCard title={t("auth.verifyTitle")}>
      <div className="grid gap-4">
        {!token ? (
          <Alert tone="destructive">{t("auth.missingToken")}</Alert>
        ) : verify.isSuccess ? (
          <Alert tone="success">{t("auth.verifyDone")}</Alert>
        ) : verify.error ? (
          <Alert tone="destructive">{errorMessage(verify.error, t)}</Alert>
        ) : (
          <p className="text-sm text-muted-foreground">{t("common.loading")}</p>
        )}
        <Button asChild variant="outline">
          {signedIn ? (
            <Link to="/notes">{t("nav.notes")}</Link>
          ) : (
            <Link to="/login" search={{}}>
              {t("auth.login")}
            </Link>
          )}
        </Button>
      </div>
    </AuthCard>
  )
}
