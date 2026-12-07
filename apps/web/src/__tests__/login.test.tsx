import { QueryClient, QueryClientProvider } from "@tanstack/react-query"
import { createMemoryHistory, createRouter, RouterProvider } from "@tanstack/react-router"
import { fireEvent, render, screen } from "@testing-library/react"
import { beforeAll, expect, test } from "vitest"
import "@/lib/i18n"
import { installApiValidationCodes } from "@app/api-client/zod"
import { useAuthStore } from "@/lib/api"
import i18n from "@/lib/i18n"
import { routeTree } from "@/routeTree.gen"

beforeAll(async () => {
  installApiValidationCodes()
  await i18n.changeLanguage("fr")
})

function renderAt(path: string) {
  const queryClient = new QueryClient()
  const router = createRouter({
    routeTree,
    context: { queryClient },
    history: createMemoryHistory({ initialEntries: [path] }),
  })
  render(
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  )
  return router
}

test("protected pages redirect to login, which validates with the API's codes", async () => {
  useAuthStore.setState({ status: "anonymous" })
  const router = renderAt("/notes")

  await screen.findByRole("button", { name: "Se connecter" })
  expect(router.state.location.pathname).toBe("/login")
  expect(router.state.location.search).toEqual({ redirect: "/notes" })

  fireEvent.click(screen.getByRole("button", { name: "Se connecter" }))
  expect(await screen.findAllByText("Ce champ est obligatoire.")).toHaveLength(2)
})
