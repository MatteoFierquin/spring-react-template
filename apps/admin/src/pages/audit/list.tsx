import { AuditEntityType, type AuditEntry } from "@app/api-client"
import { Badge } from "@app/ui/badge"
import { Select } from "@app/ui/select"
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@app/ui/table"
import { type HttpError, useTable } from "@refinedev/core"
import { Fragment, useState } from "react"
import { useTranslation } from "react-i18next"
import { Pagination } from "@/components/pagination"
import { TableState } from "@/components/state"

// From the OpenAPI enum: a type audited on the API side shows up here after `bun run api:generate`.
const ENTITY_TYPES = Object.values(AuditEntityType)

/** JaVers snapshots, read-only (like AuditLogResource in LADV). Click a row to see the state. */
export function AuditList() {
  const { t, i18n } = useTranslation()
  const [open, setOpen] = useState<string | null>(null)
  const { result, tableQuery, currentPage, setCurrentPage, pageCount, setFilters } = useTable<
    AuditEntry,
    HttpError
  >({
    resource: "audit",
    pagination: { pageSize: 50 },
    syncWithLocation: true,
  })

  return (
    <div className="grid gap-4">
      <h1 className="text-2xl font-semibold">{t("audit.title")}</h1>
      <Select
        className="w-48"
        aria-label={t("audit.entityType")}
        onChange={(e) =>
          setFilters(
            [{ field: "entityType", operator: "eq", value: e.target.value || undefined }],
            "replace",
          )
        }
      >
        <option value="">{t("common.all")}</option>
        {ENTITY_TYPES.map((type) => (
          <option key={type} value={type}>
            {type}
          </option>
        ))}
      </Select>
      <div className="rounded-lg border">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t("audit.date")}</TableHead>
              <TableHead>{t("audit.change")}</TableHead>
              <TableHead>{t("audit.entity")}</TableHead>
              <TableHead>{t("audit.changed")}</TableHead>
              <TableHead>{t("audit.author")}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableState
              colSpan={5}
              loading={tableQuery.isLoading}
              error={tableQuery.error}
              empty={result.data.length === 0}
            />
            {result.data.map((e) => (
              <Fragment key={e.id}>
                <TableRow
                  className="cursor-pointer"
                  onClick={() => setOpen(open === e.id ? null : e.id)}
                >
                  <TableCell>{new Date(e.committedAt).toLocaleString(i18n.language)}</TableCell>
                  <TableCell>
                    <Badge variant={e.type === "TERMINAL" ? "destructive" : "secondary"}>
                      {e.type}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    {e.entityType}{" "}
                    <span className="font-mono text-xs text-muted-foreground">{e.entityId}</span>
                  </TableCell>
                  <TableCell className="max-w-xs truncate">
                    {e.changedProperties.join(", ")}
                  </TableCell>
                  <TableCell>{e.author}</TableCell>
                </TableRow>
                {open === e.id ? (
                  <TableRow>
                    <TableCell colSpan={5}>
                      <pre className="overflow-x-auto rounded bg-muted p-3 text-xs">
                        {JSON.stringify(e.state, null, 2)}
                      </pre>
                    </TableCell>
                  </TableRow>
                ) : null}
              </Fragment>
            ))}
          </TableBody>
        </Table>
      </div>
      <Pagination current={currentPage} pageCount={pageCount} setCurrent={setCurrentPage} />
    </div>
  )
}
