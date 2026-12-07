import { errorMessage as apiErrorMessage } from "@app/api-client"
import apiEn from "@app/api-client/locales/en.json"
import apiFr from "@app/api-client/locales/fr.json"
import i18n from "i18next"
import { initReactI18next } from "react-i18next"
import en from "@/locales/en.json"
import fr from "@/locales/fr.json"

export const LANGUAGES = ["fr", "en"] as const
const STORAGE_KEY = "admin-language"
const stored = localStorage.getItem(STORAGE_KEY)
const browser = navigator.language.slice(0, 2)

i18n.use(initReactI18next).init({
  resources: { en: { translation: { ...apiEn, ...en } }, fr: { translation: { ...apiFr, ...fr } } },
  lng: LANGUAGES.find((l) => l === stored) ?? LANGUAGES.find((l) => l === browser) ?? "fr",
  fallbackLng: "fr",
  interpolation: { escapeValue: false },
})
document.documentElement.lang = i18n.language
i18n.on("languageChanged", (lng) => {
  localStorage.setItem(STORAGE_KEY, lng)
  document.documentElement.lang = lng
})

/** Translated message for any error (usable outside React: providers). */
export const errorMessage = (error: unknown) =>
  apiErrorMessage(error, (key, options) => i18n.t(key, options) as string)

export default i18n
