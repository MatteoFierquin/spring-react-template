import { z } from "zod"

/**
 * Makes zod report the same stable codes as the API's validation errors (`not_blank`, `email`,
 * `size`...), so a form translates client-side and server-side errors the same way
 * (`validation.<code>`). Call once at startup.
 */
export function installApiValidationCodes(): void {
  z.config({
    customError: (issue) => {
      switch (issue.code) {
        case "invalid_type":
          return issue.input === undefined || issue.input === null ? "not_null" : "type_mismatch"
        case "too_small":
          if (issue.origin === "string") return Number(issue.minimum) <= 1 ? "not_blank" : "size"
          if (issue.origin === "array" || issue.origin === "set") return "not_empty"
          return "min"
        case "too_big":
          return issue.origin === "string" || issue.origin === "array" ? "size" : "max"
        case "invalid_format":
          if (issue.input === "") return "not_blank"
          return issue.format === "email" ? "email" : "pattern"
        default:
          return "invalid"
      }
    },
  })
}
