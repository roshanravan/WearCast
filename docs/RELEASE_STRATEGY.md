# WearCast release strategy

## Gates for each authorized release

1. Review the [master registry](MASTER_FEATURE_REGISTRY.md). Preserve deferred commitments and update separate implementation, test, documentation, hardware and store evidence. Obtain approval to implement and separately to publish the exact version.
2. Keep the app ID, permanent production signing identity and compatible data formats. Exercise published APK upgrades, backups, database migration, widget preferences, channel switches where supported, API floor, native alignment, and 16 KiB and physical-device behavior.
3. Review privacy, licensing, dependency changes, startup, network, battery, accessibility and failure handling. Preserve the local core and keep unverified features out of release claims.
4. Update guides, tutorials, screenshot provenance, editable promotional originals, changelog, roadmap, release notes and known limitations. Archive prior materials and verify the rendered GitHub homepage.
5. Publish only the authorized channel. Re-download public artifacts and verify package, checksum, signer, alignment, update discovery and links. Document channel-specific limitations. [Permanent checklist](../RELEASING.md)

| Channel | Distinct gate |
| --- | --- |
| GitHub and Obtainium | Signed stable APK and checksum, release asset compatibility, updater and package protections. |
| Galaxy Store | Existing signature where supported, managed updates, seller approval, declared privacy/distribution terms and real One UI foldable/tablet acceptance. |
| F-Droid | Review recipe, flags, licenses and network dependencies. Independently rebuild Linux input, sign exact matched bytes privately and verify replay. |
| IzzyOnDroid | Recheck eligibility, dependency policy, APK size and signing evidence before making a submission proposal. |
| Google Play | Keep future readiness separate. Account, target/API policies, bundle/signing and data disclosures need approval and current portal review. |

[Distribution evidence](distribution/READINESS.md) · [Current GitHub release readiness](V1.5_RELEASE_READINESS.md)

## Prioritization and research decisions

| Workstream | Benefit and effort | Dependencies and evidence to collect |
| --- | --- | --- |
| Signed compatibility, store reproducibility and public documentation | High practical benefit and bounded changes. Start first under their applicable approvals. | Independent Linux bytes, owner-held signer, device access, labelling and portal checks. |
| SmartScan and local wardrobe refinement | High benefit with moderate effort. Keep runs local and on demand. | Multilingual models and their licenses, representative examples, confirmation UX, device camera and speech capability, storage and latency budgets. |
| Hosted adapters and conversational AI | High integration and maintenance effort, with possible variable user charges. Introduce providers only after verifying their route contract. | User-scoped authentication, region and store policies, schema and image intersections, retries, consent, privacy/retention, measured cost and network usage. No shared paid service. |
| On-device inference | Better locality, higher download, RAM and energy costs. Research before selecting a model or runtime. | License review, benchmark matrix, 16 KiB alignment, fallback for unsupported Android devices. |
| Route, calendar and automation | Useful with narrow permissions. Incrementally add offline import and explicit triggers before scheduling background work. | Forecast sample budget, missing-coverage policy, optional permission lifecycle, export surfaces, energy and privacy testing. |
| Watch, sync and additional platforms | Highest lifetime maintenance. Separate feasibility from permission to build. | Compatibility contract, encrypted data recovery, conflict strategy, shared-logic and platform licensing review, sustained CI and device ownership. |

Review source history, the original development plan and suggestions, [v1.5 checklist](V1.5_MASTER_COMPLETION.md), [implementation matrix](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md), [scorecard](V1.5_FREEZE_SCORECARD.md), [signed test evidence](V1.5_TEST_REPORT.md) and the [weather research](research/MULTI_SOURCE_WEATHER_AUDIT.md) before changing a tracked status. Link merged [PR #2](https://github.com/roshanravan/WearCast/pull/2) and any later issue, stable tag or test run to the affected record.

The public tracker audit on December 10, 2026 found two closed pull requests and no standalone public issues. [Weather PR #1](https://github.com/roshanravan/WearCast/pull/1) and [wardrobe PR #2](https://github.com/roshanravan/WearCast/pull/2) remain historical evidence. The registry and its linked acceptance reports carry the unfinished scope.
