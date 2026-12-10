# Weather Intelligence in the v1.4.0 candidate

The stable release remains v1.3.1. The v1.4.0 development candidate includes source preferences, independent fallback, forecast comparison and US warnings.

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
| MET Norway and additional public providers | Deferred pending policy, traffic management, payload and coverage assessment. | No traffic from this candidate. |
| Commercial or credentialed providers | Deferred pending cost, free eligibility, distribution and key-storage review. | No keys or paid routes in this candidate. |

No improvement in forecast accuracy has been established. The paired verification utility `tools/verify_forecasts.py` compares archived forecasts at the original issuance time against independent observations. Further evaluation needs source coverage, paired sample sizes, uncertainty and false favorable activity windows across regions and lead times. [Open-Meteo API](https://open-meteo.com/en/docs) · [Open-Meteo terms](https://open-meteo.com/en/terms) · [NOAA/NWS API](https://www.weather.gov/documentation/services-web-api) · [NOAA disclaimer](https://www.weather.gov/disclaimer).
