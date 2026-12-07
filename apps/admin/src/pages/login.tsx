import { Alert } from "@app/ui/alert"
import { Button } from "@app/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@app/ui/card"
import { Field } from "@app/ui/field"
import { Input } from "@app/ui/input"
import { useLogin } from "@refinedev/core"
import { type FormEvent, useState } from "react"
import { useTranslation } from "react-i18next"
import { useSearchParams } from "react-router"
import type { LoginParams } from "@/providers/auth-provider"

function AuthCard({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <div className="flex min-h-svh items-center justify-center bg-muted/40 p-6">
      <Card className="w-full max-w-sm">
        <CardHeader>
          <CardTitle className="text-xl">{title}</CardTitle>
        </CardHeader>
        <CardContent>{children}</CardContent>
      </Card>
    </div>
  )
}

export function LoginPage() {
  const { t } = useTranslation()
  const { mutate: login, isPending, data } = useLogin<LoginParams>()
  const [email, setEmail] = useState("")
  const [password, setPassword] = useState("")

  const submit = (e: FormEvent) => {
    e.preventDefault()
    login({ email, password })
  }

  return (
    <AuthCard title={t("admin.title")}>
      <form onSubmit={submit} className="grid gap-4">
        {data && !data.success && data.error ? (
          <Alert tone="destructive">{data.error.message}</Alert>
        ) : null}
        <Field label={t("auth.email")} htmlFor="email">
          <Input
            id="email"
            type="email"
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />
        </Field>
        <Field label={t("auth.password")} htmlFor="password">
          <Input
            id="password"
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
        </Field>
        <Button type="submit" loading={isPending}>
          {t("auth.login")}
        </Button>
      </form>
    </AuthCard>
  )
}

export function TwoFactorPage() {
  const { t } = useTranslation()
  const [params] = useSearchParams()
  const { mutate: login, isPending, data } = useLogin<LoginParams>()
  const [value, setValue] = useState("")
  const challengeToken = params.get("challenge") ?? ""

  const submit = (e: FormEvent) => {
    e.preventDefault()
    const v = value.trim()
    login(/^\d{6}$/.test(v) ? { challengeToken, code: v } : { challengeToken, recoveryCode: v })
  }

  return (
    <AuthCard title={t("auth.twoFactorTitle")}>
      <form onSubmit={submit} className="grid gap-4">
        {data && !data.success && data.error ? (
          <Alert tone="destructive">{data.error.message}</Alert>
        ) : null}
        <Field label={t("auth.twoFactorCode")} htmlFor="code">
          <Input
            id="code"
            autoComplete="one-time-code"
            value={value}
            onChange={(e) => setValue(e.target.value)}
            autoFocus
          />
        </Field>
        <Button type="submit" loading={isPending} disabled={!value}>
          {t("auth.verify")}
        </Button>
      </form>
    </AuthCard>
  )
}
