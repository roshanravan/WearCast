<p align="center"><img src="docs/icon.svg" width="120" alt="WearCast icon"></p>

# WearCast

**Know the weather. Dress accordingly.**

Smart Weather & Clothing Advisor for Android, created by **Farshid Roshanravan**.

[![Build](https://github.com/roshanravan/WearCast/actions/workflows/build.yml/badge.svg)](https://github.com/roshanravan/WearCast/actions/workflows/build.yml)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

WearCast turns weather forecasts into practical clothing advice using a local rule-based engine. No account, advertising or subscription is implemented.

## Why I Created WearCast

For decades, I've used, purchased, and subscribed to countless weather applications. Many of them are incredibly sophisticated, offering advanced weather radar, wind maps, atmospheric data, detailed charts, and an overwhelming amount of meteorological information.

Yet, despite all that technology, I often found myself asking one very simple question:

**What should I wear today?**

Living in New York City, experiencing several seasons in a single day is practically a local tradition. You can leave home on a cold winter-like morning, enjoy a surprisingly warm afternoon, experience a chilly evening, and find yourself wishing you had brought another layer by nighttime.

I didn't necessarily need more weather data. I needed something that could interpret that data for me and turn it into practical, everyday advice.

There was also a more personal reason.

I naturally tend to feel warmer than most people — aside from being a hot guy, of course. 🤫😉

I often underestimate the weather and leave home wearing less than I probably should, only to regret that decision later. My wife, on the other hand, tends to feel cold and frequently overdresses, eventually becoming uncomfortable, sweating, and having to remove layers throughout the day.

The same weather conditions can feel entirely different to two people. Temperature is measurable, but personal comfort is subjective.

That is where the idea for WearCast was born.

### Less Data, More Practical Advice

WearCast was designed around a simple philosophy: technology should simplify everyday decisions, not complicate them.

Rather than overwhelming users with meteorological information, WearCast uses its built-in clothing recommendation engine to translate weather conditions into practical suggestions for the morning, afternoon, evening, and night.

Users can personalize recommendations based on their temperature sensitivity:

- **Feel Cold** — for those who generally prefer warmer clothing.
- **Normal** — for balanced, everyday recommendations.
- **Feel Warm** — for those who naturally prefer lighter clothing.

These preferences can also be adjusted depending on personal circumstances, changing comfort levels, or when planning clothing for family members.

WearCast is equally useful when traveling. Simply select your destination and review the clothing recommendations for the upcoming days to get a better idea of what to pack before leaving home.

You don't need to understand meteorology, interpret complicated charts, or calculate how wind, humidity, and apparent temperature might affect your comfort. WearCast is designed to do that work for you.

### Free, Open Source, and Built for Everyday Life

I wanted to create something accessible to everyone.

No advertisements. No subscriptions. No unnecessary accounts. No complicated interface standing between you and a simple answer.

Just practical, personalized clothing recommendations powered by weather data and a built-in recommendation engine.

WearCast is not intended to replace professional meteorological tools. It is intended to bridge the gap between knowing the weather and knowing how to prepare for it.

### The Future of WearCast

This is only the beginning.

One of my long-term goals is to introduce a personalized digital wardrobe, allowing users to add their own clothing items to the application.

Imagine waking up in the morning and, instead of receiving a generic recommendation to wear a sweater and a jacket, WearCast suggests the actual sweater, jacket, trousers, and shoes from your own closet that are most suitable for the day ahead.

I envision WearCast evolving into a personal clothing assistant that understands your preferences, your wardrobe, your daily activities, your travel plans, and the weather around you.

There are many exciting possibilities ahead, but the original philosophy will always remain the same:

**Less complexity. More practicality. Better everyday decisions.**

Know the weather. Dress accordingly.

— **Farshid Roshanravan**  
Creator of WearCast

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

## Development snapshot

The 1.3.0 worktree includes coordinate-keyed city caches with migration, an offline clothing and gear catalog, activity-specific recommendations, a forecast window planner and independently configurable home screen widgets. See the [development checkpoint](DEVELOPMENT_CHECKPOINT.md), [catalog coverage](docs/CATALOG.md) and [release acceptance checks](docs/RELEASE_ACCEPTANCE.md) for implementation and verification status.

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
gradle :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
```

GitHub Actions builds debug artifacts. Official tagged releases require a persistent signing key; see [release instructions](RELEASING.md).

## Privacy and acknowledgments

See [Privacy](PRIVACY.md) and [Notices](NOTICE). Weather and air quality data are provided by [Open-Meteo](https://open-meteo.com/); place search also uses Android Geocoder when available. WeatherMaster inspired the clothing advisor concept. WearCast's recommendation implementation is independently written.

The free Open-Meteo endpoint is subject to its noncommercial-use terms and usage limits. Review those terms before commercial deployment.

Clothing advice is general guidance, not an official severe-weather warning or medical advice.

## Creator and license

Farshid Roshanravan — [GitHub](https://github.com/roshanravan).

Apache License 2.0. See [LICENSE](LICENSE).
