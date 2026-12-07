import { Authenticated, Refine } from "@refinedev/core"
import routerProvider, {
  CatchAllNavigate,
  DocumentTitleHandler,
  NavigateToResource,
} from "@refinedev/react-router"
import { useTranslation } from "react-i18next"
import { BrowserRouter, Outlet, Route, Routes } from "react-router"
import { Layout } from "@/components/layout"
import { queryClient } from "@/lib/query-client"
import { AuditList } from "@/pages/audit/list"
import { LoginPage, TwoFactorPage } from "@/pages/login"
import { NoteList } from "@/pages/notes/list"
import { UserList } from "@/pages/users/list"
import { UserShow } from "@/pages/users/show"
import { authProvider } from "@/providers/auth-provider"
import { dataProvider } from "@/providers/data-provider"

export function App() {
  const { t } = useTranslation()
  return (
    <BrowserRouter>
      <Refine
        dataProvider={dataProvider}
        authProvider={authProvider}
        routerProvider={routerProvider}
        resources={[
          { name: "users", list: "/users", show: "/users/:id", meta: { label: t("users.title") } },
          { name: "notes", list: "/notes", meta: { label: t("notes.title") } },
          { name: "audit", list: "/audit", meta: { label: t("audit.title") } },
        ]}
        options={{
          syncWithLocation: true,
          disableTelemetry: true,
          reactQuery: { clientConfig: queryClient },
        }}
      >
        <Routes>
          <Route
            element={
              <Authenticated key="app" fallback={<CatchAllNavigate to="/login" />}>
                <Layout>
                  <Outlet />
                </Layout>
              </Authenticated>
            }
          >
            <Route index element={<NavigateToResource resource="users" />} />
            <Route path="/users" element={<UserList />} />
            <Route path="/users/:id" element={<UserShow />} />
            <Route path="/notes" element={<NoteList />} />
            <Route path="/audit" element={<AuditList />} />
          </Route>
          <Route
            element={
              <Authenticated key="guest" fallback={<Outlet />}>
                <NavigateToResource resource="users" />
              </Authenticated>
            }
          >
            <Route path="/login" element={<LoginPage />} />
            <Route path="/two-factor" element={<TwoFactorPage />} />
          </Route>
          <Route
            path="*"
            element={<p className="p-8 text-muted-foreground">{t("admin.notFound")}</p>}
          />
        </Routes>
        <DocumentTitleHandler />
      </Refine>
    </BrowserRouter>
  )
}
