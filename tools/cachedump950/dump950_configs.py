#!/usr/bin/env python3
"""Read-only full definition dump of the 950 cache: config types, interfaces and clientscripts.

Writes one JSON object per line (``<type>.jsonl``) plus clientscript disassembly. Every record
must decode strictly: an unknown opcode, a short read or bytes left after the terminator is an
error that is reported in dump-report-configs.json and the record is written with its raw hex
instead of guessed fields. Nothing is written to the cache.

Items, NPCs, objects, sequences and render animations are dumped by DumpEngineDefs950.java,
which uses the engine's 950-client-verified decoders.

  python dump950_configs.py [--cache <flat cache>] [--out <dir>] [type ...]
"""
import argparse, json, os, sys, time, traceback
from pathlib import Path

sys.dont_write_bytecode = True
HERE = Path(__file__).resolve().parent
PROJECT = HERE.parents[1]
ASTRA_TOOLS = Path(os.environ["NATIVE947_TOOLS"]) if os.environ.get("NATIVE947_TOOLS") else None
OPCODES_TSV = Path(os.environ["CS2_OPCODES"]) if os.environ.get("CS2_OPCODES") else None


class DecodeError(Exception):
    pass


class Reader:
    __slots__ = ("d", "p")

    def __init__(self, data):
        self.d, self.p = data, 0

    def need(self, n):
        if self.p + n > len(self.d):
            raise DecodeError("record ends early at %d (+%d of %d)" % (self.p, n, len(self.d)))

    def u8(self):
        self.need(1); v = self.d[self.p]; self.p += 1; return v

    def s8(self):
        v = self.u8(); return v - 256 if v > 127 else v

    def u16(self):
        self.need(2); v = self.d[self.p] << 8 | self.d[self.p + 1]; self.p += 2; return v

    def s16(self):
        v = self.u16(); return v - 65536 if v > 32767 else v

    def u24(self):
        self.need(3); d, p = self.d, self.p; self.p += 3; return d[p] << 16 | d[p + 1] << 8 | d[p + 2]

    def i32(self):
        self.need(4); v = int.from_bytes(self.d[self.p:self.p + 4], "big", signed=True); self.p += 4; return v

    def i64(self):
        self.need(8); v = int.from_bytes(self.d[self.p:self.p + 8], "big", signed=True); self.p += 8; return v

    def jstr(self):
        try:
            end = self.d.index(0, self.p)
        except ValueError:
            raise DecodeError("unterminated string at %d" % self.p)
        v = self.d[self.p:end].decode("cp1252", errors="replace"); self.p = end + 1; return v

    def bigsmart(self):
        self.need(1)
        if self.d[self.p] < 128:
            return self.u16()
        return self.i32() & 0x7FFFFFFF

    def usmart(self):
        self.need(1)
        if self.d[self.p] < 128:
            return self.u8()
        return self.u16() - 0x8000

    def varint_le(self):
        """7 bits per byte, low group first, high bit = more bytes follow."""
        value = shift = 0
        while True:
            b = self.u8()
            value |= (b & 0x7F) << shift
            shift += 7
            if b < 128:
                return value

    def left(self):
        return len(self.d) - self.p


# ------------------------------------------------------------------------------------------ cache

def open_cache(path):
    if ASTRA_TOOLS is None or not (ASTRA_TOOLS / "inspect_native947_interface_slots.py").is_file():
        raise RuntimeError("Set NATIVE947_TOOLS to the optional reference-reader directory, or use Export-950Definitions.ps1 -EngineOnly.")
    os.environ["OPENNXT_CACHE_PATH"] = str(path)
    sys.path.insert(0, str(ASTRA_TOOLS))
    import inspect_native947_interface_slots as cache  # noqa: E402  (reads OPENNXT_CACHE_PATH)
    cache.FLAT = Path(path)
    cache.archive.cache_clear()
    cache.reference.cache_clear()
    return cache


# --------------------------------------------------------------------------------- var types

