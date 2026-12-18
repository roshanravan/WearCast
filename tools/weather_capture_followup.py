"""Additional genuine captures of advanced KWGT and weather values on a synthetic isolated AVD."""
from v163_public_discovery import adb, click, labels, PACKAGE, TEMP
import time,re


def capture(name, expected):
    visible=labels(PACKAGE)
    print(visible,flush=True)
    assert any(expected.lower() in item.lower() for item in visible),expected
    (TEMP/(name+'.png')).write_bytes(adb('exec-out','screencap','-p'))

adb('shell','am','start','-W','-a','android.settings.SETTINGS')
adb('shell','uiautomator','dump','/data/local/tmp/health.xml')
adb('shell','am','start','-W','-n',PACKAGE+'/.MainActivity')
click(PACKAGE,'Skip',optional=True)
click(PACKAGE,'Weather details',scroll=True)
click(PACKAGE,'Wind intelligence',partial=True,scroll=True)
w,h=map(int,re.findall(rb'(\d+)x(\d+)',adb('shell','wm','size'))[-1])
adb('shell','input','swipe',w//2,h*4//5,w//2,h//3,550)
time.sleep(1)
capture('weather-wind-values','Wind intelligence')
click(PACKAGE,'Home',optional=True)
click(PACKAGE,'Settings')
click(PACKAGE,'Widgets and KWGT',scroll=True)
click(PACKAGE,'Open KWGT Studio',scroll=True)
click(PACKAGE,'Enable KWGT sharing',scroll=True)
click(PACKAGE,'Weather only',scroll=True)
click(PACKAGE,'Advanced cached weather',scroll=True)
# Reopen the formula library via a reverse scroll to avoid taking an unrelated screenshot.
for _ in range(7):
 if click(PACKAGE,'Formula library',optional=True): break
 adb('shell','input','swipe',w//2,h//3,w//2,h*4//5,450)
else: raise RuntimeError('Formula library not found after enabling advanced fields')
click(PACKAGE,'Find a variable')
adb('shell','input','text','pressure_msl_hpa')
adb('shell','input','keyevent','4')
time.sleep(1)
capture('weather-kwgt-advanced','pressure_msl_hpa')
click(PACKAGE,'Copy formula')
assert any('Copied' in item for item in labels(PACKAGE))
