# Proposed Kustom setup and troubleshooting

Kustom's formula pattern is documented. WearCast-specific variables and menus below are illustrative until a bridge is approved, built and verified.

1. Install KWGT from an [official download channel](https://docs.kustom.rocks/docs/downloads/). Begin with a widget you build yourself. Check edition-specific import terms before buying Pro or installing a third-party preset.
2. In the proposed WearCast settings, enable Kustom export, select KWGT and assign your chosen city to slot 1. Turn on activity data or wardrobe labels only if you intend to display them, then use **Publish cached data**.
3. Add a KWGT widget to the launcher, open it in the editor and add a text item. Switch its text property to formula mode. Use `$br(wearcast, slot1_city)$` and a second item for `$br(wearcast, slot1_temp)$` with its `slot1_temp_unit`.
4. Add `$br(wearcast, slot1_outer)$` for outer layers, `$br(wearcast, slot1_afternoon)$` for afternoon advice, or `$br(wearcast, slot1_activity_equipment)$` for activity kit. Set a second widget to slot 2 by changing its keys or using a preset-local slot selector.
5. Style the widget with high-contrast text and simple scaling. Once approved and exported through the editor, open an official preset via the installed edition's import function, save it and verify its chosen slot. No WearCast preset is available in this research.
6. If data is blank, check WearCast has a cached forecast, sharing is enabled, the city and package are selected, and the key matches the variable reference. Update the forecast in WearCast if it is stale. Publish again with KWGT open, then test launcher delivery. In airplane mode only existing cache is available.
7. To stop publication, disable the bridge or the relevant sharing category. Remove a sensitive widget or clear its display in Kustom as needed. Prior recipient state may persist.

[Kustom formula reference](https://docs.kustom.rocks/docs/reference/functions/br/) · [Kustom Free and Pro](https://docs.kustom.rocks/docs/general_information/cracked_free/).
