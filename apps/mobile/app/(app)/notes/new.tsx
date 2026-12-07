import { useCreateNote } from "@app/api-client"
import { useQueryClient } from "@tanstack/react-query"
import { router } from "expo-router"
import { ScrollView } from "react-native"
import { NoteForm } from "@/components/NoteForm"
import { invalidateNotes } from "@/query/notes"

export default function NewNoteScreen() {
  const queryClient = useQueryClient()
  const create = useCreateNote()

  return (
    <ScrollView contentContainerClassName="p-4" keyboardShouldPersistTaps="handled">
      <NoteForm
        submitting={create.isPending}
        onSubmit={(data, onError) =>
          create.mutate(
            { data },
            {
              onSuccess: (note) => {
                invalidateNotes(queryClient)
                router.replace({ pathname: "/notes/[id]", params: { id: note.id } })
              },
              onError,
            },
          )
        }
      />
    </ScrollView>
  )
}
