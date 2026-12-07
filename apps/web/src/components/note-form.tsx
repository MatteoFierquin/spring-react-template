import { applyToForm, type NoteInput } from "@app/api-client"
import { CreateNoteBody } from "@app/api-client/zod"
import { Button } from "@app/ui/button"
import { Input, Textarea } from "@app/ui/input"
import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { useTranslation } from "react-i18next"
import { Field } from "@/components/ui/field"

export function NoteForm({
  defaultValues,
  submitting,
  onSubmit,
}: {
  defaultValues?: NoteInput
  submitting: boolean
  /** Call `onError` with the API error to show field errors. */
  onSubmit: (values: NoteInput, onError: (e: unknown) => void) => void
}) {
  const { t } = useTranslation()
  const form = useForm<NoteInput>({
    resolver: zodResolver(CreateNoteBody),
    defaultValues: defaultValues ?? { title: "", content: "" },
  })
  const { errors } = form.formState

  return (
    <form
      onSubmit={form.handleSubmit((values) =>
        onSubmit(values, (e) => applyToForm(e, form.setError)),
      )}
      className="grid gap-4"
      noValidate
    >
      <Field label={t("notes.fieldTitle")} htmlFor="title" error={errors.title}>
        <Input id="title" aria-invalid={!!errors.title} {...form.register("title")} />
      </Field>
      <Field label={t("notes.fieldContent")} htmlFor="content" error={errors.content}>
        <Textarea
          id="content"
          rows={10}
          aria-invalid={!!errors.content}
          {...form.register("content")}
        />
      </Field>
      <div>
        <Button type="submit" loading={submitting}>
          {t("common.save")}
        </Button>
      </div>
    </form>
  )
}
