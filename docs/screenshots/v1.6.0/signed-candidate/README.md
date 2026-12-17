# WearCast v1.6.0 signed candidate gallery

These untouched Android emulator captures run the same production-signed GitHub APK used for the official upgrade tests. The fixture contains synthetic Oslo and New York locations, weather and wardrobe records.

[Capture run](https://github.com/roshanravan/WearCast/actions/runs/49979765014) · [APK provenance](PROVENANCE.txt) · [Image checksums](IMAGE-SHA256SUMS.txt)

| Screen | Capture |
| --- | --- |
| Today and current weather | [Light](today.png) · [Dark](today-dark.png) · [AMOLED](today-amoled.png) · [System](today-system.png) · [Wallpaper colors](today-dynamic.png) |
| Activity planning | [Activities](activities.png) |
| Local wardrobe and SmartScan entry | [Wardrobe](wardrobe.png) |
| Searchable application settings | [Settings](settings.png) |

The emulator’s system appearance was light. Physical-device acceptance and stability evidence are tracked in the [release acceptance matrix](../../../V1.6.0_DEVELOPMENT.md). For earlier releases, see the [historical screenshot archive](../../../SCREENSHOT_ARCHIVE.md).

The [supplemental capture run](https://github.com/roshanravan/WearCast/actions/runs/49981060092) verified the same signed checksum and saved these frames before the emulator package service stopped responding. Its remaining captures did not finish.

- [What to Wear Now](what-to-wear-now.png)
- [Today's Clothing Timeline](clothing-timeline.png)
- [Travel planning](travel.png)
