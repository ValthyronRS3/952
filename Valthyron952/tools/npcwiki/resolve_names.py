"""Ask the wiki what a 910-era creature name is called today (redirect resolution).

For a 910 name no 950 cache id still carries, the creature may simply have been renamed.
The wiki keeps the old name as a redirect, so `action=query&redirects` resolves it to the
current page, whose INFOBOX then publishes the current ids. Cached on disk.
"""
import json
import os
import time
import urllib.parse
import urllib.request

import common

HERE = os.path.dirname(os.path.abspath(__file__))
UA = "950RevTest-top50-pass/1.0 (local research; contact via local operator)"
OUT = os.path.join(HERE, "name-redirects.json")


def resolve(titles):
    got = {}
    titles = list(titles)
    for i in range(0, len(titles), 40):
        chunk = titles[i:i + 40]
        url = "https://runescape.wiki/api.php?" + urllib.parse.urlencode({
            "action": "query", "format": "json", "redirects": "1",
            "titles": "|".join(chunk),
        })
        req = urllib.request.Request(url, headers={"User-Agent": UA})
        with urllib.request.urlopen(req, timeout=120) as fh:
            data = json.loads(fh.read().decode("utf-8"))
        q = data.get("query", {})
        norm = {n["from"]: n["to"] for n in q.get("normalized", [])}
        red = {r["from"]: r["to"] for r in q.get("redirects", [])}
        missing = {p["title"] for p in q.get("pages", {}).values() if "missing" in p}
        for t in chunk:
            cur = norm.get(t, t)
            seen = 0
            while cur in red and seen < 5:
                cur = red[cur]
                seen += 1
            got[t] = None if cur in missing else cur
        time.sleep(0.3)
    return got


def main():
    if os.path.exists(OUT):
        print("cached", OUT)
        return
    verdict = common.verdict_fn()
    legacy = common.legacy910()
    byid, byname = common.dumps_npcs()
    rows = common.spawns_json()
    ids = {int(r["npcId"]) for r in rows}
    wanted = set()
    for i in sorted(ids):
        if verdict(i)[0] in ("same", "restyled"):
            continue
        old = legacy.get(i)
        if not old:
            continue
        name = old.get("n")
        if not name or name == "<unnamed>":
            continue
        wanted.add(name.strip())
    print("distinct 910 names behind refused ids:", len(wanted))
    got = resolve(sorted(wanted))
    with open(OUT, "w", encoding="utf-8") as fh:
        json.dump(got, fh, indent=1)
    live = {k: v for k, v in got.items() if v}
    print("resolved to a live wiki page:", len(live))
    for k, v in sorted(live.items())[:40]:
        print("   %-32s -> %s" % (k, v))


if __name__ == "__main__":
    main()
