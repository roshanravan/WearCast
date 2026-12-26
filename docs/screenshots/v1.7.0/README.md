# WearCast v1.7.0 Targeted Emulator Captures

Genuine untouched Android screenshots captured on an isolated Android 15 (API 35, `x86_64`) emulator (`WearCastAcceptance35`) running the v1.7.0 (Build 21) GitHub debug APK (`com.wearcast.app`) seeded with clearly labeled offline synthetic demonstration fixtures via `VisualFixtureProbe`. No live weather or AI API requests were made.

All earlier v1.5.0–v1.6.7 galleries remain preserved intact in their respective versioned directories.

| File | Screen / Materially Changed Feature | Bytes | SHA-256 |
|---|---|---:|---|
| `v170-home-advisory.png` | Home · Lifestyle layering (*Mostly driving*) + compact Environmental Advisory & synthetic fixture notice | 313,845 | `d70091d46159a7fcf5e29f9c569783b33f49d4f6513eb7496f7d2ed2c6a3ceb7` |
| `v170-weather-visual.png` | Weather Details · Visual mode Temperature dual-line chart with Y-axis labels, gridlines & current-value indicator | 232,324 | `165645e207239d0575c9180833ca9a09bd2637e3439ecb48a26f0effdf29c847` |
| `v170-wind-compass.png` | Weather Details · True-north FROM Wind Compass, sustained/gust scale bars & hourly dual chart | 236,037 | `a5383a4246198201801582c092ca2a92372ac738b60247d23ca837212fecda6c` |
| `v170-rain-snow.png` | Weather Details · Rain & snow precipitation probability bars with Y-axis 0/50/100% scale & daily totals | 258,175 | `91b530762d36c7027504dff7723e361000e5f8eee9253a0d8f559336502eb651` |
| `v170-atmosphere.png` | Weather Details · Humidity & Cloud Cover rings, Visibility, Sea-level pressure & High/Mid/Low cloud layers | 286,284 | `2234a418ccadda246a403e364aed2f4959d19f4f08ced5abbf8b3607e2db0684` |
| `v170-air-quality.png` | Weather Details · Separate US AQI & European AQI scales with active-band highlight & verified PM2.5 dominant subindex | 298,234 | `ca52e15838579a1d39a89863007f2485c0fa537dc0a6b54c565356916fb0168a` |
| `v170-advisory-gear.png` | Weather Details · Environmental Advisory severity card & local-only household audience selector | 287,535 | `c9d8b54fbf144fc52706403529aa4d9c1c1ef483b05bc61e79aa71248e67f1a8` |
| `v170-sun-uv.png` | Weather Details · Dynamic Astronomy Engine Solar Arc with sky dome, elevation badge & 24h daylight/twilight bar | 236,865 | `e5fd9b6dc2a6d540c1f127e02b8d61f233c17c1929c0a038f4a1b78d57fb3216` |
| `v170-moon.png` | Weather Details · Geometric Canvas Moon phase disc with lunar maria shading, moonrise/set & 8-phase strip | 276,312 | `fc53cc905a8679b9915cf4e4d3f896d682a9cf4be7c56b15555d59002ae07707` |
| `v170-window-source-last.png` | Weather Details · Better Outdoor Window symbol-annotated heatmap, Official warnings & **Source+ pinned last (collapsed)** | 260,401 | `f42d9167a541b99af4cbdc24282d6421dc975e9915f6a3e85ca8baf96cf9c599` |
| `v170-lifestyle-settings.png` | Settings → Personal comfort · All 10 Daily Lifestyle & Exposure presets with custom vector icons | 281,158 | `7d8fa36d50c5d4f3b446592d893b422b499fea2dbaa7f6a97ce7c285b9672504` |

Capture script: [`tools/v170_capture.py`](../../../tools/v170_capture.py). WebP thumbnails under `readme-previews/` are generated directly from these PNGs.

## Website evidence

Two targeted captures on the isolated read-only Android 15 emulator running the established GitHub debug v1.7.0 build 21. Fresh synthetic forecasts were seeded by the existing VisualFixtureProbe. The capture check confirmed the conditional N95 label and the ozone gas limitation respectively.

- [PM2.5 conditional guidance](website-evidence/v170-pm25-n95-gear.png) · SHA-256 `81f54ad67b2518f23a75347ae3e5d191b0fc1124004d64eacceed9e6a1bfe626`.
- [Ozone gas limitation](website-evidence/v170-ozone-no-respirator.png) · SHA-256 `1952591c24df174f96de82e1843bad1b8db459507f1b407bb2db03b2e0f7298d`.
