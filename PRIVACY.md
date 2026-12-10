# Privacy policy

WearCast does not implement accounts, advertising or analytics. Preferences, saved places, last known coordinates and cached forecasts are stored in local app storage. Uninstalling clears this storage.

Weather and air quality requests send coordinates to Open-Meteo. Place searches send typed queries to Open-Meteo and, where available, Android Geocoder. These services may receive network metadata such as IP addresses. Their own privacy policies apply. Update checks contact GitHub. Sharing uses Android's share sheet at your request.

Approximate location permission is optional; manual city selection is available. Notification permission is optional. Daily notifications use the default city or last known live coordinates. Configured widgets can refresh forecasts in the background using those saved coordinates or a selected city. No background location permission is requested.

Disable permissions in Android Settings, disable notifications in WearCast, or clear app data to remove stored information. See https://open-meteo.com/en/terms and https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement.

Contact the maintainer via https://github.com/roshanravan/WearCast/issues. Do not post private location data in public issues.

## Optional weather sources in the v1.4 candidate

When used, Open-Meteo and NOAA/NWS receive coordinates or derived regional grid identifiers, plus standard connection metadata. NOAA/NWS weather and warning requests are based on eligibility and app settings. Forecast preferences and caches remain on the device. No personal provider keys or paid backends are included.
