# Lifestyle & Environmental Intelligence Guide

WearCast v1.7.0 (Build 21) expands the offline, account-free deterministic clothing and weather engine to answer four practical everyday questions: **What should I wear? What should I carry? How should I prepare? When is a comparatively better time to go outside?**

Weather protection and official warnings always outrank lifestyle presets and personal style preferences. Core weather, lifestyle, and environmental guidance runs locally on your device without AI, API keys, accounts, or subscriptions.

---

## 1. Daily Lifestyle & Exposure

Open **Settings → Personal comfort → Daily Lifestyle & Exposure** to configure each local profile independently.

| Preset | Practical Behavior |
|---|---|
| **Balanced (default)** | Preserves standard clothing recommendations identically to v1.6.8. |
| **Mostly indoors** | Keeps comfortable indoor primary clothing while placing outdoor coats and cold accessories under *Remove indoors* or *Add when outside*. |
| **Mostly outdoors** | Prioritizes sustained weather protection across the full exposure duration. |
| **Mostly driving** | Suggests comfortable cabin layers and keeps required coats/gloves/rain layers in *Remove indoors* or *Carry or pack* for outdoor stops or delays. Never treats a car as guaranteed protection from cold, heat, or pollution, and never weakens motorcycle equipment rules. |
| **Office worker** | Pairs indoor workspace comfort with removable commute transition layers. |
| **Walking commuter** | Emphasizes mobility, wind/rain coverage, and walking-friendly footwear. |
| **Public transportation** | Accounts for outdoor walking and waiting plus heated or air-conditioned rides. |
| **Frequent indoor/outdoor transitions** | Prioritizes zippered or easy-to-remove adjustable layers. |
| **Outdoor worker** | Sustained outdoor exposure guidance with explicit workplace PPE caveats (informational planning only — not occupational clearance). |
| **Custom** | Explicitly choose exposure duration (`Brief <30 min`, `Moderate 30 min–2 h`, `Extended >2 h`, or minutes), indoor climate, vehicle climate, optional indoor temperature, removable-layer preference, heated seats, and morning/afternoon/evening exposure. |

### Today’s Lifestyle (Home override)
Tap **Today’s Lifestyle** next to **Today’s Vibe** on Home to temporarily override your routine for the current city and profile. The override expires automatically at local midnight in the selected city's timezone, never mutates your saved profile, and never leaks into background widgets or KWGT.

---

## 2. Environmental Intelligence & Pollutant-Specific Advisories

WearCast evaluates cached weather, optional Open-Meteo / CAMS air quality and subindices, optional regional pollen, local Astronomy Engine 2.1.19 geometry, and opt-in official NOAA/NWS warnings using a versioned local rule engine (`1.7.0-2026-12-25`).

- **Separate US AQI & European AQI:** US AQI (EPA `EPA-454/B-24-002`, May 2024, 0–500+) and European AQI (Open-Meteo CAMS / EEA 6-band scale, 0–100+) are displayed separately with distinct labels and scales and are never cross-converted.
- **Modeled vs station transparency:** Open-Meteo CAMS forecasts are modeled grids, never labeled as AirNow station NowCast readings.
- **Verified dominant pollutant:** Resolved only from comparable same-scheme provider subindices (`us_aqi_*` / `european_aqi_*`), never guessed by comparing raw µg/m³ across different gases and particles.
- **Regional pollen:** CAMS pollen applies to supported European species in season. Outside coverage or season, an unavailable value is labeled honestly and never treated as zero.
- **Local-only audience selector:** Choose optional planning audiences (*General adult*, *Infant/toddler under 2*, *Child/teen 2–17*, *Older adult*, *Pregnancy*, *Heart/lung sensitivity*, *Outdoor athlete*, *Outdoor worker*, *Caregiver/family*) in Personal Comfort or Weather Details. Audience preferences stay strictly on your device and are excluded from plain exports, widgets, KWGT, and optional AI.

> **Disclaimer:** WearCast provides informational clothing, weather and environmental planning guidance based on available forecasts and public guidance. It does not provide medical advice or guarantee safety. Follow official local advisories and consult a qualified professional for individual medical concerns.

