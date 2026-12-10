# How WearCast works

![WearCast recommendation workflow](guide-workflow.svg)

WearCast translates Open-Meteo weather forecasts into practical clothing and equipment guidance using an offline, rule-based catalog. The v1.3.0 catalog contains 131 entries; it is not a personal wardrobe or an AI image-recognition system.

**Weather:** temperature, apparent temperature, precipitation, wind and other available fields.

**Personal comfort:** Feel Cold, Normal or Feel Warm adjusts clothing advice.

**Activity:** profile, variant, exertion, start time and duration influence the outfit and equipment recommendations.

**Results:** clothing layers, lower body, footwear, socks, accessories, equipment and practical advice. The same recommendation engine serves the dashboard, activity screens and widgets.

## Planning a window

The planner compares contiguous hourly forecast windows of the requested duration. It ranks windows using concerns, missing fields and favorable conditions, and offers up to three non-overlapping suggestions. Select a suggested window to update the activity start time. It does not guarantee safe conditions or provide route-specific forecasts.

Cached data older than three hours is flagged as stale in the activity planner. Missing data is not proof of safe weather. Consult official warnings and local conditions.

[Catalog details](CATALOG.md) · [User guide](USER_GUIDE.md)

## Weather repository in v1.4

Today, planning and widgets share provider-aware cached forecast data. See [source selection and fallback](WEATHER_INTELLIGENCE.md).
