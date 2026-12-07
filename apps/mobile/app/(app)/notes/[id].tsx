import { useDeleteNote, useDeleteNoteCover, useGetNote, useUpdateNote } from "@app/api-client"
import { useQueryClient } from "@tanstack/react-query"
import { Image } from "expo-image"
import { router, Stack, useLocalSearchParams } from "expo-router"
import { useTranslation } from "react-i18next"
import { Alert, ScrollView, Text, View } from "react-native"
import { NoteForm } from "@/components/NoteForm"
import { Button, ErrorState, FormError, LoadingState } from "@/components/ui"
import { useUploadNoteCover } from "@/hooks/use-note-cover"
import { invalidateNotes } from "@/query/notes"
import { errorMessage } from "@/utils/errors"

export default function NoteScreen() {
  const { t } = useTranslation()
  const { id } = useLocalSearchParams<{ id: string }>()
  const queryClient = useQueryClient()
  const note = useGetNote(id)
  const update = useUpdateNote()
  const remove = useDeleteNote()
  const removeCover = useDeleteNoteCover()
  const uploadCover = useUploadNoteCover(id)

  if (note.isPending) return <LoadingState />
  if (note.isError) {
    return (
      <ErrorState
        message={errorMessage(note.error, t)}
        retryLabel={t("common.retry")}
        onRetry={() => note.refetch()}
      />
    )
  }

  const confirmDelete = () =>
    Alert.alert(t("notes.deleteConfirm"), undefined, [
      { text: t("common.cancel"), style: "cancel" },
      {
        text: t("common.delete"),
        style: "destructive",
        onPress: () =>
          remove.mutate(
            { id },
            {
              onSuccess: () => {
                invalidateNotes(queryClient)
                router.back()
              },
            },
          ),
      },
    ])

  const coverError = uploadCover.error ?? removeCover.error

  return (
    <ScrollView contentContainerClassName="gap-6 p-4" keyboardShouldPersistTaps="handled">
      <Stack.Screen options={{ title: note.data.title }} />

      <View className="gap-3">
        <Text className="text-sm font-medium text-zinc-700">{t("notes.cover")}</Text>
        {note.data.cover ? (
          <Image
            source={{ uri: note.data.cover.url }}
            style={{ width: "100%", aspectRatio: 16 / 9, borderRadius: 12 }}
            contentFit="cover"
          />
        ) : null}
        <FormError message={coverError ? errorMessage(coverError, t) : null} />
        {uploadCover.isPending ? (
          <Text className="text-sm text-muted-foreground">{t("notes.uploading")}</Text>
        ) : null}
        <View className="flex-row gap-3">
          <Button
            className="flex-1"
            variant="secondary"
            title={note.data.cover ? t("notes.changeCover") : t("notes.addCover")}
            loading={uploadCover.isPending}
            onPress={() => uploadCover.mutate()}
          />
          {note.data.cover ? (
            <Button
              variant="ghost"
              title={t("notes.removeCover")}
              loading={removeCover.isPending}
              onPress={() =>
                removeCover.mutate({ id }, { onSuccess: () => invalidateNotes(queryClient, id) })
              }
            />
          ) : null}
        </View>
      </View>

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

      <Button
        title={t("common.delete")}
        variant="destructive"
        onPress={confirmDelete}
        loading={remove.isPending}
      />
    </ScrollView>
  )
}
