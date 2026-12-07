#!/usr/bin/env python3
"""Decode 950 client scripts (index 12) with the COMPLETE round-3 map. Read-only.

r6 systemsui (2026-09-22): this module used to carry its own copy of the stale 10 Sep map
(protocol-analysis/ui-scripts-950-evidence.json, 1,163 mappings) and a hard-coded FOUR/THREE
operand-width set, so it decoded 20,918 of the 21,098 950 scripts and silently skipped 180. It
now delegates to the complete decoder in tools/verify_950_ui_scripts.py with the round-3
evidence (reports/ui-scripts-950-evidence.json: the exact and positional 947->950 maps) and the
client's own operand-width registration (WIDTHS950_CLIENT plus the solved 950-only widths), which
decode 21,098 / 21,098. The public API (INVERSE, NAMES, decode, partial, script, show, strings,
archive, reference, FLAT) is unchanged for tools/uidrops/*, tools/death2/cs2_switch_950.py and the
other importers. Instruction tuples stay (start, end, opcode947, arg); an opcode that exists only
in 950 is reported as verify_950_ui_scripts.NATIVE950 | opcode950.
"""
import json, os, sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(r"C:\Users\developer\Desktop\950RevTest")
HERE = Path(__file__).resolve().parent
os.environ["OPENNXT_CACHE_PATH"] = str(ROOT / "cache")
sys.path.insert(0, str(HERE.parent))
import verify_950_ui_scripts as _v
# Pin the shared reader to the 950 cache before anything is read (its default is the 947 cache).
_v.cache.FLAT = ROOT / "cache"; _v.cache.archive.cache_clear(); _v.cache.reference.cache_clear()
archive, reference, FLAT = _v.cache.archive, _v.cache.reference, _v.cache.FLAT
assert Path(FLAT).resolve() == (ROOT / "cache").resolve()

EV = json.load(open(HERE.parent.parent / "reports" / "ui-scripts-950-evidence.json"))
INVERSE = {int(v["opcode950"], 16): int(k, 16) for k, v in EV["opcodeMap947to950"].items()}
for _k, _x in EV["opcodeMapPositional947to950"].items():
    INVERSE.setdefault(int(_x["opcode950"], 16), int(_k, 16))
WIDTHS = dict(_v.WIDTHS950_CLIENT)
WIDTHS.update({int(k, 16): x["width"] for k, x in EV["opcodeWidths950"].items()})
NATIVE950 = _v.NATIVE950
NAMES = dict(_v.NAMES)

def decode(data, inverse=INVERSE):
    ins, tail = _v.decode(data, inverse, WIDTHS)
    return [(start, end, op, arg) for start, end, op, arg, raw in ins], tail

def partial(data, inverse=INVERSE):
    """Instructions up to the first opcode neither map nor width table knows (never expected now)."""
    try:
        return decode(data, inverse)[0]
    except Exception:
        end = len(data) - int.from_bytes(data[-2:], 'big') - 18
        p = data.index(0) + 1
        ins = []
        while p < end:
            start = p; op = int.from_bytes(data[p:p+2], 'big'); p += 2
            old = inverse.get(op)
            if old is None:
                if op not in WIDTHS: ins.append((start, p, op, 'UNMAPPED')); break
                old = NATIVE950 | op
            if old == 0x511:
                kind = data[p]; p += 1
                if kind == 2:
                    q = data.index(0, p); value = data[p:q].decode('cp1252', errors='replace'); p = q + 1
                elif kind in (0, 1):
                    width = 8 if kind == 1 else 4
                    value = int.from_bytes(data[p:p+width], 'big', signed=True); p += width
                else: break
                arg = (kind, value)
            else:
                width = WIDTHS[op] if old & NATIVE950 else (4 if old in _v.THREE else _v.width947(old))
                arg = int.from_bytes(data[p:p+width], 'big', signed=width == 4); p += width
            ins.append((start, p, old, arg))
        return ins

def script(sid):
    return archive(12, sid)[0]

def show(sid):
    try:
        ins, tail = decode(script(sid))
    except Exception as ex:
        print("=== script %d PARTIAL (%s)" % (sid, ex))
        ins = partial(script(sid))
        for start, endp, op, arg in ins:
            print("  %5d %04x %-13s %r" % (start, op & 0xffff, NAMES.get(op, ''), arg))
        return ins
    print("=== script %d (%d instructions)" % (sid, len(ins)))
    for start, endp, op, arg in ins:
        print("  %5d %04x %-13s %r" % (start, op & 0xffff, NAMES.get(op, ''), arg))
    return ins

def strings(sid):
    try: ins, _ = decode(script(sid))
    except Exception as ex: return []
    return [a[1] for _, _, op, a in ins if op == 0x511 and isinstance(a, tuple) and a[0] == 2]

if __name__ == '__main__':
    if sys.argv[1:] == ['--coverage']:
        ok = bad = 0
        for sid in reference(12):
            try: decode(script(sid)); ok += 1
            except Exception: bad += 1
        print("decoded", ok, "failed", bad)
    else:
        for a in sys.argv[1:]:
            show(int(a))
