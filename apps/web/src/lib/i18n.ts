import apiEn from "@app/api-client/locales/en.json"
import apiFr from "@app/api-client/locales/fr.json"
import i18n from "i18next"
import { initReactI18next } from "react-i18next"
import en from "@/locales/en.json"
import fr from "@/locales/fr.json"

export const LANGUAGES = ["fr", "en"] as const
export type Language = (typeof LANGUAGES)[number]
const STORAGE_KEY = "app-language"

function initialLanguage(): Language {
  const stored = localStorage.getItem(STORAGE_KEY)
  if (stored && LANGUAGES.includes(stored as Language)) return stored as Language
  const browser = navigator.language.slice(0, 2)
  return LANGUAGES.includes(browser as Language) ? (browser as Language) : "fr"
}

i18n.use(initReactI18next).init({
  // API error/validation codes (shared with mobile and admin) + the app's own strings.
  resources: { en: { translation: { ...apiEn, ...en } }, fr: { translation: { ...apiFr, ...fr } } },
  lng: initialLanguage(),
  fallbackLng: "fr",
  interpolation: { escapeValue: false },
})

document.documentElement.lang = i18n.language
i18n.on("languageChanged", (lng) => {
  localStorage.setItem(STORAGE_KEY, lng)
  document.documentElement.lang = lng
})

export default i18n
