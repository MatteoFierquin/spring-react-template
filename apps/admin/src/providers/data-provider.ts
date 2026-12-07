import {
  type AdminListAuditParams,
  adminDeleteUser,
  adminGetUser,
  adminListAudit,
  adminListNotes,
  adminListUsers,
  adminUpdateUserRoles,
  type PageResponseNote,
  type PageResponseUser,
  problemCode,
  type Role,
} from "@app/api-client"
import type {
  BaseRecord,
  CrudFilter,
  CrudSort,
  DataProvider,
  DeleteOneParams,
  GetListParams,
  GetOneParams,
  HttpError,
  UpdateParams,
} from "@refinedev/core"
import { isAxiosError } from "axios"
import { errorMessage } from "@/lib/i18n"

/**
 * Refine data provider built on @app/api-client: each resource maps Refine's calls to the generated
 * functions, so the admin is typed by the same OpenAPI contract as web and mobile.
 *
 * To add a resource: add an entry to `resources` (only the operations the API offers), then declare
 * it in `App.tsx`. Filters arrive as `{ field: value }` (field = query parameter name).
 */
interface ListQuery {
  page: number
  size: number
  sort?: string
  filters: Record<string, string | undefined>
}

interface ResourceHandlers {
  list?: (q: ListQuery) => Promise<{ data: BaseRecord[]; total: number }>
  one?: (id: string) => Promise<BaseRecord>
  update?: (id: string, values: Record<string, unknown>) => Promise<BaseRecord>
  remove?: (id: string) => Promise<void>
}

const fromPage = (page: PageResponseUser | PageResponseNote) => ({
  data: page.items,
  total: page.page.totalElements,
})

export const resources: Record<string, ResourceHandlers> = {
  users: {
    list: async ({ page, size, sort, filters }) =>
      fromPage(
        await adminListUsers({
          page,
          size,
          sort,
          q: filters.q,
          role: filters.role as Role | undefined,
        }),
      ),
    one: (id) => adminGetUser(id),
    update: (id, values) => adminUpdateUserRoles(id, { roles: values.roles as Role[] }),
    remove: (id) => adminDeleteUser(id),
  },
  notes: {
    list: async ({ page, size, sort, filters }) =>
      fromPage(await adminListNotes({ page, size, sort, q: filters.q })),
  },
  audit: {
    // JaVers pages by skip/limit and returns no total: report "one more" while pages are full.
    list: async ({ page, size, filters }) => {
      const params: AdminListAuditParams = {
        skip: page * size,
        limit: size,
        entityType: filters.entityType as AdminListAuditParams["entityType"],
        entityId: filters.entityId,
      }
      const data = await adminListAudit(params)
      return { data, total: page * size + data.length + (data.length === size ? 1 : 0) }
    },
  },
}

/** "-createdAt" style, as the API's `sort` parameter expects. */
export function toSort(sorters?: CrudSort[]): string | undefined {
  const s = sorters?.[0]
  return s ? `${s.order === "desc" ? "-" : ""}${s.field}` : undefined
}

export function toFilters(filters?: CrudFilter[]): Record<string, string | undefined> {
  const out: Record<string, string | undefined> = {}
  for (const f of filters ?? []) {
    if ("field" in f && f.value !== undefined && f.value !== null && f.value !== "")
      out[f.field] = String(f.value)
  }
  return out
}

/** Refine expects HttpError: keep the API code and field errors, translate the message. */
export function toHttpError(error: unknown): HttpError {
  const statusCode = isAxiosError(error) ? (error.response?.status ?? 0) : 0
  return { message: errorMessage(error), statusCode, code: problemCode(error), cause: error }
}

function handlers(resource: string): ResourceHandlers {
  const h = resources[resource]
  if (!h) throw new Error(`Unknown admin resource: ${resource}`)
  return h
}

function required<T>(fn: T | undefined, resource: string, op: string): T {
  if (!fn) throw new Error(`Resource "${resource}" does not support ${op}`)
  return fn
}

async function call<T>(fn: () => Promise<T>): Promise<T> {
  try {
    return await fn()
  } catch (error) {
    throw toHttpError(error)
  }
}

export const dataProvider: DataProvider = {
  getApiUrl: () => "/api/v1/admin",
  getList: <TData extends BaseRecord>({ resource, pagination, sorters, filters }: GetListParams) =>
    call(async () => {
      const list = required(handlers(resource).list, resource, "getList")
      const size = pagination?.pageSize ?? 20
      const page = Math.max((pagination?.currentPage ?? 1) - 1, 0)
      const res = await list({ page, size, sort: toSort(sorters), filters: toFilters(filters) })
      return { data: res.data as TData[], total: res.total }
    }),
  getOne: <TData extends BaseRecord>({ resource, id }: GetOneParams) =>
    call(async () => {
      const one = required(handlers(resource).one, resource, "getOne")
      return { data: (await one(String(id))) as TData }
    }),
  update: <TData extends BaseRecord, TVariables>({
    resource,
    id,
    variables,
  }: UpdateParams<TVariables>) =>
    call(async () => {
      const update = required(handlers(resource).update, resource, "update")
      return { data: (await update(String(id), variables as Record<string, unknown>)) as TData }
    }),
  deleteOne: <TData extends BaseRecord, TVariables>({
    resource,
    id,
  }: DeleteOneParams<TVariables>) =>
    call(async () => {
      await required(handlers(resource).remove, resource, "deleteOne")(String(id))
      return { data: { id } as TData }
    }),
  create: ({ resource }) =>
    Promise.reject(new Error(`Resource "${resource}" does not support create`)),
}
