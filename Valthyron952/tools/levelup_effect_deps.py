#!/usr/bin/env python3
"""Compare the 910 and 950 dependency assets (model index 47, sequence index 20) behind the
level-up spotanims. Read-only; reuses the reader shape of tools/verify_950_player_effects.py."""
import sys, json
sys.path.insert(0, r"C:\Users\developer\Desktop\950RevTest\tools")
sys.dont_write_bytecode = True
import importlib.util
spec = importlib.util.spec_from_file_location("vpe", r"C:\Users\developer\Desktop\950RevTest\tools\verify_950_player_effects.py")
vpe = importlib.util.module_from_spec(spec); spec.loader.exec_module(vpe)

legacy = vpe.Cache(r"C:\Users\developer\Desktop\Valthyron-PS\data\cache", False)
modern = vpe.Cache(r"C:\Users\developer\Desktop\950RevTest\cache", True)
old, new = legacy.definitions(21), modern.definitions(21)

def fields(blob):
    r = vpe.Reader(blob); out = {}
    while True:
        op = r.integer(1)
        if op == 0: return out
        if op in (1, 2): out[op] = r.smart(7)
        else: return out   # stop at the first opcode we do not model

report = {}
for gid in (199, 1765, 1764, 1766):
    row = {"inBoth": gid in old and gid in new}
    if gid in old: row["legacyHex"] = old[gid].hex()
    if gid in new: row["modernHex"] = new[gid].hex()
    row["identicalDefinition"] = row["inBoth"] and old[gid] == new[gid]
    f = fields(new[gid]) if gid in new else {}
    model, seq = f.get(1), f.get(2)
    row["modelId"], row["sequenceId"] = model, seq
    for key, index, group, file in (("sequence", 20, (seq or 0) >> 7, (seq or 0) & 127),
                                    ("model47", 47, model or 0, 0)):
        try:
            a = legacy.archive(index, group)[file]
        except Exception as e:
            a = None
        try:
            b = modern.archive(index, group)[file]
        except Exception as e:
            b = None
        row[key] = dict(same=(a is not None and a == b), legacyLength=None if a is None else len(a),
                        modernLength=None if b is None else len(b),
                        legacySha256=None if a is None else vpe.sha(a),
                        modernSha256=None if b is None else vpe.sha(b))
    report[str(gid)] = row
print(json.dumps(report, indent=2))
