"""Only capture the Personal comfort screen in a clean CI emulator."""
from v163_public_discovery import adb, click, labels, PACKAGE, TEMP
import time

adb("shell","am","start","-W","-a","android.settings.SETTINGS")
adb("shell","uiautomator","dump","/data/local/tmp/health.xml")
adb("shell","am","start","-W","-n",PACKAGE+"/.MainActivity")
click(PACKAGE,"Skip",optional=True)
click(PACKAGE,"Settings")
click(PACKAGE,"Personal comfort",scroll=True)
def capture(name, expected):
    time.sleep(1)
    visible = labels(PACKAGE)
    print(visible)
    assert any(expected in label for label in visible)
    (TEMP / (name+".png")).write_bytes(adb("exec-out","screencap","-p"))
capture("comfort","Personal style")
click(PACKAGE,"Coverage · Balanced",scroll=True)
click(PACKAGE,"Full")
click(PACKAGE,"Advanced coverage and comfort",scroll=True)
adb("shell","input","swipe",500,1900,500,480,550)
capture("regions","Neckline")
click(PACKAGE,"Neckline",partial=True,scroll=True)
click(PACKAGE,"Keep covered")
assert any("Keep covered" in s for s in labels(PACKAGE))