# ScriptVarType id -> (name, base) from the engine's ParamTypeDefinitions.ScriptVarType table.
_SVT = ("0 INT i;1 BOOLEAN;2 TYPE_2;3 QUEST;4 QUESTHELP;5 CURSOR;6 SEQ;7 COLOUR;8 LOC_SHAPE;9 COMPONENT;"
        "10 IDKIT;11 MIDI;12 NPC_MODE;13 NAMEDOBJ;14 SYNTH;15 TYPE_15;16 AREA;17 STAT;18 NPC_STAT;19 WRITEINV;"
        "20 MESH;21 MAPAREA;22 COORDGRID;23 GRAPHIC;24 CHATPHRASE;25 FONTMETRICS;26 ENUM;27 TYPE_27;28 JINGLE;"
        "29 CHATCAT;30 LOC;31 MODEL;32 NPC;33 OBJ;34 PLAYER_UID;35 TYPE_35:long;36 STRING:string;37 SPOTANIM;"
        "38 NPC_UID;39 INV;40 TEXTURE;41 CATEGORY;42 CHAR;43 LASER;44 BAS;45 TYPE_45;46 COLLISION_GEOMETRY;"
        "47 PHYSICS_MODEL;48 PHYSICS_CONTROL_MODIFIER;49 CLANHASH:long;50 COORDFINE:coordfine;51 CUTSCENE;"
        "53 ITEMCODE;54 TYPE_54;55 MAPSCENEICON;56 CLANFORUMQFC:long;57 VORBIS;58 VERIFY_OBJECT;59 MAPELEMENT;"
        "60 CATEGORYTYPE;61 SOCIAL_NETWORK;62 HITMARK;63 PACKAGE;64 PARTICLE_EFFECTOR;65 TYPE_65;"
        "66 PARTICLE_EMITTER;67 PLOGTYPE;68 UNSIGNED_INT;69 SKYBOX;70 SKYDECOR;71 HASH64:long;72 INPUTTYPE;"
        "73 STRUCT;74 DBROW;75 TYPE_75;76 TYPE_76;77 TYPE_77;78 TYPE_78;79 TYPE_79;80 TYPE_80;81 TYPE_81;"
        "83 TYPE_83;84 TYPE_84;85 TYPE_85;86 TYPE_86;87 TYPE_87;88 TYPE_88;89 GWC_PLATFORM;90 TYPE_90;"
        "91 TYPE_91;92 TYPE_92;93 TYPE_93;94 BUG_TEMPLATE;95 BILLING_AUTH_FLAG;96 ACCOUNT_FEATURE_FLAG;"
        "97 INTERFACE;98 TOPLEVELINTERFACE;99 OVERLAYINTERFACE;100 CLIENTINTERFACE;101 MOVESPEED;102 MATERIAL;"
        "103 SEQGROUP;104 TEMP_HISCORE;105 TEMP_HISCORE_LENGTH_TYPE;106 TEMP_HISCORE_DISPLAY_TYPE")
SVT = {}
for _row in _SVT.split(";"):
    _id, _rest = _row.split(" ", 1)
    _name = _rest.split(" ")[0]
    _base = _name.split(":")[1] if ":" in _name else "int"
    SVT[int(_id)] = (_name.split(":")[0], _base)


ASSUMED_INT_TYPES = set()


def svt_name(type_id):
    return SVT[type_id][0] if type_id in SVT else "type_%d" % type_id


def svt_value(r, type_id):
    base = SVT[type_id][1] if type_id in SVT else None
    if base is None:
        # Not in the engine's table. Read as a 4-byte int and record the assumption; the
        # exact-length check on every record is what shows the assumption holds.
        ASSUMED_INT_TYPES.add(type_id)
        base = "int"
    if base == "int":
        return r.i32()
    if base == "long":
        return r.i64()
    if base == "string":
        return r.jstr()
    if base == "coordfine":
        return {"level": r.u8(), "x": r.i32(), "y": r.i32(), "z": r.i32()}
    raise DecodeError("base %s" % base)


def char_type(c):
    """Legacy one-byte type char (cp1252) as used by enum opcodes 1/2 and param opcode 1."""
    return bytes([c]).decode("cp1252", errors="replace")


def params_249(r):
    out = {}
    for _ in range(r.u8()):
        is_string = r.u8() == 1
        key = r.u24()
        out[str(key)] = r.jstr() if is_string else r.i32()
    return out


def unknown(op, r):
    raise DecodeError("unknown opcode %d at %d" % (op, r.p - 1))


# ----------------------------------------------------------------------------- config decoders

def dec_enum(r):
    d = {}
    while True:
        op = r.u8()
        if op == 0:
            return d
        if op == 1:
            d["keyTypeChar"] = char_type(r.u8())
        elif op == 2:
            d["valueTypeChar"] = char_type(r.u8())
        elif op == 101:
            t = r.usmart(); d["keyType"] = svt_name(t); d["keyTypeId"] = t
        elif op == 102:
            t = r.usmart(); d["valueType"] = svt_name(t); d["valueTypeId"] = t
        elif op == 3:
            d["defaultString"] = r.jstr()
        elif op == 4:
            d["defaultInt"] = r.i32()
        elif op in (5, 6):
            n = r.u16()
            vals = d.setdefault("values", {})
            for _ in range(n):
                k = r.i32()
                vals[str(k)] = r.jstr() if op == 5 else r.i32()
        elif op in (7, 8):
            d["arrayMax"] = r.u16()
            n = r.u16()
            vals = d.setdefault("values", {})
            for _ in range(n):
                k = r.u16()
                vals[str(k)] = r.jstr() if op == 7 else r.i32()
            d["arrayForm"] = True
        else:
            unknown(op, r)


