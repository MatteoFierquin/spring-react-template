import Constants from "expo-constants"
import { Platform } from "react-native"

const extra = Constants.expoConfig?.extra ?? {}
const envApiUrl = process.env.EXPO_PUBLIC_API_URL?.trim()
const extraApiUrl = typeof extra.apiUrl === "string" ? extra.apiUrl.trim() : ""

// `__DEV__` is injected by Metro. Tests run outside Metro, so fall back to NODE_ENV.
const isDev = typeof __DEV__ !== "undefined" ? __DEV__ : process.env.NODE_ENV !== "production"

/** In dev, the Android emulator reaches the host machine through 10.0.2.2. */
const devFallback = Platform.OS === "android" ? "http://10.0.2.2:8080" : "http://localhost:8080"

/**
 * API base URL, without /api/v1 (generated paths include it).
 * Resolution order: EXPO_PUBLIC_API_URL (eas.json / .env), then extra.apiUrl in app.json.
 * The localhost fallback is dev-only: shipping it would make every request fail on a real device.
 */
export const API_URL: string = envApiUrl || extraApiUrl || (isDev ? devFallback : "")
