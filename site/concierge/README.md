# WearCast Website AI Concierge

Self-contained, offline-first floating AI Concierge exclusively for the public WearCast showcase website (`https://roshanravan.omg.lol/WearCast/`).

- **Website-only scope:** Lives entirely inside `site/concierge/` and is linked via two lines in `site/index.html`. Zero Android application files, Gradle scripts, or app resources are touched.
- **Visitor product specialist:** Answers questions about WearCast's features, weather sources, clothing & style intelligence, lifestyle & exposure, environmental AQI/N95 rules, outdoor activities, Sun & Moon, wardrobe/SmartScan, travel packing, native widgets, KWGT Studio, privacy, backups, demos, and APK installation. Never pretends to access the visitor's live weather, GPS location, or installed app.
- **Lazy-loaded & offline-first:** `assistant-config.json` and `knowledge-index.json` are fetched only when the visitor opens `#wearcast-ai-toggle`. Works completely offline with zero API keys or tracking.

## Refresh, Watch & Verify Website Knowledge

```sh
node site/concierge/build_knowledge_index.mjs          # Regenerate index, manifest & coverage report
node site/concierge/build_knowledge_index.mjs --check  # Verify zero drift & safety guardrails
node site/concierge/build_knowledge_index.mjs --watch  # Auto-regenerate whenever public docs change
```

See [`DOCUMENTATION_COVERAGE_REPORT.md`](DOCUMENTATION_COVERAGE_REPORT.md) for the complete documentation audit (52 indexed public guides, 243 entries, excluded files & reasons, and feature coverage).

## Run Website Concierge Automated Tests (70 Q&A + Multi-Section + Adapter + Security)

```sh
node site/concierge/test_concierge.mjs
```

## Optional Future Cloudflare Worker Integration

Hosted AI mode is **disabled by default** (`"cloudflare": { "enabled": false }` in `assistant-config.json`).

See [`persona-and-rules.md`](persona-and-rules.md) for WearCast AI's editable system instructions and [`CLOUDFLARE_WORKER_PROPOSAL.md`](CLOUDFLARE_WORKER_PROPOSAL.md) for the exact multi-project Cloudflare Worker deployment proposal (`projectId: "wearcast"`, `mineralatlas`, `mineralatlas-web`) that keeps Rayan Gems (`jewelry`) and `occulta1337` completely untouched.
