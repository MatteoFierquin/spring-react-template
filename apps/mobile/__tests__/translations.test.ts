import { expect, test } from "bun:test"
import en from "@/locales/en.json"
import fr from "@/locales/fr.json"

type Tree = { [key: string]: string | Tree }
const keys = (tree: Tree, prefix = ""): string[] =>
  Object.entries(tree).flatMap(([k, v]) =>
    typeof v === "string" ? [`${prefix}${k}`] : keys(v, `${prefix}${k}.`),
  )

test("fr and en have the same keys", () => {
  expect(keys(en).sort()).toEqual(keys(fr).sort())
})
