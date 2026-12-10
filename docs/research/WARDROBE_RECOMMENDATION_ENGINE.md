# Personalized recommendation engine

Research date: **December 10, 2026**. Design only.

## Contract

Keep the existing weather, activity and sensitivity engine in charge of generic item requirements. Convert its selected item types into named slots with stable IDs and role metadata. A local matcher fills those slots for the current profile, or preserves the generic suggestion with a message such as “Rain shell · wardrobe gap.” The generic engine continues to work when the wardrobe is empty, disabled or unavailable.

```mermaid
flowchart LR
    A[Weather, activity and comfort] --> B[Existing recommendation rules]
    B --> C[Generic slots and preparation advice]
    D[Owned items and availability] --> E[Deterministic matching]
    C --> E
    E --> F[Owned items with reasons]
    E --> G[Generic wardrobe gaps]
    C --> H[Generic mode when wardrobe is off]
```

## Matching policy

1. **Hard filters.** Match only the chosen profile, item category/layer, valid activity compatibility and READY availability. Prevent one item from filling two incompatible slots. Never drop an essential item because no suitable owned entry exists.
2. **Evidence gates.** A technical requirement must be supported by an eligible user-confirmed field or a suitable catalog default the user confirmed for that item. An ambiguous photograph or label text can suggest a candidate, but cannot satisfy a confirmed waterproofing, PPE or protective equipment requirement.
3. **Rank predictable choices.** Use exact confirmed template match first, then approved same-category substitutes. Rank activity compatibility, suitable properties, fit preference and favorites. Apply an optional bounded comfort adjustment below the hard gates. Resolve ties by stable IDs. Return explicit reasons and evidence provenance.
4. **Choose coherent slots.** Begin with essential gear and higher-confidence matches, with no repeated item unless rules explicitly permit reuse. Test against a simple maximum-weight matching variant if greedy assignment causes wrong layers. Do not treat a garment with a hood as both jacket and hat by default.
5. **Show gaps honestly.** If the only hiking boots are in laundry, keep the generic boot advice and show why the owned pair is unavailable. If rain protection is needed and the only jacket has unknown water resistance, present it as an uncertain choice and retain the generic waterproof-shell gap.
6. **Preserve advisory semantics.** Weather freshness, official warnings where available, preparation guidance and missing data remain separate from item matching. An assembled outfit does not make adverse conditions safe.

### Example

The existing Cycling / Road recommendation asks for a cycling helmet, wind-resistant outerwear and lights. An owned helmet linked to the cycling template fills the helmet slot, and the laundry jacket is skipped. A favorite jacket with no wind-resistance evidence appears under “Possible alternative” only. The output keeps the wind layer and front/rear lights as generic gaps if no eligible item exists. On a wet hike, a confirmed rain shell can replace the generic shell name, while footwear guidance and terrain caveats stay visible.

### Comfort feedback

Start with an explicit “Too cold,” “Comfortable” or “Too warm” response tied to a coarse context and the consciously selected outfit. Keep it device-local and optional. A later adjustment can prefer a nearby warmer/cooler option after repeated consistent signals in the same activity/exertion bands. Bound the change, show the reason, support reset and keep members of a family isolated. Avoid learning from garment photos, precise locations, absent feedback or one-off ratings. Never change official-warning logic, PPE or protective gear through learned preferences.

Test matcher determinism, household/profile isolation, availability, catalog updates, no-owned-item behavior, duplicate garments, uncertain technical properties, negative preferences and stale forecasts. Compare existing generic-mode snapshots before any rollout. No generative model is required in the recommendation path.
