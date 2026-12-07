import type { Note } from "@app/api-client"
import { Input } from "@app/ui/input"
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@app/ui/table"
import { type HttpError, useTable } from "@refinedev/core"
import { useTranslation } from "react-i18next"
import { Link } from "react-router"
import { Pagination } from "@/components/pagination"
import { TableState } from "@/components/state"

/** Read-only, as the plan asks: the admin can inspect notes, not edit them. */
export function NoteList() {
  const { t, i18n } = useTranslation()
  const { result, tableQuery, currentPage, setCurrentPage, pageCount, setFilters } = useTable<
    Note,
    HttpError
  >({
    resource: "notes",
    pagination: { pageSize: 20 },
    sorters: { initial: [{ field: "updatedAt", order: "desc" }] },
    syncWithLocation: true,
  })

  return (
    <div className="grid gap-4">
      <h1 className="text-2xl font-semibold">{t("notes.title")}</h1>
      <Input
        placeholder={t("common.search")}
        onChange={(e) =>
          setFilters(
            [{ field: "q", operator: "contains", value: e.target.value || undefined }],
            "replace",
          )
        }
        className="max-w-xs"
      />
      <div className="rounded-lg border">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead className="w-16" />
              <TableHead>{t("notes.noteTitle")}</TableHead>
              <TableHead>{t("notes.owner")}</TableHead>
              <TableHead>{t("notes.updatedAt")}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableState
              colSpan={4}
              loading={tableQuery.isLoading}
              error={tableQuery.error}
              empty={result.data.length === 0}
            />
            {result.data.map((n) => (
              <TableRow key={n.id}>
                <TableCell>
                  {n.cover ? (
                    <img src={n.cover.url} alt="" className="size-10 rounded object-cover" />
                  ) : null}
                </TableCell>
                <TableCell className="max-w-md truncate font-medium">{n.title}</TableCell>
                <TableCell>
                  <Link to={`/users/${n.ownerId}`} className="font-mono text-xs hover:underline">
                    {n.ownerId}
                  </Link>
                </TableCell>
                <TableCell>{new Date(n.updatedAt).toLocaleString(i18n.language)}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
      <Pagination current={currentPage} pageCount={pageCount} setCurrent={setCurrentPage} />
    </div>
  )
}
