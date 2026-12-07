"""Independently prove the native950 channel countdown, end modes and HUD slot.

Read-only cache access. --write retains derived evidence and the runtime hash pins;
otherwise the existing pin file must agree with the cache byte for byte.
"""
import hashlib
import json
from pathlib import Path
import sys

sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
import cache950 as cache
import verify_950_components as component
import verify_950_lodestones as decoder
import verify_950_ui_scripts as cs

pins = {}
def pin(index, group, file=0):
    raw = cache.archive(index, group)[file]
    pins[f"{index}.{group}.{file}"] = hashlib.sha256(raw).hexdigest()
    return raw

def struct(id):
    pin(22, id >> 5, id & 31)
    return cache.params(id)

def script(id):
    return cs.decode(pin(12, id), decoder.INVERSE, cs.WIDTHS950_CLIENT)

slot = struct(49467)
assert cache.enum(7716)[1053] == 49467
pin(17, 7716 >> 8, 7716 & 255)
assert slot[3493] == "Channel Bar"
assert slot[3503] == (1477 << 16) | 686
assert slot[3505] == (1477 << 16) | 568
assert slot[3494] == 49466
assert struct(49466) == {3541: 128, 3542: 58, 3543: 7424}
assert component.decode(pin(3, 1477, 686))["onLoad"] == [8409, 1053]
assert component.decode(pin(3, 1477, 568))["parent"] == 686

faces = {id: component.decode(pin(3, 764, id)) for id in cache.archive(3, 764)}
assert len(faces) == 38 and faces[0]["h"] == 58
assert faces[3]["type"] == 4 and faces[5]["type"] == 4
assert faces[1]["onLoad"] == [10896, -2147483645, -1, 49435]
struct(49435); struct(49436)
sprites = sorted({v["graphic"] for v in faces.values() if "graphic" in v} | {4127})
for sprite in sprites: pin(8, sprite)

scripts = {id: script(id) for id in list(range(18766, 18778)) + [15973, 12422, 16472, 2996]}
ops = lambda id: [(v[2], v[3]) for v in scripts[id][0]]
assert scripts[18766][1][10:14] == bytes.fromhex("00030001"), "start args must be three ints and one string"
assert ops(18766)[:10] == [(0x35e, 0), (0x195, 35452672),
    (0x389, 0), (0x195, 35452160), (0x389, 0),
    (0x511, (0, 30)), (0x35e, 1), (0x51e, 0),
    (0x1d, 0), (0x195, 35452416)]
assert decoder.switches(scripts[18766][1]) == [{0:1, 1:14}]
assert decoder.switches(scripts[18767][1]) == [{0:1, 1:6}]
assert ops(18767)[28:32] == [(0x35e, 0), (0x35e, 1), (0x730, 0), (0x592, 1)]
assert ops(18767)[38:48] == [(0x1ca, 35452416), (0x389, 0), (0x730, 0),
    (0x511, (0, 30)), (0x1d, 0), (0x511, (0, 1)), (0x730, 0),
    (0x511, (0, 30)), (0x585, 0), (0x895, 18771)]
assert decoder.switches(scripts[18768][1]) == [{1:1, 2:8, 3:19, 4:30}]
assert ops(18768)[20:22] == [(0x511, (2, "Cancelled")), (0x895, 18772)]
assert ops(18768)[31:33] == [(0x511, (2, "Interrupted")), (0x895, 18772)]
assert ops(18768)[42:44] == [(0x511, (2, "Finished")), (0x895, 18772)]
assert ops(18772)[:3] == [(0x25a, 0), (0x511, (0, (764 << 16) | 5)), (0x3c8, 0)]

evidence = {"revision": 950, "slot": slot, "interface": 764, "components": faces,
    "start": {"script": 18766, "arguments": ["direction (0 fills, 1 drains)", "game ticks", "RGB tint", "label"],
        "varc_mode": 7415, "varc_start": 7413, "varc_end": 7414,
        "formula": "start=clock(); end=clock()+30*ticks; ticksRemaining=(end-clock()+29)/30"},
    "end": {"script": 18768, "modes": {1:"silent completion", 2:"Cancelled", 3:"Interrupted", 4:"Finished"}},
    "sprites": sprites,
    "scripts": {id:{"instructions":cs.lines(ins), "switches":decoder.switches(tail)} for id,(ins,tail) in scripts.items()},
    "source": "https://runescape.wiki/w/Channel_Bar?oldid=36488815",
    "qualification": "Default white tint preserves the authored sprite colours; the Wiki does not document the server RGB argument."}
pinfile = ROOT / "Valthyron952/resources/native950/channel-bar-950.properties"
if "--write" in sys.argv:
    (ROOT / "protocol-analysis/combat-authenticity-2026-09-30-channel-bar.json").write_text(json.dumps(evidence, indent=2)+"\n", encoding="utf-8")
    pinfile.write_text("# Paired950 native Channel Bar; independently derived by channel_bar_evidence.py\n"+
        f"count={len(pins)}\n"+"\n".join(f"{key}={value}" for key,value in sorted(pins.items()))+"\n", encoding="utf-8")
else:
    existing = dict(line.split("=",1) for line in pinfile.read_text(encoding="utf-8").splitlines() if line and not line.startswith("#"))
    assert int(existing.pop("count")) == len(pins)
    assert pins == existing, "channel UI runtime pins disagree with the paired cache"
print(f"PASS native950 Channel Bar: slot1053, interface764, exact start/countdown/end contracts, {len(pins)} hash pins")
