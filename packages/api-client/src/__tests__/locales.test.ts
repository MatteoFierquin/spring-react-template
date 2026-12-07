import { describe, expect, test } from "bun:test"
import { readdirSync, readFileSync, statSync } from "node:fs"
import { join } from "node:path"
import en from "../locales/en.json"
import fr from "../locales/fr.json"

type Tree = { [key: string]: string | Tree }

function keys(tree: Tree, prefix = ""): string[] {
  return Object.entries(tree).flatMap(([k, v]) =>
    typeof v === "string" ? [`${prefix}${k}`] : keys(v, `${prefix}${k}.`),
  )
}

function javaFiles(dir: string): string[] {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name)
    return statSync(path).isDirectory() ? javaFiles(path) : path.endsWith(".java") ? [path] : []
  })
}

describe("error translations", () => {
  test("fr and en have the same keys", () => {
    expect(keys(en as Tree).sort()).toEqual(keys(fr as Tree).sort())
  })

  test("every error code declared by the API is translated", () => {
    const sources = join(import.meta.dir, "../../../../apps/api/src/main/java")
    const codes = new Set<string>()
    for (const file of javaFiles(sources)) {
      // Error codes are declared as constants: static final String X = "domain.code";
      for (const m of readFileSync(file, "utf8").matchAll(
        /static final String \w+ = "([a-z]+\.[a-z_]+)"/g,
      )) {
        codes.add(m[1])
      }
    }
    expect(codes.size).toBeGreaterThan(20)
    const translated = new Set(keys(fr as Tree))
    const missing = [...codes].filter((c) => !translated.has(`errors.${c}`))
    expect(missing).toEqual([])
  })
})
