# Weather Intelligence in WearCast 1.4

WearCast 1.4 includes source preferences, independent fallback, forecast comparison and US warnings.

## Choose a source

Open **Settings → Weather Intelligence**. Keep **Automatic · Best Match** for Open-Meteo's location-specific model selection, or choose an eligible source globally or for the current location. A provider operates the delivery service. A forecasting model produces forecasts that a provider may serve alongside other models. Selecting two Open-Meteo models does not provide independent service fallback. NOAA/NWS is an independent US provider. The app hides or disables choices outside their supported region.

Enable **Independent fallback** to allow a request to the other eligible provider when the preferred service fails. Source labels identify the served forecast. When no fresh forecast is available, WearCast can display cached results with freshness information. Widgets keep their configured place and consume the same weather repository. Air quality comes separately from Open-Meteo/CAMS where available. Personal API keys are deferred.

```mermaid
flowchart LR
    P[Global and saved-place preferences] --> R[Weather repository]
    M[Open-Meteo models] --> R
    N[NOAA NWS US forecasts] --> R
    A[Open-Meteo CAMS air quality] --> R
    R --> C[Source and place cache]
    C --> U[Today and activity planner]
    C --> W[Native widgets]
```

![Weather Intelligence source settings](screenshots/v1.4-sources.png)

## Compare an activity window

Open the plan for your activity and choose **Compare forecasts**. Compare sources over the same local time window. For cycling, wind/gust differences can change the layers or wind protection you bring. For hiking, compare rain and apparent-temperature disagreement before planning layers. Some hourly fields may be unavailable, and two model runs may share underlying inputs. The optional ECMWF range shows member spread and has no calibrated confidence interpretation.

For eligible US points, opt into **Official NWS warnings** and read the effective and expiration times and the linked source instructions. This in-app feature is supplementary to official emergency channels. Cached warnings only appear while still effective.

![Forecast comparison source picker](screenshots/v1.4-compare.png)

## Access and limitations

| Service | Coverage and access | Use and attribution |
| --- | --- | --- |
| Open-Meteo | Keyless public endpoints with noncommercial and usage limits. Some individual models are regional. | Forecast, ensemble and CAMS AQ. Retain Open-Meteo and upstream source credits. |
| NOAA/NWS | US eligible points and active warnings, identified HTTP requests, throttling and endpoint-dependent availability. | Independent forecast, US warnings; credit NOAA/NWS and follow NOAA usage guidance. |
| MET Norway and additional public providers | Deferred pending policy, traffic management, payload and coverage assessment. | No requests in this release. |
| Commercial or credentialed providers | Deferred pending cost, free eligibility, distribution and key-storage review. | No keys or paid routes in this release. |

