"""Audit and report all v1.6.8 identities, families and metadata against the public v1.6.7 tag."""
import csv, json, subprocess
from pathlib import Path
from collections import Counter, defaultdict

asset=Path('app/src/main/assets/catalog.json')
old=json.loads(subprocess.check_output(['git','show','v1.6.7:'+asset.as_posix()]))
new=json.loads(asset.read_bytes())
assert old['schema']==new['schema']==1
baseline={r['id']:r for r in old['items']}; candidate={r['id']:r for r in new['items']}
assert len(baseline)==len(candidate)==797 and baseline.keys()==candidate.keys()
functional=['insulation','breathability','moisture','wind','water','layering','intensity','exposure','weather','uv','upf','quick_drying','reflectivity','traction']
rows=[];families=defaultdict(list);changed=[];cold=[];names=defaultdict(set)
for key,before in baseline.items():
    after=candidate[key];style=after.get('style',{});ref=after['refinement'];prev_style=before.get('style',{});prev_ref=before['refinement'];families[ref['family']].append(key)
    assert all(after[k]==v for k,v in before.items() if k not in ('style','refinement')),key
    assert all(style[k]==v for k,v in prev_style.items() if k not in ('slots','aliases')),key
    assert set(prev_style.get('aliases',[]))<=set(style.get('aliases',[])),key
    assert ref['family']==prev_ref['family'] and ref['aesthetics']==prev_ref['aesthetics'],key
    if style:assert set(style['slots'])==set(ref['slots']),key
    assert set(ref.get('covered_regions',[]))<=set(['neckline','shoulders','upper_arms','forearms','midriff','upper_back','lower_back','pelvis','upper_thighs','lower_thighs','knees','calves','ankles','feet','head_hair']),key
    for label in [after['name'],*style.get('aliases',[])]:names[label.casefold()].add(key)
    edits=[]
    if style.get('slots')!=prev_style.get('slots'):edits.append('corrected semantic layer')
    if ref.get('display_names'):edits.append('presentation-specific display terminology')
    if style.get('aliases')!=prev_style.get('aliases'):edits.append('expanded recognition aliases')
    if ref.get('covered_regions')!=prev_ref.get('covered_regions'):edits.append('reviewed generic-cut coverage')
    for target in ref.get('ordinary_cold_equivalents',[]):
        base=candidate[target];bs=base['style'];assert after['role']==base['role']=='COMFORT' and after['category']==base['category'];assert style['slots']==bs['slots'] and style['weight']==bs['weight'] and set(bs['season'])<=set(style['season']);assert not any(base.get(f) or after.get(f) for f in functional if f!='layering');assert not after['uses'];cold.append((key,target));edits.append('ordinary seasonal counterpart; no thermal claim')
    if edits:changed.append(key)
    fields={k:after.get(k) for k in functional if after.get(k) is not None}
    rows.append([key,after['name'],style.get('affinity','unknown'),ref['family'],after['category'],after['role'],'|'.join(ref['slots']) or 'unknown','|'.join(style.get('season',[])) or 'unknown',style.get('weight','unknown'),'|'.join(ref.get('covered_regions',[])) or 'unknown','|'.join(style.get('material_hints',[])) or 'unknown','|'.join(style.get('styles',[])),'|'.join(ref['aesthetics']),'|'.join(after['uses']),json.dumps(fields,ensure_ascii=False),'|'.join(ref.get('ordinary_cold_equivalents',[])),json.dumps(ref.get('display_names',{}),ensure_ascii=False),'|'.join(style.get('aliases',[])), ' | '.join(dict.fromkeys(edits)) or 'retained; no new unsupported property inferred'])
assert len(families)==101
with open('docs/V1.6.8_CATALOG_AUDIT.csv','w',encoding='utf8',newline='') as f:
    csv.writer(f,lineterminator='\n').writerows([['id','name','affinity','family','category','priority','semantic_slots','seasons','nominal_weight','positive_generic_coverage','possible_materials','styles','aesthetics','activity_uses','known_legacy_properties','reviewed_ordinary_equivalents','display_names','aliases','decision'],*rows])
with open('docs/V1.6.8_FAMILY_AUDIT.csv','w',encoding='utf8',newline='') as f:
    csv.writer(f,lineterminator='\n').writerows([['family','record_count','catalog_ids','equivalence_rule'],*((key,len(ids),'|'.join(ids),'Organizational only; only explicit ordinary cut counterparts may substitute') for key,ids in sorted(families.items()))])
summary={'records':len(candidate),'families':len(families),'changed_records':changed,'reviewed_ordinary_pairs':len(cold),'positive_generic_coverage_records':sum(bool(i['refinement'].get('covered_regions')) for i in candidate.values()),'affinities':dict(Counter(i.get('style',{}).get('affinity','unknown') for i in candidate.values())),'categories':dict(Counter(i['category'] for i in candidate.values())),'roles':dict(Counter(i['role'] for i in candidate.values())),'name_collisions':{k:sorted(v) for k,v in sorted(names.items()) if len(v)>1},'all_functional_properties_preserved':True}
Path('docs/V1.6.8_CATALOG_SUMMARY.json').write_text(json.dumps(summary,indent=2,ensure_ascii=False)+'\n',encoding='utf8');print(json.dumps(summary,indent=2,ensure_ascii=False))
