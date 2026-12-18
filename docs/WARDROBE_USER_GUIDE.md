# My Wardrobe development preview

**v1.6.5** · [Choose personal styles, coverage and occasions](PERSONAL_STYLE.md). Each profile can have its own preferences. The default profile supplies launcher widget clothing advice.

Open **Wardrobe** in the navigation row. Select a local profile before adding items. To create another inventory, choose **Add local profile** and enter a nickname.

- Choose **Quick Add** to search the bundled catalog, or **Manual entry** for a custom item. Name and category are enough to start. Open **Edit garment properties** for materials, size, care and other details.
- The expanded properties show known sources for the name, category and populated properties. WearCast distinguishes your entries, catalog fields, label and receipt OCR, barcodes scanned from photos, imported product information and AI photo suggestions. Corrections are marked as user entered. Older values with no recorded source remain marked unknown. [Garment editor example](screenshots/v1.5/development/raw-screenshots/samsung-tablet-wardrobe-sources.png).
- Use **Describe several garments** for typed suggestions. Separate items with commas or line breaks, and review every suggestion before saving it.
- In **Describe several garments**, choose **Dictate offline** if your Android 12+ device provides on-device speech recognition. Microphone permission is optional. Edit the transcript before selecting **Review suggestions**.
- Mark an item as a favorite or set it to Laundry or Unavailable. Search by name, category, brand, material, color or subtype. Filter by availability and favorites, then sort by name or favorites first. Choose **Create outfit** to save a combination of garments for this profile.
- For an existing item, open **Photos**, choose a label such as Front or Care label, and select or take a photo. Open a stored photo and choose **Read barcode or QR**. Confirm the result in the garment editor. A scanned identifier is plain text, and product information is entered separately.
- WearCast applies the camera or gallery photo's saved orientation before storing a private JPEG. It leaves out the original image metadata, including location.
- Turn on **Use owned clothing in forecasts** for the selected profile. Eligible catalog-linked items can appear as owned in Today and Activities. A manually entered garment can appear next to a generic comfort layer when its category, subtype and insulation match. WearCast keeps the generic layer visible and never uses this match for protective equipment.
- Open **SmartScan** to choose or photograph garment labels or receipts. Up to eight images are processed locally in each batch. English OCR proposes label fields or possible apparel purchases. Check each suggestion, edit unfamiliar details and reject any incorrect item. For existing garments, open **Photos → Read label offline** to propose fields that are still empty.
- **Import manufacturer page** reads public HTTPS product metadata on compatible sites. The app removes query parameters, checks access rules, accepts a single structured product record and remembers its URL and date. Redirected, protected, JavaScript-only and ambiguous pages can require manual entry.
- Editions with **Optional cloud recognition** can validate your own OpenRouter key and discover eligible free structured-output vision models. Select one garment-only photo and explicitly authorize the send. Review or discard the returned suggestions. Keep receipts offline. Gemini and Groq are unavailable until free-account eligibility can be checked without risking charges.
- Choose a profile in **Wardrobe**, then use **Settings → Temperature sensitivity** to set its comfort preference for Today and Activities. New profiles start at Normal. Widgets and daily reminders use the default profile, which retains the sensitivity set in earlier releases.
- Use **Export JSON** to save garments and outfits from the selected profile. Choose **Include photos in export** or **Include profile settings in export** before selecting a trusted destination. Profile settings include sensitivity, whether to suggest owned clothing and the saved planner default. Switch to the intended profile before importing and enable **Apply profile settings on import** if you want the file to replace those preferences. Existing garment and photo IDs are retained, and a backup cannot move records still owned by another profile. The backup has an 8 MB file limit.
- Choose **Export inventory CSV** for a spreadsheet of garment records without photos or settings. Choose JSON for a restorable backup.

## Travel packing and comfort

Open **Wardrobe → Travel packing**. Select each saved destination and its travel dates, then tap **Add destination dates**. Choose the travelers. Add each planned activity to the applicable destination or to **All destinations**, then indicate whether laundry is available. **Generate checklist** groups suggestions by traveler and garment category. Each row shows the suggested quantity and how many more ready wardrobe items are needed. Check items off, adjust quantities, save the list, or share or export its text.

