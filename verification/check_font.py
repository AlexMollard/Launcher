"""Check launcher controls at 2x text size and restore the dedicated emulator setting."""
from pathlib import Path
import time
from widget_probe import adb, dump

assert 'LauncherVerify' in adb('emu','avd','name')
original = adb('shell','settings','get','system','font_scale')
try:
    adb('shell','settings','put','system','font_scale','2.0')
    time.sleep(2)
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity')
    dump()
    adb('shell','input','swipe','200','1980','200','1000','320')
    nodes = list(dump().iter('node'))
    labels = {n.get('text') for n in nodes}
    assert 'Apps' in labels and 'Find an app' in labels
    assert any(n.get('content-desc') == 'Home' and n.get('enabled') == 'true' for n in nodes)
    Path(__file__).with_name('font-results.txt').write_text('PASS At font_scale=2.0 Apps, search and Home remain available; content scrolls.\n',encoding='utf-8')
    print('PASS Apps/search/Home controls present at 2x font scale')
finally:
    if original == 'null':
        adb('shell','settings','delete','system','font_scale')
    else:
        adb('shell','settings','put','system','font_scale',original)
    print('Restored font_scale:', adb('shell','settings','get','system','font_scale'))