def dec_struct(r):
    d = {}
    while True:
        op = r.u8()
        if op == 0:
            return d
        if op == 249:
            d.setdefault("params", {}).update(params_249(r))
        else:
            unknown(op, r)


def dec_param(r):
    d = {}
    while True:
        op = r.u8()
        if op == 0:
            return d
        if op == 1:
            d["typeChar"] = char_type(r.u8())
        elif op == 101:
            t = r.usmart(); d["type"] = svt_name(t); d["typeId"] = t
        elif op == 2:
            d["defaultInt"] = r.i32()
        elif op == 4:
            d["autoDisable"] = False
        elif op == 5:
            d["defaultString"] = r.jstr()
        else:
            unknown(op, r)


def dec_varbit(r):
    d = {}
    while True:
        op = r.u8()
        if op == 0:
            return d
        if op == 1:
            d["domain"] = r.u8()
            d["domainName"] = VAR_DOMAINS.get(d["domain"], ("domain_%d" % d["domain"],))[0]
            d["baseVar"] = r.bigsmart()
        elif op == 2:
            d["startBit"] = r.u8(); d["endBit"] = r.u8()
        elif op == 16:
            d["opcode16"] = True
        else:
            unknown(op, r)


def dec_var(r):
    d = {}
    while True:
        op = r.u8()
        if op == 0:
            return d
        if op == 3:
            t = r.u8(); d["type"] = svt_name(t); d["typeId"] = t
        elif op == 4:
            d["lifetime"] = r.u8()
        elif op == 7:
            d["opcode7"] = True
        elif op == 8:
            d["opcode8"] = True
        elif op == 110:
            d["opcode110"] = r.u16()
        else:
            unknown(op, r)


def dec_inv(r):
    d = {}
    while True:
        op = r.u8()
        if op == 0:
            return d
        if op == 2:
            d["size"] = r.u16()
        elif op == 21:
            stock = d.setdefault("stock", [])
            for _ in range(r.u8()):
                stock.append({"item": r.u24(), "amount": r.u16()})
        else:
            unknown(op, r)


def dec_spotanim(r):
    d = {}
    while True:
        op = r.u8()
        if op == 0:
            return d
        if op == 1:
            d["model"] = r.bigsmart()
        elif op == 2:
            d["animation"] = r.bigsmart()
        elif op == 4:
            d["resizeX"] = r.u16()
        elif op == 5:
            d["resizeY"] = r.u16()
        elif op == 6:
            d["rotation"] = r.u16()
        elif op == 7:
            d["ambient"] = r.u8()
        elif op == 8:
            d["contrast"] = r.u8()
        elif op == 9:
            d["opcode9"] = True
        elif op == 10:
            d["opcode10"] = True
        elif op == 15:
            d["opcode15"] = r.u16()
        elif op == 16:
            d["opcode16"] = r.i32()
        elif op in (40, 41):
            n = r.u8()
            pairs = [[r.u16(), r.u16()] for _ in range(n)]
            d["recolour" if op == 40 else "retexture"] = pairs
        elif op == 44:
            d["recolourPaletteMask"] = r.u16()
        elif op == 45:
            d["retexturePaletteMask"] = r.u16()
        elif op == 46:
            d["opcode46"] = True
        else:
            unknown(op, r)


def db_column_values(r, types):
    count = r.usmart()
    rows = []
    for _ in range(count):
        rows.append([svt_value(r, t) for t in types])
    return rows


def dec_dbtable(r):
    d = {}
    while True:
        op = r.u8()
        if op == 0:
            return d
        if op == 2:
            d["opcode2Int"] = r.i32()
            d["columnCount"] = r.u8()
            cols = d.setdefault("columns", {})
            while True:
                idx = r.u8()
                if idx == 255:
                    break
                col = {"opcode2Byte": r.u8()}
                types = [r.usmart() for _ in range(r.u8())]
                col["types"] = [svt_name(t) for t in types]
                col["typeIds"] = types
                while True:
                    prop = r.u8()
                    if prop == 0:
                        break
                    if prop == 2:
                        col["default"] = db_column_values(r, types)
                    else:
                        raise DecodeError("unknown dbtable column property %d at %d" % (prop, r.p - 1))
                cols[str(idx)] = col
        else:
            unknown(op, r)