---

## 3. Protective Equipment Intelligence

Environmental protective equipment uses a dedicated taxonomy (`gear-*`) separate from the 797 clothing catalog items and integrates into Home, Weather Details, Activities, and Travel packing:

- **Particulate pollution (verified PM2.5 / PM10 only):** Staying indoors with clean air is always primary. For unavoidable adult outdoor exposure, WearCast conditionally presents a properly fitting **NIOSH-approved N95 particulate respirator** (noting P100 and regional EN 149 FFP2/FFP3 standards, tight facial seal, facial hair limitations, breathing/heat load, clinician advice for heart/lung conditions, and employer respiratory programs).
- **Strict safety exclusions:**
  - **Infants and toddlers under age 2:** NEVER recommended masks or respirators.
  - **Children and teens (2–17):** No automatic adult respirator assignment; NIOSH does not approve child-sized respirators.
  - **Gases (Ozone, NO₂, SO₂, CO) or unknown dominant pollutant:** Particulate respirators are NEVER recommended because they do not filter gases. Outdoor modeled CO is never a household CO detector.
  - **Official severe warnings / evacuation / shelter orders:** Always override respirator and outdoor-window guidance.
- **Additional hazard gear:** UV400 sunglasses, wide-brimmed sun hat & verified UPF clothing, broad-spectrum SPF 30+ sunscreen, hydration bottle, cooling towel, cold-weather gloves/footwear/face covering (explicitly noting thermal scarves are not respiratory filtration), wind shell, waterproof shell, winter traction aids, and low-light reflective/headlamp gear.

---

## 4. Native Graphical Weather Details & Source+

Open **Weather details** from Home or **Settings → Weather Intelligence**. Choose between three display modes in the header or **Settings → Personalization Center**:

- **Compact:** Essential metrics and icons; tap cards to expand.
- **Visual (default):** Native Jetpack Compose charts, dual temperature and wind lines, true-north FROM wind compass with gust bars and travel heading, separate rain probability (%) and accumulation metrics, humidity and cloud percentage rings, MSL/surface pressure trend, cloud layer stack, separate US/EU AQI scales, pollen bars, dynamic Astronomy Engine solar arc and 24-hour twilight bar, 0–11+ UV index scale, geometric illuminated Moon phase disc and 8-phase strip, and multi-hazard hourly Outdoor Activity heatmap.
- **Professional:** Full visuals plus every supported numeric field and source timestamp.

Reorder sections freely in **Customize layout** or **Personalization Center** — **Source+ is always pinned to the final position and collapsed by default** while active official warnings stay prominent at the top.

---

## 5. Notifications, Native Widgets & KWGT Studio

- **Notifications:** Enable optional **Environmental Alerts** under **Settings → Notifications** for concise cached AQI (≥ 101), Very High/Extreme UV (≥ 8), or active official warning cues respecting quiet hours, cooldown, deduplication, and stale suppression. Add the optional **Advisory** field in Notification Studio.
- **Native Widgets (19 layouts):** All 18 existing layouts remain intact alongside the new **Environmental Advisory** (`4×3`) widget and optional `env_advisory_level`, `env_aqi_category`, and `env_gear_summary` fields in Custom Weather. Private audience preferences are never displayed on widgets.
- **KWGT Studio (404 city-slot variables, 33 templates):** All 392 existing variables and 31 templates remain unchanged, plus 12 bounded non-sensitive `env_*` variables and 2 new environmental templates (`Environmental Advisory & Gear` and `Outdoor Window & Air Quality`).

---

## Reference Documentation
- [Practical Engine-Verified Examples](V1.7.0_PRACTICAL_EXAMPLES.md)
- [Traceability Matrix & Authoritative Scientific Register](V1.7.0_TRACEABILITY_MATRIX.md)
- [Development & Verification Evidence](V1.7.0_DEVELOPMENT.md)
- [Original 15-Panel Visual Design Concept (SVG)](design/v1.7.0-visual-intelligence-concept.svg)
