"""Fetch the RS3 wiki Bucket tables this stream needs, once, to local JSON.

Buckets: coordinates (map pins), npc_id (infobox identity), infobox_npc,
infobox_monster, removal_date. Paged with .limit()/.offset(); cached on disk so a
re-run does not re-crawl.
"""
import json
import os
import sys
import time
import urllib.parse
import urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "buckets")
os.makedirs(OUT, exist_ok=True)
UA = "950RevTest-top50-pass/1.0 (local research; contact via local operator)"
API = "https://runescape.wiki/api.php"


def query(q):
    url = API + "?" + urllib.parse.urlencode({"action": "bucket", "format": "json", "query": q})
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    for attempt in range(5):
        try:
            with urllib.request.urlopen(req, timeout=120) as fh:
                data = json.loads(fh.read().decode("utf-8"))
            if "error" in data:
                raise RuntimeError(data["error"])
            return data.get("bucket", [])
        except RuntimeError:
            raise
        except Exception as exc:  # network hiccup
            if attempt == 4:
                raise
            sys.stderr.write("retry %d: %s\n" % (attempt, exc))
            time.sleep(3 * (attempt + 1))


def dump(name, bucket, fields, page=2500, where=None):
    path = os.path.join(OUT, name + ".json")
    if os.path.exists(path) and os.path.getsize(path) > 2:
        print("cached %s (%d bytes)" % (path, os.path.getsize(path)))
        return path
    rows = []
    offset = 0
    select = ",".join("'%s'" % f for f in fields)
    while True:
        q = "bucket('%s').select(%s)" % (bucket, select)
        if where:
            q += where
        q += ".limit(%d).offset(%d).run()" % (page, offset)
        batch = query(q)
        rows.extend(batch)
        print("  %s offset=%d got=%d total=%d" % (bucket, offset, len(batch), len(rows)))
        if len(batch) < page:
            break
        offset += page
        time.sleep(0.4)
    with open(path, "w", encoding="utf-8") as fh:
        json.dump(rows, fh)
    print("wrote %s rows=%d" % (path, len(rows)))
    return path


if __name__ == "__main__":
    dump("coordinates", "coordinates", ["page_name", "type", "title", "x", "y", "plane", "mapid"])
    dump("npc_id", "npc_id", ["page_name", "id"])
    dump("infobox_npc", "infobox_npc", ["page_name", "npc_id", "location", "is_members_only", "examine", "options"])
    dump("infobox_monster", "infobox_monster", ["page_name", "id", "name", "version_anchor", "combat_level", "size", "is_aggressive", "slayer_level"])
    dump("removal_date", "removal_date", ["page_name", "date_text", "date", "year"])
