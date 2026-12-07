import { createFileRoute, redirect } from "@tanstack/react-router"
import { useAuthStore } from "@/lib/api"

export const Route = createFileRoute("/")({
  beforeLoad: () => {
    throw redirect({ to: useAuthStore.getState().status === "authenticated" ? "/notes" : "/login" })
  },
})
