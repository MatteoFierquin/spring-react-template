import { createFileRoute, Outlet, redirect } from "@tanstack/react-router"
import { useAuthStore } from "@/lib/api"

/** Signed-out pages (login, register...): a signed-in user goes straight to the app. */
export const Route = createFileRoute("/_guest")({
  beforeLoad: () => {
    if (useAuthStore.getState().status === "authenticated") throw redirect({ to: "/notes" })
  },
  component: Outlet,
})
