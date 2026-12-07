const { getDefaultConfig } = require("expo/metro-config")
const { withNativeWind } = require("nativewind/metro")

// Expo detects the Bun workspace and watches packages/* (api-client, auth-client are consumed as source).
const config = getDefaultConfig(__dirname)

module.exports = withNativeWind(config, { input: "./global.css" })
