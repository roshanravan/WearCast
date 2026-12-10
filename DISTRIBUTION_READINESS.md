# WearCast distribution readiness

Account status reported by Farshid Roshanravan on December 10, 2026.

| Account or channel | Status | Next owner action |
| --- | --- | --- |
| GitHub / Obtainium | Existing `roshanravan` account and official GitHub Releases feed. Obtainium follows that feed. | Approve the next stable release after candidate verification. |
| Codeberg | Registered as `roshanravan`. | Decide whether to authorize a mirror and choose its role. The canonical source remains GitHub. |
| GitLab / F-Droid | Registered and able to access Requests for Packaging. | Review the draft disclosure and authorize filing after signed reproducibility checks. |
| Samsung Galaxy Store | Seller Portal registration completed under Farshid Roshanravan. | Confirm commercial seller status and the public support email. Approve the signed binary, declarations and eventual submission separately. |
| Google Play | Developer registration pending. | Complete account verification, review signing custody and review the testing gate applicable to the account. |
| IzzyOnDroid | Current source provenance is incompatible with the published inclusion policy. | No submission recommended. |

## Submission packages

| Priority | Package | Prepared |
| --- | --- | --- |
| 1 | [Samsung Galaxy Store](docs/distribution/samsung/SUBMISSION.md) | Dedicated managed-update flavor, local unsigned APK, public policy and Fold compatibility checks, listing and Seller Portal checklist |
| 1 | [F-Droid](docs/distribution/fdroid/SUBMISSION.md) | FOSS flavor, unsigned APK, draft fdroiddata recipe and RFP, byte-matching local rebuild evidence |
| Existing | [GitHub and Obtainium](docs/distribution/github/SUBMISSION.md) | Existing signed v1.4.0, stable feed and next-release checklist |
| Future | [Google Play](docs/distribution/google-play/SUBMISSION.md) | Managed-update flavor, unsigned API 35 AAB for technical validation and listing checklist |

Reuse the [listing, privacy and media packet](docs/distribution/LISTING.md) across platform directories. The public-ready listing currently describes stable v1.4.0. Review candidate-specific notes, privacy and screenshots against the exact v1.5 binary before uploading. See the [distribution audit](docs/distribution/READINESS.md) and [dependency inventory](docs/distribution/DEPENDENCIES.md).

The existing v1.4.0 GitHub APK is the production-signed public artifact. New store candidates were compiled unsigned. Production signing requires the owner-controlled key environment, followed by signature and install verification. No account changes, submissions, terms acceptance, publication or signing transfers were performed.
