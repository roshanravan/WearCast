/**
 * WearCast Site & Feature Manifest — Compact structured catalog of public website sections,
 * demos, intelligence modules, widgets/KWGT, privacy/BYOK docs, and official downloads.
 *
 * Shared by:
 * 1. Tier 1 Online Cloudflare Workers AI (`toolCatalog` payload on POST /api/assistant/chat)
 * 2. Tier 2 Intent-First Offline Router (`concierge-rag.mjs`)
 *
 * Every route strictly uses a validated same-page `#section` anchor matching the Worker's allowlist.
 */

export const WEARCAST_SITE_MANIFEST = Object.freeze([
  {
    id: "verified-demos",
    title: "Try Verified Demos",
    shortName: "Try Verified Demos",
    route: "#demos",
    purpose: "Inspect fixed engine-verified lifestyle layering and US/European AQI examples directly in the browser.",
    requiredInputs: [],
    exampleGoals: ["what should i wear", "preview clothing advice", "see verified aqi examples", "try demos"]
  },
  {
    id: "interactive-playground",
    title: "Interactive Playground",
    shortName: "Interactive Playground",
    route: "#playground",
    purpose: "Experiment with simplified temperature, rain, wind, comfort, wardrobe, notification, and theme previews without installing.",
    requiredInputs: [],
    exampleGoals: ["test outfit preview", "try clothing playground", "preview dark or amoled theme"]
  },
  {
    id: "explore-intelligence",
    title: "Explore Intelligence",
    shortName: "Explore Intelligence",
    route: "#intelligence",
    purpose: "Overview of all 10 WearCast intelligence modules across clothing, lifestyle, weather, air quality, activities, wardrobe, travel, and widgets.",
    requiredInputs: [],
    exampleGoals: ["what is wearcast", "how does wearcast work", "explore features"]
  },
  {
    id: "personal-clothing",
    title: "Clothing & Layering Intelligence",
    shortName: "Clothing Intelligence",
    route: "#clothing",
    purpose: "Local rule-based What to Wear Now and Plan Your Day layer-by-layer outfit and carry recommendations across 797 clothing types and 101 families.",
    requiredInputs: [],
    exampleGoals: ["how does clothing advice work", "layers", "jacket", "umbrella", "outfit recommendations"]
  },
  {
    id: "style-intelligence",
    title: "Personal Clothing & Style",
    shortName: "Style & Today's Vibe",
    route: "#style-intelligence",
    purpose: "Today's Vibe (31 fashion aesthetics, 16 moods, 7 palettes), Strict vs Flexible matching, thermal sensitivity, and body coverage.",
    requiredInputs: [],
    exampleGoals: ["personal style", "today's vibe", "strict matching", "body coverage", "feel cold or warm"]
  },
  {
    id: "lifestyle-exposure",
    title: "Daily Lifestyle & Exposure",
    shortName: "Lifestyle & Exposure",
    route: "#lifestyle-environmental",
    purpose: "10 per-profile presets (Balanced, Mostly driving, Office worker, Walking commuter, etc.) and midnight-expiring Today's Lifestyle override organizing Wear now, Remove indoors, Carry, and Add outside.",
    requiredInputs: [],
    exampleGoals: ["commuting", "driving preset", "indoor outdoor layers", "lifestyle presets"]
  },
  {
    id: "environmental-aqi",
    title: "Environmental Intelligence & AQI",
    shortName: "Environmental & AQI",
    route: "#environment",
    purpose: "Separate US EPA (May 2024 PM2.5 breakpoints) and European CAMS AQI scales, same-scheme dominant pollutant resolution, regional pollen, UV, and local-only audiences.",
    requiredInputs: [],
    exampleGoals: ["air quality", "aqi", "wildfire smoke", "pm2.5", "ozone", "pollen", "uv index"]
  },
  {
    id: "protective-equipment",
    title: "Protective Gear & Respirators",
    shortName: "Protective Equipment",
    route: "#protective-equipment",
    purpose: "Conditional adult NIOSH-approved N95 guidance for verified elevated particulates (PM2.5/PM10) with strict exclusions for ozone/gases, infants under 2, minors, and overriding official alerts.",
    requiredInputs: [],
    exampleGoals: ["do i need a mask for wildfire smoke", "n95 respirator", "ozone mask", "protective gear"]
  },
  {
    id: "weather-intelligence",
    title: "Weather Sources & Models",
    shortName: "Weather Sources",
    route: "#weather",
    purpose: "Open-Meteo Best Match, direct NOAA/NWS (eligible US areas), ECMWF IFS, GFS/HRRR, ICON, GEM, JMA, ARPEGE, UK Met Office, and 12-hour forecast comparison.",
    requiredInputs: [],
    exampleGoals: ["weather providers", "noaa nws", "open-meteo", "compare forecast models"]
  },
  {
    id: "weather-details",
    title: "Graphical Weather Details",
    shortName: "Weather Details",
    route: "#weather-details",
    purpose: "Compact, Visual, and Professional views with temperature charts, true-north wind compass, rain/snow bars, pressure, clouds, and Source+ always pinned last.",
    requiredInputs: [],
    exampleGoals: ["wind compass", "weather charts", "compact visual professional", "source+"]
  },
  {
    id: "sun-moon",
    title: "Sun & Moon Astronomy",
    shortName: "Sun & Moon",
    route: "#sun-moon",
    purpose: "Offline Astronomy Engine solar elevation, dynamic solar arc, 24-hour twilight bar, daylight duration, and geometric lunar phases.",
    requiredInputs: [],
    exampleGoals: ["sunrise sunset", "moon phase", "daylight timeline", "twilight"]
  },
  {
    id: "outdoor-activities",
    title: "Outdoor Activities & Heatmap",
    shortName: "Outdoor Activities",
    route: "#activities",
    purpose: "Activity profiles (Walking, Running, Cycling, Hiking, Motorcycling) with specialized gear and 6-hazard Better Outdoor Window heatmap.",
    requiredInputs: [],
    exampleGoals: ["cycling", "hiking", "motorcycling", "best time for a walk", "outdoor window"]
  },
  {
    id: "wardrobe-smartscan",
    title: "My Wardrobe & SmartScan",
    shortName: "My Wardrobe",
    route: "#wardrobe",
    purpose: "Local household wardrobe profiles, owned garment matching, offline OCR/barcode/QR SmartScan, favorites, and saved outfits.",
    requiredInputs: [],
    exampleGoals: ["wardrobe matching", "closet inventory", "offline ocr", "smartscan"]
  },
  {
    id: "byok-ai",
    title: "Optional BYOK AI Setup",
    shortName: "Optional BYOK AI",
    route: "#ai",
    purpose: "Core app requires zero AI or API key; optional SmartScan 2.0 BYOK supports Google Gemini, OpenRouter, Groq, Mistral, Anthropic Claude, xAI Grok, OpenAI, Together AI, and Local HTTPS with direct v1.7.1 API key console links.",
    requiredInputs: [],
    exampleGoals: ["use my own openai or gemini key", "byok api key", "optional ai providers", "local llm"]
  },
  {
    id: "travel-packing",
    title: "Travel & Packing",
    shortName: "Travel & Packing",
    route: "#travel",
    purpose: "Multi-city dated trip packing lists, shared household travelers, laundry toggles, and wardrobe gap review.",
    requiredInputs: [],
    exampleGoals: ["packing checklist", "travel packing", "multi-city trip", "suitcase"]
  },
  {
    id: "widgets-kwgt",
    title: "Native Android Widgets",
    shortName: "Native Widgets",
    route: "#widgets",
    purpose: "19 native Android launcher widget layouts (including Environmental Advisory) with customizable city, advice mode, colors, and transparency.",
    requiredInputs: [],
    exampleGoals: ["add to home screen", "android widgets", "launcher widget", "19 layouts"]
  },
  {
    id: "kwgt-studio",
    title: "KWGT Studio & Formula Builder",
    shortName: "KWGT Studio",
    route: "#kwgt",
    purpose: "404 city-slot broadcast variables (wearcast1-wearcast3), 33 templates, receiver test, and interactive browser KWGT formula builder.",
    requiredInputs: [],
    exampleGoals: ["kwgt formulas", "kustom widget", "wearcast1", "home screen customization"]
  },
  {
    id: "privacy-backup",
    title: "Privacy, Local-First & Backup",
    shortName: "Privacy & Backup",
    route: "#privacy",
    purpose: "Free, Apache 2.0 open source, zero ads, zero telemetry/tracking, no account required, local preferences/wardrobe, and optional AES-256-GCM encrypted backup.",
    requiredInputs: [],
    exampleGoals: ["does this track my location", "need an account", "privacy policy", "encrypted backup", "offline"]
  },
  {
    id: "play-testing",
    title: "Google Play Closed Testing (3 Steps)",
    shortName: "Join Google Play Test",
    route: "#play-testing",
    purpose: "Join WearCast v1.7.1 (Build 22) in Google Play Closed Testing for automatic Play Store updates: (1) join groups.google.com/g/wearcast-closed-testers, (2) opt in at play.google.com/apps/testing/com.wearcast.app, (3) install from Google Play and keep installed 14 days.",
    requiredInputs: [],
    exampleGoals: ["google play", "play store", "join closed test", "become a tester", "automatic play updates"]
  },
  {
    id: "download-apk",
    title: "Download APK & Verify SHA-256",
    shortName: "Download APK",
    route: "#install",
    purpose: "Choose Google Play Closed Testing (recommended for testers, automatic Play Store updates) or the Direct GitHub APK (WearCast-v1.7.1.apk, Build 22 for Android 10+) with SHA-256 verification and Obtainium.",
    requiredInputs: [],
    exampleGoals: ["download apk", "install wearcast", "verify sha-256", "obtainium", "latest release"]
  },
  {
    id: "documentation",
    title: "Documentation & FAQ",
    shortName: "Documentation",
    route: "#docs",
    purpose: "Searchable user guides, practical examples, scientific traceability matrix, FAQ, and troubleshooting documentation.",
    requiredInputs: [],
    exampleGoals: ["user guides", "tutorials", "faq", "troubleshooting", "documentation"]
  }
]);

export const WEARCAST_MANIFEST_BY_ID = new Map(
  WEARCAST_SITE_MANIFEST.map(item => [item.id, item])
);

export const WEARCAST_MANIFEST_BY_ROUTE = new Map(
  WEARCAST_SITE_MANIFEST.map(item => [item.route, item])
);

export function actionFromManifest(id, labelOverride = null, reasonOverride = null) {
  const item = WEARCAST_MANIFEST_BY_ID.get(id);
  if (!item) return null;
  return {
    id: item.id,
    label: labelOverride || `${item.shortName} →`,
    target: item.route,
    route: item.route,
    reason: reasonOverride || item.purpose
  };
}
