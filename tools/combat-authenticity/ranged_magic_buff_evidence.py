"""Verify paired-950 combat status timer writers/readers, then retain evidence and pins.

Run with --write to regenerate the reviewed artifacts; without it compare the pins.
No cache writes. Timer flags alone are never accepted as evidence of a usable route.
"""
import hashlib
import json
from pathlib import Path
import sys

sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
import cache950 as cache
import verify_950_lodestones as decoder
import verify_950_ui_scripts as cs

# Struct: exact native timer variable; CS2 domain2 is client varc.
TIMERS = {52778: 35703296, 46308: 35377664, 46309: 35377664,
          52801: 35702016, 52802: 35701760, 45563: 35706368,
          52779: 35703552, 48283: 35420416, 44066: 35324160,
          44820: 35324672, 44068: 35324416, 49070: 35436032,
          50228: 35550464,  # Prayer agent independently traced Eclipsed Soul.
          48348:35419392, 48349:35419904, 52063:35686144,
          48351:35420160, 52065:35685888,
          52776:35703808, 49534:35449344, 40939:35214848,
          14662:35704576,44793:35311104,46213:35363840,37216:35248128,
          47053:35369728,45447:35335680,49540:35451136,51667:35679488,44040:35323904,39029:35180544}
STACKS = {44066: 9912, 44820: 9913, 44040: 9911}
SCRIPT_IDS = (4252, 11073, 11077, 10886, 17464, 20086)
scripts = {sid: decoder.script(sid) for sid in SCRIPT_IDS}

def case(sid, struct):
    ins, tail = scripts[sid]
    tables = decoder.switches(tail)
    for i, (_, _, opcode, operand, _) in enumerate(ins):
        if opcode != 0x51a or struct not in tables[operand]:
            continue
        table = tables[operand]
        start = i + 1 + table[struct]
        end = min([i + 1 + v for v in table.values() if i + 1 + v > start] + [len(ins)])
        return ins[start:end]
    return []

def ops(ins):
    return [(row[2], row[3]) for row in ins]

assert ops(scripts[4252][0][:6]) == [(0x389, 0), (0x35e, 1),
    (0x511, (0, 30)), (0x51e, 0), (0x1d, 0), (0x592, 2)], "duration formula changed"
evidence = {"revision": 950, "timer_formula": "client clock + ticks * 30", "rows": []}
pins = {}
for sid in SCRIPT_IDS:
    pins[f"12.{sid}.0"] = hashlib.sha256(cache.archive(12, sid)[0]).hexdigest()
for struct, variable in TIMERS.items():
    p = cache.params(struct)
    assert p[8109] == (1 if struct in (44068,48348,48349,52063,14662,44793,49540,51667,39029) else 0) and p[8112] == 1
    assert (p.get(8114,0)==0 if struct in (14662,44793) else p[8114]>0) and p[8115] > 0
    write, read = case(4252, struct), case(11073, struct)
    assert ops(write[:2]) == [(0x35e, 2), (0x195, variable)], (struct, "writer")
    assert ops(read[:2]) == [(0x1ca, variable), (0x495, 0)], (struct, "reader")
    row = {"struct": struct, "name": p[2794], "timer_variable": variable,
           "timer_varc": (variable >> 8) & 0xffff, "params": p,
           "writer": list(cs.lines(write)), "reader": list(cs.lines(read))}
    if struct in (14662,44793):
        raw=cache.archive(2,11)[8114]
        assert raw.hex()=='6500020000000000', 'native category default changed'
        pins['2.11.8114']=hashlib.sha256(raw).hexdigest()
        row['category_default']='0: parameter8114 opcode101 type0, opcode2 int0; exact statuses omit explicit category'
    if struct in STACKS:
        stack = case(11077, struct)
        assert p[8110] == 1 and ops(stack[:2]) == [(0x1ca, STACKS[struct] << 8), (0x495, 0)]
        row["stack_varp"] = STACKS[struct]
        row["stack_reader"] = list(cs.lines(stack))
    if struct in (46308, 46309):
        assert not case(11077, struct) and 9486 not in p
        row["limitation"] = "950 stack reader returns zero; painter hides zero. Timer/icon only, no invented reduction counter."
    evidence["rows"].append(row)
    pins[f"22.{struct >> 5}.{struct & 31}"] = hashlib.sha256(cache.archive(22, struct >> 5)[struct & 31]).hexdigest()
for struct, varp, maximum, helper in ((48350,11085,5,17464),(52064,12291,4,20086)):
    p=cache.params(struct)
    assert p[8109]==0 and p[8110]==1 and 8112 not in p and p[8114]>0 and p[8115]>0
    read=case(11077,struct)
    # Decoder normalizes native950 opcode0x5eb to the matching947 opcode0xc2 (integer remainder).
    assert ops(read[:3])==[(0x1ca,varp<<8),(0x895,helper),(0xc2,0)], (struct,"weapon stack reader")
    assert ops(scripts[helper][0][:2])==[(0x511,(0,maximum)),(0x495,0)]
    evidence["rows"].append({"struct":struct,"name":p[2794],"params":p,"stack_varp":varp,"stack_reader":list(cs.lines(read)),"maximum_helper":helper})
    pins[f"22.{struct>>5}.{struct&31}"]=hashlib.sha256(cache.archive(22,struct>>5)[struct&31]).hexdigest()
p=cache.params(40938)
assert p[8109]==0 and 8112 not in p and 8110 not in p and p[8114]>0 and p[8115]>0
assert not case(11073,40938) and not case(11077,40938)
evidence["rows"].append({"struct":40938,"name":p[2794],"params":p,"route":"untimed readiness icon"})
pins[f"22.{40938>>5}.{40938&31}"]=hashlib.sha256(cache.archive(22,40938>>5)[40938&31]).hexdigest()
for struct in (14865,39026):
    p=cache.params(struct)
    assert p[8109]==0 and 8112 not in p and 8110 not in p and p[8114]>0 and p[8115]>0
    assert not case(11073,struct) and not case(11077,struct)
    evidence["rows"].append({"struct":struct,"name":p[2794],"params":p,"route":"untimed armed spell icon"})
    pins[f"22.{struct>>5}.{struct&31}"]=hashlib.sha256(cache.archive(22,struct>>5)[struct&31]).hexdigest()
resource = ROOT / "Valthyron952/resources/native950/ranged-magic-buffs-950.properties"
encoded = "# Paired 950 scripts and combat status structs; generated by ranged_magic_buff_evidence.py\n"
encoded += f"count={len(pins)}\n" + "".join(f"{k}={v}\n" for k, v in sorted(pins.items()))
if "--write" in sys.argv:
    resource.write_text(encoded, encoding="utf-8")
    (ROOT / "protocol-analysis/combat-authenticity-2026-09-30-ranged-magic-buffs.json").write_text(json.dumps(evidence, indent=2) + "\n", encoding="utf-8")
else:
    assert resource.read_text(encoding="utf-8") == encoded, "Pinned combat UI definitions drifted"
print(f"PASS: {len(TIMERS)} exact paired timer routes, {len(STACKS)} stack varps, {len(pins)} SHA-256 pins")

