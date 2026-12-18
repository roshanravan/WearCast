"""Audit the candidate against the exact approved catalog revision and write review dispositions."""
import csv
import json
import subprocess
from collections import Counter
from pathlib import Path

ROOT = Path('docs/development/clothing-catalog-refinement')
PACK = ROOT / 'research-pack'
ASSET = Path('app/src/main/assets/catalog.json')
BASE = 'ee689ddc3d14e5b72ee71ac99a1152eb1a37987d'
OUT = Path('docs')


def csv_rows(path):
    with path.open(encoding='utf8', newline='') as stream:
        return list(csv.DictReader(stream))


def write(name, header, rows):
    with (OUT / name).open('w', encoding='utf8', newline='') as stream:
        csv.writer(stream, lineterminator='\n').writerows([header, *rows])


baseline = json.loads(subprocess.check_output(['git', 'show', f'{BASE}:{ASSET.as_posix()}']))
current = json.loads(ASSET.read_bytes())
assert baseline['schema'] == current['schema'] == 1
old = {item['id']: item for item in baseline['items']}
new = {item['id']: item for item in current['items']}
assert old.keys() == new.keys() and len(new) == 797
report = []
for key, before in old.items():
    after = new[key]
    assert all(after[k] == v for k, v in before.items() if k != 'style'), key
    orig, updated = before.get('style', {}), after.get('style', {})
    assert all(updated[k] == v for k, v in orig.items() if k not in ('aliases', 'material_hints')), key
    assert set(orig.get('aliases', [])) <= set(updated.get('aliases', [])), key
    refinement = after['refinement']
    assert set(orig.get('material_hints', [])) == set(updated.get('material_hints', [])) | set(refinement.get('guidance', [])), key
    report.append([key, refinement['family'], '|'.join(refinement['slots']) or 'unknown',
                   '|'.join(refinement.get('covered_regions', [])) or 'unknown', '|'.join(refinement['aesthetics']),
                   '|'.join(sorted(set(updated.get('aliases', [])) - set(orig.get('aliases', [])))),
                   '|'.join(refinement.get('guidance', [])), 'retained original ID and functional attributes'])
write('V1.6.7_CATALOG_DISPOSITION.csv', ['id','family','display_slots','positive_generic_coverage','aesthetic_associations','added_aliases','guidance','disposition'], report)
looks = Counter(look for item in new.values() for look in item['refinement']['aesthetics'])
shipped = {entry['id'] for entry in current['style_reference']['aesthetics']}
write('V1.6.7_AESTHETIC_DISPOSITION.csv', ['id','candidate_label','mapped_items','disposition'], [
    [row['id'], row['preferred_label'], looks[row['id']], 'available visual association' if row['id'] in shipped else 'deferred: insufficient distinct reviewed garment mappings']
    for row in csv_rows(ROOT / 'STYLE_MOOD_VOCABULARY.csv') if row['kind'] == 'aesthetic'
])
write('V1.6.7_GAP_DISPOSITION.csv', ['candidate','nearby_ids','decision','reason'], [
    [row['candidate_name'], row['nearby_ids'], 'retain existing type; optional actual garment detail', row['proposal']]
    for row in csv_rows(PACK / 'GAP_CANDIDATE_SEED.csv')
])
summary = dict(baseline=len(old), retained=len(new), new_ids=0, families=len({v['refinement']['family'] for v in new.values()}),
               categories=dict(Counter(i['category'] for i in new.values())), roles=dict(Counter(i['role'] for i in new.values())),
               affinities=dict(Counter(i.get('style', {}).get('affinity', 'unknown') for i in new.values())),
               positive_coverage_records=sum(bool(i['refinement'].get('covered_regions')) for i in new.values()),
               guidance_notes=sum(len(i['refinement'].get('guidance', [])) for i in new.values()), aesthetic_associations=dict(sorted(looks.items())),
               fabrics=len(current['style_reference']['fabrics']), palettes=len(current['style_reference']['palettes']))
(OUT / 'V1.6.7_CATALOG_AUDIT.json').write_text(json.dumps(summary,indent=2)+'\n',encoding='utf8')
print(json.dumps(summary, indent=2))
