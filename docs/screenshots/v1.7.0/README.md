# WearCast v1.7.0 Targeted Emulator Captures

Genuine untouched Android screenshots captured on an isolated Android 15 (API 35, `x86_64`) emulator (`WearCastAcceptance35`) running the v1.7.0 (Build 21) GitHub debug APK (`com.wearcast.app`) seeded with offline synthetic demonstration data via `VisualFixtureProbe` (`v170Ui=true`). No live weather or AI API requests were made.

All earlier v1.5.0–v1.6.7 galleries remain preserved intact in their respective versioned directories.

| File | Screen / Materially Changed Feature | Bytes | SHA-256 |
|---|---|---:|---|
| `v170-home-advisory.png` | Home · Lifestyle layering (*Mostly driving*) + compact Environmental Advisory & Better Outdoor Window | 325,003 | `da859f933c92e49e78b45ba1f5926c59b262e25deafb570ccf0968391d2617cb` |
| `v170-weather-visual.png` | Weather Details · Compact/Visual/Professional modes, Hourly/Daily tabs, Temperature dual-line chart | 231,289 | `25fa1fb5e614c13d44a7d2ac82e6aaa6c76c6816038c257d01fa01e05c68e47e` |
| `v170-wind-compass.png` | Weather Details · True-north FROM Wind Compass, sustained/gust bars & hourly wind trace | 214,071 | `d840796985e35666f8bbba63d539e012246f53e2a23ba5c49a67e075477a0d06` |
| `v170-air-quality.png` | Weather Details · Separate US AQI & European AQI scales, verified PM2.5 dominant subindex & raw pollutants | 276,111 | `b2bbbc34cf9e16aa1ce8439d938d35f096ed8b7cb00271899e4daa650d77b21e` |
| `v170-advisory-gear.png` | Weather Details · Honest regional Pollen notice + Environmental Advisory & local-only audience selector | 270,373 | `dd8892c61f44ff7f3fc38215096749ab82faf9d830fedaec51ac8a244ec3520a` |
| `v170-sun-uv.png` | Weather Details · Protective Gear card + disclaimer + dynamic Astronomy Engine Solar Arc & 24h twilight bar | 267,019 | `1d2031d0b7e59011311cb5bfb669cf31ce5acacd20253e9f3dac21581d007c40` |
| `v170-window-source-last.png` | Weather Details · Better Outdoor Window multi-hazard heatmap, Official warnings & **Source+ pinned last (collapsed)** | 237,221 | `8db4a4b867be5db06cd58c09172b6c8cb0334e53e7a96bc968a690925e559c81` |
| `v170-lifestyle-settings.png` | Settings → Personal comfort · All 10 Daily Lifestyle & Exposure presets | 235,079 | `83127c8c78ed389ef93209e8bc3bb673af3a3b994baeba8a8a15b4f27ec56d1d` |

Capture script: [`tools/v170_capture.py`](../../../tools/v170_capture.py). WebP thumbnails under `readme-previews/` are generated directly from these PNGs.
