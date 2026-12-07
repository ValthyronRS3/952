"""Print the decoded components of one 950 interface. Read-only.

  python -B tools/retaliate/dump_interface.py <interface> [firstComponent] [lastComponent]
"""
import json, sys
import _cache950 as cache

iface = int(sys.argv[1])
lo = int(sys.argv[2]) if len(sys.argv) > 2 else 0
hi = int(sys.argv[3]) if len(sys.argv) > 3 else 99999
group = cache.archive(3, iface)
print("interface %d: %d components, ids %d..%d" % (iface, len(group), min(group), max(group)))
for cid in sorted(group):
    if cid < lo or cid > hi:
        continue
    try:
        decoded = cache.decode_component(group[cid])
    except Exception as failure:                     # noqa: BLE001 - a refusal is data here
        print(cid, "DECODE REFUSED", failure)
        continue
    slim = {k: v for k, v in decoded.items() if v not in (None, -1, 0, [], {}, False, "")}
    print(cid, json.dumps(slim, default=str))
