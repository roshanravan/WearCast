"""Exercise the new controls in a disposable seeded emulator, retaining original app data."""
from v163_public_discovery import adb, click, labels, PACKAGE, TEMP
import time


def capture(name):
    time.sleep(.7)
    (TEMP / (name + '.png')).write_bytes(adb('exec-out', 'screencap', '-p'))
    print(labels(PACKAGE), flush=True)


adb('shell', 'am', 'start', '-W', '-n', PACKAGE + '/.MainActivity')
click(PACKAGE, 'Skip', optional=True)
click(PACKAGE, 'Settings')
click(PACKAGE, 'Personal comfort', scroll=True)
click(PACKAGE, 'Matching · Flexible', scroll=True)
click(PACKAGE, 'Strict')
assert any('Matching · Strict' in item for item in labels(PACKAGE))
capture('v167-matching')
click(PACKAGE, 'Style and mood intelligence', scroll=True)
click(PACKAGE, 'Find an aesthetic', scroll=True)
adb('shell', 'input', 'text', 'goth')
adb('shell', 'input', 'keyevent', '4')
click(PACKAGE, 'Goth / Gothic', scroll=True)
capture('v167-style')
click(PACKAGE, 'Home')
time.sleep(2)
print('Home after navigation:', labels(PACKAGE), flush=True)
if not click(PACKAGE, 'Today’s Vibe', partial=True, optional=True):
    # Restart into the seeded Home rather than scrolling down past a top-level control.
    adb('shell', 'am', 'force-stop', PACKAGE)
    adb('shell', 'am', 'start', '-W', '-n', PACKAGE + '/.MainActivity')
    time.sleep(3)
    print('Home after cold launch:', labels(PACKAGE), flush=True)
    click(PACKAGE, 'Today’s Vibe', partial=True, scroll=True)
click(PACKAGE, 'Mood · Automatic', partial=True)
click(PACKAGE, 'Dark', scroll=True)
capture('v167-vibe')
click(PACKAGE, 'Done')
assert any('Today’s Vibe · active' in item for item in labels(PACKAGE))
click(PACKAGE, 'Activities')
click(PACKAGE, 'Home')
click(PACKAGE, 'Today’s Vibe · active', partial=True)
click(PACKAGE, 'Clear today')
assert any('Today’s Vibe' in item for item in labels(PACKAGE))
