import { expect, test } from "bun:test"
import { CreateNoteBody, LoginBody } from "../generated/zod/index.zod"
import { installApiValidationCodes } from "../zod-codes"

test("zod issues carry the API's validation codes", () => {
  installApiValidationCodes()
  const login = LoginBody.safeParse({ email: "nope", password: "" })
  const loginCodes = Object.fromEntries(login.error!.issues.map((i) => [i.path[0], i.message]))
  expect(loginCodes).toEqual({ email: "email", password: "not_blank" })

  const note = CreateNoteBody.safeParse({ title: "", content: "x" })
  expect(note.error!.issues.map((i) => i.message)).toEqual(["not_blank"])
  expect(LoginBody.safeParse({ email: "", password: "x" }).error!.issues[0].message).toBe(
    "not_blank",
  )
  expect(CreateNoteBody.safeParse({ title: "x".repeat(201) }).error!.issues[0].message).toBe("size")
})