Refresh the selected destinations before you plan. The assistant uses any current cached forecast hours covering the selected dates and labels unforecast dates as general preparation. It does not estimate daily conditions beyond forecast coverage.

In **Activities**, enable **Learn from comfort feedback** for the selected profile. Choose **Too cold**, **Slightly cold**, **Comfortable**, **Slightly warm**, or **Too warm**. Confirm a report only when you wore comparable clothing in similar conditions. At least three reports in the same direction, making up a majority of the last five comparable reports, can suggest a removable layer or safe ventilation. You can disable learning and reset local feedback from the same controls.

Use **Save as profile default** in Activities to remember the chosen activity variant, exertion and duration for the selected wardrobe profile. The planner still opens with a fresh start time. A widget can open the activity configured for that widget. **Clear saved default** removes the saved preferences.

These instructions describe the development build. Physical camera, gallery, and code recognition from real labels still require practical validation.

## SmartScan 2.0 development preview

On the development branch, open a garment editor and enter its name. Choose **AutoFill from text** to suggest properties locally. You can paste labeled specifications such as Material: Wool or Style number: 1411621. Use **Import product URL**, **Scan label or barcode**, or optional AI recognition for further suggestions. Review each property, select any changes to existing values explicitly and apply the selected values. Expand the relevant property group to edit values before saving. See [development status and limits](SMARTSCAN_2_DEVELOPMENT.md).

For optional cloud recognition, choose a garment-only photo and optionally enter a product name or description. Review the consent for the destination and entered information before sending. Changes to the description require fresh consent.

If a product URL is unknown, choose **Search product name externally** to hand only its entered name to an Android search app, then copy the manufacturer URL. When an imported page was retrieved in the last 14 days, its original specifications and date can be retrieved locally using **Use cached specifications**. Choose **Read product data** for a fresh import or **Clear product cache** to remove cached product lookups.

### In-app product research and AI AutoFill (development)

Open **Wardrobe → Import manufacturer page** or choose **Research product / import URL** within a garment editor. Enter the product name and an HTTPS SearXNG server's /search endpoint that enables JSON responses. Select **Search product name (send to server)**. Choose **Read** for the relevant manufacturer result; its structured product fields are retrieved and presented for review. A pasted direct URL still works. If a site supplies no unique structured product or blocks automated access, use the manual specification fields.

With optional AI enabled, configure a supported model and personal API credential. In **Optional AI recognition**, enter a description alone, choose one photo, or select up to three views of the same garment. Authorize the exact input and review results before saving. In paid-allowed mode with a saved OpenAI model, **AI web search with OpenAI** offers a separate confirmation for possible charges. Only cited URLs are displayed; choose a source page for independent retrieval. Field source labels and qualitative evidence indicators distinguish user input, published product data and unverified AI or text interpretation.

### Independent research provider selection

Product research defaults to **Offline text**. Select **Direct manufacturer URL**, **SearXNG**, **OpenAI web search**, or **Gemini Google Search** independently of the wardrobe recognition provider. In **Automatic fallback**, select the routes in the order you want and review the exact destinations and potential costs before confirming. Only selected routes are attempted once, and a result ends the search. SearXNG is optional.

Gemini displays the grounded answer with its Google Search suggestions. It does not pass grounding links automatically into the product importer. OpenAI and SearXNG show candidate links that can be selected for structured manufacturer retrieval. Direct manufacturer pages may provide a canonical style shared by color and size variants; WearCast leaves child identifiers unset until the actual variant is known. Choose fields and the proposed name in the review before saving.

Settings → AI Intelligence → **Recognition diagnostics** offers separate text-only, single-photo and multiple-photo recognition tests using the saved provider key and temporary model/provider selection. The result is shown for review without saving a garment. Authentication/model-list tests are separate from inference. Test only nonprivate garment images and authorize possible charges in each request.
