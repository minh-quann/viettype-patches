"""Erase dedicated WebView and Ask AI bodies in the Buwin Hermes v85 bundles."""

import hashlib
import io
import re
import struct
import sys
import zipfile
from collections import defaultdict
from translate_hbc import layout, read_strings, u32
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "tools/hermes-dec/src"))
from hermes_dec.parsers.hbc_bytecode_parser import parse_hbc_bytecode
from hermes_dec.parsers.hbc_file_parser import HBCReader
from hermes_dec.parsers.hbc_opcodes import hbc85 as op
from hermes_dec.parsers.hbc_opcodes.def_classes import OperandMeaning


def instruction(opcode, fmt="", *operands):
    return bytes([opcode.opcode]) + struct.pack("<" + fmt, *operands)


def result(opcode):
    return instruction(opcode, "B", 0) + instruction(op.Ret, "B", 0)


def default_export(reader, child):
    return (
        instruction(op.LoadParam, "BB", 0, 6)
        + instruction(op.LoadConstTrue, "B", 2)
        + instruction(op.PutById, "BBBH", 0, 2, 1, reader.strings.index("__esModule"))
        + instruction(op.CreateEnvironment, "B", 1)
        + instruction(op.CreateClosure, "BBH", 1, 1, child)
        + instruction(op.PutById, "BBBH", 0, 1, 2, reader.strings.index("default"))
        + result(op.LoadConstUndefined)
    )


def disabled_ask_state(reader, noop):
    empty = reader.strings.index("")
    code = (
        instruction(op.NewObject, "B", 0)
        + instruction(op.LoadConstString, "BH", 1, empty)
        + instruction(op.CreateEnvironment, "B", 2)
        + instruction(op.CreateClosure, "BBH", 2, 2, noop)
    )
    for key in ("entryTips", "chatPageTips", "getNew", "dismissNew", "refresh"):
        register = 1 if key.endswith("Tips") else 2
        code += instruction(op.PutNewOwnById, "BBH", 0, register, reader.strings.index(key))
    return code + instruction(op.Ret, "B", 0)


def bundle_plan(name, reader):
    if name == "platform":
        roots = {6282, 6284, 6308, 6309, 6310, 6338, 6340}
        return roots, {}
    if name == "general":
        return {4592, 4605, 4606}, {
            4592: default_export(reader, 4600),
            4600: result(op.LoadConstNull),
        }
    if name == "setup":
        return {4889}, {
            4889: default_export(reader, 4891),
            4891: disabled_ask_state(reader, 4892),
        }
    raise ValueError(name)


AI_LABEL = re.compile(
    r"DeepSeek.R1|Hunyuan.T1|Hỏi AI|AI Hỏi sách|AI问书|AI问答|AI智能回复|一键润色|润色或扩写",
    re.IGNORECASE,
)


def strip_labels(data, reader):
    _, count, _, size, small, large, start = layout(data)
    selected = set()
    retained = bytearray(size)
    removed = bytearray(size)
    for index, label in enumerate(reader.strings):
        table_offset = small + index * 4
        entry = u32(data, table_offset)
        offset, length = (entry >> 1) & 0x7fffff, entry >> 24
        if length == 255:
            offset, length = struct.unpack_from("<II", data, large + offset * 8)
        length *= 2 if entry & 1 else 1
        if reader.string_kinds[index].name == "String" and AI_LABEL.search(label):
            selected.add(index)
            struct.pack_into("<I", data, table_offset, 0)
            removed[offset:offset + length] = b"\x01" * length
        else:
            retained[offset:offset + length] = b"\x01" * length
    for offset, used in enumerate(removed):
        if used and not retained[offset]:
            data[start + offset] = 0
    return selected


def strip_bundle(name, original):
    reader = HBCReader()
    reader.read_whole_file(io.BytesIO(original))
    roots, replacements = bundle_plan(name, reader) if name != "feedback" else (set(), {})
    offsets = defaultdict(set)
    edges = {}
    for index, header in enumerate(reader.function_headers):
        offsets[header.offset].add(index)
        edges[index] = {
            getattr(parsed, f"arg{slot}")
            for parsed in parse_hbc_bytecode(header, reader)
            for slot, operand in enumerate(parsed.inst.operands, 1)
            if operand.operand_meaning == OperandMeaning.function_id
        }
    if not roots <= edges[0]:
        raise ValueError(f"Unexpected module roots for {name}")

    def reachable(seeds):
        found = set(seeds)
        pending = list(seeds)
        while pending:
            for child in edges[pending.pop()] - found:
                found.add(child)
                pending.append(child)
        return found

    exclusive = reachable(roots) - reachable(edges[0] - roots)
    if not replacements.keys() <= exclusive:
        raise ValueError(f"Replacement shares a function with another module in {name}")
    data = bytearray(original)
    labels = strip_labels(data, reader)
    count = 0
    for offset, ids in offsets.items():
        if not ids <= exclusive:
            if ids & replacements.keys():
                raise ValueError(f"Replacement aliases shared bytecode in {name}")
            continue
        bodies = {replacements.get(index, result(op.LoadConstUndefined)) for index in ids}
        lengths = {reader.function_headers[index].bytecodeSizeInBytes for index in ids}
        if len(bodies) != 1 or len(lengths) != 1:
            raise ValueError(f"Inconsistent bytecode aliases in {name}")
        (body,), (size,) = bodies, lengths
        if not 4 <= len(body) <= size:
            raise ValueError(f"Replacement does not fit in {name}")
        data[offset:offset + size] = body + bytes([op.Unreachable.opcode]) * (size - len(body))
        count += len(ids)
    data[-20:] = hashlib.sha1(data[:-20]).digest()
    if read_strings(data) != ["" if index in labels else label for index, label in enumerate(read_strings(original))]:
        raise ValueError(f"Unrelated string changed in {name}")
    verified = HBCReader()
    verified.read_whole_file(io.BytesIO(data))
    for index in replacements:
        list(parse_hbc_bytecode(verified.function_headers[index], verified))
    print(f"{name}.hbc: erased {count} dedicated function bodies and {len(labels)} AI labels")
    return bytes(data)


def main(source, output):
    with zipfile.ZipFile(source) as old, zipfile.ZipFile(output, "x") as new:
        for entry in old.infolist():
            data = old.read(entry)
            if entry.filename in {f"assets/{name}.hbc" for name in ("general", "platform", "setup", "feedback")}:
                data = strip_bundle(Path(entry.filename).stem, data)
            new.writestr(entry, data)


if __name__ == "__main__":
    main(*sys.argv[1:])
