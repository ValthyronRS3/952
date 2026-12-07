"""Where do the surviving pins actually sit? Cluster them into 128x128-tile blocks."""
import collections

import common
import measure_pins as mp  # noqa: F401  (unused, kept for parity)


def main():
    tiles, _ = common.existing_tables()
    pins = common.npc_pins()
    infobox = common.page_infobox_ids()
    removed = common.removed_pages()
    byid, _ = common.dumps_npcs()

    evidence = collections.Counter()
    for p in pins:
        if (p["pinId"], p["x"], p["y"], p["plane"]) in tiles:
            evidence[p["mapid"]] += 1
    trusted = {m for m, n in evidence.items() if n >= 5 and m is not None and m >= 0}

    claimed_tiles = {(x, y, pl) for (_, x, y, pl) in tiles}

    def nm(s):
        s = (s or "").strip()
        if s.endswith(")") and "(" in s:
            s = s[: s.rindex("(")].strip()
        return s.lower()

    kept = []
    for p in pins:
        if p["mapid"] not in trusted:
            continue
        if (p["x"], p["y"], p["plane"]) in claimed_tiles:
            continue
        if p["page"] in removed:
            continue
        ids = infobox.get(p["page"])
        if not ids or p["pinId"] not in ids:
            continue
        cache = byid.get(p["pinId"])
        if not cache or cache == "<unnamed>":
            continue
        if nm(cache) not in (nm(p["page"]), nm(p["pinName"] or "")):
            continue
        kept.append(p)

    print("kept", len(kept))
    block = collections.Counter()
    pages = collections.defaultdict(collections.Counter)
    for p in kept:
        b = (p["x"] >> 7, p["y"] >> 7)
        block[b] += 1
        pages[b][p["page"]] += 1
    print("blocks", len(block))
    for b, n in block.most_common(45):
        print("  x %5d-%5d  y %5d-%5d  n=%4d  %s" % (
            b[0] << 7, (b[0] << 7) + 127, b[1] << 7, (b[1] << 7) + 127, n,
            ", ".join(k for k, _ in pages[b].most_common(4))))


if __name__ == "__main__":
    main()
