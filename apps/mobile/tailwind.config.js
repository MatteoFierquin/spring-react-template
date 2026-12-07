/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ["./app/**/*.{ts,tsx}", "./components/**/*.{ts,tsx}"],
  presets: [require("nativewind/preset")],
  theme: {
    extend: {
      colors: {
        primary: { DEFAULT: "#18181b", foreground: "#fafafa" },
        muted: { DEFAULT: "#f4f4f5", foreground: "#71717a" },
        border: "#e4e4e7",
        destructive: "#dc2626",
      },
    },
  },
  plugins: [],
}
