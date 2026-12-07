import { useGetCurrentUser, useResendVerificationEmail } from "@app/api-client"
import { Button } from "@app/ui/button"
import { cn } from "@app/ui/utils"
import {
  createFileRoute,
  Link,
  Outlet,
  redirect,
  useNavigate,
  useRouterState,
} from "@tanstack/react-router"
import { LogOut, NotebookPen, Settings } from "lucide-react"
import { useEffect } from "react"
import { useTranslation } from "react-i18next"
import { useSignOut } from "@/hooks/use-auth"
import { useAuthStore } from "@/lib/api"
import { errorMessage } from "@/lib/errors"

/** Signed-in area. */
export const Route = createFileRoute("/_app")({
  beforeLoad: ({ location }) => {
    if (useAuthStore.getState().status !== "authenticated") {
      throw redirect({ to: "/login", search: { redirect: location.href } })
    }
  },
  component: AppLayout,
})

function AppLayout() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const status = useAuthStore((s) => s.status)
  const signOut = useSignOut()
  const pathname = useRouterState({ select: (s) => s.location.pathname })

  // Keeps the user fresh (roles, emailVerified...) after the bootstrap.
  const me = useGetCurrentUser({ query: { enabled: status === "authenticated" } })
  useEffect(() => {
    if (me.data) useAuthStore.getState().setUser(me.data)
  }, [me.data])

  // Session lost while on a page (logout elsewhere, refresh refused): back to login.
  useEffect(() => {
    if (status === "anonymous") navigate({ to: "/login", search: {} })
  }, [status, navigate])

  const user = useAuthStore((s) => s.user)
  const nav = [
    { to: "/notes", label: t("nav.notes"), icon: NotebookPen },
    { to: "/settings", label: t("nav.settings"), icon: Settings },
  ] as const

  return (
    <div className="min-h-svh bg-muted/30">
      <header className="border-b bg-background">
        <div className="mx-auto flex h-14 max-w-5xl items-center gap-6 px-4">
          <Link to="/notes" className="font-semibold">
            {t("app.name")}
          </Link>
          <nav className="flex gap-1">
            {nav.map(({ to, label, icon: Icon }) => (
              <Link
                key={to}
                to={to}
                className={cn(
                  "flex items-center gap-2 rounded-md px-3 py-1.5 text-sm text-muted-foreground hover:bg-accent",
                  pathname.startsWith(to) && "bg-accent text-foreground",
                )}
              >
                <Icon className="size-4" />
                {label}
              </Link>
            ))}
          </nav>
          <div className="ml-auto flex items-center gap-3">
            <span className="hidden text-sm text-muted-foreground sm:inline">{user?.name}</span>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => signOut.mutate()}
              loading={signOut.isPending}
            >
              <LogOut />
              {t("auth.logout")}
            </Button>
          </div>
        </div>
      </header>
      {user && !user.emailVerified ? <VerifyEmailBanner /> : null}
      <main className="mx-auto max-w-5xl px-4 py-8">
        <Outlet />
      </main>
    </div>
  )
}

function VerifyEmailBanner() {
  const { t } = useTranslation()
  const resend = useResendVerificationEmail()
  return (
    <div className="border-b border-amber-200 bg-amber-50 text-sm text-amber-900">
      <div className="mx-auto flex max-w-5xl items-center gap-3 px-4 py-2">
        <span>{t("auth.verifyBanner")}</span>
        {resend.isSuccess ? (
          <span className="font-medium">{t("auth.verifyResent")}</span>
        ) : (
          <Button
            variant="link"
            size="sm"
            className="h-auto p-0 text-amber-900"
            onClick={() => resend.mutate()}
          >
            {t("auth.verifyResend")}
          </Button>
        )}
        {resend.error ? (
          <span className="text-destructive">{errorMessage(resend.error, t)}</span>
        ) : null}
      </div>
    </div>
  )
}