def dec_dbrow(r):
    d = {}
    while True:
        op = r.u8()
        if op == 0:
            return d
        if op == 4:
            d["table"] = r.varint_le()
        elif op == 3:
            d["columnCount"] = r.u8()
            cols = d.setdefault("columns", {})
            while True:
                idx = r.u8()
                if idx == 255:
                    break
                types = [r.usmart() for _ in range(r.u8())]
                cols[str(idx)] = {"types": [svt_name(t) for t in types], "values": db_column_values(r, types)}
        else:
            unknown(op, r)


def gjstr2(r):
    version = r.u8()
    if version != 0:
        raise DecodeError("string version %d" % version)
    return r.jstr()


def dec_quest(r):
    """Opcode meanings checked against the wiki on known quests (skill/quest/QP requirements);
    op5, op6 and op12 are kept by number because their meaning is not established."""
    d = {}
    while True:
        op = r.u8()
        if op == 0:
            return d
        if op == 1:
            d["name"] = gjstr2(r)
        elif op == 2:
            d["sortName"] = gjstr2(r)
        elif op == 3:
            d["varpProgress"] = [{"varp": r.u16(), "start": r.i32(), "end": r.i32()} for _ in range(r.u8())]
        elif op == 22:
            d["varbitProgress"] = [{"varbit": r.u24(), "start": r.i32(), "end": r.i32()} for _ in range(r.u8())]
        elif op == 5:
            d["op5"] = r.u16()
        elif op == 6:
            d["op6"] = r.u8()
        elif op == 7:
            d["difficulty"] = r.u8()
        elif op == 8:
            d["members"] = True
        elif op == 9:
            d["length"] = r.u8()
        elif op == 10:
            d["startCoordsPacked"] = [r.i32() for _ in range(r.u8())]
        elif op == 12:
            d["op12CoordPacked"] = r.i32()
        elif op == 13:
            d["questReqs"] = [r.u16() for _ in range(r.u8())]
        elif op == 14:
            d["statReqs"] = [{"stat": r.u8(), "level": r.u8()} for _ in range(r.u8())]
        elif op == 15:
            d["questPointReq"] = r.u16()
        elif op == 17:
            d["graphic"] = r.bigsmart()
        elif op == 249:
            d.setdefault("params", {}).update(params_249(r))
        else:
            unknown(op, r)


# Var domains: config group = 60 + domain (domain 9 = varbits). Names follow RS3 VarDomainType.
VAR_DOMAINS = {0: ("player", "varp"), 1: ("npc", "varn"), 2: ("client", "varc"), 3: ("world", "varworld"),
               4: ("region", "varregion"), 5: ("object", "varobj"), 6: ("clan", "varclan"),
               7: ("clan_setting", "varclansetting"), 8: ("controller", "varcontroller"),
               10: ("domain_10", "var_domain10"), 15: ("domain_15", "var_domain15")}

CONFIG_TYPES = {
    # name: (index, group or None, id shift for grouped indexes, decoder)
    "enums": (17, None, 8, dec_enum),
    "structs": (22, None, 5, dec_struct),
    "params": (2, 11, 0, dec_param),
    "varbits": (2, 69, 0, dec_varbit),
    "inventories": (2, 5, 0, dec_inv),
    "spotanims": (21, None, 8, dec_spotanim),
    "dbtables": (2, 40, 0, dec_dbtable),
    "dbrows": (2, 41, 0, dec_dbrow),
    "quests": (2, 35, 0, dec_quest),
}
for _dom, (_name, _short) in VAR_DOMAINS.items():
    CONFIG_TYPES["vars_" + _name] = (2, 60 + _dom, 0, dec_var)


def iter_records(cache, index, group, shift):
    if group is not None:
        files = cache.archive(index, group)
        for fid in sorted(files):
            yield fid, files[fid]
        return
    for g in sorted(cache.reference(index)):
        files = cache.archive(index, g)
        for fid in sorted(files):
            yield (g << shift) | fid, files[fid]


def dump_config(cache, name, out_dir, report):
    index, group, shift, decoder = CONFIG_TYPES[name]
    t0 = time.time()
    count = errors = 0
    path = out_dir / (name + ".jsonl")
    with open(path, "w", encoding="utf-8", newline="\n") as w:
        for rid, data in iter_records(cache, index, group, shift):
            r = Reader(data)
            try:
                d = decoder(r)
                if r.left():
                    raise DecodeError("%d byte(s) after the terminator" % r.left())
                rec = {"id": rid}
                rec.update(d)
            except DecodeError as e:
                errors += 1
                report.setdefault("errors", []).append({"type": name, "id": rid, "reason": str(e)})
                rec = {"id": rid, "decodeError": str(e), "raw": data.hex()}
            w.write(json.dumps(rec, ensure_ascii=False, separators=(",", ":")) + "\n")
            count += 1
    report["types"][name] = {"source": "%d/%s" % (index, group if group is not None else "*"),
                             "records": count, "errors": errors, "file": path.name,
                             "seconds": round(time.time() - t0, 1)}
    print("%-22s %7d records %5d errors" % (name, count, errors), flush=True)


