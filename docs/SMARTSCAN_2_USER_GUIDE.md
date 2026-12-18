# SmartScan 2.0 (v1.6.3)

**v1.6.5** · [Choose personal styles, coverage and occasions](PERSONAL_STYLE.md). Each profile can have its own preferences. The default profile supplies launcher widget clothing advice.

## Identify a garment

1. Open **Wardrobe → Manual entry** to create an editable draft, or use the existing offline **SmartScan** label, receipt or photo workflow.
2. Enter a garment name or paste specifications. Select **AutoFill from text** to propose fields locally. For a generic name such as Tommy Hilfiger midweight crewneck sweatshirt, the name indicates a sweatshirt and crewneck, but does not establish fabric composition or an exact style identifier.
3. Review suggestions, confirm the category and choose only the properties which apply to your item. Expand the relevant property groups before saving.

## Research a product

From the garment editor choose **Research product / import URL**. Select **Offline text**, **Direct manufacturer URL**, or an eligible configured search provider. Direct URL accepts public HTTPS pages whose access policy and structured data support retrieval. For example, the Columbia Hart Mountain II Half-Zip style 1411621 lists 60% cotton / 40% polyester sueded fleece and 280 gsm. Review the exact product and source before applying properties.

SearXNG requires a user-configured HTTPS JSON search endpoint. OpenAI web search requires a personal API key and compatible research model; choose the official manufacturer candidate for independent retrieval. Gemini Google Search has a separate model configuration and only displays the grounded response with Google search suggestions. Gemini grounding cannot automatically populate the wardrobe from those links. Configure automatic fallback only with destinations you are willing to authorize. Each route is attempted at most once.

## Optional AI recognition

In **Settings → AI Intelligence Center**, enable the optional route of your choice, review provider terms, and configure your own key and a supported garment model. `gemini-3.5-flash-lite` passed live text and image tests in WearCast. Choose a current compatible OpenAI Responses model with image and structured-output support. Discovered model IDs can be stale or restricted. Model selection for research is separate from recognition.

In the garment editor, select **Optional AI recognition**, enter your description or select up to three views of the same garment. Review the destination and possible charges before authorizing. Recognized properties are suggestions, with separate field source labels. Settings → AI Intelligence Center → Recognition diagnostics lets you test without saving a wardrobe item.

## Troubleshooting

- Authentication failure: verify the personal API key and project access in your provider account.
- Model unavailable: check the current model catalog, capability and deprecation status. Model-list access can succeed even when inference access fails.
- Invalid request: check compatible input and structured-output support.
- Rate limit: wait for the provider's limit to reset before manually trying again. Quota exhaustion requires checking project/model/tool allowances. A generic HTTP 429 can be ambiguous.
- Billing restriction: review your own account's API billing and eligibility. Gemini Google Search requires an eligible paid API tier for API use. It may return HTTP 429 even when Gemini text and image recognition work.
- No published specifications: use the free local text workflow or enter verified manufacturer information yourself.

No cloud account is required for the core wardrobe, clothing or weather functionality. See [privacy and AI](PRIVACY_AND_AI.md) and [release notes](RELEASE_NOTES_1.6.3.md).
