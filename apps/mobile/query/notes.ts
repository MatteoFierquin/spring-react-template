import { getGetNoteQueryKey, getGetNoteStatsQueryKey, getListNotesQueryKey } from "@app/api-client"
import type { QueryClient } from "@tanstack/react-query"

/** After a change to notes: every list page, the stats and (optionally) one note. */
export function invalidateNotes(queryClient: QueryClient, id?: string) {
  queryClient.invalidateQueries({ queryKey: getListNotesQueryKey().slice(0, 1) })
  queryClient.invalidateQueries({ queryKey: getGetNoteStatsQueryKey() })
  if (id) queryClient.invalidateQueries({ queryKey: getGetNoteQueryKey(id) })
}