# ------------------------------------------------------------------------------- interfaces

TYPE_NAMES = ["layer", "type1", "type2", "rectangle", "text", "sprite", "model", "type7", "type8", "line",
              "text_button", "native11", "native12", "native13", "type14", "native15", "native16"]
HOOK_NAMES = ["onLoad", "onMouseOver", "onMouseLeave", "onTargetLeave", "onTargetEnter", "onVarpTransmit",
              "onInvTransmit", "onStatTransmit", "onTimer", "onOp", "onUseOnObj", "onMouseRepeat", "onClick",
              "onClickRepeat", "onRelease", "onHold", "onDrag", "onDragComplete", "onScrollWheel",
              "onVarcTransmit", "onVarcstrTransmit", "extraHook21", "extraHook22", "extraHook23", "extraHook24"]
TRANSMIT_NAMES = ["varpTriggers", "invTriggers", "statTriggers", "varcTriggers", "varcstrTriggers"]


def hook(r):
    n = r.u8()
    if n == 0:
        return None
    out = []
    for _ in range(n):
        kind = r.u8()
        if kind == 0:
            out.append(r.i32())
        elif kind == 1:
            out.append(r.jstr())
        else:
            raise DecodeError("unknown hook argument kind %d" % kind)
    return out


def dec_component(r):
    """Layout from the 950CacheTool interface viewer (every component in the cache consumed
    exactly); bytes whose meaning is not established are kept as hex rather than dropped."""
    c = {}
    fmt = r.u8()
    if fmt == 255:
        fmt = -1
    c["format"] = fmt
    t = r.u8()
    if t & 0x80:
        t &= 0x7F
        c["name"] = r.jstr()
    c["type"] = t
    c["typeName"] = TYPE_NAMES[t] if t < len(TYPE_NAMES) else "type%d" % t
    c["contentType"] = r.u16()
    c["x"], c["y"], c["width"], c["height"] = r.s16(), r.s16(), r.u16(), r.u16()
    c["widthMode"], c["heightMode"], c["xMode"], c["yMode"] = r.s8(), r.s8(), r.s8(), r.s8()
    if fmt >= 5 and (c["widthMode"] == 4 or c["heightMode"] == 4):
        c["aspectRatioBytes"] = r.d[r.p:r.p + 4].hex(); r.need(4); r.p += 4
    parent = r.u16()
    c["parent"] = -1 if parent == 65535 else parent
    flags = r.u8()
    c["hidden"] = bool(flags & 1)
    if fmt >= 0:
        c["noClickThrough"] = bool(flags & 2)

    def raw(n, key):
        r.need(n); c[key] = r.d[r.p:r.p + n].hex(); r.p += n

    if t == 0:
        c["scrollWidth"], c["scrollHeight"] = r.u16(), r.u16()
        if fmt < 0:
            c["noClickThrough"] = r.u8() == 1
    if t == 5:
        c["sprite"] = r.i32(); c["spriteRotation"] = r.u16()
        f = r.u8(); c["tiling"] = bool(f & 1); c["spriteAlpha"] = bool(f & 2)
        c["transparency"] = r.u8(); c["outline"] = r.u8(); c["shadowColour"] = r.i32()
        c["flipV"] = r.u8() == 1; c["flipH"] = r.u8() == 1; c["colour"] = r.i32()
        if fmt >= 3:
            c["clickMask"] = r.u8() == 1
    if t == 6:
        c["model"] = r.bigsmart()
        f = r.u8()
        c["modelViewFlags"] = f
        if f & 1:
            raw(12, "modelViewBytes")
        elif f & 2:
            raw(14, "modelViewBytes")
        c["modelAnimation"] = r.bigsmart()
        if c["widthMode"] != 0:
            c["modelAspectWidth"] = r.u16()
        if c["heightMode"] != 0:
            c["modelAspectHeight"] = r.u16()
    if t == 10:
        if fmt not in (6, 9, 11):
            raise DecodeError("type 10 in format %d" % fmt)
        raw(38, "textButtonPrefixBytes")
    if t in (4, 10):
        c["font"] = r.bigsmart()
        if fmt >= 2:
            c["monochrome"] = r.u8()
        c["text"] = r.jstr()
        c["lineHeight"], c["hAlign"], c["vAlign"] = r.u8(), r.u8(), r.u8()
        c["shadowed"] = r.u8() == 1
        c["colour"] = r.i32(); c["transparency"] = r.u8()
        if fmt >= 0:
            c["maxLines"] = r.u8()
    if t == 3:
        c["colour"] = r.i32(); c["filled"] = r.u8() == 1; c["transparency"] = r.u8()
    if t == 9:
        c["lineWidth"] = r.u8(); c["colour"] = r.i32(); c["lineMirrored"] = r.u8() == 1
    if t in (11, 12, 13, 15, 16):
        if fmt not in (9, 11):
            raise DecodeError("native widget type %d in format %d" % (t, fmt))
        if t in (11, 15):
            raw(6 if t == 11 else 10, "nativeBytes")
        else:
            raw(33 if t == 12 else 39 if t == 13 else 5, "nativePrefixBytes")
            if t == 16:
                n = r.i32()
                if n < 0 or n > r.left():
                    raise DecodeError("bad type-16 byte count")
                raw(n, "nativeType16Bytes")
                ints = r.u16()
                c["nativeType16Ints"] = [r.i32() for _ in range(ints)]
                raw(87, "nativeType16Middle")
            c["nativeLabelFont"] = r.bigsmart()
            c["nativeLabelFlag"] = r.u8()
            c["nativeLabel"] = r.jstr()
            raw(10 if t == 12 else 86, "nativeSuffixBytes")
    if t not in (0, 3, 4, 5, 6, 9, 10, 11, 12, 13, 15, 16):
        raise DecodeError("unknown component type %d" % t)
    wide = fmt in (6, 9, 11)
    if wide:
        raw((12 if t == 0 else 8 if t == 5 else 4) if fmt == 6 else (9 if t in (0, 5) else 5), "formatExtensionBytes")
    mask = r.i32() if wide else r.u24()
    c["eventMask"] = mask & 0xFFFFFFFF
    keys = []
    while True:
        k = r.u8()
        if k == 0:
            break
        keys.append([k, r.u8(), r.u8(), r.u8()])
    if keys:
        c["keyBindings"] = keys
    c["opBase"] = r.jstr()
    menu = r.u8()
    ops = [r.jstr() for _ in range(menu & 0xF)]
    if ops:
        c["ops"] = ops
    cursors = menu >> 4
    if cursors > 0:
        c["opCursor1"] = [r.u8(), r.u16()]
    if cursors > 1:
        c["opCursor2"] = [r.u8(), r.u16()]
    c["pauseText"] = r.jstr()
    c["dragDeadZone"], c["dragDeadTime"], c["dragRenderBehaviour"] = r.u8(), r.u8(), r.u8()
    c["targetVerb"] = r.jstr()
    if (mask >> 11) & 0x7F:
        c["targetCursors"] = [r.u16(), r.u16(), r.u16()]
    if fmt >= 0:
        c["mouseOverCursor"] = r.u16()
        params = {}
        for _ in range(r.u8()):
            key = r.u24(); params[str(key)] = r.i32()
        for _ in range(r.u8()):
            key = r.u24()
            if r.u8() != 0:
                raise DecodeError("bad param string version")
            params[str(key)] = r.jstr()
        if params:
            c["params"] = params
    hooks = {}
    for i in range(21):
        if i == 10 and fmt < 0:
            continue
        h = hook(r)
        if h is not None:
            hooks[HOOK_NAMES[i]] = h
    if wide:
        for i in range(3 if fmt == 6 else 4):
            h = hook(r)
            if h is not None:
                hooks[HOOK_NAMES[21 + i]] = h
    if hooks:
        c["hooks"] = hooks
    for name in TRANSMIT_NAMES:
        n = r.u8()
        if n:
            c[name] = [r.i32() for _ in range(n)]
    # Drop empty defaults to keep lines short.
    for k in ("opBase", "pauseText", "targetVerb"):
        if c.get(k) == "":
            del c[k]
    return c


