"""Apply reviewed v1.6.7 metadata to the existing schema-1 catalog; idempotent."""
import csv
import json
from collections import Counter
from pathlib import Path

ROOT = Path("docs/development/clothing-catalog-refinement")
PACK = ROOT / "research-pack"
ASSET = Path("app/src/main/assets/catalog.json")

def rows(name):
    with (PACK / name).open(encoding="utf-8", newline="") as file:
        return list(csv.DictReader(file))

# Visual associations use explicit cut/design words. They describe possible looks,
# never actual material, color, thermal equivalence or certified protection.
CUES = {
    "goth": ("leather-look", "long-wool-skirt", "high-neck", "turtleneck", "lace-up-casual-boots"),
    "nerd_geek": ("oxford", "pleated-trousers", "polo", "cardigan"),
    "glam": ("satin", "cocktail", "gown", "silk-blouse", "patent-leather"),
    "punk": ("denim-cutoff", "leather-look", "denim-mini", "lace-up-casual-boots", "biker-style"),
    "grunge": ("flannel", "relaxed-jeans", "denim-cutoff", "oversized-hoodie", "lace-up-casual-boots"),
    "techwear": ("cargo", "utility", "joggers", "softshell"),
    "old_money": ("chinos", "dress-trousers", "linen-trousers", "loafers", "oxford", "polo", "tailored", "cashmere"),
    "bohemian": ("palazzo", "maxi", "tiered", "wrap-skirt", "tunic"),
    "rocker_metalhead": ("leather-look", "denim-cutoff", "lace-up-casual-boots", "biker-style"),
    "minimalist": ("crew-neck", "v-neck", "chinos", "straight-leg", "fitted-t-shirt", "breathable-everyday-shirt"),
    "retro_vintage": ("bootcut", "flared", "high-rise", "corduroy", "pleated", "wrap-dress", "pedal-pushers"),
    "gorpcore": ("cargo", "utility", "fleece", "hiking", "trail"),
    "dark_academia": ("pleated", "corduroy", "oxford", "loafers", "waistcoat", "turtleneck"),
    "preppy": ("pleated", "chinos", "polo", "oxford", "loafers", "tennis-skort"),
    "sporty": ("joggers", "track-pants", "sneakers", "tennis-skort", "performance-t-shirt"),
    "athleisure": ("joggers", "track-pants", "stretch-leggings", "sweatshirt", "performance-t-shirt"),
    "romantic_aesthetic": ("fit-and-flare", "wrap-dress", "tiered-dress", "puff-sleeve", "silk-blouse", "satin-blouse"),
    "cottagecore": ("smocked", "tiered", "puff-sleeve", "cardigan"),
    "western": ("bootcut", "denim-shirt", "denim-jacket"),
    "military_inspired": ("cargo", "utility"),
    "hip_hop": ("wide-leg", "cargo", "track-pants", "sneakers", "oversized"),
    "k_fashion": ("pleated", "wide-leg", "longline-cardigan", "oversized-hoodie"),
    "y2k": ("wide-leg", "bootcut", "mini-skirt", "crop-top", "cropped-cardigan"),
    "steampunk": ("lace-up-casual-boots", "high-neck", "turtleneck", "waistcoat"),
    "biker": ("leather-look", "lace-up-casual-boots", "biker-style"),
}
LEGACY = {"classic":"classic_elegant", "business_casual":"business_casual", "business_formal":"formal", "streetwear":"streetwear", "resort":"resort_beach", "traditional":"traditional"}

