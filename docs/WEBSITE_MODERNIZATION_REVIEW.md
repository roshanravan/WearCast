# Website modernization review

## Scope and preflight

Baseline `a9dca13` matched `origin/main` when the worktree was clean. Development used `codex/website-modernization`. The latest release was verified as v1.7.0 Build 21. The existing public APK SHA-256 is `7d69b46b67e187bf6256cd754009021df3c82d744f8def7fc7c80d515cf4f30a`.

| Brief | Implementation and evidence |
| --- | --- |
| 1–2. Authorization and baseline | Website and docs scope. Reviewed source registries, release notes, screenshots, public desktop/mobile, static builder and Pages pipeline. Before screenshots and Chrome timing observations are in the review package. |
| 3. Hero | Current Android capture, existing identity, stable download and accessible exploration links. |
| 4. Ten intelligence areas | Indexed feature cards with Android iconography, screenshots, settings, examples and underlying guides. Historical images retain their provenance. |
| 5. Weather Details | Nine graphical panels, three mode descriptions, official warnings and Source+ position. Related panels are grouped when one screenshot captures several measurements. |
| 6. Gallery | Latest default, historical ordering, categories, captions, modal navigation, zoom, full-resolution links and lazy previews. The baseline has 43 historical and 11 v1.7.0 public captures. Supplementary capture evidence is recorded separately. |
| 7. Lifestyle demo | All 10 presets run through the actual released engine using the same synthetic cold, wet forecast. Versioned results include placement groups and profile inputs. |
| 8. Environmental demo | Released rule outputs for US and EU schemes, PM2.5, ozone, audience restrictions, stale and missing data and warning precedence. No live or personal data is used by either demo. |
| 9. Examples | Searchable released-engine fixture library covering v1.7.0 exposure and environmental cases and v1.6.8 style cases. Additional scenario guides include walking, cycling, hiking and travel. |
| 10. KWGT | All three slots, 404 variables, 33 templates, environmental fields, live builder, copying and setup guidance. No personal audience or lifestyle fields were added. |
| 11–12. Navigation and design | Main landmarks, intelligence index, preserved deep links, dark themes, responsive cards and reduced-motion support. |
| 13. Preservation | Creator story hash validated. Historical screenshots, credits, licensing and original release artifacts retained. |
| 14. Statistics | Website manifest derived from released catalog, source, activity, widget, lifestyle and Kustom registries. |
| 15–16. README, docs and discovery | Ten-category README index, linked guides and examples, preserved release metadata, canonical URL, sitemap, robots and structured software record. |
| 17. Accessibility and performance | Six Chrome viewport checks with reduced-motion emulation, keyboard modal navigation, focus return, meaningful image alternatives, filters and clipboard checks. Browser timings are observational, not Lighthouse scores. |
| 18–20. Scope, merge, deployment | Full diff audited. Established Pages workflow and existing stable release used. Live deployment results are included in the review package. |
| 21–22. Review and maintenance | Review archive and [permanent documentation policy](DOCUMENTATION_POLICY.md). |

## Runtime inventory

797 catalog types, 101 families, 30 fabric references, 31 aesthetics, 16 moods, seven palettes, ten lifestyle presets, ten weather choices, 13 activities, 19 native widgets, 404 KWGT fields per city slot and 33 templates. See the [release notes](RELEASE_NOTES_1.7.0.md) and [traceability matrix](V1.7.0_TRACEABILITY_MATRIX.md).

## Repeatable checks

- Build the site with `python tools/build_showcase.py <output-directory>`.
- Re-export engine examples from the v1.7.0 app source with `gradlew -I tools/website/fixture-export.init.gradle :app:testGithubReleaseUnitTest --tests '*WebsiteFixtureExport'`. This injects a website-only harness into the local test source set. It does not modify Android files or produce a new APK.
- Check local documentation with `python tools/check_docs.py`.
- Run `python tools/website/browser_acceptance.py <public-url> <evidence-directory> live` with Python Playwright and Chrome. For generated files, pass `https://wearcast-preview.test/` with `--local-dir <output-directory>`.

## Limits

Fixture presets demonstrate deterministic outputs for specific controlled inputs. They are educational examples rather than current conditions. Browser timing varies with network, viewport and lazy assets. Automated checks do not establish comprehensive WCAG conformance. Older screens without replacement captures retain their original versions.
