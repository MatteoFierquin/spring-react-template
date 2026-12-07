import { describe, expect, test } from "vitest"
import "@/lib/i18n"
import i18n from "@/lib/i18n"
import { dataProvider } from "@/providers/data-provider"
import { fakeApi } from "./fake-api"

const page = (items: unknown[], totalElements: number) => ({
  items,
  page: { number: 0, size: 20, totalElements, totalPages: 1 },
})

describe("dataProvider", () => {
  test("getList maps Refine pagination, sorters and filters to the API's query", async () => {
    const calls = fakeApi(() => [200, page([{ id: "u1" }], 41)])
    const res = await dataProvider.getList({
      resource: "users",
      pagination: { currentPage: 3, pageSize: 20 },
      sorters: [{ field: "createdAt", order: "desc" }],
      filters: [
        { field: "q", operator: "contains", value: "ada" },
        { field: "role", operator: "eq", value: "ADMIN" },
        { field: "ignored", operator: "eq", value: "" },
      ],
    })
    expect(res).toEqual({ data: [{ id: "u1" }], total: 41 })
    expect(calls).toEqual([
      "GET /api/v1/admin/users?page=2&size=20&sort=-createdAt&q=ada&role=ADMIN",
    ])
  })

  test("audit pages by skip/limit and guesses whether there is more", async () => {
    const full = Array.from({ length: 50 }, (_, i) => ({ id: String(i) }))
    const calls = fakeApi(() => [200, full])
    const res = await dataProvider.getList({
      resource: "audit",
      pagination: { currentPage: 2, pageSize: 50 },
    })
    expect(res.total).toBe(101)
    expect(calls).toEqual(["GET /api/v1/admin/audit?skip=50&limit=50"])
  })

  test("update and errors: API code kept, message translated", async () => {
    await i18n.changeLanguage("fr")
    fakeApi(() => [409, { status: 409, code: "user.last_admin" }])
    await expect(
      dataProvider.update({ resource: "users", id: "u1", variables: { roles: ["USER"] } }),
    ).rejects.toMatchObject({
      statusCode: 409,
      code: "user.last_admin",
      message: "Impossible : c'est le dernier administrateur.",
    })
  })
})
