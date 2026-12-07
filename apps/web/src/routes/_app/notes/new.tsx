import { useCreateNote } from "@app/api-client"
import { Card, CardContent, CardHeader, CardTitle } from "@app/ui/card"
import { useQueryClient } from "@tanstack/react-query"
import { createFileRoute, useNavigate } from "@tanstack/react-router"
import { useTranslation } from "react-i18next"
import { NoteForm } from "@/components/note-form"
import { invalidateNotes } from "@/lib/notes"

export const Route = createFileRoute("/_app/notes/new")({ component: NewNotePage })

function NewNotePage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const create = useCreateNote()

  return (
    <Card className="mx-auto max-w-2xl">
      <CardHeader>
        <CardTitle>{t("notes.new")}</CardTitle>
      </CardHeader>
      <CardContent>
        <NoteForm
          submitting={create.isPending}
          onSubmit={(data, onError) =>
            create.mutate(
              { data },
              {
                onSuccess: (note) => {
                  invalidateNotes(queryClient)
                  navigate({ to: "/notes/$id", params: { id: note.id } })
                },
                onError,
              },
            )
          }
        />
      </CardContent>
    </Card>
  )
}
