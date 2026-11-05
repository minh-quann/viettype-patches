"""Relocate Hermes v85 string storage while preserving bytecode and string IDs.

Wire layout: facebook/hermes BytecodeFileFormat.h (v0.11), little endian.
Every absolute function/code/debug pointer after storage is relocated; exception
handlers and debug records contain function-relative offsets and remain intact.
"""
import hashlib
import json
import re
import struct
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
def u32(data, offset): return struct.unpack_from('<I', data, offset)[0]
def put(data, offset, value): struct.pack_into('<I', data, offset, value)
def align(n): return (n + 3) & ~3

def layout(data):
    if data[:8] != bytes.fromhex('c61fbc03c103191f') or u32(data, 8) != 85:
        raise ValueError('Only the source APK Hermes v85 format is supported')
    length = u32(data, 32)
    if length != len(data) or hashlib.sha1(data[:-20]).digest() != data[-20:]:
        raise ValueError('Invalid source HBC footer/length')
    functions, kinds, identifiers, strings, overflow, storage = struct.unpack_from('<6I', data, 40)
    small = 128 + functions * 16 + kinds * 4 + identifiers * 4
    large = small + strings * 4
    start = large + overflow * 8
    return functions, strings, overflow, storage, small, large, start

def read_strings(data):
    _, count, _, _, small, large, start = layout(data)
    result = []
    for i in range(count):
        entry = u32(data, small + i * 4)
        utf16, offset, length = entry & 1, (entry >> 1) & 0x7fffff, entry >> 24
        if length == 255: offset, length = struct.unpack_from('<II', data, large + offset * 8)
        raw = data[start + offset:start + offset + length * (2 if utf16 else 1)]
        result.append(raw.decode('utf-16le' if utf16 else 'latin1', errors='surrogatepass'))
    return result

def translate(data, mapping, extra_strings=()):
    functions, count, overflow_count, size, small, large, start = layout(data)
    strings = read_strings(data)
    storage = bytearray(data[start:start + size])
    overflow = bytearray(data[large:start])
    entries = bytearray(data[small:large])
    changed = {}
    # Identifiers are used for property lookup; preserve them even if they look like labels.
    identifier_ids = set()
    cursor = 0
    for i in range(u32(data, 44)):
        kind = u32(data, 128 + functions * 16 + i * 4)
        n = kind & 0x7fffffff
        if kind >> 31: identifier_ids.update(range(cursor, cursor + n))
        cursor += n
    for i, source in enumerate(strings):
        translated = mapping.get(source)
        # Hermes also stores module names and computed property keys as ordinary
        # strings. Preserve ASCII tokens even when not tagged as identifiers.
        if (translated is None or translated == source or i in identifier_ids
                or re.fullmatch(r"[A-Za-z_$][A-Za-z0-9_.$/@:-]*", source)):
            continue
        raw = translated.encode('utf-16le', errors='surrogatepass')
        if len(storage) & 1: storage.append(0)
        offset = len(storage)
        storage.extend(raw)
        length = len(raw) // 2
        if length >= 255:
            index = len(overflow) // 8
            overflow.extend(struct.pack('<II', offset, length))
            offset, length = index, 255
        if offset >= 1 << 23: raise ValueError('String storage overflow')
        put(entries, i * 4, 1 | (offset << 1) | (length << 24))
        changed[i] = translated
    for label in extra_strings:
        raw = label.encode('utf-16le')
        if len(storage) & 1: storage.append(0)
        if len(storage) >= 1 << 23 or len(raw) // 2 >= 255:
            raise ValueError('Appended string exceeds the small string table')
        entries.extend(struct.pack('<I', 1 | (len(storage) << 1) | ((len(raw) // 2) << 24)))
        storage.extend(raw)
    if not changed and not extra_strings: return data, 0
    end = align(start + size)
    kinds_end = 128 + functions * 16 + u32(data, 44) * 4
    front = bytearray(data[:kinds_end])
    if extra_strings:
        front.extend(struct.pack('<I', len(extra_strings)))
    front.extend(data[kinds_end:small] + entries + overflow + storage)
    front.extend(b'\0' * (align(len(front)) - len(front)))
    delta = len(front) - end
    result = front + data[end:]
    put(result, 32, len(result))
    if extra_strings:
        put(result, 44, u32(data, 44) + 1)
        put(result, 52, count + len(extra_strings))
    put(result, 56, len(overflow) // 8)
    put(result, 60, len(storage))
    debug = u32(data, 96)
    if debug: put(result, 96, debug + delta)
    for i in range(functions):
        pos = 128 + 16 * i
        offset_word, info_word = u32(data, pos), u32(data, pos + 8)
        offset, info = offset_word & 0x1ffffff, info_word & 0x1ffffff
        if data[pos + 15] & 0x20:  # Overflow header address uses low/high 16-bit halves.
            old_large = (info << 16) | offset
            new_large = old_large + delta
            put(result, pos, (offset_word & ~0x1ffffff) | (new_large & 0xffff))
            put(result, pos + 8, (info_word & ~0x1ffffff) | (new_large >> 16))
            code = u32(data, old_large)
            aux = u32(data, old_large + 16)
            put(result, new_large, code + delta)
            if aux: put(result, new_large + 16, aux + delta)
        else:
            if offset + delta >= 1 << 25 or (info and info + delta >= 1 << 25): raise ValueError('Function header overflow')
            put(result, pos, (offset_word & ~0x1ffffff) | (offset + delta))
            if info: put(result, pos + 8, (info_word & ~0x1ffffff) | (info + delta))
    result[-20:] = hashlib.sha1(result[:-20]).digest()
    decoded = read_strings(result)
    for i, source in enumerate(strings):
        if decoded[i] != changed.get(i, source): raise AssertionError('String ID changed')
    if decoded[count:] != list(extra_strings): raise AssertionError('Appended string IDs changed')
    return bytes(result), len(changed)

if __name__ == '__main__':
    mapping = json.loads((ROOT / 'resources/viettype/translations.json').read_text(encoding='utf-8'))
    output = ROOT / 'resources/hermes'
    output.mkdir(exist_ok=True)
    with zipfile.ZipFile(ROOT.parent / 'original/liquid-glass-3.3.0.apk') as apk:
        for name in ('feedback', 'general', 'setup', 'platform'):
            original = apk.read('assets/' + name + '.hbc')
            result, count = translate(original, mapping)
            (output / (name + '.hbc')).write_bytes(result)
            print(f'{name}.hbc: {count} translated strings; {len(result)} bytes')
