from pathlib import Path
import zipfile
import io
root = Path(__file__).resolve().parents[1]
with zipfile.ZipFile(root / 'build/android-test/unsigned.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(root / 'build/android-test/dex/classes.dex', 'classes.dex')
    for path in sorted((root / 'resources').rglob('*')):
        if path.is_file(): z.write(path, 'assets/' + path.relative_to(root / 'resources').as_posix())
    buffer = io.BytesIO()
    with zipfile.ZipFile(root / 'dist/buwin-keyboard-0.1.2.apk') as patched, zipfile.ZipFile(buffer, 'w', zipfile.ZIP_DEFLATED) as dex:
        for name in patched.namelist():
            if '/' not in name and name.endswith('.dex'): dex.writestr(name, patched.read(name))
    z.writestr('assets/patched-dex.jar', buffer.getvalue())
    z.write(root / 'dist/buwin-keyboard-0.1.2.mpp', 'assets/viettype.mpp')
