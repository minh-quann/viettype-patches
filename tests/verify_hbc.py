"""Independent Hermes parser check of the actual rebuilt APK; PC only."""
import io
import sys
import zipfile
from pathlib import Path

root = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(root.parent / 'tools/hermes-dec/src'))
from hermes_dec.parsers.hbc_file_parser import HBCReader

total = 0
with zipfile.ZipFile(root.parent / 'original/liquid-glass-3.3.0.apk') as source, zipfile.ZipFile(root / 'dist/buwin-keyboard-0.1.2.apk') as target:
    for name in ['feedback', 'general', 'platform', 'setup']:
        old = source.read('assets/' + name + '.hbc')
        new = target.read('assets/' + name + '.hbc')
        a, b = HBCReader(), HBCReader()
        a.read_whole_file(io.BytesIO(old)); b.read_whole_file(io.BytesIO(new))
        assert len(a.function_headers) == len(b.function_headers)
        for x, y in zip(a.function_headers, b.function_headers):
            assert old[x.offset:x.offset + x.bytecodeSizeInBytes] == new[y.offset:y.offset + y.bytecodeSizeInBytes], name
        assert a.arrays == b.arrays and a.object_keys == b.object_keys and a.object_values == b.object_values, name
        assert a.function_id_to_exc_handlers.keys() == b.function_id_to_exc_handlers.keys(), name
        for k in a.function_id_to_exc_handlers: assert bytes(a.function_id_to_exc_handlers[k]) == bytes(b.function_id_to_exc_handlers[k]), name
        total += len(a.function_headers)
        print(name + '.hbc: complete parser/footer validation passed; function code and exception tables unchanged')
print(f'PASS 4 compiled bundles and {total} function bodies')