No improvement in forecast accuracy has been established. The paired verification utility `tools/verify_forecasts.py` compares archived forecasts at the original issuance time against independent observations. Further evaluation needs source coverage, paired sample sizes, uncertainty and false favorable activity windows across regions and lead times. [Open-Meteo API](https://open-meteo.com/en/docs) · [Open-Meteo terms](https://open-meteo.com/en/terms) · [NOAA/NWS API](https://www.weather.gov/documentation/services-web-api) · [NOAA disclaimer](https://www.weather.gov/disclaimer).


## Weather source comparison: all ten selectable choices

These are practical selection suggestions, not measured accuracy rankings. All models except the direct NWS choice are delivered by Open-Meteo.

| Choice | Coverage | When to try it |
|---|---|---|
| Automatic · Best Match | Global, location-specific selection | Everyday default; no meteorological expertise needed |
| NOAA/NWS | Eligible US locations and territories | Independent US forecast and local planning |
| ECMWF IFS | Global | Compare broader weather patterns and multi-day plans |
| NOAA GFS | Global | Alternative global forecast for travel and outdoor plans |
| NOAA HRRR | Contiguous US, short horizon | Near-term local conditions; check available hours |
| DWD ICON Global | Global | Alternative model for forecast comparison |
| Canadian GEM Global | Global | Another perspective on changing weather systems |
| JMA GSM | Global | Alternative global forecast, including Asian destinations |
| Météo-France ARPEGE World | Global | Alternative global forecast, including European destinations |
| UK Met Office Global | Global | Alternative global forecast for daily and travel planning |

Regional eligibility is approximate until the provider confirms coverage. Individual models may return fewer hours or fields than requested. A missing value is not zero. No model is guaranteed to be best for a particular city or activity.

## Tutorial 1 — Set up everyday weather

1. Save a city and select its tab on Today.
2. Open Settings → Weather Intelligence.
3. Start with Automatic · Best Match. Apply the preference globally, or choose a preference for the current location.
4. Return to Today and refresh. Check the actual source label and forecast freshness.
5. Expand a day to see clothing recommendations for morning, afternoon, evening and night.
6. For an eligible US location, optionally enable independent fallback and official NWS warnings.

A location-specific preference overrides the global preference. For example, keep Best Match globally and choose NOAA/NWS for New York. A city outside NWS coverage can still use Best Match.

## Tutorial 2 — Compare forecasts before a cycling ride

1. Select your saved city and open Activities → Cycling.
2. Choose the subtype, planned start and duration (for example, a two-hour recreational ride).
3. Review the suggested layers, gear and precautions.
4. Open Compare forecasts and select eligible alternatives, such as Best Match, NOAA/NWS or HRRR for a US ride.
5. Compare the same time window, paying attention to available apparent temperature, precipitation and wind/gust information.
6. If one forecast suggests stronger wind or rain, consider carrying an extra protective layer or changing your plan. Recheck closer to departure.

Illustrative example, not live weather: one forecast suggests 10 mph wind and another suggests 20 mph. The disagreement is a reason to prepare for stronger wind, not proof that either forecast is correct.

## Tutorial 3 — Hiking and travel

For hiking, select the trail activity subtype and duration, then compare rain, temperature and gusts for the planned window. Review daylight and visibility when available. A favorable forecast is not a guarantee of safe trail conditions; check local trail reports and official warnings.

For travel, save the destination as a separate city. Compare global models if desired, review the seven-day forecast and expand each day for clothing advice. Forecast coverage varies. WearCast 1.4 does not yet have a dedicated personal wardrobe or packing-list generator.

## Tutorial 4 — Understand uncertainty and fallback

- Today also offers Compare forecasts for a 12-hour window.
- ECMWF ensemble ranges describe the spread of available model members, not a calibrated probability or confidence guarantee.
- Different models can share inputs; agreement does not guarantee accuracy.
- Independent fallback is opt-in. For eligible locations it switches between Open-Meteo and NWS when the preferred service fails; switching Open-Meteo models alone is not independent fallback.
- When offline or when requests fail, check the cached forecast timestamp and actual source label. Refresh when connectivity returns.
- AQI is supplied separately through Open-Meteo/CAMS where available; changing the weather model does not change the AQI provider.
- NWS warnings are supplementary; follow official emergency instructions and local authorities.

[Return to the complete user guide](USER_GUIDE.md) · [Activity tutorials](activities/README.md) · [Widget setup](WIDGET_GUIDE.md)

## Time coverage, fields and refresh behavior

WearCast requests up to seven days from Open-Meteo. The dashboard shows up to seven local calendar dates and an hourly strip of up to 24 samples. Direct NWS and HRRR can return fewer usable hours. The planner needs contiguous coverage for the chosen duration. Check the returned coverage before assuming a model can compare an entire trip.

Open-Meteo’s model list identifies the ECMWF IFS choice used here as the 0.25° feed. The GFS global feed exposes 0.11°/0.25° grids. HRRR is a short-range regional model whose upstream availability can change. Grid spacing, upstream model issuance and WearCast refresh are different measures. See the provider’s model-specific tables for current resolution and issuance. [Open-Meteo model documentation](https://open-meteo.com/en/docs#models) · [Ensemble API](https://open-meteo.com/en/docs/ensemble-api) · [NWS API](https://www.weather.gov/documentation/services-web-api).

WearCast treats direct NWS and regional HRRR forecasts as fresh for roughly one hour after a fetch, and its other forecast choices for roughly three hours. That is a cache age policy. It does not imply that a model issues a new run at that interval. Current and apparent temperature, wind, gusts, precipitation probability, humidity, visibility, UV, snow and daylight information depend on the selected source and location. AQI and active alerts come from separate feeds. When comparison coverage is incomplete, act on the available context and review the limitations of each source.

In the [v1.6.0 development build](V1.6.0_USER_GUIDE.md#read-official-warnings), the NWS card distinguishes a successful empty result from a feed outage or unreadable cache. It labels advisories, watches and warnings. The card can show an unexpired cached alert with an outage notice. [NWS product definitions](https://www.weather.gov/dtx/wwa_defs)


## Advanced Weather details

The [v1.6.6 Advanced Weather guide](ADVANCED_WEATHER.md) documents the optional data groups, field availability, source semantics, local astronomy, Weather Snapshot, charts and widget sharing.
