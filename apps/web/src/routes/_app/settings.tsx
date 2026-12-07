import {
  applyToForm,
  getGetCurrentUserQueryKey,
  getListSessionsQueryKey,
  type TwoFactorSetupResponse,
  type User,
  useConfirmTwoFactor,
  useDeleteAccount,
  useDisableTwoFactor,
  useEnableTwoFactor,
  useListSessions,
  useRevokeOtherSessions,
  useRevokeSession,
  useUpdateProfile,
} from "@app/api-client"
import { Alert } from "@app/ui/alert"
import { Button } from "@app/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@app/ui/card"
import { Input } from "@app/ui/input"
import { Label } from "@app/ui/label"
import { cn } from "@app/ui/utils"
import { useQueryClient } from "@tanstack/react-query"
import { createFileRoute } from "@tanstack/react-router"
import { QRCodeSVG } from "qrcode.react"
import { type FormEvent, useState } from "react"
import { useForm } from "react-hook-form"
import { useTranslation } from "react-i18next"
import { Field } from "@/components/ui/field"
import { useAuthStore } from "@/lib/api"
import { errorMessage } from "@/lib/errors"
import { LANGUAGES } from "@/lib/i18n"

export const Route = createFileRoute("/_app/settings")({ component: SettingsPage })

function SettingsPage() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  if (!user) return null
  return (
    <div className="mx-auto grid max-w-2xl gap-6">
      <h1 className="text-2xl font-semibold">{t("settings.title")}</h1>
      <ProfileCard user={user} />
      <TwoFactorCard user={user} />
      <SessionsCard />
      <DeleteAccountCard />
    </div>
  )
}

function useUserUpdated() {
  const queryClient = useQueryClient()
  return (user: User) => {
    useAuthStore.getState().setUser(user)
    queryClient.setQueryData(getGetCurrentUserQueryKey(), user)
  }
}

function ProfileCard({ user }: { user: User }) {
  const { t, i18n } = useTranslation()
  const onUpdated = useUserUpdated()
  const update = useUpdateProfile({ mutation: { onSuccess: onUpdated } })
  const form = useForm<{ name: string }>({ defaultValues: { name: user.name } })

  // The API language matters too: emails are sent in it.
  const setLanguage = (locale: string) => {
    i18n.changeLanguage(locale)
    update.mutate({ data: { locale } })
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>{t("settings.profile")}</CardTitle>
        <CardDescription>{user.email}</CardDescription>
      </CardHeader>
      <CardContent className="grid gap-6">
        <form
          className="flex items-end gap-2"
          onSubmit={form.handleSubmit((data) =>
            update.mutate({ data }, { onError: (e) => applyToForm(e, form.setError) }),
          )}
        >
          <div className="flex-1">
            <Field label={t("auth.name")} htmlFor="name" error={form.formState.errors.name}>
              <Input id="name" {...form.register("name")} />
            </Field>
          </div>
          <Button type="submit" variant="outline" loading={update.isPending}>
            {t("common.save")}
          </Button>
        </form>
        <div className="grid gap-2">
          <Label>{t("settings.language")}</Label>
          <div className="flex gap-2">
            {LANGUAGES.map((lng) => (
              <Button
                key={lng}
                size="sm"
                variant={i18n.language === lng ? "default" : "outline"}
                onClick={() => setLanguage(lng)}
              >
                {lng.toUpperCase()}
              </Button>
            ))}
          </div>
        </div>
      </CardContent>
    </Card>
  )
}

