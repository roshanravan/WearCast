"""Build additive schema-1 style metadata. Re-run against the checked-in asset."""
import csv
import json
from collections import Counter
from pathlib import Path

asset = Path("app/src/main/assets/catalog.json")
root = json.loads(asset.read_text())
items = {i["id"]: i for i in root["items"] if not i.get("styleOnly")}
assert len(items) == 314
seeds = {}
for file in sorted(Path("docs/development/personal-style-comfort").glob("*.csv")):
    for row in csv.DictReader(file.open(encoding="utf8")):
        assert row["id"] not in seeds
        seeds[row["id"]] = row
assert len(seeds) == 505
merge = {
    "style-men-s-shalwar-kameez": "style-salwar-kameez",
    "style-men-s-tailored-suit-trousers": "style-dress-trousers",
    "style-midweight-crewneck-sweatshirt": "style-crewneck-sweatshirt",
    "style-women-s-thermal-base-layer-top": "thermal-top",
}
for source, target in merge.items():
    row = seeds[source]
    seeds[target]["aliases"] += ";" + row["name"] + ";" + row["aliases"]
for slug, name, template in [
    ("loose-sun-tunic", "Loose long-sleeve sun tunic", "lightweight-long-sleeve-sun-shirt"),
    ("summer-slacks", "Relaxed full-length summer slacks", "linen-trousers"),
    ("winter-wrap", "Quilted winter wrap skirt", "women-s-insulated-skirt"),
    ("monsoon-cape", "Ventilated monsoon cape", "rain-poncho"),
    ("transitional-coat", "Unlined spring trench", "trench-coat"),
    ("summer-dress", "Loose long-sleeve summer maxi dress", "sleeveless-linen-dress"),
    ("summer-blouse", "Relaxed summer office blouse", "short-sleeve-blouse"),
]:
    seeds["style-"+slug] = dict(seeds["style-"+template], name=name, aliases="", material_hints="")
mapping = []
for index, (key, row) in enumerate(seeds.items()):
    existing = key in items
    assert existing == (row["operation"] == "enrich_existing")
    mapping.append([key, merge.get(key,key), "merge synonym or variant" if key in merge else
                    "enrich" if existing else "add" if index < 505 else "expand"])
    if key in merge:
        continue
    category = row["category"]
    item = items.setdefault(key, dict(id=key, name=row["name"], category="BASE" if category=="FULL_BODY" else category,
                                      subcategory=row["subcategory"], role="COMFORT", uses=[], styleOnly=True))
    tags = {k: row[k] for k in ("affinity","weight","context")}
    for k in ("slots","styles","aliases","season","material_hints"):
        tags[k] = sorted(set(filter(None,row[k].split(";"))))
    if "component_set" in tags["slots"]:
        tags["material_hints"] = []
    if key in ("style-summer-dress","style-summer-slacks","style-loose-sun-tunic","style-summer-blouse"):
        tags.update(weight="light",season=["summer","spring"])
    if key == "style-transitional-coat":
        tags.update(weight="light_medium",season=["spring","autumn"])
    if key == "style-winter-wrap":
        tags.update(weight="heavy",season=["winter"])
    if existing and item["name"] != row["name"]:
        tags["aliases"].append(row["name"])
    item["style"] = tags
root["items"] = list(items.values())
asset.write_text(json.dumps(root, indent=2, ensure_ascii=False)+"\n")
with open("docs/STYLE_MAPPING.csv","w") as out:
    csv.writer(out,lineterminator="\n").writerows([["source","canonical","decision"],*mapping])
if "style_reference" in root:
    from refine_clothing_catalog import build
    build()
print(len(items),Counter(i["category"] for i in items.values()),Counter(i.get("style",{}).get("affinity") for i in items.values()))
