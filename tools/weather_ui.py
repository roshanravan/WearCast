"""Capture and verify only newly introduced weather interfaces on a disposable CI emulator."""
from v163_public_discovery import adb, click, labels, PACKAGE, TEMP
import time


def capture(name, expected):
    time.sleep(1)
    visible = labels(PACKAGE)
    print(visible, flush=True)
    assert any(expected.lower() in label.lower() for label in visible), expected
    (TEMP / (name + '.png')).write_bytes(adb('exec-out','screencap','-p'))

adb('shell','am','start','-W','-a','android.settings.SETTINGS')
adb('shell','uiautomator','dump','/data/local/tmp/health.xml')
adb('shell','am','start','-W','-n',PACKAGE+'/.MainActivity')
click(PACKAGE,'Skip',optional=True)
click(PACKAGE,'Weather details',scroll=True)
capture('weather-details','Weather details')
click(PACKAGE,'Wind intelligence',partial=True,scroll=True)
capture('weather-wind','Wind intelligence')
click(PACKAGE,'Home',optional=True)
if not any('What to Wear Now' in text for text in labels(PACKAGE)):
    adb('shell','input','keyevent','4')
click(PACKAGE,'Weather Snapshot',partial=True,scroll=True,optional=True)
# Expand if the first tap folded a default-open card.
if not any('View all weather details' in text for text in labels(PACKAGE)):
    click(PACKAGE,'Weather Snapshot',partial=True,scroll=True)
capture('weather-snapshot','Weather Snapshot')
click(PACKAGE,'Settings')
click(PACKAGE,'Widgets and KWGT',scroll=True)
click(PACKAGE,'Open KWGT Studio',scroll=True)
click(PACKAGE,'Formula library',scroll=True)
capture('weather-kwgt','Variables')
