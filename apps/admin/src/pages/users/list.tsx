import type { Role, User } from "@app/api-client"
import { Badge } from "@app/ui/badge"
import { Input } from "@app/ui/input"
import { Select } from "@app/ui/select"
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@app/ui/table"
import { type HttpError, useTable } from "@refinedev/core"
import { useTranslation } from "react-i18next"
import { Link } from "react-router"
import { Pagination } from "@/components/pagination"
import { TableState } from "@/components/state"

const ROLES: Role[] = ["USER", "ADMIN"]

export function UserList() {
  const { t, i18n } = useTranslation()
  const { result, tableQuery, currentPage, setCurrentPage, pageCount, filters, setFilters } =
    useTable<User, HttpError>({
      resource: "users",
      pagination: { pageSize: 20 },
      sorters: { initial: [{ field: "createdAt", order: "desc" }] },
      syncWithLocation: true,
    })
  const filterValue = (field: string) => {
    const f = filters.find((x) => "field" in x && x.field === field)
    return (f?.value as string | undefined) ?? ""
  }
  const setFilter = (field: string, value: string) =>
    setFilters(
      [{ field, operator: field === "q" ? "contains" : "eq", value: value || undefined }],
      "merge",
    )

  return (
    <div className="grid gap-4">
      <h1 className="text-2xl font-semibold">{t("users.title")}</h1>
      <div className="flex gap-2">
        <Input
          placeholder={t("common.search")}
          defaultValue={filterValue("q")}
          onChange={(e) => setFilter("q", e.target.value)}
          className="max-w-xs"
        />
        <Select
          value={filterValue("role")}
          onChange={(e) => setFilter("role", e.target.value)}
          aria-label={t("users.roles")}
        >
          <option value="">{t("common.all")}</option>
          {ROLES.map((r) => (
            <option key={r} value={r}>
              {r}
            </option>
          ))}
        </Select>
      </div>
      <div className="rounded-lg border">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t("users.name")}</TableHead>
              <TableHead>{t("users.email")}</TableHead>
              <TableHead>{t("users.roles")}</TableHead>
              <TableHead>{t("users.verified")}</TableHead>
              <TableHead>{t("users.twoFactor")}</TableHead>
              <TableHead>{t("users.createdAt")}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableState
              colSpan={6}
              loading={tableQuery.isLoading}
              error={tableQuery.error}
              empty={result.data.length === 0}
            />
            {result.data.map((u) => (
              <TableRow key={u.id}>
                <TableCell>
                  <Link to={`/users/${u.id}`} className="font-medium hover:underline">
                    {u.name}
                  </Link>
                </TableCell>
                <TableCell>{u.email}</TableCell>
                <TableCell className="flex gap-1">
                  {u.roles.map((r) => (
                    <Badge key={r} variant={r === "ADMIN" ? "default" : "secondary"}>
                      {r}
                    </Badge>
                  ))}
                </TableCell>
                <TableCell>{u.emailVerified ? t("common.yes") : t("common.no")}</TableCell>
                <TableCell>{u.twoFactorEnabled ? t("common.yes") : t("common.no")}</TableCell>
                <TableCell>{new Date(u.createdAt).toLocaleDateString(i18n.language)}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
      <Pagination current={currentPage} pageCount={pageCount} setCurrent={setCurrentPage} />
    </div>
  )
}
