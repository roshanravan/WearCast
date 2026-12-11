# WearCast v1.5.1 development captures

Reviewed originals from Android 15 GitHub debug builds of v1.5.1 (11). The manifest records the source commit and actual installed APK for each capture. No API keys or personal images were used. The new appearance and navigation captures use synthetic New York and Oslo forecasts and synthetic garments in a separate Android profile.

[Travel checklist progress](raw-screenshots/travel-packed-progress.png) shows a synthetic Oslo motorcycling trip, the coverage note, and the number of items packed.

[Saved Travel checklist controls](raw-screenshots/travel-checklist-controls.png) shows the actions beside packing progress, with one hidden packed row.

[Edited outfit](raw-screenshots/wardrobe-saved-outfit.png) shows one saved outfit after replacing a garment in the synthetic wardrobe.

[KWGT formula library](raw-screenshots/kwgt-formula-library.png) shows the two-city template and its copy confirmation in the synthetic WearCast profile.

[KWGT Studio connection test](raw-screenshots/kwgt-studio-connection.png) shows receiver detection and Android dispatch status. [Formula builder](raw-screenshots/kwgt-studio-copy.png) shows the copy confirmation in the builder’s persistent footer.

[SmartScan picker-to-review result](raw-screenshots/smartscan-picker-review.png) shows the synthetic Wool hiking socks suggestion after selection in Android’s image picker.

| Capture | Evidence |
| --- | --- |
| [Free-only settings](raw-screenshots/ai-free-only.png) | Optional AI, billing notice and restricted OpenRouter route. |
| [Paid-allowed settings](raw-screenshots/ai-paid-allowed.png) | Provider choices and optional billing disclosure at the earlier checkpoint, before paid OpenRouter routing was added. Selecting this mode by itself sends no photos. |
| [Mistral provider selection](raw-screenshots/ai-mistral-provider.png) | Earlier provider list with Mistral AI selected and billing guidance visible. No authenticated call was made. |
| [Hosted provider controls](raw-screenshots/ai-hosted-providers.png) | Compact routing controls with Claude and Grok visible in Paid allowed mode. |
| [Local provider controls](raw-screenshots/ai-local-provider.png) | Local only mode with a trusted HTTPS endpoint requirement and no configured credentials. |
| [Illustrated wardrobe list](raw-screenshots/wardrobe-illustrated-list.png) | Synthetic base-layer entry using existing garment artwork and showing inventory actions. |
| [SmartScan language selector](raw-screenshots/smartscan-language.png) | Offline clothing-label mode with French selected and English and Spanish available. |
| [Wardrobe conflict review](raw-screenshots/smartscan-conflict-review.png) | Two entered jacket suggestions remain separate. The first card shows its source, quantity and a conflicting quantity in the other draft. |
| [Cached widget preview](raw-screenshots/widget-cached-preview.png) | Launcher-bound native widget configuration with exact preview text and appearance controls. |
| [Light](raw-screenshots/navigation-light.png), [Dark](raw-screenshots/navigation-dark.png), [AMOLED](raw-screenshots/navigation-amoled.png), [Follow System](raw-screenshots/navigation-system.png), [Wallpaper colors](raw-screenshots/navigation-dynamic.png) | The same Today forecast and responsive phone navigation in five appearance configurations. |
| [Wallpaper and display settings](raw-screenshots/settings-wallpaper.png) | Appearance options, wallpaper colors switch, dashboard detail and morning notification. |
| [Current wardrobe inventory](raw-screenshots/wardrobe-light.png) | Catalog illustrations, availability and favorite status for synthetic garments. |
| [Activities](raw-screenshots/activities-light.png) | Planning controls and the shared navigation with wallpaper colors enabled. |
| [Landscape](raw-screenshots/navigation-landscape.png), [140% font](raw-screenshots/navigation-large-type.png) | One row in landscape and all four navigation entries visible with larger portrait text. |
| [Five destinations](raw-screenshots/five-destinations.png), [Searchable Settings](raw-screenshots/settings-directory.png) | Persistent Today, Activities, Wardrobe, Travel and Settings controls, and the category directory. |
| [Wardrobe screen](raw-screenshots/wardrobe-destination.png), [Travel setup](raw-screenshots/travel-destination.png), [Generated checklist](raw-screenshots/travel-checklist.png) | Dedicated garment management and trip planning using synthetic data. The Travel setup capture shows the first date-picker layout. |
| [Settings values](raw-screenshots/settings-current-values.png), [Compact date fields](raw-screenshots/travel-compact-dates.png) | Settings shows the selected city, comfort and appearance. Travel opens its calendar from the arrival or departure field. |
| [Forecast sources](raw-screenshots/forecast-source-pair.png), [Cached coverage](raw-screenshots/forecast-cached-coverage.png), [Activity selector](raw-screenshots/activity-profile-selector.png) | A and B pickers, timestamps from a synthetic cached pair, and the illustrated planner choice list with Motorcycling visible. |

[Capture manifest](manifest.json) · [Development guide](../../../V1.5.1_DEVELOPMENT.md) · [Historical release gallery](../../../SCREENSHOT_ARCHIVE.md).
