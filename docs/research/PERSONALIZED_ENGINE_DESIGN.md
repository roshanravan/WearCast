# Deterministic personalized engine design

Research date: **December 10, 2026**. Supplements the [wardrobe matching contract](WARDROBE_RECOMMENDATION_ENGINE.md).

## Inputs, policy and explanation

1. Existing weather and activity code produces required slots and advisory context using the selected forecast, valid time, duration, activity and sensitivity. A compatible v1.4 source comparison may supply explicit disagreement and completeness later. Never assume the strongest or weakest model is correct, and never aggregate incompatible or unlabelled forecast data.
2. For forecast uncertainty, retain the base generic requirement and optional contingency protection. For example, materially differing rain guidance can add a separate carry-shell slot when existing rules permit. If information is stale or missing, display the limitation and keep essentials. Do not convert uncertainty into an incorrect property constraint or treat agreement as safety.
3. Gather profile-owned items, evidence quality, compatible layer/category, preferences and READY status. Exclude unknown technical matches from verified protective slots. Keep template, measured/confirmed values and catalog defaults provenance visible.
4. Select a deterministic nonconflicting assignment. Use lexicographic priority: fill an essential slot when verifiably eligible, maximize coverage of suitable slots, apply known fit/comfort preferences, then favorite and stable-ID tie-break. A matrix assignment is useful for interchangeable mid/outer garments after profile filtering. Prefer a simple deterministic approach until conflicts justify the optimizer.
5. Produce owned-item choices, conditionally suitable alternatives, generic wardrobe gaps and explicit reasons. Include the catalog item ID, owned item ID where eligible, evidence and notes. Preview a changed or out-of-stock choice before modifying a saved outfit. No background AI uploads or external recommendation dependency.

### Technical evidence and local learning

Use observed color and pattern for aesthetic preferences only. The data model stores source and confirmation separately, so an accepted category cannot imply a garment rating. Deterministic comfort feedback can adjust the tie-breaker in a narrow profile and context window. Prototype a regularized local preference score later only if blinded comparisons show benefit over explicit rules. Allow reset, skip and exclusion of individual notes. Do not use preference learning to de-rank protective equipment.

### Acceptance scenarios

- A waterproof jacket in laundry leaves the shell gap visible, with a generic rain shell and an explanation.
- An uncertain forecast and a confirmed shell allow “Carry your navy shell if rain develops,” rather than claiming certainty or that the outfit is safe.
- If two family profiles own identical helmet models, the matcher scopes IDs and availability to the chosen profile.
- With wardrobe disabled, database unavailable or no suitable items, the weather and activity engines still return their existing generic outputs. Widgets have no AI or photo dependency.
- Test exact and substitute matches, conflicting overrides, archived items, competing slots, unit handling, DST, missing weather and future catalog alias migration.
