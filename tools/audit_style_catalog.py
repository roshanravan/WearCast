"""Verify the additive 1.6.5 migration against the owner-approved source revision."""
import csv
import json
import subprocess
from collections import Counter, defaultdict
from pathlib import Path

baseline = "6d39c715f93f87fb3ba271cc9096119040e6646a"
path = Path("app/src/main/assets/catalog.json")
before = json.loads(subprocess.check_output(["git", "show", f"{baseline}:{path.as_posix()}"]))
after = json.loads(path.read_text())
rows = after["items"]
assert before["schema"] == after["schema"] == 1
assert len(before["items"]) == 314 and len(rows) == len({r["id"] for r in rows}) == 797
for old, new in zip(before["items"], rows):
    assert all(new[key] == value for key, value in old.items()), old["id"]
ids = {x["id"] for x in rows}
sources = {r["id"] for file in Path("docs/development/personal-style-comfort").glob("*.csv")
           for r in csv.DictReader(file.open())}
mapping = list(csv.DictReader(open("docs/STYLE_MAPPING.csv")))
assert {r["source"] for r in mapping[:505]} == sources
assert all(r["canonical"] in ids for r in mapping)
assert Counter(r["decision"] for r in mapping) == {
    "enrich": 25, "add": 476, "merge synonym or variant": 4, "expand": 7}
assert sum("style" in r for r in rows[:314]) == 25
names = defaultdict(set)
for row in rows:
    data = row.get("style", {})
    if row.get("styleOnly"):
        assert not row["uses"] and row["role"] == "COMFORT" and data
        assert not any(row.get(k) for k in ["insulation","water","wind","upf","traction","reflectivity"])
    if data:
        assert data["affinity"] in {"men","women","all"}
        assert data["season"] and set(data["season"]) <= {"winter","spring","summer","autumn"}
        assert data["slots"] and data["styles"]
        if len(data["slots"]) > 1:
            assert row["category"] == "BASE", row["id"]
    for label in [row["name"], *data.get("aliases", [])]:
        names[label.casefold()].add(row["id"])
overlaps = {key: values for key, values in names.items() if len(values) > 1}
assert len(overlaps) == 5 and all(sum(k.startswith("moto-") for k in values) == 1 for values in overlaps.values())
print("Preserved all baseline fields and IDs. Mapped all 505 seeds.",len(rows),"items.")
print("Shared display names:", sorted(overlaps))
print("Categories:",Counter(r["category"] for r in rows))
print("Style tags:",Counter(tag for r in rows for tag in r.get("style",{}).get("styles",[])))
