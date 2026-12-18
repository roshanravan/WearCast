"""Bounded public-data audit of existing WearCast providers. No user coordinates or credentials."""
import csv
import json
import math
from pathlib import Path
from urllib.parse import urlencode
from urllib.request import Request, urlopen
from urllib.error import HTTPError, URLError
from datetime import datetime, timezone

ROOT = Path(__file__).resolve().parents[1]
MATRIX = ROOT / 'docs/development/advanced-weather-intelligence/DATA_FIELD_MATRIX.csv'
MODEL_IDS = {'best':None, 'ecmwf':'ecmwf_ifs025', 'gfs':'ncep_gfs_global', 'hrrr':'ncep_hrrr_conus', 'icon':'icon_global', 'gem':'cmc_gem_gdps', 'jma':'jma_gsm', 'arpege':'meteofrance_arpege_world', 'ukmo':'ukmo_global_deterministic_10km'}
PLACES = {'New York':(40.71,-74.01),'Oslo':(59.91,10.75),'Sydney':(-33.87,151.21),'Tromso':(69.65,18.96),'Quito':(-0.18,-78.47),'San Juan':(18.47,-66.11)}
CORE = 'temperature_2m,apparent_temperature,relative_humidity_2m,precipitation_probability,precipitation,weather_code,wind_speed_10m,uv_index,wind_gusts_10m,wind_direction_10m,visibility,dew_point_2m,snow_depth,freezing_level_height,is_day'
OPTIONAL = 'pressure_msl,surface_pressure,cloud_cover,cloud_cover_low,cloud_cover_mid,cloud_cover_high,rain,showers,snowfall,shortwave_radiation,direct_radiation,diffuse_radiation,uv_index_clear_sky,sunshine_duration,snowfall_height,cape,wind_speed_80m,wind_speed_120m,wind_speed_180m,wind_direction_80m,wind_direction_120m,wind_direction_180m'
AIR = 'us_aqi,european_aqi,pm2_5,pm10,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone,dust,aerosol_optical_depth,carbon_dioxide,methane,ammonia,alder_pollen,birch_pollen,grass_pollen,mugwort_pollen,olive_pollen,ragweed_pollen'

def fetch(url):
    try:
        req = Request(url, headers={'User-Agent':'WearCast capability audit (https://github.com/roshanravan/WearCast/issues)', 'Accept':'application/json'})
        with urlopen(req, timeout=12) as response:
            return json.load(response), str(response.status)
    except HTTPError as error:
        return {}, f'HTTP {error.code}'
    except (URLError, TimeoutError, ValueError) as error:
        return {}, type(error).__name__

def om(model, city, optional):
    lat, lon = PLACES[city]
    args = {'latitude':lat,'longitude':lon,'timezone':'auto','timeformat':'unixtime','forecast_days':1,'hourly':','.join(key for key in OPTIONAL.split(',') if key != 'snowfall_height' or model in (None,'icon_global')) if optional else CORE}
    if model: args['models'] = model
    if not optional: args['daily'] = 'sunrise,sunset'
    return fetch('https://api.open-meteo.com/v1/forecast?' + urlencode(args))

def air(city):
    lat, lon = PLACES[city]
    return fetch('https://air-quality-api.open-meteo.com/v1/air-quality?' + urlencode({'latitude':lat,'longitude':lon,'current':AIR,'timeformat':'unixtime'}))

def readings(raw):
    result = {}
    for section in ('current','hourly','daily'):
        values = raw.get(section, {})
        units = raw.get(section+'_units', {})
        for name, values_list in values.items():
            if name == 'time': continue
            items = values_list if isinstance(values_list,list) else [values_list]
            valid = [i for i in items if isinstance(i,(int,float)) and math.isfinite(i)]
            result[name] = (units.get(name,''), str(values.get('time',''))[:80], f'{len(valid)}/{len(items)} finite')
    return result

def main():
    source = list(csv.DictReader(MATRIX.open(encoding='utf-8-sig')))
    runs = []
    for choice, model in MODEL_IDS.items():
        city = 'New York'
        for optional in (False,True):
            data, status = om(model,city,optional)
            runs.append((choice,city,'forecast optional' if optional else 'forecast core',status,readings(data)))
            print(choice, city, optional, status, flush=True)
    for city in ('Oslo','Sydney','Tromso','Quito','San Juan'):
        data,status = om(None,city,True)
        runs.append(('best',city,'forecast optional',status,readings(data)))
        print('best',city,status,flush=True)
    for city in ('New York','Oslo','Sydney'):
        data,status = air(city)
        runs.append(('cams',city,'air quality',status,readings(data)))
        print('cams',city,status,flush=True)
    for city in ('New York','San Juan'):
        lat,lon=PLACES[city]
        data,status=fetch(f'https://api.weather.gov/points/{lat},{lon}')
        props=data.get('properties',{})
        raw_url=props.get('forecastGridData','')
        grid,status=fetch(raw_url) if raw_url.startswith('https://api.weather.gov/gridpoints/') else ({},status)
        values={}
        for name,field in grid.get('properties',{}).items():
            if not isinstance(field,dict) or 'values' not in field: continue
            samples=field['values']
            valid=sum(isinstance(x.get('value'),(int,float)) for x in samples)
            values[name]=(field.get('uom',''),samples[0].get('validTime','') if samples else '',f'{valid}/{len(samples)} numeric')
        runs.append(('nws',city,'raw grid forecast',status,values))
        print('nws',city,status,flush=True)
    date=datetime.now(timezone.utc).isoformat()
    target=ROOT/'docs/V1.6.6_PROVIDER_CAPABILITIES.csv'
    with target.open('w',newline='',encoding='utf-8') as stream:
        writer=csv.writer(stream)
        writer.writerow(['field_id','provider_choice','public_city','endpoint_group','requested_or_documented_field','returned_unit','sample_time','response','evidence','audit_utc'])
        for row in source:
            for choice,city,endpoint,status,values in runs:
                mapping=row['nws'] if choice=='nws' else row['open_meteo']
                mapping_names = {name.strip() for name in mapping.split(';')}
                keys=[name for name in values if name in mapping_names or ('AQ:'+name) in mapping_names]
                if keys:
                    for key in keys:
                        unit,stamp,evidence=values[key]
                        writer.writerow([row['id'],choice,city,endpoint,key,unit,stamp,status,evidence,date])
                else:
                    writer.writerow([row['id'],choice,city,endpoint,mapping,'','',status,'Not established by this sample; documented mapping or derived field',date])
    print('Wrote',target,flush=True)

if __name__=='__main__': main()