def dump_interfaces(cache, out_dir, report):
    t0 = time.time()
    count = errors = 0
    ref = cache.reference(3)
    path = out_dir / "interfaces.jsonl"
    with open(path, "w", encoding="utf-8", newline="\n") as w:
        for iface in sorted(ref):
            files = cache.archive(3, iface)
            for comp in sorted(files):
                data = files[comp]
                rec = {"interface": iface, "component": comp, "hash": iface << 16 | comp}
                if not data:
                    rec["empty"] = True
                else:
                    r = Reader(data)
                    try:
                        rec.update(dec_component(r))
                        if r.left():
                            raise DecodeError("%d byte(s) left over" % r.left())
                    except DecodeError as e:
                        errors += 1
                        report.setdefault("errors", []).append({"type": "interfaces", "id": "%d:%d" % (iface, comp), "reason": str(e)})
                        rec = {"interface": iface, "component": comp, "decodeError": str(e), "raw": data.hex()}
                w.write(json.dumps(rec, ensure_ascii=False, separators=(",", ":")) + "\n")
                count += 1
    report["types"]["interfaces"] = {"source": "3/*", "interfaces": len(ref), "records": count, "errors": errors,
                                     "file": path.name, "seconds": round(time.time() - t0, 1)}
    print("%-22s %7d components in %d interfaces, %d errors" % ("interfaces", count, len(ref), errors), flush=True)


