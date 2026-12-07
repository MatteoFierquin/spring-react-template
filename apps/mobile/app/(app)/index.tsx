import { type Note, useListNotes } from "@app/api-client"
import { Ionicons } from "@expo/vector-icons"
import { Image } from "expo-image"
import { Link, Stack } from "expo-router"
import { useState } from "react"
import { useTranslation } from "react-i18next"
import { FlatList, Pressable, RefreshControl, Text, View } from "react-native"
import { EmptyState, ErrorState, LoadingState, TextInput } from "@/components/ui"
import { errorMessage } from "@/utils/errors"

function NoteRow({ note }: { note: Note }) {
  return (
    <Link href={{ pathname: "/notes/[id]", params: { id: note.id } }} asChild>
      <Pressable className="flex-row items-center gap-3 border-b border-border bg-white px-4 py-3 active:bg-muted">
        {note.cover ? (
          <Image
            source={{ uri: note.cover.url }}
            style={{ width: 48, height: 48, borderRadius: 8 }}
            contentFit="cover"
          />
        ) : (
          <View className="h-12 w-12 items-center justify-center rounded-lg bg-muted">
            <Ionicons name="document-text-outline" size={22} color="#71717a" />
          </View>
        )}
        <View className="flex-1">
          <Text className="text-base font-semibold text-zinc-900" numberOfLines={1}>
            {note.title}
          </Text>
          <Text className="text-sm text-muted-foreground" numberOfLines={1}>
            {note.content}
          </Text>
        </View>
      </Pressable>
    </Link>
  )
}

export default function NotesScreen() {
  const { t } = useTranslation()
  const [q, setQ] = useState("")
  const notes = useListNotes({ q: q || undefined, size: 50, sort: "-updatedAt" })

  return (
    <View className="flex-1 bg-zinc-50">
      <Stack.Screen
        options={{
          headerRight: () => (
            <View className="flex-row gap-4">
              <Link href="/notes/new" accessibilityLabel={t("notes.new")}>
                <Ionicons name="add" size={26} color="#18181b" />
              </Link>
              <Link href="/settings" accessibilityLabel={t("settings.title")}>
                <Ionicons name="settings-outline" size={22} color="#18181b" />
              </Link>
            </View>
          ),
        }}
      />
      <View className="p-3">
        <TextInput
          placeholder={t("notes.search")}
          value={q}
          onChangeText={setQ}
          autoCapitalize="none"
        />
      </View>
      {notes.isPending ? (
        <LoadingState />
      ) : notes.isError ? (
        <ErrorState
          message={errorMessage(notes.error, t)}
          retryLabel={t("common.retry")}
          onRetry={() => notes.refetch()}
        />
      ) : (
        <FlatList
          data={notes.data.items}
          keyExtractor={(n) => n.id}
          renderItem={({ item }) => <NoteRow note={item} />}
          ListEmptyComponent={<EmptyState title={t("notes.empty")} />}
          refreshControl={
            <RefreshControl
              refreshing={notes.isRefetching}
              onRefresh={() => void notes.refetch()}
            />
          }
        />
      )}
    </View>
  )
}
