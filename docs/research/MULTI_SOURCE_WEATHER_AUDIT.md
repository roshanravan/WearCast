# Multi-source weather intelligence audit

Prepared December 10, 2026 for WearCast v1.4.0 consideration. Findings concern integration feasibility and service eligibility. An API’s terms may change, and product-specific quotas, licensing and storage rules require reconfirmation before integration.

## How to read the evidence

- **Verified** describes capabilities, access terms or source structure supported by dated official documentation or a tagged repository.
- **Assumptions** include anticipated battery impact, expected request costs and conditional integration suitability.
- **Unresolved** includes exact quotas, mobile distribution rights and retention for any product without a verified statement. Obtain written clarification before relying on these terms.
- **Recommendations** are design choices for owner approval. The reviewed sources do not establish relative forecast accuracy for WearCast users.

## Reference architecture

WeatherMaster v3.11.1 provides a useful comparison at the level of architecture. Its tagged tree separates weather source implementations from geocoding, alert and air-quality sources, exposes a source manager and source model, and defines distinct alert and pollutant domain types. The release notes describe source-key configuration, cache-backed widgets and architecture refactoring. The repository’s license and the separate ownership of provider datasets make independent design essential. A source visible in the tree proves that WeatherMaster has attempted an integration. Service authorization for another app requires its own evidence. [Latest tagged release](https://github.com/PranshulGG/WeatherMaster/releases/tag/v3.11.1) · [Tagged source tree](https://github.com/PranshulGG/WeatherMaster/tree/v3.11.1/app/src/main/java/com/pranshulgg/weather_master_app/core) · [License](https://github.com/PranshulGG/WeatherMaster/blob/v3.11.1/LICENSE)

The tagged SourceManager updates forecast, alert and air-quality sources independently for a saved location. It clears location-specific keys and refreshes affected data when the source changes. The weather cache policy checks current, hourly and daily coverage and separately evaluates manual and automatic refresh age thresholds. The key repository stores keys by source through an app database DAO. The reviewed repository does not establish encrypted storage at rest. [Source selection](https://github.com/PranshulGG/WeatherMaster/blob/v3.11.1/app/src/main/java/com/pranshulgg/weather_master_app/core/managers/SourceManager.kt) · [Cache policy](https://github.com/PranshulGG/WeatherMaster/blob/v3.11.1/app/src/main/java/com/pranshulgg/weather_master_app/core/utils/weather/cache/WeatherCachePolicy.kt) · [Key repository](https://github.com/PranshulGG/WeatherMaster/blob/v3.11.1/app/src/main/java/com/pranshulgg/weather_master_app/data/repository/ApikeysRepository.kt)

The patterns worth evaluating are capability-aware selection, source-specific parsing, shared domain records and offline reuse across foreground and background surfaces. Treat source availability and API keys as configuration. Keep geocoding, forecast, observation, official alerts and AQ separate even when one vendor offers several feeds. Persist source provenance with cached records. WeatherMaster’s exact regional preference, cache expiry and storage/key security guarantees should be treated as implementation-specific. WearCast needs its own safeguards and tests.

## WearCast as shipped

| Component | Current behavior | Future seam |
| --- | --- | --- |
| WeatherService and ForecastData | Direct Open-Meteo forecast and AQ requests. A JSON parser handles epoch timestamps and legacy local ISO data. | An Open-Meteo adapter preserves the request and parser behavior while providing a typed response. |
| HourlyForecast | Zone, hourly samples, update instant, elevation and daylight intervals. Optional fields are nullable. | Add model and source metadata and explicit units at the adapter boundary. Separate forecast issuance, validity, fetch and expiry timestamps. |
| ActivityPlanner and clothing engine | Shared recommendations and comparisons from normalized hourly samples. Missing-value handling varies by rule. | Validate completeness explicitly. A missing field cannot support a favorable reason. Distinguish absent precipitation from zero and absent weather codes from clear. |
| PlaceStore | Coordinate-based saved-place IDs, a live namespace, one weather JSON snapshot and AQ value per key. | Preserve existing keys on migration. Layer a provider/product cache with immutable normalized snapshots and separate AQ freshness. |
| WidgetRefresh and notifications | Android WorkManager uses saved or last-known coordinates. App, worker and widget reuse cached advice. | A shared repository deduplicates provider requests, preserves offline snapshots and applies the same attribution and freshness rules everywhere. |

## Findings and recommendation

**Verified:** WearCast already accepts nullable hourly weather fields, supports location-scoped offline snapshots and uses the same recommendation logic across app surfaces. Provider request methods and current dashboard rendering still couple directly to Open-Meteo JSON.

**Assumption:** Preserving the existing request behavior under a small normalization boundary should keep v1.4.0 development low risk, provided golden parity checks pass.

**Unresolved:** No paired observation benchmark has been run. Cache and redistribution rights also remain unresolved for several candidate services. Neither a commercial subscription nor an undocumented endpoint is an integration shortcut.

**Recommendation:** Begin with Open-Meteo Best Match behind a normalized contract. Then measure a model or ensemble alternative on demand. Pilot a documented regional source only when a coverage or reliability need and permitted use are established.

- [Weather provider comparison](WEATHER_PROVIDER_COMPARISON.md)
- [Provider matrix CSV](WEATHER_PROVIDER_MATRIX.csv)
- [Weather architecture options](WEATHER_ARCHITECTURE_OPTIONS.md)
- [v1.4 implementation proposal and validation plan](V1.4_IMPLEMENTATION_PROPOSAL.md)
- [Consolidated PDF export](WEARCAST_WEATHER_RESEARCH.pdf)
