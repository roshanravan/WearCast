# WearCast development checkpoint

Target 1.3.0. Official baseline v1.0.1, version code 6. No release publication or tag is authorized.

## Baseline audit

- MainActivity mixed networking, preferences, location callbacks, forecast parsing, rendering and recommendation rules. Name-based keys could collide and the fallback global cache could display the wrong city. Removing a currently selected city left its coordinates active.
- Daily and four-period advice used different temperature thresholds. The widget read the last globally fetched city and all instances shared one appearance.
- Fixed 24-hour indexing misrepresented local days around offset transitions. Missing data could be rendered as zero or throw during composition. Synchronous JSON parsing recurred during recomposition.
- Refresh on every onStart and a separate notification fetch duplicated requests. The existing approximate-location and notification permissions are sufficient.
- Release signing is already configured through environment variables and tag-triggered CI. Published baseline uses Android 10+ and com.wearcast.app. Existing signing files and credentials were left alone.

## Current implementation

Initial foundation adds typed weather and activity data, duration-aware contiguous window assessment, an offline JSON catalog and a shared recommendation engine. Check the worktree diff for integration progress. Preserve cache migration, validated catalog references and epoch timestamps when extending this work.

## Verification pending

Run compilation, lint, tests and the device acceptance matrix before declaring a release candidate. Verify Open-Meteo responses and Android widget sizing on a real launcher. Keep this checkpoint current as gates are closed.
