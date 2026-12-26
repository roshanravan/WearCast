# Documentation and archive policy

A feature is complete when its user-facing documentation explains how to find, use and troubleshoot it. Update the relevant guide, settings reference, scenario, FAQ, capability matrix, changelog and roadmap in the same milestone. Record compatibility, costs, privacy behavior, licensing and limitations when they change.

Keep stable descriptions tied to the latest official release. Keep preview screenshots and experimental claims in the appropriate development branch until verified and released. Use genuine screenshots from a named build and Android version, record fixture context, redact private data and label illustrations as artwork. Store historic screenshots under permanent paths or link the historical tag. Reuse images through links instead of duplicating binaries. Preserve existing releases, screenshots, notes and illustrations.

For each approved release, prepare the README stable block and badge, APK and checksum links, What's New and comparison, user and technical guides, privacy and dependencies, a verified screenshot gallery, and a new release history row. When available, archive the publication date, code, test evidence and previous stable guide. Mark unavailable historical details as such. Update the creator story only with explicit owner approval.

Run the repository documentation checks, then review the rendered homepage and guides on GitHub. These checks validate documentation and cannot publish a release. [Release checklist](../RELEASING.md) · [Release history](RELEASE_HISTORY.md)

Synchronize [Fastlane metadata](../fastlane/metadata/android/en-US) with each approved official release. Add a changelog named for its version code. Store screenshots must accurately depict the documented channel and form factor. Reuse verified equivalent captures under the permanent screenshot policy. Preserve earlier screenshots in the versioned archive. Record the edition matrix, dependency and network disclosures, independent rebuilds, signer verification and channel-upgrade results with release evidence. [Distribution audit](distribution/READINESS.md)

Maintain a visual coverage inventory by feature, setting, theme, device and edition. Record the exact build and fixture behind every new screenshot and use the untouched image as the archive master. Keep editable designs and platform exports separately. Recheck official platform requirements when generating assets, review new captures and derivatives, and rerun the documented capture procedure only when the permanent screenshot policy warrants affected images. [Visual production and capture workflow](V1.5_VISUAL_PRODUCTION.md)

Maintain the [official GitHub Pages showcase](https://roshanravan.omg.lol/WearCast/) with the README, release notes, feature registry and KWGT guide. Reuse versioned evidence and capture changed screens only. Run `python tools/build_showcase.py <output-directory>` to validate the gallery and regenerate the formula reference from the broadcast registry. Test the published gallery, keyboard controls, download links and clipboard on desktop and mobile layouts.

Use the [website feature coverage matrix](WEBSITE_FEATURE_COVERAGE.md) to check stable features, experimental and edition-specific capabilities, and planned work. The site uses genuine versioned images and labels browser demonstrations as illustrations. Validate search, themes, gallery, clipboard, release links, and social metadata before deployment.

## Permanent screenshot and website maintenance policy

Preserve the existing GitHub README and website screenshot galleries, their order, website design, interactive showcase, animations and presentation for this and all future releases. Routine releases, bug fixes, performance and backend changes, AI improvements and minor UI adjustments reuse existing genuine screenshots unchanged whenever they remain accurate. A screenshot update is warranted only for a major new feature, a substantial visual or functional redesign, or a materially misleading or obsolete image. Replace or add only the affected captures and retain historical evidence. Internal testing screenshots are permitted when needed for verification and are not automatically promoted to the README or website.

For routine releases update version information, release notes, CHANGELOG.md, download links and assets, affected feature documentation, roadmap and development tracker, and website release information. Prioritize application functionality, stability and release verification. The same threshold applies to Fastlane/store captures for active distribution channels, subject to applicable store requirements.


## Website-only updates

Verify claims against the current stable APK, released documentation and runtime registries. Generate website statistics from the released source registries and use versioned, verified engine outputs for recommendation demonstrations. Distinguish synthetic-input Android captures, historical captures and design concepts. The existing screenshot replacement rules apply and the approved creator story remains protected. Website and documentation revisions do not require an Android version increment.
