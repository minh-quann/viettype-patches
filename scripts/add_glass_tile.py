"""Add the Liquid Glass card to WeType's existing SetupMain registry and sort order."""
import io
import hashlib
from strip_feature_hbc import HBCReader, instruction, op, parse_hbc_bytecode
from translate_hbc import translate, put, u32

FUNCTION = 4021
MODULE = "BuWinGlassSettings"
TITLE = "Giao diện kính"
DESCRIPTION = "Nền Liquid Glass, màu sắc và độ làm mờ"


def add_glass_tile(original):
    data, _ = translate(original, {}, (MODULE, TITLE, DESCRIPTION))
    reader = HBCReader()
    reader.read_whole_file(io.BytesIO(data))
    header = reader.function_headers[FUNCTION]
    if header.overflowed or header.hasDebugInfo or header.hasExceptionHandler:
        raise ValueError("Unexpected SetupMain function header")
    source = bytearray(data[header.offset:header.offset + header.bytecodeSizeInBytes])
    parsed = {item.original_pos: item for item in parse_hbc_bytecode(header, reader)}

    def emit(opcode, fmt, *args):
        return instruction(opcode, fmt, *args)

    def literal(register, value):
        return emit(op.LoadConstString, "BH", register, reader.strings.index(value))

    def prop(obj, name, value):
        return emit(op.PutNewOwnById, "BBH", obj, value, reader.strings.index(name))

    def new_object(register):
        return emit(op.NewObject, "B", register)

    def index(array, value, position):
        return emit(op.PutOwnByIndex, "BBB", array, value, position)

    # r19 holds Scene, r11 the Settings group, and r15 the stock settings icon.
    tile = (
        new_object(17) + literal(20, "setup") + prop(17, "bundleName", 20)
        + literal(20, MODULE) + prop(17, "moduleName", 20)
        + new_object(10) + prop(10, "actionType", 19) + prop(10, "sceneParams", 17)
        + new_object(17) + prop(10, "busActions", 17)
        + new_object(7) + prop(7, "action", 10)
        + literal(20, TITLE) + prop(7, "title", 20)
        + literal(20, MODULE) + prop(7, "key", 20)
        + prop(7, "icon", 15) + prop(7, "group", 11)
        + emit(op.NewArray, "BH", 10, 1) + literal(20, DESCRIPTION) + index(10, 20, 0)
        + prop(7, "desc", 10) + index(8, 7, 11)
    )

    # Place it immediately after the four main settings cards.
    order_start, order_end = 0xf31, 0xff5
    if source[0xb47:0xb4b] != index(8, 7, 10) or source[0xeff:0xf03] != emit(op.NewArray, "BH", 5, 18):
        raise ValueError("Unexpected SetupMain registry layout")
    settings_arrays = [item for item in parsed.values()
                       if item.inst == op.NewArray and (item.arg1, item.arg2) == (8, 11)]
    if len(settings_arrays) != 1:
        raise ValueError("Unexpected SetupMain settings array")
    settings = settings_arrays[0]
    source[settings.original_pos:settings.next_pos] = emit(op.NewArray, "BH", 8, 12)
    source[0xeff:0xf03] = emit(op.NewArray, "BH", 5, 19)
    order_items = [item for pos, item in parsed.items()
                   if order_start <= pos < order_end and item.inst == op.PutOwnByIndex]
    if [item.arg3 for item in order_items] != list(range(4, 18)):
        raise ValueError("Unexpected SetupMain card order")
    for item in order_items:
        source[item.original_pos:item.next_pos] = index(5, 4, item.arg3 + 1)

    # All control flow in this version is before both insertion points.
    for item in parsed.values():
        for slot, operand in enumerate(item.inst.operands, 1):
            if operand.operand_type.name.startswith("Addr"):
                target = item.original_pos + getattr(item, f"arg{slot}")
                if max(item.original_pos, target) >= 0xb4b:
                    raise ValueError("SetupMain branches across new card instructions")
    order = literal(4, MODULE) + index(5, 4, 4)
    body = source[:0xb4b] + tile + source[0xb4b:order_start] + order + source[order_start:]

    # Relocate only this function to the unused space immediately before debug data.
    debug = u32(data, 96)
    body_end = (len(body) + 3) & ~3
    result = bytearray(data[:debug]) + body + bytes(body_end - len(body)) + data[debug:]
    position = 128 + FUNCTION * 16
    put(result, position, (u32(result, position) & ~0x1ffffff) | debug)
    put(result, position + 4, (u32(result, position + 4) & ~0x7fff) | len(body))
    put(result, 96, debug + body_end)
    put(result, 32, len(result))
    result[-20:] = hashlib.sha1(result[:-20]).digest()
    verified = HBCReader()
    verified.read_whole_file(io.BytesIO(result))
    actual = verified.function_headers[FUNCTION]
    if actual.offset != debug or actual.bytecodeSizeInBytes != len(body):
        raise ValueError("Incorrect relocated SetupMain header")
    list(parse_hbc_bytecode(actual, verified))
    return result
