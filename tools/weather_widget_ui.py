"""Attempt a real launcher placement and weather configuration on an isolated AVD."""
from v163_public_discovery import adb, click, labels, nodes, PACKAGE, TEMP
import re,time

adb('shell','input','keyevent','3');time.sleep(2)
launcher=next((n.get('package') for n in nodes() if 'launcher' in n.get('package','').lower()),None)
if not launcher: raise RuntimeError('No supported launcher in this emulator')
w,h=map(int,re.findall(rb'(\d+)x(\d+)',adb('shell','wm','size'))[-1])
adb('shell','input','swipe',w//2,h*3//5,w//2,h*3//5,900);time.sleep(1)
click(launcher,'Widgets',partial=True,scroll=False)
if click(launcher,'Search',partial=True,optional=True):
 adb('shell','input','text','WearCast');time.sleep(1)
click(launcher,'WearCast',partial=True,scroll=True)
time.sleep(1)
print('Launcher controls:',labels(launcher),flush=True)
if not click(launcher,'Add',partial=True,optional=True):
 candidates=[n for n in nodes(launcher) if 'wearcast' in (n.get('text','')+' '+n.get('content-desc','')).lower()]
 candidates=[n for n in candidates if n.get('bounds') and len(re.findall(r'\d+',n.get('bounds')))==4]
 for n in reversed(candidates):
  x,y,x2,y2=map(int,re.findall(r'\d+',n.get('bounds')))
  if x2-x>50 and y2-y>35:
   adb('shell','input','swipe',(x+x2)//2,(y+y2)//2,w//2,h//2,1100);break
 time.sleep(2)
if not any('WearCast widget' in t for t in labels(PACKAGE)):
 click(launcher,'Add',partial=True,optional=True);time.sleep(1)
if not any('WearCast widget' in t for t in labels(PACKAGE)):
 raise RuntimeError('Launcher did not open widget configuration')
click(PACKAGE,'Wind Intelligence',partial=True,scroll=True)
assert any('Wind Intelligence' in text for text in labels(PACKAGE))
(TEMP/'weather-widget-configuration.png').write_bytes(adb('exec-out','screencap','-p'))
print('Actual launcher configuration selected Wind Intelligence',flush=True)
