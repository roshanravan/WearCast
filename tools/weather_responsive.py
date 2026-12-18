"""Check the frozen weather screen under large text, dark mode, and landscape rotation on a clean emulator."""
from v163_public_discovery import adb, click, labels, PACKAGE, TEMP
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
if not any('Weather details' in item or 'Wind intelligence' in item or 'Back to Home' in item for item in current):
 click(PACKAGE,'Weather details',partial=True,scroll=True)
assert click(PACKAGE,'Wind intelligence',partial=True,scroll=True,optional=True) or any('Weather details' in item for item in labels(PACKAGE))
# Restore fixture-only emulator configuration.
adb('shell','settings','put','system','font_scale','1.0')
adb('shell','settings','put','system','user_rotation','0')
adb('shell','settings','put','system','accelerometer_rotation','1')
adb('shell','cmd','uimode','night','no')
print('Large-font dark-mode and landscape Weather Details traversal passed.',flush=True)
