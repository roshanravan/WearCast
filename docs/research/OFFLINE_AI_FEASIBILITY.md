# Offline garment recognition feasibility

Research date: **December 10, 2026**. This is a controlled baseline and design assessment. No Android model, hardware or resource benchmark was performed.

## Isolated probe

A NumPy nearest-prototype script ran against the Zalando Fashion-MNIST test files. The official project publishes Fashion-MNIST under MIT terms. The repository holds the script and aggregate metrics only. It contains no derived weights, photos or downloaded images. The dataset contains centered 28 × 28 grayscale fashion thumbnails. It differs from household phone photos in lighting, viewpoints, clutter, garments being worn and available categories. [Dataset and downloads](https://github.com/zalandoresearch/fashion-mnist) · [MIT license](https://github.com/zalandoresearch/fashion-mnist/blob/master/LICENSE)

The probe uses 14 × 14 pooled normalized features and eight class-average templates. There were 1,920 source thumbnails for templates, 1,200 separate calibration examples and 2,000 evaluation examples. The test includes 1,600 known-class examples, with 400 dresses/sandals treated as held-out categories. Thresholds were selected only on calibration, using the mean of correct accepted known rate and held-out rejection rate. This is a local partition of one dataset, not a comparison with leaderboard models trained on the official training split. Similarity scores are not probabilities.

| Metric | Measured result |
| --- | --- |
| Known-class top-1 without rejection | 71.81% of 1,600 |
| Known samples accepted | 50.25%, or 804 of 1,600 |
| Accuracy among accepted known samples | 73.63%, or 592 of 804 |
| Wrong labels among accepted known samples | 212 |
| Held-out samples rejected | 95.5%, or 382 of 400 |
| Prototype weights | 6,272 bytes of raw float32 weights, with 784 bytes per feature vector |
| Host CPU latency | 0.0097 ms median and 0.0101 ms p95 for already-loaded thumbnails on this Windows/AMD64 execution; excludes camera, decode and storage. |

The prototype weight count excludes Python, NumPy, working arrays and packaging. The timing is not an Android latency or battery estimate. [Runnable probe](wardrobe-prototype/recognition_probe.py) · [Per-class results and source hashes](wardrobe-prototype/results.json)

| Evaluated class | Correct / accepted | Practical finding |
| --- | ---: | --- |
| T-shirt/top | 121 / 130 | Nine accepted tops were called shirts. |
| Trouser | 129 / 132 | The small thumbnail task separated most trousers. |
| Pullover | 89 / 131 | Mislabels included coats and shirts. |
| Coat | 78 / 143 | Pullover and shirt mistakes were frequent. |
| Shirt | 30 / 121 | Most accepted shirts were labeled as other layers. |
| Sneaker | 61 / 61 | High precision among accepted examples, with 139 of 200 unaccepted. |
| Bag | 19 / 20 | Coverage was low. The class does not establish backpack-specific accuracy. |
| Ankle boot | 65 / 66 | This does not establish hiking boot suitability. |
| Held-out dress / sandal | 15 / 3 accepted incorrectly | Most held-out examples were rejected, with 18 remaining errors. |

The probe supports testing a coarse category suggestion with abstention. It does not support using thumbnail similarity for production classification. Thermal base layers, fleece versus sweater, rain shells versus other jackets, shorts, gloves, hats, cycling apparel, hiking equipment, helmets and dedicated backpacks have no verified class-specific results. Neither OCR nor barcode recognition was run. No Android RAM, camera latency, package-size delta, GPU/NPU acceleration, battery drain or sustained thermal results are available.

## Practical Android benchmark before any AI rollout

1. Acquire opt-in or appropriately licensed household photos. Capture shirts, thermal tops, sweaters, fleece, jackets, rain shells, trousers, shorts, shoes, boots, gloves, hats, cycling garments, hiking gear, helmets and backpacks. Include unknown and non-clothing items. Use original different garments per split, multiple devices and varied lighting, backgrounds, folds and subjects. Document data redistribution and consent.
2. Compare manual Quick Add, a general model, and a compact classifier trained or fine-tuned on cleared data. Use a predefined coarse label map and permit “unknown.” Separate train, calibrate and test by item, photographer and household. Report per-class precision/recall with sample sizes, accepted accuracy at coverage, unknown rejection and risk-class errors. A photograph can only propose category, style or color.
3. Measure correction time and total task time including camera, edit and confirm. Benchmark cold and warm device runs, camera-to-suggestion median and p95, model/APK/ABI sizes, app process RSS, battery and thermal behavior. Include an Android 10 device, a recent low/mid-tier device and a current high-end device. Run offline and on a no-GMS device.
4. Suggested pilot gates for owner review: median correction time below manual entry, at least 90% accepted precision on intended classes, at least 90% rejection on held-out items at useful coverage, and no unsupported technical property shown as verified. Record confidence intervals and allow per-class deactivation. Suggested budgets: up to 8 MB for an optional compact model download and under 700 ms warm on selected mid-tier hardware. These are candidate targets, not measured outcomes.
5. For OCR, score exact fields and user correction time for fiber percentages, units, scripts, care instructions and overlapping labels. Keep barcode parsing separate from product lookups. Evaluate Play, F-Droid and GitHub packaging and verify licenses for each exact runtime and model revision.

## Reproduce locally

Use Python 3 and NumPy. Download the two official Fashion-MNIST test gzip files from the maintainers, verify their hashes in the results file, then pass their paths as arguments to `wardrobe-prototype/recognition_probe.py`. Wall-clock results vary by machine, while the seeded split and classification outcomes are deterministic for the tested environment. There is no application Gradle dependency or network behavior in the probe.
