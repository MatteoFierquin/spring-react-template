import { getListNotesQueryOptions, type ListNotesParams, useListNotes } from "@app/api-client"
import { Alert } from "@app/ui/alert"
import { Button } from "@app/ui/button"
import { Input } from "@app/ui/input"
import { keepPreviousData } from "@tanstack/react-query"
import { createFileRoute, Link, useNavigate } from "@tanstack/react-router"
import { FileText, Plus } from "lucide-react"
import { useTranslation } from "react-i18next"
import { z } from "zod"
import { errorMessage } from "@/lib/errors"

const PAGE_SIZE = 12

export const Route = createFileRoute("/_app/notes/")({
  validateSearch: z.object({
    q: z.string().optional().catch(undefined),
    page: z.number().int().min(0).optional().catch(undefined),
  }),
  loaderDeps: ({ search }) => search,
  // Prefetch on hover/navigation; the component reads the same cache entry.
  loader: ({ context, deps }) =>
    context.queryClient.prefetchQuery(getListNotesQueryOptions(params(deps))),
  component: NotesPage,
})

function params(search: { q?: string; page?: number }): ListNotesParams {
  return { q: search.q || undefined, page: search.page ?? 0, size: PAGE_SIZE, sort: "-updatedAt" }
}

function NotesPage() {
  const { t, i18n } = useTranslation()
  const search = Route.useSearch()
  const navigate = useNavigate({ from: Route.fullPath })
  const notes = useListNotes(params(search), { query: { placeholderData: keepPreviousData } })
  const page = notes.data?.page

  return (
    <div className="grid gap-6">
      <div className="flex items-center justify-between gap-4">
        <h1 className="text-2xl font-semibold">{t("notes.title")}</h1>
        <Button asChild>
          <Link to="/notes/new">
            <Plus />
            {t("notes.new")}
          </Link>
        </Button>
      </div>
      <Input
        placeholder={t("notes.search")}
        defaultValue={search.q}
        onChange={(e) => navigate({ search: { q: e.target.value || undefined }, replace: true })}
        className="max-w-sm bg-background"
      />

      {notes.error ? <Alert tone="destructive">{errorMessage(notes.error, t)}</Alert> : null}
      {notes.data && notes.data.items.length === 0 ? (
        <p className="py-16 text-center text-muted-foreground">{t("notes.empty")}</p>
      ) : null}

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {notes.data?.items.map((note) => (
          <Link
            key={note.id}
            to="/notes/$id"
            params={{ id: note.id }}
            className="overflow-hidden rounded-xl border bg-card shadow-sm transition hover:shadow-md"
          >
            {note.cover ? (
              <img
                src={note.cover.url}
                alt=""
                className="aspect-video w-full object-cover"
                loading="lazy"
              />
            ) : (
              <div className="flex aspect-video items-center justify-center bg-muted">
                <FileText className="size-8 text-muted-foreground" />
              </div>
            )}
            <div className="grid gap-1 p-4">
              <h2 className="truncate font-medium">{note.title}</h2>
              <p className="line-clamp-2 text-sm text-muted-foreground">{note.content}</p>
              <p className="text-xs text-muted-foreground">
                {t("notes.updatedAt", {
                  date: new Date(note.updatedAt).toLocaleDateString(i18n.language),
                })}
              </p>
            </div>
          </Link>
        ))}
      </div>

      {page && page.totalPages > 1 ? (
        <div className="flex items-center justify-center gap-3 text-sm">
          <Button
            variant="outline"
            size="sm"
            disabled={page.number === 0}
            onClick={() => navigate({ search: (s) => ({ ...s, page: page.number - 1 }) })}
          >
            {t("common.previous")}
          </Button>
          <span>{t("common.pageOf", { page: page.number + 1, total: page.totalPages })}</span>
          <Button
            variant="outline"
            size="sm"
            disabled={page.number + 1 >= page.totalPages}
            onClick={() => navigate({ search: (s) => ({ ...s, page: page.number + 1 }) })}
          >
            {t("common.next")}
          </Button>
        </div>
      ) : null}
    </div>
  )
}