# ------------------------------------------------------------------------------ clientscripts

def load_opcodes():
    if OPCODES_TSV is None or not OPCODES_TSV.is_file():
        raise RuntimeError("Set CS2_OPCODES to the optional opcodes-950.tsv file.")
    width, names = {}, {}
    for line in OPCODES_TSV.read_text(encoding="utf-8").splitlines():
        if line.startswith("#") or not line.strip():
            continue
        f = line.split("\t")
        op = int(f[0], 16)
        width[op] = int(f[1])
        if len(f) > 2 and f[2].strip():
            names[op] = f[2].strip()
    return width, names


def dec_script(sid, d, width, names, push):
    switch_bytes = d[-2] << 8 | d[-1]
    end = len(d) - switch_bytes - 18
    if end < 0:
        raise DecodeError("too short")
    f = Reader(d); f.p = end
    s = {"id": sid}
    count = f.i32()
    s["intLocals"], s["stringLocals"], s["longLocals"] = f.u16(), f.u16(), f.u16()
    s["intArgs"], s["stringArgs"], s["longArgs"] = f.u16(), f.u16(), f.u16()
    switches = []
    if switch_bytes:
        for _ in range(f.u8()):
            table = []
            for _ in range(f.u16()):
                table.append((f.i32(), f.i32()))
            switches.append(table)
    if f.p != len(d) - 2:
        raise DecodeError("switch tables end at %d, footer says %d" % (f.p, len(d) - 2))
    r = Reader(d)
    s["name"] = r.jstr()
    code = []
    while r.p < end:
        op = r.u16()
        if op == push:
            kind = r.u8()
            if kind == 0:
                arg = r.i32()
            elif kind == 1:
                arg = r.i64()
            elif kind == 2:
                arg = r.jstr()
            else:
                raise DecodeError("push of unknown kind %d" % kind)
            code.append((op, kind, arg))
        else:
            w = width.get(op)
            if w is None:
                raise DecodeError("unknown opcode %04x at %d" % (op, r.p - 2))
            code.append((op, None, r.i32() if w == 4 else r.u8()))
    if r.p != end or len(code) != count:
        raise DecodeError("decoded %d of %d instructions" % (len(code), count))
    s["instructions"] = code
    s["switches"] = switches
    return s


def disassemble(s, names, push, gosub, switch_op):
    code = s["instructions"]
    labels = {}
    for pc, (op, kind, arg) in enumerate(code):
        n = names.get(op, "")
        if n.startswith("branch"):
            labels[pc + 1 + arg] = None
        if op == switch_op and 0 <= arg < len(s["switches"]):
            for _, off in s["switches"][arg]:
                labels[pc + 1 + off] = None
    for i, pc in enumerate(sorted(labels)):
        labels[pc] = "L%d" % (i + 1)
    out = ["// script %d%s" % (s["id"], (" \"%s\"" % s["name"]) if s["name"] else ""),
           "// args int=%d string=%d long=%d   locals int=%d string=%d long=%d   instructions=%d" % (
               s["intArgs"], s["stringArgs"], s["longArgs"], s["intLocals"], s["stringLocals"], s["longLocals"], len(code))]
    for pc, (op, kind, arg) in enumerate(code):
        if pc in labels:
            out.append("%s:" % labels[pc])
        n = names.get(op) or "op_%04x" % op
        if op == push:
            text = json.dumps(arg, ensure_ascii=False) if kind == 2 else ("%dL" % arg if kind == 1 else str(arg))
        elif n.startswith("branch"):
            text = "-> %s" % labels.get(pc + 1 + arg, pc + 1 + arg)
        elif op == switch_op and 0 <= arg < len(s["switches"]):
            text = "table %d: %s" % (arg, ", ".join("%d->%s" % (v, labels.get(pc + 1 + off, pc + 1 + off))
                                                     for v, off in s["switches"][arg]))
        elif op == gosub:
            text = "script %d" % arg
        elif n.endswith("_var") or n.endswith("_varbit"):
            # Operand = domain << 24 | id << 8 | flag byte (checked over every var operand in
            # the cache: the low byte is only ever 0 or 1). Varbits always use domain 0.
            v = arg & 0xFFFFFFFF
            if n.endswith("_varbit"):
                text = "%d  ; varbit %d" % (arg, v >> 8)
            else:
                dom = v >> 24
                text = "%d  ; %s %d" % (arg, VAR_DOMAINS.get(dom, ("domain%d" % dom, "domain%d" % dom))[1], (v >> 8) & 0xFFFF)
            if v & 0xFF:
                text += " flag %d" % (v & 0xFF)
        else:
            text = str(arg)
        out.append("    %5d  %04x %-34s %s" % (pc, op, n, text))
    if len(code) in labels:
        out.append("%s:" % labels[len(code)])
    return "\n".join(out) + "\n"