function TwoFactorCard({ user }: { user: User }) {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const [setup, setSetup] = useState<TwoFactorSetupResponse | null>(null)
  const [recoveryCodes, setRecoveryCodes] = useState<string[] | null>(null)
  const [code, setCode] = useState("")
  const [password, setPassword] = useState("")
  const refreshUser = () => queryClient.invalidateQueries({ queryKey: getGetCurrentUserQueryKey() })

  const enable = useEnableTwoFactor({ mutation: { onSuccess: setSetup } })
  const confirm = useConfirmTwoFactor({
    mutation: {
      onSuccess: (res) => {
        setSetup(null)
        setCode("")
        setRecoveryCodes(res.recoveryCodes)
        refreshUser()
      },
    },
  })
  const disable = useDisableTwoFactor({
    mutation: {
      onSuccess: () => {
        setPassword("")
        refreshUser()
      },
    },
  })
  const error = enable.error ?? confirm.error ?? disable.error

  return (
    <Card>
      <CardHeader>
        <CardTitle>{t("settings.twoFactor")}</CardTitle>
        <CardDescription>
          {user.twoFactorEnabled ? t("settings.twoFactorOn") : t("settings.twoFactorOff")}
        </CardDescription>
      </CardHeader>
      <CardContent className="grid gap-4">
        {error ? <Alert tone="destructive">{errorMessage(error, t)}</Alert> : null}

        {recoveryCodes ? (
          <div className="grid gap-2">
            <p className="font-medium">{t("settings.recoveryCodes")}</p>
            <p className="text-sm text-muted-foreground">{t("settings.recoveryCodesHelp")}</p>
            <pre className="grid grid-cols-2 gap-1 rounded-lg bg-muted p-3 font-mono text-sm">
              {recoveryCodes.map((c) => (
                <span key={c}>{c}</span>
              ))}
            </pre>
          </div>
        ) : null}

        {user.twoFactorEnabled ? (
          <form
            className="flex items-end gap-2"
            onSubmit={(e: FormEvent) => {
              e.preventDefault()
              disable.mutate({ data: { password } })
            }}
          >
            <div className="grid flex-1 gap-2">
              <Label htmlFor="2fa-password">{t("auth.password")}</Label>
              <Input
                id="2fa-password"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </div>
            <Button
              type="submit"
              variant="outline"
              disabled={!password}
              loading={disable.isPending}
            >
              {t("settings.twoFactorDisable")}
            </Button>
          </form>
        ) : setup ? (
          <form
            className="grid gap-4"
            onSubmit={(e: FormEvent) => {
              e.preventDefault()
              confirm.mutate({ data: { code } })
            }}
          >
            <p className="text-sm">{t("settings.twoFactorScan")}</p>
            <QRCodeSVG
              value={setup.otpauthUri}
              size={176}
              className="rounded-lg border bg-white p-2"
            />
            <p className="break-all font-mono text-xs text-muted-foreground">
              {t("settings.twoFactorSecret", { secret: setup.secret })}
            </p>
            <div className="flex items-end gap-2">
              <div className="grid flex-1 gap-2">
                <Label htmlFor="2fa-code">{t("auth.twoFactorCode")}</Label>
                <Input
                  id="2fa-code"
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  maxLength={6}
                  value={code}
                  onChange={(e) => setCode(e.target.value)}
                />
              </div>
              <Button type="submit" disabled={code.length !== 6} loading={confirm.isPending}>
                {t("settings.twoFactorConfirm")}
              </Button>
            </div>
          </form>
        ) : (
          <div>
            <Button onClick={() => enable.mutate()} loading={enable.isPending}>
              {t("settings.twoFactorEnable")}
            </Button>
          </div>
        )}
      </CardContent>
    </Card>
  )
}

function SessionsCard() {
  const { t, i18n } = useTranslation()
  const queryClient = useQueryClient()
  const sessions = useListSessions()
  const refresh = () => queryClient.invalidateQueries({ queryKey: getListSessionsQueryKey() })
  const revoke = useRevokeSession({ mutation: { onSuccess: refresh } })
  const revokeOthers = useRevokeOtherSessions({ mutation: { onSuccess: refresh } })

  return (
    <Card>
      <CardHeader>
        <CardTitle>{t("settings.devices")}</CardTitle>
      </CardHeader>
      <CardContent className="grid gap-3">
        {sessions.data?.map((s) => (
          <div
            key={s.id}
            className={cn(
              "flex items-center justify-between rounded-lg border p-3",
              s.current && "bg-muted/50",
            )}
          >
            <div>
              <p className="text-sm font-medium">
                {s.deviceName ?? s.platform}
                {s.current ? (
                  <span className="ml-2 text-muted-foreground">· {t("settings.thisDevice")}</span>
                ) : null}
              </p>
              <p className="text-xs text-muted-foreground">
                {t("settings.lastUsed", {
                  date: new Date(s.lastUsedAt).toLocaleString(i18n.language),
                })}
              </p>
            </div>
            {!s.current ? (
              <Button variant="ghost" size="sm" onClick={() => revoke.mutate({ id: s.id })}>
                {t("settings.signOutDevice")}
              </Button>
            ) : null}
          </div>
        ))}
        <div>
          <Button
            variant="outline"
            loading={revokeOthers.isPending}
            onClick={() => revokeOthers.mutate()}
          >
            {t("settings.signOutOthers")}
          </Button>
        </div>
      </CardContent>
    </Card>
  )
}

function DeleteAccountCard() {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const [password, setPassword] = useState("")
  const remove = useDeleteAccount({
    mutation: {
      onSuccess: () => {
        useAuthStore.getState().clear()
        queryClient.clear()
      },
    },
  })

  return (
    <Card className="border-destructive/40">
      <CardHeader>
        <CardTitle className="text-destructive">{t("settings.dangerZone")}</CardTitle>
        <CardDescription>{t("settings.deleteAccountHelp")}</CardDescription>
      </CardHeader>
      <CardContent className="grid gap-3">
        {remove.error ? <Alert tone="destructive">{errorMessage(remove.error, t)}</Alert> : null}
        <form
          className="flex items-end gap-2"
          onSubmit={(e: FormEvent) => {
            e.preventDefault()
            remove.mutate({ data: { password } })
          }}
        >
          <div className="grid flex-1 gap-2">
            <Label htmlFor="delete-password">{t("auth.password")}</Label>
            <Input
              id="delete-password"
              type="password"
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </div>
          <Button
            type="submit"
            variant="destructive"
            disabled={!password}
            loading={remove.isPending}
          >
            {t("settings.deleteAccount")}
          </Button>
        </form>
      </CardContent>
    </Card>
  )
}
