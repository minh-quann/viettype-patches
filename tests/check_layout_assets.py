"""Inspect the actual rebuilt APK's keyboard layouts and compiled app labels."""
import json
import subprocess
import zipfile
from pathlib import Path

root = Path(__file__).resolve().parents[1]
apk = root / 'dist/buwin-keyboard-0.1.2.apk'
def keys(value):
    if isinstance(value, dict):
        if isinstance(value.get('id'), list): yield value
        for child in value.values(): yield from keys(child)
    elif isinstance(value, list):
        for child in value: yield from keys(child)

count = 0
switches = enters = spaces = 0
with zipfile.ZipFile(apk) as archive:
    names = [n for n in archive.namelist() if n.startswith('assets/keyboard/output/') and n.endswith('.json')]
    assert len(names) == 36
    for name in names:
        for key in keys(json.loads(archive.read(name))):
            ids = key['id']
            if 'enter' in ids:
                assert all(v == '' for v in key['mainText']), name
                assert all(v == 'imageType' for v in key['drawerType']), name
                assert all(v == '@drawable/icon_keys_return' for v in key['imgSrc']), name
                assert all(v == 2 for v in key['touchFunctionCode']), name
                enters += 1; count += 4
            if 'enSwitch' in ids or 'chSwitch' in ids:
                assert not any(key['isVisible']), name
                assert not any(key['width']), name
                switches += 1; count += 2
            if 'space' in ids:
                assert not any(v in ('enSwitch', 'chSwitch') for v in key.get('toLeftOf', [])), name
                spaces += 1; count += 1
badging = subprocess.check_output([str(root.parent/'tools/aapt2.exe'), 'dump', 'badging', str(apk)], text=True, encoding='utf-8')
labels = [line for line in badging.splitlines() if line.startswith('application-label')]
assert labels and all(line.endswith(":'BuWin Keyboard'") for line in labels)
launcher = [line for line in badging.splitlines() if 'WeTypeHookLauncherActivity' in line]
assert launcher and "label='BuWin Keyboard'" in launcher[0]
print(f'PASS {count + len(labels) + 1} asset/branding assertions across {len(names)} layouts: {enters} icon Enter keys, {switches} removed switch keys, {spaces} space keys.')
