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

## Live verification

The website and README were fast-forwarded from `a9dca13` to deployment commit `6dd15cd` on main. [Pages deployment](https://github.com/roshanravan/WearCast/actions/runs/51896774430) and [documentation validation](https://github.com/roshanravan/WearCast/actions/runs/51896774316) passed. The updated GitHub README rendered the intelligence index and creator story, and the GitHub Pages alias and canonical site returned HTTP 200.

- All 56 gallery previews returned HTTP 200. The gallery includes the original 43 historical captures in their existing order, 11 previously published v1.7.0 captures and two targeted [particulate and ozone captures](screenshots/v1.7.0/README.md#website-evidence). The other specialized acceptance images reported in the earlier release audit were not available as public source files.
- Chrome checks passed at 360, 390, 768, 1024, 1440 and 1920 px, including theme changes, unique IDs, anchor resolution, link targets, gallery keyboard navigation and focus return, formula copying, index filtering, and demo and example rendering. Full-resolution zoom loaded the original image. Tested text/background contrast pairs ranged from 7.36:1 to 19.22:1 across Light, Dark and AMOLED.
- Median navigation load across the six public Chrome samples was 1,817 ms before and 1,763 ms after. This is an unthrottled observational comparison. The richer site transferred more image bytes in these samples, and the review package includes raw timings. Lighthouse was unavailable in this environment.
- The 68 checked public URLs returned HTTP 200, including gallery previews, screenshot originals, the canonical site and alias, guides, release links and checksum. The APK was independently downloaded and verified as `com.wearcast.app`, version 1.7.0, code 21, with its original published SHA-256.
- The deployment diff is limited to website, docs and website-specific tools. The Android tree, Gradle settings and production workflow match the existing stable tag. The remote stable tag and APK asset were retained.
