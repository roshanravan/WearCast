# AI opportunities and delivery priorities

Research date: **December 10, 2026**. Estimates are engineering judgments. No on-device or hosted generative API benchmark was conducted.

| Opportunity | Default approach | Where AI could earn a place | Proposed stage |
| --- | --- | --- | --- |
| Categorization | Quick Add and stable category aliases | Suggest labels on difficult photos and propose regions, with abstention | v1.6 pilot |
| Natural-language wardrobe search | SQLite FTS, synonyms, tags and filters | Optional local embeddings only if queries regularly fail lexical retrieval | v1.6 lexical, later AI |
| Outfit creation | Deterministic compatibility and availability solver | Optional ideas after safety and wardrobe filtering. Generative output never controls the rules. | v1.5 deterministic |
| Color coordination | User colors and simple palettes | Optional color extraction after segmentation; lighting shifts perceived color | v1.6 |
| Comfort | Explicit feedback and bounded deterministic adjustments | Lightweight local learning if controlled testing improves acceptance | v1.6+ |
| Duplicate detection | ID, normalized fields and hashes | Optional on-device image similarity, with user-confirmed suggestions | v1.5 exact detection |
| Outdoor equipment checklists | Existing catalog roles, activities and gaps | AI may help draft descriptions, but cannot remove essentials | v1.5 deterministic |
| Travel packing | Outfit coverage across dates, planned activity and laundry | Natural-language plan parsing after the checklist and input preview are reliable | v1.6+ |
| Seasonal organization | Filters and rule-based tags | Local suggestions only after users can override season and climate assumptions | v1.6 |
| Natural-language activity planning | Structured inputs and dictionaries for durations, dates and exertion | Offline structured extraction with user confirmation if more convenient | Later |
| Voice | Optional on-device microphone session, editable transcript | Local speech recognition if accessible and available; no always-on listener | Later pilot |
| Clothing care | Confirmed label symbols/text and product instructions | OCR aids transcription; generated care advice cannot override label evidence | v1.6 OCR pilot |
| Wardrobe gaps | Deterministic unmatched slots with reasons | No clear value from generative AI | v1.5 |
| Personalized explanations | Fixed messages from matching reasons and evidence state | Optional language rewrite only after factual parity checks | v1.5 templates |

Prototype evidence is limited to the [offline thumbnail probe](OFFLINE_AI_FEASIBILITY.md). Retention and usage policies can change. Any model integration must have a manual alternative, independent rights review and a measurable user benefit. [Technology and cost comparison](AI_TECHNOLOGY_COMPARISON.csv)
