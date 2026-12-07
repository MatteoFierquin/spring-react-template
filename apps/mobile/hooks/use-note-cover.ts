import { uploadMedia } from "@app/api-client"
import { useMutation, useQueryClient } from "@tanstack/react-query"
import * as ImagePicker from "expo-image-picker"
import { invalidateNotes } from "@/query/notes"

/** Pick a photo, upload it straight to S3 (presigned), attach it as the note's cover. */
export function useUploadNoteCover(noteId: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: async () => {
      const result = await ImagePicker.launchImageLibraryAsync({
        mediaTypes: ["images"],
        quality: 0.8,
        allowsEditing: true,
      })
      if (result.canceled || !result.assets[0]) return null
      const asset = result.assets[0]
      const blob = await (await fetch(asset.uri)).blob()
      return uploadMedia({ ownerType: "note", ownerId: noteId, collection: "cover" }, blob, {
        contentType: asset.mimeType ?? "image/jpeg",
        fileName: asset.fileName ?? undefined,
      })
    },
    onSuccess: (media) => {
      if (media) invalidateNotes(queryClient, noteId)
    },
  })
}
