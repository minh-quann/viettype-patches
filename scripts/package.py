import hashlib
import json
import sys
import zipfile
from pathlib import Path

root = Path(__file__).resolve().parents[1]
dist = root / 'dist'
dist.mkdir(exist_ok=True)
version = '0.2.16'
manifest = '\r\n'.join([
    'Manifest-Version: 1.0', 'Name: BuWin Keyboard Local Patches',
    'Description: Vietnamese localization and Telex for WeType glass 3.3.0',
    f'Version: {version}', 'Patcher-Version: 2.0.0', 'Author: Quan',
    'License: GPL-3.0-or-later', '', ''
])
output = dist / f'buwin-keyboard-{version}.mpp'
with zipfile.ZipFile(output, 'w', zipfile.ZIP_DEFLATED) as z:
    z.writestr('META-INF/MANIFEST.MF', manifest)
    for path in sorted((root / 'build/patch').rglob('*.class')):
        z.write(path, path.relative_to(root / 'build/patch').as_posix())
    with zipfile.ZipFile(root.parent / 'tools/gson.jar') as dependency:
        for name in dependency.namelist():
            if name.startswith('com/google/gson/') and name.endswith('.class'):
                z.writestr(name, dependency.read(name))
    for path in sorted((root / 'build/patch-dex').glob('*.dex')):
        z.write(path, path.name)
    z.write(root / 'build/extension-dex/classes.dex', 'extensions/viettype.dex')
    for path in sorted((root / 'resources').rglob('*')):
        if path.is_file(): z.write(path, path.relative_to(root / 'resources').as_posix())
    z.write(root / 'LICENSE', 'META-INF/LICENSE')
    z.write(root / 'third-party/LICENSE-gson.txt', 'META-INF/LICENSE-gson.txt')
digest = hashlib.sha256(output.read_bytes()).hexdigest()
output.with_suffix('.mpp.sha256').write_text(f'{digest}  {output.name}\n')
print(output)
print(digest)

# Preserve the local bundle paths already selected in Morphe.
for alias in ('buwin-keyboard-0.1.2.mpp', 'viettype-0.1.0.mpp'):
    target = dist / alias
    target.write_bytes(output.read_bytes())
    target.with_suffix('.mpp.sha256').write_text(f'{digest}  {alias}\n')
