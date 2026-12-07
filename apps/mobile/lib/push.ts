import { registerPushToken, unregisterPushToken } from "@app/api-client"
import Constants from "expo-constants"
import * as Device from "expo-device"
import * as Notifications from "expo-notifications"
import { Platform } from "react-native"

let currentToken: string | null = null

/**
 * Asks permission, gets the Expo push token and sends it to the API. Silent no-op on simulators,
 * without an EAS projectId, or when the user declines.
 */
export async function registerForPush(): Promise<void> {
  try {
    if (!Device.isDevice) return
    const projectId = Constants.expoConfig?.extra?.eas?.projectId
    if (!projectId) return
    if (Platform.OS === "android") {
      await Notifications.setNotificationChannelAsync("default", {
        name: "default",
        importance: Notifications.AndroidImportance.DEFAULT,
      })
    }
    const { status } = await Notifications.requestPermissionsAsync()
    if (status !== "granted") return
    const { data } = await Notifications.getExpoPushTokenAsync({ projectId })
    currentToken = data
    await registerPushToken({ token: data, platform: Platform.OS === "ios" ? "IOS" : "ANDROID" })
  } catch (e) {
    console.warn("Push registration failed", e)
  }
}

/** Call before logout, while the access token is still valid. */
export async function unregisterFromPush(): Promise<void> {
  if (!currentToken) return
  try {
    await unregisterPushToken({ token: currentToken }, { _skipAuthRefresh: true } as never)
  } catch {
    // best effort
  }
  currentToken = null
}
