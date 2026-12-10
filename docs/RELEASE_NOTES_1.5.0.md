# WearCast v1.5.0 — Personal Wardrobe and Motorcycling Intelligence

WearCast 1.5.0 adds a private wardrobe, offline clothing recognition, multi-stop packing and motorcycling advice. The official release includes the signed GitHub APK and SHA-256 file. [Upgrade instructions](GETTING_STARTED.md).

## Help and developer support

- Access Help & Support from Settings and About. Prepare local bug or feedback drafts, preview optional diagnostics and continue through email or GitHub.
- Support independent development through a voluntary Ko-fi link in supported editions. [Help & Support guide](V1.5_HELP_SUPPORT.md).

## My Wardrobe

- Keep separate local inventories for household members. Record garments and equipment, quantities, availability, favorites, properties and photos. Search and filter inventory, create saved outfits and export inventory records.
- Use optional profile settings and image data in versioned JSON backups. Import into the selected profile. Turn on applying profile settings only when you want to replace the destination profile’s settings.
- Turn on owned clothing suggestions for Today and Activities. Available catalog matches can appear alongside recommendations. Personalization preserves protective equipment and weather precautions.
- Record local comfort feedback on a five-point scale. Repeated feedback for comparable conditions can suggest a removable layer or safe ventilation.

## SmartScan and travel packing

- Read English clothing labels and candidate apparel receipt lines with local OCR. Review proposals individually. Scan QR and EAN identifiers offline and use supported Android on-device speech recognition where available.
- Import an individual structured item from supported public HTTPS manufacturer pages. No arbitrary web scraping or browser automation is built into this feature.
- Open garment properties to see where recorded values came from, including WearCast's catalog, your entries, photo barcode scans, label and receipt OCR, structured product pages and optional AI suggestions.
- Experimental, opt-in OpenRouter visual recognition in eligible editions is restricted to eligible free routes with a user key and per-photo consent. The FOSS edition omits cloud recognition. Gemini and Groq remain disabled.
- Build editable packing lists across saved cities and local wardrobe profiles. Plan activities at one destination or throughout the trip, account for laundry and owned quantities, and share or export checklists. Forecast coverage and general preparation are labeled separately.

## Outdoor, weather and widgets

- Plan Motorcycling separately from Cycling. Use named motorcycle setups and per-variant inputs for wind exposure, preparation and removable equipment layers. Protective gear stays visible, with advice for rain, low visibility, gusts, wintry precipitation and thunderstorms. The app does not model road grip or personal injury risk.
- Continue using multi-location forecasts, optional independent NWS fallback at eligible points, saved-city source overrides, forecast comparison and available fields from the existing ten choices.
- Keep nine native Android layouts. The optional KWGT bridge exposes configured city weather and general clothing and activity advice. Favorite item names require a separate one-time confirmation. KWGT remains a separate app.

## Distribution and compatibility

- The GitHub edition adds opt-in downloads for eligible official updates. Downloads are checked against their published SHA-256 and existing production certificate before Android opens its installer. Local history records verified downloads and installer handoff.
- Samsung, FOSS and Play editions omit the GitHub updater. WearCast retains package `com.wearcast.app`, requires Android 10 or later, and targets Android 15. The version code is 10.
- WearCast remains free, open source under Apache 2.0, ad-free and subscription-free. Created and developed by Farshid Roshanravan (`roshanravan`). **Know the weather. Dress accordingly.**

[Wardrobe and SmartScan guide](WARDROBE_USER_GUIDE.md) · [Motorcycling guide](MOTORCYCLING_GUIDE.md) · [App updates](APP_UPDATE_MANAGER.md) · [Kustom variables](KUSTOM_VARIABLE_REFERENCE.md) · [Test results](V1.5_TEST_REPORT.md)

## Known limitations

English OCR results need review. Voice depends on the installed Android on-device service. Manufacturer imports depend on supported structured HTTPS metadata. OpenRouter live routing is unverified, and portable KWGT preset export remains open. Physical Samsung foldable testing and F-Droid distribution are separate from this GitHub release.
