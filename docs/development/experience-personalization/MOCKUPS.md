# Conceptual layout references (not actual screenshots)
## Compact phone
```text
WearCast                    ↻  ⚙  ⋮
📍 Rego Park ▾       Updated 2m ago
[Important warning only when applicable]
┌──────────────────────────────────┐
│ ☀ 2°C  Clear · Feels −2°C         │
│ WHAT TO WEAR NOW                 │
│ 👕 Thermal top  🧶 Fleece         │
│ 🧥 Insulated coat  👖 Thermals    │
│ 🥾 Boots  🧦 Socks  🧤 Gloves      │
│ Full outfit ▾                    │
└──────────────────────────────────┘
Wind 18 | Rain 5% | UV 1 | AQI 27
Plan Your Day ▾
Next 24 Hours ▾
Upcoming Forecast ▾
   (⌂ Home  △ Activities  Wardrobe  Travel)
```
Classic uses full-width anchored bar; floating uses inset rounded bar; three-dot removes bar and lists destinations in overflow. Wide display: rail on left, hero and daily planning in main pane, hourly/future forecast in second pane, avoid hinge. All sample values illustrative.
## Onboarding
Welcome → Navigation previews → Theme/font → Dashboard → City/units → Comfort → Notifications → Review. Back/skip/continue; no mandatory cloud account.
## Notification
```text
WearCast                      9:56
What to Wear Now
☀ New York · 2°C · Feels −2°C
👕 Thermal top · 🧶 Fleece
🧥 Insulated coat · 👖 Trousers + thermals
🥾 Boots · 🧦 Wool socks
🧤 Gloves, scarf, beanie
Forecast estimate · 9:00 AM
Refresh       Open app       Settings
```
Minimal collapses to one outfit line; Detailed adds metrics only after outfit; Custom previews selected fields. These text wireframes are implementation references, not production artwork. CP01 should create editable visual mockups and CP11 genuine screenshots with provenance.

## Editable wide reference
```
Fold (each pane usable)          Tablet
Rail | Now       | Hourly        Rail | Now + precautions | Hourly
     | Metrics   | Tomorrow           | Metrics           | Tomorrow
     | Plan      | …                  | Plan              | …
```
Use surface and onSurface for text, primaryContainer and its matching foreground for emphasis across system, light, dark, black and wallpaper palettes. Keep system scaling, 12 dp section gaps and 48 dp actions. Pair existing vectors with names. Check narrow panes with large type and use a single column when needed.
