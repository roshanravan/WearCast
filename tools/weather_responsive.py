"""Check the frozen weather screen under large text, dark mode, and landscape rotation on a clean emulator."""
from v163_public_discovery import adb, click, labels, nodes, tap, PACKAGE, TEMP
import re
import time

adb('shell','am','start','-W','-a','android.settings.SETTINGS')
adb('shell','uiautomator','dump','/data/local/tmp/health.xml')
adb('shell','am','start','-W','-n',PACKAGE+'/.MainActivity')
click(PACKAGE,'Skip',optional=True)
click(PACKAGE,'Weather details',scroll=True)
adb('shell','settings','put','system','font_scale','1.45')
adb('shell','cmd','uimode','night','yes')
time.sleep(5)
print('Large-text dark mode visible labels:',labels(PACKAGE),flush=True)
if not any('Weather details' in item for item in labels(PACKAGE)):
 click(PACKAGE,'Weather details',partial=True,scroll=True)
assert any('Weather details' in item for item in labels(PACKAGE))
click(PACKAGE,'Wind intelligence',partial=True,scroll=True)
assert any('Wind intelligence' in item for item in labels(PACKAGE))
# Respect the app's existing rotation and responsive layout settings.
adb('shell','settings','put','system','accelerometer_rotation','0')
adb('shell','settings','put','system','user_rotation','1');time.sleep(3)
current=labels(PACKAGE)
print('Landscape large-text visible labels:',current,flush=True)
assert any('Additional forecast measurements' in item or 'Wind intelligence' in item or 'Weather details' in item for item in current), current
# Android wm size reports natural portrait dimensions even after rotation. Use the
# actual rotated hierarchy bounds and scroll inside the weather content area.
for _ in range(12):
 visible=nodes(PACKAGE)
 match=next((n for n in visible if 'wind intelligence' in n.get('text','').lower()),None)
 if match is not None:
  tap(match)
  break
 bounds=[tuple(map(int,re.findall(r'\d+',n.get('bounds','')))) for n in visible if n.get('bounds')]
 width=max(b[2] for b in bounds); height=max(b[3] for b in bounds)
 assert width > height, (width,height)
 adb('shell','input','swipe',width//2,height*65//100,width//2,height*35//100,450)
 time.sleep(.5)
else:
 raise RuntimeError('Landscape Wind intelligence section unavailable')
assert any('Wind intelligence' in item for item in labels(PACKAGE))
# Restore fixture-only emulator configuration.
adb('shell','settings','put','system','font_scale','1.0')
adb('shell','settings','put','system','user_rotation','0')
adb('shell','settings','put','system','accelerometer_rotation','1')
adb('shell','cmd','uimode','night','no')
print('Large-font dark-mode and landscape Weather Details traversal passed.',flush=True)
