module.exports = (api) => {
  api.cache(true)
  return {
    presets: [["babel-preset-expo", { jsxImportSource: "nativewind" }], "nativewind/babel"],
    plugins: [
      // other plugins (if any) go here, BEFORE reanimated
      "react-native-reanimated/plugin", // MUST be listed last
    ],
  }
}
