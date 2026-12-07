import { Button } from "@app/ui/button"
import { cn } from "@app/ui/utils"
import { useLogout } from "@refinedev/core"
import { History, LogOut, NotebookPen, Users } from "lucide-react"
import type * as React from "react"
import { useTranslation } from "react-i18next"
import { NavLink } from "react-router"
import { useAuthStore } from "@/lib/api"
import { LANGUAGES } from "@/lib/i18n"

export function Layout({ children }: { children: React.ReactNode }) {
  const { t, i18n } = useTranslation()
  const { mutate: logout } = useLogout()
  const user = useAuthStore((s) => s.user)
  const nav = [
    { to: "/users", label: t("users.title"), icon: Users },
    { to: "/notes", label: t("notes.title"), icon: NotebookPen },
    { to: "/audit", label: t("audit.title"), icon: History },
  ]

  return (
    <div className="flex min-h-svh">
      <aside className="flex w-56 shrink-0 flex-col border-r bg-muted/40 p-3">
        <div className="px-3 py-2 font-semibold">{t("admin.title")}</div>
        <nav className="mt-4 grid gap-1">
          {nav.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) =>
                cn(
                  "flex items-center gap-2 rounded-md px-3 py-2 text-sm text-muted-foreground hover:bg-accent",
                  isActive && "bg-accent font-medium text-foreground",
                )
              }
            >
              <Icon className="size-4" />
              {label}
            </NavLink>
          ))}
        </nav>
        <div className="mt-auto grid gap-2 px-3 text-sm">
          <span className="truncate text-muted-foreground">{user?.email}</span>
          <div className="flex gap-1">
            {LANGUAGES.map((l) => (
              <Button
                key={l}
                size="sm"
                variant={i18n.language === l ? "secondary" : "ghost"}
                onClick={() => i18n.changeLanguage(l)}
              >
                {l.toUpperCase()}
              </Button>
            ))}
          </div>
          <Button variant="ghost" size="sm" className="justify-start px-0" onClick={() => logout()}>
            <LogOut />
            {t("auth.logout")}
          </Button>
        </div>
      </aside>
      <main className="min-w-0 flex-1 p-8">{children}</main>
    </div>
  )
}
