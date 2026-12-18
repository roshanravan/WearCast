# WearCast v1.6.3 — SmartScan 2.0

Stable GitHub release (versionCode 15). [Production-signed APK](https://github.com/roshanravan/WearCast/releases/download/v1.6.3/WearCast-v1.6.3.apk) · [SHA-256 checksums](https://github.com/roshanravan/WearCast/releases/download/v1.6.3/SHA256SUMS.txt).

SmartScan now helps identify a garment, obtain eligible public product specifications and review suggested properties in a full-screen editor. WearCast's core remains free, ad-free, open-source and independent of cloud AI.

- Classify garments from names, pasted specifications or supported offline scans. Ask an optional configured AI provider to interpret one photo, several views of the same garment, text or combined photos and text.
- Independently select offline research, direct public manufacturer URL, a configured SearXNG instance, OpenAI web search or Gemini Google Search. Automatic fallback uses only explicitly configured and authorized routes.
- Review candidate fields individually. Published product information carries a source URL, retrieval date and qualitative evidence label. AI interpretations remain suggestions. Review and confirm category and exact variant before saving.
- Use verified equivalence in wardrobe comfort matching while retaining deterministic weather and protective-equipment guidance.
- Distinguish authentication, unsupported models, invalid responses or requests, billing, quota and rate errors where provider information permits. Numeric HTTP status is retained without storing raw responses or credentials.

## Verified and limited

OpenAI `gpt-4o` and Gemini `gemini-3.5-flash-lite` completed live structured text, single-photo and two-photo recognition on the privately production-signed development build. OpenAI search returned Columbia's official style page, and WearCast retrieved its published material and fabric weight and populated the unsaved editor. Gemini Google Search returned HTTP 429 twice with two distinct authorized models. Grounding requires an eligible API billing tier and remains experimental. SearXNG needs a configured endpoint. Product retrieval depends on site access policy and structured data. Other AI routes retain their documented account-dependent validation limits.

The exact production-signed candidate passed fresh installation and upgrades from all nine published baseline versions on Android 16 with 16 KiB pages. Synthetic cities and units survived every upgrade, and applicable wardrobe and outfit data survived the four newest baselines. Android 10 and two other 16 KiB runtime profiles passed. The legacy Android 15 Google APIs emulator encountered a system_server crash, with the independent Android 15 Play-backed and Android 16 runs passing. The owner confirmed personal data retention on the earlier signed physical feature build. [Signed verification](https://github.com/roshanravan/WearCast/actions/runs/50211942713) · [Runtime regression](https://github.com/roshanravan/WearCast/actions/runs/50211942624).

See [SmartScan guide](SMARTSCAN_2_USER_GUIDE.md), [development and acceptance evidence](SMARTSCAN_2_DEVELOPMENT.md), [privacy and AI](PRIVACY_AND_AI.md), and [changelog](../CHANGELOG.md).
