import { Button } from "@app/ui/button"
import { useTranslation } from "react-i18next"

export function Pagination({
  current,
  pageCount,
  setCurrent,
}: {
  current: number
  pageCount: number
  setCurrent: (page: number) => void
}) {
  const { t } = useTranslation()
  if (pageCount <= 1) return null
  return (
    <div className="flex items-center justify-end gap-3 text-sm">
      <Button
        variant="outline"
        size="sm"
        disabled={current <= 1}
        onClick={() => setCurrent(current - 1)}
      >
        {t("common.previous")}
      </Button>
      <span>{t("common.pageOf", { page: current, total: pageCount })}</span>
      <Button
        variant="outline"
        size="sm"
        disabled={current >= pageCount}
        onClick={() => setCurrent(current + 1)}
      >
        {t("common.next")}
      </Button>
    </div>
  )
}
