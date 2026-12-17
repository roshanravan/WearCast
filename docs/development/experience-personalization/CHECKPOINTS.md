# Persistent checkpoint tracker and acceptance
Development underway. Find each commit with `git log --oneline --grep=^CP`. Source checks include git diff --check. All device acceptance remains open unless explicitly recorded.
| ID | Scope | Acceptance evidence | Status |
|---|---|---|---|
| CP00 | Baseline audit | Verify latest release/tag/version, branch ancestry, existing features, unresolved registry/gates, clean checkout and baseline tests; select unused version | Clean 4d67ead includes main. GitHub latest and tag v1.6.0 code 12 match app. Selected 1.6.1 code 13. Existing registry gates retained. No installed device. Baseline Gradle download refused. |
| CP01 | Design system | Editable visual references for phone/fold/tablet, themes, typography, icons and spacing; accessibility review | Source checked. Contrast and TalkBack pending. |
| CP02 | Navigation | Three styles, settings gear, back/deep links, persistence, no overlap at 200% text | Source checked. Device navigation and scaling pending. |
| CP03 | Home hero | Current outfit visible first at ordinary phone scale; compact city/source/freshness, alerts and offline state verified | Source checked. Verify hero visibility and offline behavior on device. |
| CP04 | Daily/future planning | Changes and carry list without duplicate outfits; tomorrow-only forecast with honest coverage; DST and timezone tests | Source checked. DST and zone regression pending. |
| CP05 | Dashboard modes | Three modes, accessible reorder/hide/reset, persistence and mandatory warning/hero visibility | Source checked. Drag and restoration need runtime verification. |
| CP06 | Personalization | Theme/font/size previews, independent settings, reset appearance without data loss | Source checked. Appearance reset excludes personal data. Device checks pending. |
| CP07 | Onboarding | Fresh/skip/resume/deny/offline/rerun and existing-user migration tests | Not started |
| CP08 | Live/Studio | Four modes, icon toggle, field order, preview/test, collapsed advice, actions, stale/permission/reboot/dedup/privacy tests | Not started |
| CP09 | Adaptive layout | Phone, landscape, fold/unfold, split-screen and tablet captures; keyboard/TalkBack and 200% text | Not started |
| CP10 | Regression | Unit/lint/build/runtime, 4/16KiB, equivalent profiling, upgrade/data retention, physical acceptance and updater checks | Not started |
| CP11 | Docs/release prep | Accurate guides, genuine screenshots, archives, registry/roadmap, hashes and separate channel readiness; owner authorization required | Not started |
## Regression matrix
Exercise every existing weather source/fallback, current and daily clothing, activity, travel, wardrobe profiles/outfits/photos, SmartScan/import, AI consent and no-charge synthetic tests, native widgets all layouts, KWGT formulas/clipboard/cache dispatch and receiver evidence separately, notifications, offline/stale, location, units, updater and edition isolation. Test Android 10 and supported modern versions, 4/16KiB runtime and alignment separately, phone S25 Ultra, OnePlus, Sia Fold and tablet; physical ARM64 page size recorded if used. No claims based solely on emulator. Verify signed upgrades from official baselines without uninstall and preserve all data; signing is owner-gated. Compare startup/memory/network under equivalent conditions; do not claim battery results from emulator. Preserve deferred store flavors and reproducibility work; active GitHub gate separate. Never close a gate without evidence.
