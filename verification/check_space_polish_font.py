"""Large-text visual check on LauncherVerify, restoring system font scale."""
import time,subprocess
from pathlib import Path
from widget_probe import adb,dump,tap,ADB
assert 'LauncherVerify' in adb('emu','avd','name')
def shot(name):Path('verification/screenshots/'+name+'.png').write_bytes(subprocess.check_output([ADB,'-s','emulator-5556','exec-out','screencap','-p']))
font=adb('shell','settings','get','system','font_scale')
try:
    adb('shell','settings','put','system','font_scale','2.0');time.sleep(2)
    adb('shell','am','force-stop','com.alexmollard.launcher')
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity');dump()
    adb('shell','input','swipe','100','1000','950','1000','350');dump();shot('space-polish-font-200')
    for i in range(7):
        if any(n.get('content-desc')=='Open AI model releases' for n in dump().iter('node')):break
        adb('shell','input','swipe','500','1850','500','650','350')
    tap('Open AI model releases');dump();shot('ai-inbox-font-200')
    tap('AI release options');dump();shot('ai-options-font-200')
    assert any(n.get('text')=='Intelligence Index leaderboard' for n in dump().iter('node'))
    print('PASS large-text card/inbox/options accessible',flush=True)
finally:
    if font=='null':adb('shell','settings','delete','system','font_scale')
    else:adb('shell','settings','put','system','font_scale',font)
    assert adb('shell','settings','get','system','font_scale')==font
    print('PASS restored font_scale '+font,flush=True)
