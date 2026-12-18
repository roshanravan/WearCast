"""Compare frozen baseline/candidate debug builds on one disposable AVD with identical fixture settings."""
import json, statistics, subprocess, time, re, os
from pathlib import Path
from v163_public_discovery import adb, PACKAGE, TEMP


def start():
    adb('shell','am','force-stop',PACKAGE)
    output=adb('shell','am','start','-W','-n',PACKAGE+'/.MainActivity').decode()
    assert 'Status: ok' in output, output
    value=re.search(r'TotalTime:\s*(\d+)',output)
    assert value,output
    return int(value.group(1))


def measure(label, apk, tests):
    adb('install',apk); adb('install',tests)
    date=time.strftime('%Y-%m-%dT%H:%M:%SZ',time.gmtime())
    output=adb('shell','am','instrument','-w','-e','visualFixture','manual','-e','fixtureObservedAt',date,'-e','class','com.wearcast.app.VisualFixtureProbe#seedEmptyDebugEmulator',PACKAGE+'.test/androidx.test.runner.AndroidJUnitRunner').decode()
    assert 'OK (1 test)' in output,output
    # Disable network on both fixtures for identical cache-only launches; no device outside the runner.
    adb('shell','svc','wifi','disable'); adb('shell','svc','data','disable')
    start()
    elapsed=[start() for _ in range(7)]
    time.sleep(2)
    mem=adb('shell','dumpsys','meminfo',PACKAGE).decode()
    m=re.search(r'TOTAL PSS:\s*(\d+)',mem)
    prefs=adb('shell','run-as',PACKAGE,'wc','-c','shared_prefs/MainActivity.xml').decode()
    result={'label':label,'cold_start_ms':elapsed,'median_ms':statistics.median(elapsed),'pss_kib':int(m.group(1)) if m else None,'main_preferences_bytes':int(prefs.split()[0])}
    adb('uninstall',PACKAGE+'.test'); adb('uninstall',PACKAGE)
    print(result,flush=True); return result


base=Path(os.environ['WEARCAST_BASELINE_APKS']); new=Path(os.environ['WEARCAST_CANDIDATE_APKS'])
adb('shell','am','start','-W','-a','android.settings.SETTINGS'); adb('shell','uiautomator','dump','/data/local/tmp/health.xml')
result=[measure(os.environ.get('WEARCAST_BASELINE_LABEL','v1.6.5'),base/'app-github-debug.apk',base/'app-github-debug-androidTest.apk'),measure(os.environ.get('WEARCAST_CANDIDATE_LABEL','v1.6.6'),new/'app-github-debug.apk',new/'app-github-debug-androidTest.apk')]
(TEMP/'weather-performance.json').write_text(json.dumps(result,indent=2),encoding='utf-8')
