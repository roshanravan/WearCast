# WearCast distribution readiness

Account status reported by Farshid Roshanravan on December 10, 2026.

Official public developer identity · **Farshid Roshanravan** · **`roshanravan`** · [roshanravan@omg.lol](mailto:roshanravan@omg.lol)

| Account or channel | Status | Next owner action |
| --- | --- | --- |
| GitHub / Obtainium | Existing `roshanravan` account and official GitHub Releases feed. Obtainium follows that feed. | Approve the next stable release after candidate verification. |
| Codeberg | Registered as `roshanravan`. | Decide whether to authorize a mirror and choose its role. The canonical source remains GitHub. |
| GitLab / F-Droid | Registered and able to access Requests for Packaging. | Review the draft disclosure and authorize filing after signed reproducibility checks. |
| Samsung Galaxy Store | First priority. Corporate Commercial Distribution Seller application under Rayan Gems Inc. is pending. | Once Samsung responds and v1.5 is ready, confirm the approved corporate status and review the binary, declarations and eventual store submission separately. |
| Google Play | Submission deferred. Developer registration pending. | Revisit on explicit owner direction. |
| IzzyOnDroid | Submission deferred. The audit records the published policy blocker. | Revisit on explicit owner direction if eligibility changes. |

## Submission packages

| Priority | Package | Prepared |
| --- | --- | --- |
| 1 | [Samsung Galaxy Store](docs/distribution/samsung/SUBMISSION.md) | Dedicated managed-update flavor, local unsigned APK, public policy and Fold compatibility checks, listing and Seller Portal checklist |
| 2 | [F-Droid](docs/distribution/fdroid/SUBMISSION.md) | FOSS flavor, unsigned APK, draft fdroiddata recipe and RFP, byte-matching local rebuild evidence |
| Existing | [GitHub and Obtainium](docs/distribution/github/SUBMISSION.md) | Existing signed v1.4.0, stable feed and next-release checklist |
| Deferred | [Google Play](docs/distribution/google-play/SUBMISSION.md) | Technical reference for the existing flavor and API 35 AAB |

Reuse the [listing, privacy and media packet](docs/distribution/LISTING.md) across platform directories. The public-ready listing currently describes stable v1.4.0. Review candidate-specific notes, privacy and screenshots against the exact v1.5 binary before uploading. See the [distribution audit](docs/distribution/READINESS.md) and [dependency inventory](docs/distribution/DEPENDENCIES.md).

The existing v1.4.0 GitHub APK is the production-signed public artifact. New store candidates were compiled unsigned. Production signing requires the owner-controlled key environment, followed by signature and install verification. No account changes, submissions, terms acceptance, publication or signing transfers were performed.

Store packages become final after the [approved v1.5 features](docs/V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) pass acceptance and the exact signed binaries pass the [distribution verification plan](docs/distribution/ACCEPTANCE.md). The [Samsung form answers](docs/distribution/samsung/FORM_ANSWERS.md) and [F-Droid form answers](docs/distribution/fdroid/FORM_ANSWERS.md) contain the asset paths and prepared entries.
