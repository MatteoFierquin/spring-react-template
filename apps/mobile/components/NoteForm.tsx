import { applyToForm, type NoteInput } from "@app/api-client"
import { CreateNoteBody } from "@app/api-client/zod"
import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { useTranslation } from "react-i18next"
import { View } from "react-native"
import { Button, FormField } from "@/components/ui"

interface NoteFormProps {
  defaultValues?: NoteInput
  submitting: boolean
  onSubmit: (values: NoteInput, onError: (e: unknown) => void) => void
}

export function NoteForm({ defaultValues, submitting, onSubmit }: NoteFormProps) {
  const { t } = useTranslation()
  const form = useForm<NoteInput>({
    resolver: zodResolver(CreateNoteBody),
    defaultValues: defaultValues ?? { title: "", content: "" },
  })
  const submit = form.handleSubmit((values) =>
    onSubmit(values, (e) => applyToForm(e, form.setError)),
  )

  return (
    <View className="gap-4">
      <FormField control={form.control} name="title" label={t("notes.fieldTitle")} />
      <FormField
        control={form.control}
        name="content"
        label={t("notes.fieldContent")}
        multiline
        textAlignVertical="top"
        className="min-h-40"
      />
      <Button title={t("common.save")} onPress={() => submit()} loading={submitting} />
    </View>
  )
}
