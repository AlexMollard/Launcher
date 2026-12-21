"""Verify live tram refresh and provider countdown with the one-minute early buffer on LauncherVerify."""
import json,re,time,xml.etree.ElementTree as E
from widget_probe import adb,dump,tap
assert 'LauncherVerify' in adb('emu','avd','name')
adb('shell','am','force-stop','com.alexmollard.launcher')
adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity')
time.sleep(3)
for attempt in range(4):
    ui=dump()
    if any(n.get('content-desc')=='Your space options' for n in ui.iter('node')):break
    adb('shell','input','swipe','100','1000','950','1000','350');time.sleep(2)
for attempt in range(12):
    if any(n.get('content-desc')=='Refresh tram departures' for n in dump().iter('node')):break
    time.sleep(1)
tap('Refresh tram departures');time.sleep(4)
labels=[n.get('text','') for n in dump().iter('node')]
launcher=E.fromstring(adb('shell','run-as','com.alexmollard.launcher','cat','shared_prefs/launcher.xml'))
prefs={n.get('name'):n.text for n in launcher}
stops=json.loads(prefs['tramStops'])
# Stop names come from the device's saved stops, so no real stop is written into the repo.
assert len(stops)>=2 and (stops[0]['name'] in labels) != (stops[1]['name'] in labels)
selected=prefs.get('selectedTramStop') or str(stops[0]['route'])+':'+str(stops[0]['number'])
route=selected.split(':')[0]
raw=E.fromstring(adb('shell','run-as','com.alexmollard.launcher','cat','shared_prefs/tram.xml'))
now=int(adb('shell','date','+%s'))*1000
expected=[]
for n in raw:
 if n.get('name')=='departures:'+selected:
  j=json.loads(n.text)
  arrivals=sorted(int(re.search(r'-?\d+',r['PredictedArrivalDateTime']).group()) for r in j['responseObject'] if str(r.get('RouteNo'))==route)
  expected += ['Due' if a-now<120000 else str((a-now)//60000-1)+' min' for a in arrivals if a>=now-60000][:2]
assert expected and all(x in labels for x in expected),(expected,labels)
assert not any('unavailable' in x for x in labels)
print('PASS visible countdowns match fresh provider timestamps with the one-minute early buffer',expected,flush=True)
