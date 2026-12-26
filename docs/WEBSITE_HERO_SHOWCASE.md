# WearCast three-device homepage showcase

The homepage hero adapts the Apache-2.0 [MineralAtlas showcase](https://roshanravan.omg.lol/MineralAtlas/). The reference uses layered images, a raised center phone flanked by angled phones, mobile phone tabs, cached upcoming previews and playback controls. WearCast follows those patterns and advances a coordinated group every seven seconds. It uses the existing WearCast gallery viewer and WearCast-only imagery. No MineralAtlas files or branding ship with the site. [Reference repository](https://github.com/roshanravan/MineralAtlas).

| Group | Left | Center | Right |
| --- | --- | --- | --- |
| Core Intelligence | `v170-home-advisory` | `v170-weather-visual` | `v170-air-quality` |
| Personalization & Lifestyle | `comfort` | `v170-lifestyle-settings` | `v167-vibe` |
| Professional Weather Intelligence | `v170-wind-compass` | `v170-rain-snow` | `v170-air-quality` |
| Outdoor & Environmental Protection | `v170-sun-uv` | `v170-window-source-last` | `v170-pm25-n95-gear` |
| Wardrobe & SmartScan | `wardrobe` | `smartscan` | `what-to-wear-now` |
| Widgets & Customization | `native-dashboard` | `kwgt-builder` | `typography` |

The Weather Details showcase retains separate atmospheric and lunar screenshots. Where the hero uses older captures for unchanged workflows, the viewer shows those original versions. Current PM2.5 imagery comes from the documented synthetic Android fixture. [Genuine v1.7.0 screenshot provenance](screenshots/v1.7.0/README.md).

## Maintenance

Edit `HERO_GROUPS` in [build_showcase.py](../tools/build_showcase.py). Each group contains exactly three existing gallery keys with a feature label and a short description. The generator resolves full-resolution paths and provenance from the gallery, then builds the hero manifest and initial HTML. Add only the relevant smaller WebP under `site/assets/hero-previews/` when a group changes. Its stem must match the original gallery preview. The 320 px derivatives retain the original aspect ratio and leave archived captures intact. The first group totals 62,108 bytes of preview images. Only an explicit viewer action requests a full-resolution image.

At widths up to 620 px, the center phone appears first and the selector exposes both side phones. The timer stops on pause, hidden tabs, an open image viewer or keyboard focus on a phone. Reduced motion starts paused and removes crossfades. Manual navigation remains available. The browser test checks 360, 390, 768, 1024, 1440 and 1920 px, all group transitions, keyboard focus return, theme switching and the original screenshot viewer.

```text
python tools/build_showcase.py <output-directory>
python tools/check_docs.py
python tools/website/hero_acceptance.py https://roshanravan.omg.lol/WearCast/ <evidence-directory>
```

## Deployment and acceptance

The website enhancement reached main in `12c8a68`. [GitHub Pages deployment](https://github.com/roshanravan/WearCast/actions/runs/51898154445) and [documentation validation](https://github.com/roshanravan/WearCast/actions/runs/51898154438) passed.

The live site passed six viewport checks with no horizontal overflow or browser exceptions. All 17 distinct hero previews returned HTTP 200. The existing 56-image gallery, 404 KWGT variables, 33 templates, demo filters and documentation links passed regression checks. Chrome verified automatic and manual group changes, user pause and resume, simulated hidden-tab pause, dialog pause, keyboard focus return and reduced motion. Full resolution loaded on demand.

Median navigation load across the six live Chrome observations was 1,697 ms versus 1,763 ms for the preceding homepage verification. These are unthrottled observations, with variable image bytes due to caching and lazy loading. The initial showcase previews total about 61 KiB. No Lighthouse score was measured.

The latest Android release remains v1.7.0 Build 21. GitHub reports the original APK SHA-256, `7d69b46b67e187bf6256cd754009021df3c82d744f8def7fc7c80d515cf4f30a`. The deployment diff contains website, website tests and related documentation only.