def dump_scripts(cache, out_dir, report):
    t0 = time.time()
    width, names = load_opcodes()
    rev = {v: k for k, v in names.items()}
    push, gosub, switch_op = rev["push"], rev["gosub_with_params"], rev["switch"]
    sdir = out_dir / "clientscripts"
    sdir.mkdir(parents=True, exist_ok=True)
    ids = sorted(cache.reference(12))
    count = errors = 0
    index_rows = []
    with open(out_dir / "clientscripts.txt", "w", encoding="utf-8", newline="\n") as all_out:
        for sid in ids:
            data = cache.archive(12, sid)
            data = data[min(data)]
            try:
                s = dec_script(sid, data, width, names, push)
                text = disassemble(s, names, push, gosub, switch_op)
                calls = sorted({arg for op, k, arg in s["instructions"] if op == gosub})
                index_rows.append({"id": sid, "name": s["name"], "instructions": len(s["instructions"]),
                                   "intArgs": s["intArgs"], "stringArgs": s["stringArgs"], "longArgs": s["longArgs"],
                                   "calls": calls})
            except DecodeError as e:
                errors += 1
                report.setdefault("errors", []).append({"type": "clientscripts", "id": sid, "reason": str(e)})
                text = "// script %d: DECODE ERROR %s\n// raw %s\n" % (sid, e, data.hex())
                index_rows.append({"id": sid, "decodeError": str(e)})
            (sdir / ("%d.cs2.txt" % sid)).write_text(text, encoding="utf-8", newline="\n")
            all_out.write(text)
            all_out.write("\n")
            count += 1
    with open(out_dir / "clientscripts-index.jsonl", "w", encoding="utf-8", newline="\n") as w:
        for row in index_rows:
            w.write(json.dumps(row, ensure_ascii=False, separators=(",", ":")) + "\n")
    with open(out_dir / "clientscript-opcodes.tsv", "w", encoding="utf-8", newline="\n") as w:
        w.write("# 950 clientscript opcode\toperand width (bytes; push is typed)\tname if known\n")
        for op in sorted(width):
            w.write("%04x\t%d\t%s\n" % (op, width[op], names.get(op, "")))
    report["types"]["clientscripts"] = {"source": "12/*", "records": count, "errors": errors,
                                        "namedOpcodes": len(names), "opcodes": len(width),
                                        "file": "clientscripts.txt + clientscripts/<id>.cs2.txt",
                                        "seconds": round(time.time() - t0, 1)}
    print("%-22s %7d scripts %5d errors" % ("clientscripts", count, errors), flush=True)


# ------------------------------------------------------------------------------------- main

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--cache", default=str(PROJECT / "cache"))
    ap.add_argument("--out", default=str(PROJECT / "dumps" / "definitions"))
    ap.add_argument("types", nargs="*")
    a = ap.parse_args()
    out_dir = Path(a.out)
    out_dir.mkdir(parents=True, exist_ok=True)
    cache = open_cache(a.cache)
    wanted = a.types or (list(CONFIG_TYPES) + ["interfaces", "clientscripts"])
    report = {"generatedUtc": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()), "cache": str(Path(a.cache).resolve()),
              "types": {}}
    for name in wanted:
        try:
            if name == "interfaces":
                dump_interfaces(cache, out_dir, report)
            elif name == "clientscripts":
                dump_scripts(cache, out_dir, report)
            else:
                dump_config(cache, name, out_dir, report)
        except Exception as e:  # a missing group etc.: record it, keep going
            traceback.print_exc()
            report["types"][name] = {"failed": repr(e)}
    report["scriptVarTypesAssumedInt"] = sorted(ASSUMED_INT_TYPES)
    errs = report.get("errors", [])
    report["errorCount"] = len(errs)
    report["errors"] = errs[:2000]
    rp = out_dir / ("dump-report-configs.json" if not a.types else "dump-report-configs-partial.json")
    rp.write_text(json.dumps(report, indent=1, ensure_ascii=False) + "\n", encoding="utf-8")
    print("errors:", len(errs), "report:", rp)


if __name__ == "__main__":
    main()
