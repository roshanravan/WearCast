# v1.6.6 targeted weather screenshots

These genuine captures came from the [passing API 36 Pixel 6 Google APIs 16 KiB emulator workflow](https://github.com/roshanravan/WearCast/actions/runs/50307453864), using the GitHub debug build compiled from frozen application revision `6b94af63ec7df4ce3e9ce1ec87c86363aa1c86e2`. Public demo weather and wardrobe values are synthetic. No owner device, credentials or private content was used. The originals are unchanged; the small WebP files are display derivatives.

| Original | SHA-256 |
| --- | --- |
| [Weather details](weather-details.png) | `14ff9cd1811188ba19ef9b4a0dced1ecff9f18c9ba0300b86744b0d65e9bdf25` |
| [Weather Snapshot](weather-snapshot.png) | `0416c1a5d465c84e3258dd192412070c8ad088f39f402b97a84f2b38f067bef7` |

The same run completed five RemoteViews/widget instrumented tests, including the original and new weather-only layouts. It did not establish an OEM launcher-specific acceptance result. The initial captures show the new screen and snapshot. The [targeted follow-up](https://github.com/roshanravan/WearCast/actions/runs/50308858926) reused the exact frozen runtime APK and captured the new wind data and advanced pressure formula after searching and copying it in KWGT Studio. Prior valid captures remain in the gallery.

| Follow-up original | SHA-256 |
| --- | --- |
| [Wind measurements](weather-wind-values.png) | `969ba7c8eeb8012f07dcc77b33b279bbe848b7427c4f468943ca7265f5c0d1b2` |
| [Advanced KWGT pressure formula](weather-kwgt-advanced.png) | `cd29cd0bedd749469ff6e142a25c4fd81908e0859a1f6d8c787abd885bdfd6b1` |
