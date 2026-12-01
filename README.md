<p align="center"><img src="docs/icon.svg" width="120" alt="WearCast icon"></p>

# WearCast

**Know the weather. Dress accordingly.**

Smart Weather & Clothing Advisor for Android, created by **Farshid Roshanravan**.

[![Build](https://github.com/roshanravan/WearCast/actions/workflows/build.yml/badge.svg)](https://github.com/roshanravan/WearCast/actions/workflows/build.yml)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

WearCast turns weather forecasts into practical clothing advice using a local rule-based engine. No account, advertising or subscription is implemented.

## Features

- Current temperature, feels-like temperature, weather icons, wind and precipitation
- Daily clothing summary and base, middle and outer layering advice
- Seven-day expandable forecast with morning, afternoon, evening and night recommendations
- Live approximate location, city and neighborhood search, saved locations
- Celsius/Fahrenheit, personal temperature sensitivity, light/dark/AMOLED and Android 12+ wallpaper colors
- Air quality and UV guidance, pull to refresh, offline forecast cache
- Home screen widget (cached data; open the app to refresh)
- Optional daily notification (delivery time is approximate; live mode uses last known coordinates)
- Share advice and check GitHub for updates

## Screenshots

Actual WearCast v1.0.0 screenshots on Android.

| Daily dashboard and forecast | Personalization and settings | About WearCast |
| :---: | :---: | :---: |
| <img src="docs/screenshots/dashboard.jpg" width="220" alt="Daily weather, clothing layers and seven-day forecast"> | <img src="docs/screenshots/settings.jpg" width="220" alt="Location, appearance and notification settings"> | <img src="docs/screenshots/about.jpg" width="220" alt="Version, creator and data provider information"> |

### Home screen widget

<img src="docs/screenshots/widget.jpg" width="480" alt="WearCast home screen widget with temperature and clothing layers">

## Install

Android 10 (API 29) or newer. Download the signed APK from [the latest official release](https://github.com/roshanravan/WearCast/releases/latest). Verify the SHA-256 checksum before installing. A one-time uninstall of earlier debug builds may be necessary; this clears their local settings.

## Build

Use JDK 17, Gradle 8.9, Android SDK 35 and build tools 35.0.0.

```sh
gradle :app:assembleDebug :app:lintDebug
```

GitHub Actions builds debug artifacts. Official tagged releases require a persistent signing key; see [release instructions](RELEASING.md).

## Privacy and acknowledgments

See [Privacy](PRIVACY.md) and [Notices](NOTICE). Weather and air quality data are provided by [Open-Meteo](https://open-meteo.com/); place search also uses Android Geocoder when available. WeatherMaster inspired the clothing advisor concept. WearCast's recommendation implementation is independently written.

The free Open-Meteo endpoint is subject to its noncommercial-use terms and usage limits. Review those terms before commercial deployment.

Clothing advice is general guidance, not an official severe-weather warning or medical advice.

## Creator and license

Farshid Roshanravan — [GitHub](https://github.com/roshanravan).

Apache License 2.0. See [LICENSE](LICENSE).