def build():
    root = json.loads(ASSET.read_text(encoding="utf-8"))
    records = {row["id"]: row for row in root["items"]}
    review = {row["id"]: row for row in rows("CATALOG_REVIEW_797.csv")}
    assert records.keys() == review.keys() and len(records) == 797
    proposed = {row["id"]: set(row["proposed_aesthetic_ids"].split("|")) for row in rows("AESTHETIC_CANDIDATES.csv")}
    notes = {}
    for row in rows("MATERIAL_HINT_REVIEW.csv"):
        notes.setdefault(row["id"], []).append(row["legacy_value"])
    counts = Counter()
    for key, item in records.items():
        row = review[key]
        style = item.get("style", {})
        # Shared family is organizational only, with distinct recorded purpose.
        meta = {"family": row["family_candidate"], "slots": row["proposed_display_slot"].split("|") if row["proposed_display_slot"] != "REVIEW" else [], "aesthetics": []}
        # Positive coverage of explicitly described generic cuts. Unknown elsewhere;
        # product-specific sleeve and hem confirmation overrides this reference.
        torso = {"shoulders", "midriff", "upper_back", "lower_back"}
        arms = {"upper_arms", "forearms"}
        thighs = {"pelvis", "upper_thighs", "lower_thighs"}
        legs = thighs | {"knees", "calves"}
        covered = set()
        if "long-sleeve" in key and "crop" not in key:
            covered |= arms
            if style.get("slots") == ["upper_primary"] or key in {"style-long-sleeve-maxi-dress", "style-loose-sun-tunic"}:
                covered |= torso
        if key in {"style-oxford-button-down", "style-poplin-dress-shirt", "style-summer-blouse"} or "short-sleeve" in key or "crew-neck-t-shirt" in key:
            if "crop" not in key:
                covered |= torso
        if key in {"style-loose-sun-tunic", "style-summer-dress", "style-lightweight-turtleneck"}:
            covered |= torso | arms
        if "high-neck" in key or "turtleneck" in key:
            covered.add("neckline")
        if key in {"style-summer-slacks", "style-linen-trousers", "style-dress-trousers", "style-chinos", "style-lightweight-chinos", "style-summer-dress", "style-long-sleeve-maxi-dress"}:
            covered |= legs
        if "knee-length" in key:
            covered |= thighs
        if key in {"style-ankle-socks", "style-crew-socks", "style-knee-high-socks"}:
            covered |= {"feet", "ankles"}
        if any(term in key for term in ("sneakers", "oxford-shoes", "closed-toe")):
            covered.add("feet")
        if covered:
            meta["covered_regions"] = sorted(covered)
        if key in notes:
            # Preserve legacy values in an explicit guidance list.
            meta["guidance"] = notes[key]
            style["material_hints"] = [hint for hint in style["material_hints"] if hint not in notes[key]]
        if style.get("context") == "everyday" and item["role"] == "COMFORT" and not item["uses"]:
            tags = proposed.get(key, set())
            meta["aesthetics"] = sorted({look for look, terms in CUES.items() if any(term in key for term in terms) and (look in tags or look == "goth")} | {look for look, legacy in LEGACY.items() if look in tags and legacy in style.get("styles", [])})
        # Only certain equivalent regional terms. Existing ambiguous labels retained.
        aliases = {"thermal-top": ["thermal base-layer top", "thermal underwear top"], "thermal-leggings": ["thermal base-layer bottoms", "thermal long johns"], "style-chinos": ["chino trousers"], "style-windbreaker": ["windcheater"], "style-crew-neck-t-shirt": ["crewneck tee"], "style-walking-sneakers": ["walking trainers"]}.get(key, [])
        if aliases and style:
            style["aliases"] = sorted(set(style["aliases"] + aliases))
        item["refinement"] = meta
        counts.update(meta["aesthetics"])
    with (ROOT / "STYLE_MOOD_VOCABULARY.csv").open(encoding="utf-8") as file:
        vocabulary = list(csv.DictReader(file))
    root["style_reference"] = {
        "aesthetics": [{"id": r["id"], "label": r["preferred_label"], "aliases": r["search_aliases"]} for r in vocabulary if r["kind"] == "aesthetic" and counts[r["id"]]],
        "colors": rows("COLOR_FAMILIES.csv"), "palettes": json.loads((PACK / "COLOR_PALETTES.json").read_text())["palettes"],
        "fabrics": rows("FABRIC_REFERENCE_SEED.csv"), "convenience": rows("CONVENIENCE_PREFERENCES.csv")
    }
    ASSET.write_text(json.dumps(root, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"{len(records)} IDs retained; {len(counts)} reviewed visual associations, {sum(counts.values())} garment/look links, {sum(map(len, notes.values()))} guidance notes")
    print(dict(sorted(counts.items())))

if __name__ == "__main__":
    build()
