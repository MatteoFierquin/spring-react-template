import {
  AuditEntityType,
  type AuditEntry,
  getAdminListUserSessionsQueryKey,
  type Role,
  type User,
  useAdminListUserSessions,
  useAdminRevokeUserSessions,
} from "@app/api-client"
import { Alert } from "@app/ui/alert"
import { Button } from "@app/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@app/ui/card"
import { type HttpError, useDelete, useList, useOne, useUpdate } from "@refinedev/core"
import { useQueryClient } from "@tanstack/react-query"
import { ArrowLeft } from "lucide-react"
import { useState } from "react"
import { useTranslation } from "react-i18next"
import { Link, useNavigate, useParams } from "react-router"
import { errorMessage } from "@/lib/i18n"

const ROLES: Role[] = ["USER", "ADMIN"]

export function UserShow() {
  const { t } = useTranslation()
  const { id = "" } = useParams()
  const { result: user, query } = useOne<User, HttpError>({ resource: "users", id })

  if (query.error) return <Alert tone="destructive">{query.error.message}</Alert>
  if (!user) return <p className="text-muted-foreground">{t("common.loading")}</p>

  return (
    <div className="grid max-w-3xl gap-6">
      <Link
        to="/users"
        className="flex items-center gap-1 text-sm text-muted-foreground hover:underline"
      >
        <ArrowLeft className="size-4" />
        {t("common.back")}
      </Link>
      <div>
        <h1 className="text-2xl font-semibold">{user.name}</h1>
        <p className="text-muted-foreground">{user.email}</p>
      </div>
      <RolesCard user={user} />
      <SessionsCard userId={user.id} />
      <HistoryCard userId={user.id} />
      <DeleteCard user={user} />
    </div>
  )
}

function RolesCard({ user }: { user: User }) {
  const { t } = useTranslation()
  const [roles, setRoles] = useState<Role[]>(user.roles)
  const { mutate, mutation } = useUpdate<User, HttpError, { roles: Role[] }>()
  const toggle = (role: Role) =>
    setRoles((rs) => (rs.includes(role) ? rs.filter((r) => r !== role) : [...rs, role]))

  return (
    <Card>
      <CardHeader>
        <CardTitle>{t("users.roles")}</CardTitle>
      </CardHeader>
      <CardContent className="grid gap-4">
        {mutation.error ? <Alert tone="destructive">{mutation.error.message}</Alert> : null}
        {mutation.isSuccess ? <Alert tone="success">{t("users.rolesSaved")}</Alert> : null}
        <div className="flex gap-4">
          {ROLES.map((role) => (
            <label key={role} className="flex items-center gap-2 text-sm">
              <input type="checkbox" checked={roles.includes(role)} onChange={() => toggle(role)} />
              {role}
            </label>
          ))}
        </div>
        <div>
          <Button
            loading={mutation.isPending}
            disabled={roles.length === 0}
            onClick={() => mutate({ resource: "users", id: user.id, values: { roles } })}
          >
            {t("common.save")}
          </Button>
        </div>
      </CardContent>
    </Card>
  )
}

function SessionsCard({ userId }: { userId: string }) {
  const { t, i18n } = useTranslation()
  const queryClient = useQueryClient()
  // Not a CRUD resource: the generated React Query hooks are used directly.
  const sessions = useAdminListUserSessions(userId)
  const revoke = useAdminRevokeUserSessions({
    mutation: {
      onSuccess: () =>
        queryClient.invalidateQueries({ queryKey: getAdminListUserSessionsQueryKey(userId) }),
    },
  })

  return (
    <Card>
      <CardHeader>
        <CardTitle>{t("users.sessions")}</CardTitle>
      </CardHeader>
      <CardContent className="grid gap-3">
        {revoke.error ? <Alert tone="destructive">{errorMessage(revoke.error)}</Alert> : null}
        {sessions.data?.length === 0 ? (
          <p className="text-sm text-muted-foreground">{t("users.noSessions")}</p>
        ) : null}
        {sessions.data?.map((s) => (
          <div key={s.id} className="flex justify-between rounded-md border p-3 text-sm">
            <span>{s.deviceName ?? s.platform}</span>
            <span className="text-muted-foreground">
              {new Date(s.lastUsedAt).toLocaleString(i18n.language)}
            </span>
          </div>
        ))}
        {sessions.data?.length ? (
          <div>
            <Button
              variant="outline"
              loading={revoke.isPending}
              onClick={() => revoke.mutate({ userId })}
            >
              {t("users.revokeSessions")}
            </Button>
          </div>
        ) : null}
      </CardContent>
    </Card>
  )
}

function HistoryCard({ userId }: { userId: string }) {
  const { t, i18n } = useTranslation()
  const { result } = useList<AuditEntry, HttpError>({
    resource: "audit",
    filters: [
      { field: "entityType", operator: "eq", value: AuditEntityType.User },
      { field: "entityId", operator: "eq", value: userId },
    ],
    pagination: { pageSize: 20 },
  })

  return (
    <Card>
      <CardHeader>
        <CardTitle>{t("users.history")}</CardTitle>
      </CardHeader>
      <CardContent className="grid gap-2 text-sm">
        {result.data.map((e) => (
          <div key={e.id} className="flex justify-between gap-4 border-b pb-2 last:border-0">
            <span>
              <span className="font-medium">{e.type}</span>{" "}
              <span className="text-muted-foreground">{e.changedProperties.join(", ")}</span>
            </span>
            <span className="text-muted-foreground">
              {e.author} · {new Date(e.committedAt).toLocaleString(i18n.language)}
            </span>
          </div>
        ))}
      </CardContent>
    </Card>
  )
}

function DeleteCard({ user }: { user: User }) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { mutate, mutation } = useDelete<User, HttpError>()

  return (
    <Card className="border-destructive/40">
      <CardHeader>
        <CardTitle className="text-destructive">{t("common.delete")}</CardTitle>
        <CardDescription>{t("users.deleteConfirm", { name: user.name })}</CardDescription>
      </CardHeader>
      <CardContent className="grid gap-3">
        {mutation.error ? <Alert tone="destructive">{mutation.error.message}</Alert> : null}
        <div>
          <Button
            variant="destructive"
            loading={mutation.isPending}
            onClick={() => {
              if (!window.confirm(t("users.deleteConfirm", { name: user.name }))) return
              mutate({ resource: "users", id: user.id }, { onSuccess: () => navigate("/users") })
            }}
          >
            {t("common.delete")}
          </Button>
        </div>
      </CardContent>
    </Card>
  )
}
