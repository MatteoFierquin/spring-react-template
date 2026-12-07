// Global mocks for native modules. Loaded via bunfig.toml `preload`.
import { mock } from "bun:test"

const memory = new Map<string, string>()
mock.module("expo-secure-store", () => ({
  getItemAsync: async (k: string) => memory.get(k) ?? null,
  setItemAsync: async (k: string, v: string) => void memory.set(k, v),
  deleteItemAsync: async (k: string) => void memory.delete(k),
}))
