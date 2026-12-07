import "./styles.css"
import "./lib/i18n"
import { StrictMode } from "react"
import { createRoot } from "react-dom/client"
import { App } from "./App"
import { bootstrap, keepFresh } from "./lib/api"

// Restore the session (refresh cookie) before the first render.
bootstrap().finally(() => {
  keepFresh()
  createRoot(document.getElementById("root")!).render(
    <StrictMode>
      <App />
    </StrictMode>,
  )
})
