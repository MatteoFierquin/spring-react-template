import {
  getGetNoteQueryOptions,
  uploadMedia,
  useDeleteNote,
  useDeleteNoteCover,
  useGetNote,
  useUpdateNote,
} from "@app/api-client"
import { Alert } from "@app/ui/alert"
import { Button } from "@app/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@app/ui/card"
import { useMutation, useQueryClient } from "@tanstack/react-query"
import { createFileRoute, useNavigate } from "@tanstack/react-router"
import { ImagePlus, Trash2 } from "lucide-react"
import { useRef } from "react"
import { useTranslation } from "react-i18next"
import { NoteForm } from "@/components/note-form"
import { errorMessage } from "@/lib/errors"
import { invalidateNotes } from "@/lib/notes"

export const Route = createFileRoute("/_app/notes/$id")({
  loader: ({ context, params }) =>
    context.queryClient.prefetchQuery(getGetNoteQueryOptions(params.id)),
  component: NotePage,
})

function NotePage() {
  const { t } = useTranslation()
  const { id } = Route.useParams()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const note = useGetNote(id)
  const update = useUpdateNote()
  const remove = useDeleteNote()
  const removeCover = useDeleteNoteCover()
  const fileInput = useRef<HTMLInputElement>(null)

  // Presigned upload: the browser PUTs straight to S3, the API only signs and confirms.
  const uploadCover = useMutation({
    mutationFn: (file: File) =>
      uploadMedia({ ownerType: "note", ownerId: id, collection: "cover" }, file, {
        fileName: file.name,
      }),
    onSuccess: () => invalidateNotes(queryClient, id),
  })

  if (note.error) return <Alert tone="destructive">{errorMessage(note.error, t)}</Alert>
  if (!note.data) return <p className="text-muted-foreground">{t("common.loading")}</p>

  const coverError = uploadCover.error ?? removeCover.error

  return (
    <div className="mx-auto grid max-w-2xl gap-6">
      <Card>
        <CardHeader>
          <CardTitle>{t("notes.cover")}</CardTitle>
        </CardHeader>
        <CardContent className="grid gap-4">
          {note.data.cover ? (
            <img
              src={note.data.cover.url}
              alt=""
              className="aspect-video w-full rounded-lg object-cover"
            />
          ) : null}
          {coverError ? <Alert tone="destructive">{errorMessage(coverError, t)}</Alert> : null}
          <input
            ref={fileInput}
            type="file"
            accept="image/jpeg,image/png,image/webp"
            className="hidden"
            onChange={(e) => {
              const file = e.target.files?.[0]
              if (file) uploadCover.mutate(file)
              e.target.value = ""
            }}
          />
          <div className="flex gap-2">
            <Button
              variant="outline"
              onClick={() => fileInput.current?.click()}
              loading={uploadCover.isPending}
            >
              <ImagePlus />
              {uploadCover.isPending
                ? t("notes.uploading")
                : note.data.cover
                  ? t("notes.changeCover")
                  : t("notes.addCover")}
            </Button>
            {note.data.cover ? (
              <Button
                variant="ghost"
                loading={removeCover.isPending}
                onClick={() =>
                  removeCover.mutate({ id }, { onSuccess: () => invalidateNotes(queryClient, id) })
                }
              >
                {t("notes.removeCover")}
              </Button>
            ) : null}
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardContent>
          <NoteForm
            key={note.data.updatedAt}
            defaultValues={{ title: note.data.title, content: note.data.content }}
            submitting={update.isPending}
            onSubmit={(data, onError) =>
              update.mutate(
                { id, data },
                { onSuccess: () => invalidateNotes(queryClient, id), onError },
              )
            }
          />
        </CardContent>
      </Card>

      <div>
        <Button
          variant="destructive"
          loading={remove.isPending}
          onClick={() => {
            if (!window.confirm(t("notes.deleteConfirm"))) return
            remove.mutate(
              { id },
              {
                onSuccess: () => {
                  invalidateNotes(queryClient)
                  navigate({ to: "/notes" })
                },
              },
            )
          }}
        >
          <Trash2 />
          {t("common.delete")}
        </Button>
      </div>
    </div>
  )
}
