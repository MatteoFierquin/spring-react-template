import { Alert } from "@app/ui/alert"
import { TableCell, TableRow } from "@app/ui/table"
import type { HttpError } from "@refinedev/core"
import { useTranslation } from "react-i18next"

/** Loading / error / empty row for a table with `colSpan` columns. */
export function TableState({
  colSpan,
  loading,
  error,
  empty,
}: {
  colSpan: number
  loading: boolean
  error: HttpError | null
  empty: boolean
}) {
  const { t } = useTranslation()
  const content = error ? (
    <Alert tone="destructive">{error.message}</Alert>
  ) : loading ? (
    t("common.loading")
  ) : empty ? (
    t("common.empty")
  ) : null
  if (!content) return null
  return (
    <TableRow>
      <TableCell colSpan={colSpan} className="py-10 text-center text-muted-foreground">
        {content}
      </TableCell>
    </TableRow>
  )
}
