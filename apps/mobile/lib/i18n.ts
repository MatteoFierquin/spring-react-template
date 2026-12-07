import apiEn from "@app/api-client/locales/en.json"
import apiFr from "@app/api-client/locales/fr.json"
import * as Localization from "expo-localization"
import * as SecureStore from "expo-secure-store"
import i18n from "i18next"
import { initReactI18next } from "react-i18next/initReactI18next"
import en from "@/locales/en.json"
import fr from "@/locales/fr.json"

export const LANG_KEY = "app-language"
export const LANGUAGES = ["fr", "en"] as const
export type Language = (typeof LANGUAGES)[number]
export const DEFAULT_LANGUAGE: Language = "fr"

function deviceLanguage(): Language {
  const code = Localization.getLocales()[0]?.languageCode
  return LANGUAGES.includes(code as Language) ? (code as Language) : DEFAULT_LANGUAGE
}

i18n.use(initReactI18next).init({
  // API error/validation codes (shared with web and admin) + the app's own strings.
  resources: { en: { translation: { ...apiEn, ...en } }, fr: { translation: { ...apiFr, ...fr } } },
  lng: DEFAULT_LANGUAGE,
  fallbackLng: DEFAULT_LANGUAGE,
  interpolation: { escapeValue: false },
})

SecureStore.getItemAsync(LANG_KEY)
  .then((stored) => {
    const lng = (stored as Language | null) ?? deviceLanguage()
    if (lng !== i18n.language) i18n.changeLanguage(lng)
  })
  .catch(() => {})

i18n.on("languageChanged", (lng) => {
  SecureStore.setItemAsync(LANG_KEY, lng).catch(() => {})
})

export default i18n
