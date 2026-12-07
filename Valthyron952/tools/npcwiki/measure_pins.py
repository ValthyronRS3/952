"""Measure the NPC-pin harvest funnel, gate by gate."""
import collections
import common

tiles, per_area = common.existing_tables()
pins = common.npc_pins()
infobox = common.page_infobox_ids()
removed = common.removed_pages()
byid, byname = common.dumps_npcs()

# Map ids whose pins the EARLIER verified harvest landed on exactly: world-frame evidence.
evidence = collections.Counter()
for p in pins:
    if (p["pinId"], p["x"], p["y"], p["plane"]) in tiles:
        evidence[p["mapid"]] += 1
TRUSTED = {m for m, n in evidence.items() if n >= 5 and m is not None and m >= 0}
print("trusted map ids (>=5 exact matches with shipped tables):", sorted(TRUSTED))

covered_regions = {((x >> 6) << 8) + (y >> 6) for (_, x, y, _) in tiles}
print("regions covered by shipped tables:", len(covered_regions))


def norm(name):
    if not name:
        return ""
    n = name.strip()
    if n.endswith(")") and "(" in n:
        n = n[: n.rindex("(")].strip()
    return n.lower()


gate = collections.Counter()
kept = []
for p in pins:
    if p["mapid"] not in TRUSTED:
        gate["mapid not evidenced world-frame"] += 1
        continue
    if (p["pinId"], p["x"], p["y"], p["plane"]) in tiles:
        gate["already a shipped overlay row"] += 1
        continue
    if p["page"] in removed:
        gate["wiki removal_date"] += 1
        continue
    ids = infobox.get(p["page"])
    if not ids:
        gate["page publishes no infobox npc id"] += 1
        continue
    if p["pinId"] not in ids:
        gate["pin id not published by the page infobox"] += 1
        continue
    cache = byid.get(p["pinId"])
    if cache is None or cache == "<unnamed>":
        gate["no named 950 definition"] += 1
        continue
    if norm(cache) != norm(p["page"]):
        gate["cache name != wiki page name"] += 1
        continue
    if not (0 <= p["plane"] <= 3) or not (1 <= p["x"] <= 16383) or not (1 <= p["y"] <= 16383):
        gate["tile out of range"] += 1
        continue
    kept.append(p)

print()
for k, v in gate.most_common():
    print("  %-45s %6d" % (k, v))
print("KEPT (pre-cache-validation): %d" % len(kept))

reg = collections.Counter()
for p in kept:
    reg[((p["x"] >> 6) << 8) + (p["y"] >> 6)] += 1
print("distinct regions in kept rows:", len(reg))
print("kept rows in regions a shipped table already covers:",
      sum(v for r, v in reg.items() if r in covered_regions))
print("kept rows in NEW regions:", sum(v for r, v in reg.items() if r not in covered_regions))
print("top new regions:", [(r, n) for r, n in reg.most_common(25) if r not in covered_regions][:25])
print("distinct pages kept:", len({p["page"] for p in kept}))
print("distinct ids kept:", len({p["pinId"] for p in kept}))
print("by mapid:", collections.Counter(p["mapid"] for p in kept).most_common(20))
