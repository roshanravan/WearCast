import json, subprocess, datetime, pathlib, urllib.request, urllib.parse, csv, os
root=pathlib.Path('.').resolve(); stdlib=next(root.glob('.gradle/caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.0.21/*/*.jar'))
cp=str(root/'app/build/tmp/kotlin-classes/githubRelease')+os.pathsep+str(stdlib)
cases=[('New York',40.71,-74.01,'America/New_York','2026-12-18',-5),('Sydney',-33.87,151.21,'Australia/Sydney','2026-06-21',10),('Quito',-0.18,-78.47,'America/Guayaquil','2026-03-20',-5),('Longyearbyen',78.22,15.65,'Arctic/Longyearbyen','2026-12-18',1),('New York DST start',40.71,-74.01,'America/New_York','2026-03-08',-4),('New York DST end',40.71,-74.01,'America/New_York','2026-11-01',-5),('Oslo leap day',59.91,10.75,'Europe/Oslo','2024-02-29',1)]
records=[]
for name,lat,lon,zone,date,tz in cases:
 url='https://aa.usno.navy.mil/api/rstt/oneday?'+urllib.parse.urlencode({'date':date,'coords':f'{lat},{lon}','tz':tz})
 try:
  with urllib.request.urlopen(url,timeout=15) as response: ref=json.load(response)['properties']['data']
 except Exception as error:
  print(name,'reference unavailable',type(error).__name__,flush=True);continue
 proc=subprocess.check_output(['java','-cp',cp,str(root/'tools/AstronomyReference.java'),str(lat),str(lon),zone,date],text=True,timeout=20)
 actual=dict(x.split('=',1) for x in proc.splitlines() if '=' in x)
 comparisons=[]
 for body,items in [('sun',ref.get('sundata',[])),('moon',ref.get('moondata',[]))]:
  keys={('sun','Rise'):'astro_sunrise_epoch',('sun','Set'):'astro_sunset_epoch',('sun','Begin Civil Twilight'):'civil_dawn_epoch',('sun','End Civil Twilight'):'civil_dusk_epoch',('sun','Upper Transit'):'solar_noon_epoch',('moon','Rise'):'moonrise_epoch',('moon','Set'):'moonset_epoch'}
  for row in items:
   key=keys.get((body,row.get('phen')));value=row.get('time','')
   if not key or not isinstance(value,str) or ':' not in value: continue
   try: expected=datetime.datetime.fromisoformat(date+'T'+value).replace(tzinfo=datetime.timezone(datetime.timedelta(hours=tz))).timestamp()
   except ValueError: continue
   measured=actual.get(key);delta=abs(int(measured)-expected)/60 if measured is not None else None
   comparisons.append({'field':key,'usno_local':value,'expected_epoch':int(expected),'wearcast_epoch':measured,'difference_minutes':delta,'within_tolerance':delta is not None and delta <= (4 if body=='moon' else 2)})
 records.append({'case':name,'date':date,'zone':zone,'public_reference':url,'reference':ref,'computed':actual,'comparisons':comparisons})
 print(name,[(x['field'],round(x['difference_minutes'],2) if x['difference_minutes'] is not None else 'missing') for x in comparisons], 'runtime',actual.get('elapsed_ms'),flush=True)
path=root/'docs/V1.6.6_ASTRONOMY_REFERENCE.json';path.write_text(json.dumps(records,indent=2),encoding='utf-8');print('records',len(records), 'comparisons',sum(len(x['comparisons']) for x in records))
