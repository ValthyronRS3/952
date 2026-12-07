"""Resolve every MUTE placed 950 NPC identity to its location-specific RuneScape Wiki page.

TOP50 #6 round 2, work item 1: "271 Talk-capable names (463 placements) stay mute because no
Transcript page exists under that exact 950 name - typically because the wiki title is a
disambiguation such as 'Cook', 'Goblin' or 'Guard'. Build the per-name mapping the previous pass
declined to invent: resolve each mute name to its location-specific wiki page using the NPC's tile
and the wiki's own disambiguation links, and harvest that page. Every mapping needs a citation;
leave unresolved names mute and count them."

Two routes, both citing the wiki's own data - nothing here is invented:

  1. `infobox_npc` (Bucket API). The wiki's NPC infoboxes publish the game's own NPC ids. The whole
     table is downloaded once (11,350 rows) and cached, and an identity resolves when EXACTLY ONE
     infobox page carries this identity's id AND that page's title base (the title without its
     parenthetical) equals the 950 cache name for the id. Citation: `infobox_npc:<id>`.
     This is the strong route: it is the wiki stating which page is this exact NPC.
  2. Transcript-namespace listing + the placement's own location. For an identity route 1 cannot
     answer, the Transcript: namespace is listed by the cache name as a prefix
     (`list=allpages&apnamespace=120`), which yields the wiki's own set of location-specific
     titles (`Transcript:Guard (Falador)`, `Transcript:Goblin (Goblin Village)`). A title is
     accepted only when its parenthetical matches a location word of the table that PLACES this
     identity - the overlay file name (falador-npcs-950.tsv -> Falador) or the `area` column of
     modern-area-npcs-950.tsv - and only when exactly one candidate matches. Citation:
     `allpages:<cache name>|<overlay>`.
     An identity placed only by data/npcs/spawns.json has no location table of its own, so its
     location words come from its TILE: an overlay row for the SAME cache name within 20 tiles on
     the same plane names the place the wiki puts that NPC in (the overlay tables are themselves
     harvested from the wiki's {{LocLine}} / {{NPC map}} pins under a named location - see each
     file's own header). Citation: `spawns-tile:<x>,<y>,<plane>|overlay:<slug>`.

Output (NOT a resource): temp/top50/wiki/dialogue3/mute-resolution.tsv
  npcId <TAB> cacheName <TAB> wikiPage <TAB> evidence
harvest_transcripts.py reads it, harvests those pages and writes the resource
resources/native950/dialogue-mutemap-950.tsv for the identities that actually produced lines.

Run (Git Bash): python <worktree>/tools/dialogue/resolve_mute_names.py [--offline]
"""
import collections, io, json, os, re, sys, time, urllib.parse, urllib.request

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8", errors="replace")
ROOT = r"C:/Users/developer/Desktop/950RevTest"
WT = os.environ.get("DIALOGUE3_WT", ROOT + "/temp/top50/wt/dialogue3")
WIKI2 = ROOT + "/temp/top50/wiki/dialogue2"
WIKI = ROOT + "/temp/top50/wiki/dialogue3"
COVERAGE = WT + "/reports/r3-dialogue3-coverage-2026-09-21.tsv"
BUCKET = WIKI2 + "/infobox_npc.json"
PREFIX_CACHE = WIKI + "/transcript-prefixes.json"
PREFIX_CACHE_R2 = WIKI2 + "/transcript-prefixes.json"
PINS_CACHE = WIKI + "/candidate-pins.json"
OUT = WIKI + "/mute-resolution.tsv"
UNRESOLVED = WIKI + "/mute-unresolved.tsv"
UA = {"User-Agent": "950RevTest-top50/1.0 (local research; dialogue3 stream)"}
TRANSCRIPT_NS = 120

# Overlay table -> the location words its own file name and the wiki use for that place. The key is
# the overlay slug (<slug>-npcs-950.tsv) or, for modern-area-npcs-950.tsv, its `area` column.
LOCATIONS = {
    "alkharid": ["Al Kharid"], "apeatoll": ["Ape Atoll"],
    "ardougne": ["East Ardougne", "West Ardougne", "Ardougne"],
    "barbarian": ["Barbarian Village"], "brimhaven": ["Brimhaven"],
    "brimhavendungeon": ["Brimhaven Dungeon"], "burthorpe": ["Burthorpe"],
    "camelot": ["Camelot", "Seers' Village"], "canifis": ["Canifis"], "catherby": ["Catherby"],
    "draynor": ["Draynor Village", "Draynor Manor", "Draynor"], "edgeville": ["Edgeville"],
    "edgevilledungeon": ["Edgeville Dungeon"], "etceteria": ["Etceteria"],
    "falador": ["Falador"], "gutanoth": ["Gu'Tanoth"],
    "gwd1": ["God Wars Dungeon"], "gwd2": ["Heart of Gielinor"],
    "havenhythe": ["Havenhythe"], "jatizso": ["Jatizso"], "kalphitehive": ["Kalphite Hive"],
    "lletya": ["Lletya"], "lumbridge": ["Lumbridge"],
    "lumbridgeswampcaves": ["Lumbridge Swamp Caves", "Lumbridge Swamp"],
    "lunarisle": ["Lunar Isle"], "melee-training": ["Combat Training Camp", "Burthorpe"],
    "mosleharmless": ["Mos Le'Harmless"], "mosleharmlesscaves": ["Mos Le'Harmless Cave"],
    "musapoint": ["Musa Point", "Karamja"], "nardah": ["Nardah"], "neitiznot": ["Neitiznot"],
    "pollnivneach": ["Pollnivneach"], "portsarim": ["Port Sarim"], "prifddinas": ["Prifddinas"],
    "rellekka": ["Rellekka"], "rimmington": ["Rimmington"], "seers": ["Seers' Village"],
    "senntisten": ["Senntisten"], "shilo": ["Shilo Village"],
    "taibwowannai": ["Tai Bwo Wannai"], "taverley": ["Taverley"],
    "taverleydungeon": ["Taverley Dungeon"], "varrock": ["Varrock", "East Varrock"],
    "witchaven": ["Witchaven"], "yanille": ["Yanille"],
    "anachronia": ["Anachronia"], "digsites": ["excavation sites", "Archaeology"],
    "menaphos": ["Menaphos"], "um": ["City of Um", "Um"],
}


def api(params, tries=4):
    url = "https://runescape.wiki/api.php?" + urllib.parse.urlencode(params)
    for attempt in range(tries):
        try:
            return json.load(urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=300))
        except Exception:
            if attempt == tries - 1:
                raise
            time.sleep(3 * (attempt + 1))


def bucket_index(offline):
    """{npcId: {page titles}} from the wiki's own infobox_npc table, downloaded once and cached."""
    if not os.path.exists(BUCKET):
        if offline:
            raise SystemExit("no cached %s and --offline was given" % BUCKET)
        rows, off = [], 0
        while True:
            data = api({"action": "bucket", "format": "json",
                        "query": "bucket('infobox_npc').select('page_name','page_name_sub','npc_id')"
                                 ".limit(5000).offset(%d).run()" % off})
            if data.get("error"):
                raise SystemExit("bucket error: " + data["error"])
            batch = data.get("bucket", [])
            rows += batch
            print("  infobox_npc offset %d: %d rows" % (off, len(batch)))
            if len(batch) < 5000:
                break
            off += 5000
            time.sleep(0.4)
        os.makedirs(WIKI, exist_ok=True)
        json.dump(rows, open(BUCKET, "w", encoding="utf-8"))
    rows = json.load(open(BUCKET, encoding="utf-8"))
    out = collections.defaultdict(set)
    for row in rows:
        ids = row.get("npc_id") or []
        if isinstance(ids, str):
            ids = [ids]
        for value in ids:
            try:
                out[int(str(value).strip())].add(row["page_name"])
            except ValueError:
                continue
    print("infobox_npc rows: %d, distinct npc ids: %d" % (len(rows), len(out)))
    return out


def title_base(title):
    return re.sub(r"\s*\([^)]*\)\s*$", "", title).strip()


def parenthetical(title):
    m = re.search(r"\(([^)]*)\)\s*$", title)
    return m.group(1).strip() if m else ""


def prefixes(names, offline):
    """{cacheName: [Transcript: titles starting with it]} - the wiki's own disambiguation set."""
    cached = {}
    if os.path.exists(PREFIX_CACHE_R2):
        cached = json.load(open(PREFIX_CACHE_R2, encoding="utf-8"))
    if os.path.exists(PREFIX_CACHE):
        cached.update(json.load(open(PREFIX_CACHE, encoding="utf-8")))
    todo = [n for n in names if n not in cached]
    if todo and offline:
        print("  --offline: %d prefixes unlisted" % len(todo))
    for i, name in enumerate(todo):
        if offline:
            break
        data = api({"action": "query", "list": "allpages", "apnamespace": TRANSCRIPT_NS,
                    "apprefix": name, "aplimit": 100, "format": "json", "formatversion": 2})
        cached[name] = [p["title"] for p in data.get("query", {}).get("allpages", [])]
        if (i + 1) % 20 == 0:
            print("  listed %d/%d prefixes" % (i + 1, len(todo)))
        time.sleep(0.25)
    if todo and not offline:
        os.makedirs(WIKI, exist_ok=True)
        json.dump(cached, open(PREFIX_CACHE, "w", encoding="utf-8"))
    return cached


# Categories of the coverage measurement this resolver is asked to answer: the identities that are
# mute, plus the ones a PREVIOUS run of this resolver already gave their own page. The second group
# matters because the coverage probe measures the table as it stands: once an identity has an
# `id:` conversation it is no longer "mute", so leaving it out would silently drop its resolution on
# the next round. Re-resolving it is idempotent.
NEEDS_RESOLUTION = ("mute-no-transcript", "mute-refused-id",
                    "transcript-identity", "transcript-identity-unported")


def mute_identities():
    """[(npcId, cacheName, [sources])] from the committed coverage measurement."""
    rows = []
    for line in open(COVERAGE, encoding="utf-8", errors="replace"):
        if line.startswith("#"):
            continue
        cell = line.rstrip("\n").split("\t")
        if len(cell) < 6 or cell[4] not in NEEDS_RESOLUTION:
            continue
        rows.append((int(cell[0]), cell[1], cell[5].split(",")))
    return rows


def areas_for(npc_id, name, sources):
    """The location words of every table that places this identity, and how they were reached."""
    words, why = [], []
    for source in sources:
        if not source.startswith("overlay:"):
            continue
        slug = source[len("overlay:"):]
        for area in (overlay_areas(slug).get(npc_id) or ({slug} if slug != "modern-area" else set())):
            if LOCATIONS.get(area):
                words += LOCATIONS[area]
                why.append("overlay:" + slug)
    if not words:
        # No location table places it: take the place from the tile instead.
        for x, y, plane in spawn_tiles().get(npc_id, ()):
            for slug, area, ox, oy, op in overlay_rows_named(name):
                if op == plane and abs(ox - x) <= 20 and abs(oy - y) <= 20 and LOCATIONS.get(area):
                    words += LOCATIONS[area]
                    why.append("spawns-tile:%d,%d,%d|overlay:%s" % (x, y, plane, slug))
    return words, sorted(set(why))


PLACEMENT_HEADER = "npcId\tx\ty\tplane\twanderRadius\tcacheName\tarea"
_overlays = None


def overlays():
    """{slug: [(area, npcId, cacheName, x, y, plane)]} for the real PLACEMENT tables only.

    melee-training-npcs-950.tsv matches the *-npcs-950.tsv glob but is a life-points / Defence
    table with no coordinates (header `id name lifepoints ...`), so it is not a placement source;
    the previous pass's harvester counted its ids as placed. Only files whose own header is the
    placement header are read here."""
    global _overlays
    if _overlays is not None:
        return _overlays
    _overlays = {}
    res = WT + "/resources/native950"
    for file in sorted(os.listdir(res)):
        if not file.endswith("-npcs-950.tsv"):
            continue
        slug = file[:-len("-npcs-950.tsv")]
        rows, placement = [], False
        for line in open(os.path.join(res, file), encoding="utf-8", errors="replace"):
            if line.startswith("#"):
                if line.strip("#\n").strip() == PLACEMENT_HEADER:
                    placement = True
                continue
            if not line.strip():
                continue
            cell = line.rstrip("\n").split("\t")
            if placement and len(cell) >= 7 and cell[0].isdigit():
                rows.append((cell[6] if slug == "modern-area" else slug, int(cell[0]), cell[5],
                             int(cell[1]), int(cell[2]), int(cell[3])))
        if placement:
            _overlays[slug] = rows
    return _overlays


def overlay_areas(slug):
    out = collections.defaultdict(set)
    for area, npc_id, _, _, _, _ in overlays().get(slug, ()):
        out[npc_id].add(area)
    return out


def overlay_rows_named(name):
    out = []
    for slug, rows in overlays().items():
        for area, _, cache_name, x, y, plane in rows:
            if cache_name == name:
                out.append((slug, area, x, y, plane))
    return out


# ----------------------------------------------------------------------- route 3: the tile itself

# How near a wiki map pin must be to the placed tile, in tiles, for the pin's page to be accepted as
# this identity's page. The overlay tables and spawns.json are themselves derived from the wiki's
# pins, so a placement of the RIGHT character sits within a few tiles of one of its own pins; 10
# tiles is well inside the smallest gap between two same-named locations in the candidate sets.
PIN_RADIUS = 10


def candidate_pins(titles, offline):
    """{page title: [(x, y, plane)]} - the wiki's OWN map pins for these pages ('coordinates').

    The pins are used for LOCATION only, never for identity: which NPC this is comes from the
    cache name matching the title's base, exactly as route 2. (Map-table npc ids can be stale,
    which is why identity is never taken from here.)"""
    cached = {}
    if os.path.exists(PINS_CACHE):
        cached = json.load(open(PINS_CACHE, encoding="utf-8"))
    todo = [t for t in titles if t not in cached]
    if todo and offline:
        print("  --offline: %d candidate pin sets unfetched" % len(todo))
    for index, title in enumerate(todo):
        if offline:
            break
        quoted = title.replace("'", "\\'")
        data = api({"action": "bucket", "format": "json",
                    "query": "bucket('coordinates').select('page_name','x','y','plane')"
                             ".where('page_name','%s').limit(500).run()" % quoted})
        rows = [] if data.get("error") else data.get("bucket", [])
        pins = []
        for row in rows:
            xs, ys = row.get("x") or [], row.get("y") or []
            if isinstance(xs, (int, str)):
                xs = [xs]
            if isinstance(ys, (int, str)):
                ys = [ys]
            for x, y in zip(xs, ys):
                try:
                    pins.append([int(x), int(y), int(row.get("plane") or 0)])
                except (TypeError, ValueError):
                    continue
        cached[title] = pins
        if (index + 1) % 20 == 0:
            print("  fetched %d/%d candidate pin sets" % (index + 1, len(todo)))
        time.sleep(0.3)
    if todo and not offline:
        os.makedirs(WIKI, exist_ok=True)
        json.dump(cached, open(PINS_CACHE, "w", encoding="utf-8"))
    return cached


def near_pin(tiles, pins):
    """The closest (distance, pin) between any placed tile and any wiki pin on the same plane."""
    best = None
    for x, y, plane in tiles:
        for px, py, pplane in pins:
            if pplane != plane:
                continue
            distance = max(abs(px - x), abs(py - y))
            if best is None or distance < best[0]:
                best = (distance, (x, y, plane), (px, py, pplane))
    return best


_placed_tiles = None


def placed_tiles():
    """{npcId: [(x, y, plane)]} from spawns.json AND every placement overlay."""
    global _placed_tiles
    if _placed_tiles is None:
        _placed_tiles = collections.defaultdict(list)
        for npc_id, rows in spawn_tiles().items():
            _placed_tiles[npc_id] += list(rows)
        for rows in overlays().values():
            for _, npc_id, _, x, y, plane in rows:
                _placed_tiles[npc_id].append((x, y, plane))
    return _placed_tiles


_tiles = None


def spawn_tiles():
    """{npcId: [(x, y, plane)]} from data/npcs/spawns.json."""
    global _tiles
    if _tiles is None:
        _tiles = collections.defaultdict(list)
        for row in json.load(open(WT + "/data/npcs/spawns.json", encoding="utf-8", errors="replace")):
            where = row.get("location") or {}
            if "x" in where and "y" in where:
                _tiles[row["npcId"]].append((where["x"], where["y"], where.get("z", 0)))
    return _tiles


def main():
    offline = "--offline" in sys.argv
    index = bucket_index(offline)
    identities = mute_identities()
    print("mute identities: %d over %d names" % (len(identities), len({n for _, n, _ in identities})))

    resolved, unresolved = [], []
    needs_prefix = []
    for npc_id, name, sources in identities:
        candidates = sorted(t for t in index.get(npc_id, ()) if title_base(t).lower() == name.lower())
        if len(candidates) == 1:
            resolved.append((npc_id, name, candidates[0], "infobox_npc:%d" % npc_id))
        else:
            needs_prefix.append((npc_id, name, sources, len(candidates)))
    print("resolved by infobox_npc: %d" % len(resolved))

    listing = prefixes(sorted({n for _, n, _, _ in needs_prefix}), offline)
    # Route 3 needs the wiki's own map pins for every location-disambiguated candidate title of a
    # name the first two routes could not answer; fetched once and cached.
    wanted = set()
    for npc_id, name, sources, ambiguous in needs_prefix:
        for title in listing.get(name, []):
            bare = title[len("Transcript:"):]
            if title_base(bare).lower() == name.lower() and parenthetical(bare):
                wanted.add(bare)
    pins = candidate_pins(sorted(wanted), offline)

    by_route = collections.Counter()
    for npc_id, name, sources, ambiguous in needs_prefix:
        words, why = areas_for(npc_id, name, sources)
        titles = [t[len("Transcript:"):] for t in listing.get(name, [])]
        local = [t for t in titles if title_base(t).lower() == name.lower() and parenthetical(t)]
        # Route 2: a location-disambiguated title of this exact name, matched against a location
        # word of the table that places this identity.
        hits = sorted({t for t in local if any(w.lower() == parenthetical(t).lower() for w in words)})
        if len(hits) == 1:
            resolved.append((npc_id, name, hits[0], "allpages:%s|%s" % (name, ",".join(why))))
            by_route["allpages"] += 1
            continue
        # Route 3: the placing table's TILE against the wiki's own map pins for each candidate
        # page. "Goblin" is thirteen identities and fifty-one placements with no location table and
        # twenty candidate titles; nothing but the tile can say which Goblin they are.
        near = []
        tiles = placed_tiles().get(npc_id) or []
        for title in local:
            best = near_pin(tiles, pins.get(title) or [])
            if best and best[0] <= PIN_RADIUS:
                near.append((best[0], title, best[1], best[2]))
        near.sort()
        if len(near) == 1 or (len(near) > 1 and near[0][0] < near[1][0]):
            distance, title, tile, pin = near[0]
            resolved.append((npc_id, name, title, "coordinates:%s|tile %d,%d,%d is %d from pin %d,%d,%d"
                             % (title, tile[0], tile[1], tile[2], distance, pin[0], pin[1], pin[2])))
            by_route["coordinates"] += 1
            continue
        why = ("infobox_npc gave %d name-matching pages" % ambiguous) if ambiguous else "no infobox_npc row"
        if not words:
            why += "; no location table places it"
        elif hits:
            why += "; %d location titles matched (%s)" % (len(hits), ", ".join(hits))
        else:
            why += "; no Transcript title matches %s" % (words or "-")
        if not local:
            why += "; no location-specific Transcript title of this name exists"
        elif not near:
            why += "; no candidate page has a wiki map pin within %d tiles of %d placed tile(s)" % (PIN_RADIUS, len(tiles))
        else:
            why += "; %d candidate pages tie at %d tiles (%s)" % (
                sum(1 for row in near if row[0] == near[0][0]), near[0][0],
                ", ".join(row[1] for row in near if row[0] == near[0][0]))
        unresolved.append((npc_id, name, why))
    print("resolved by route: infobox_npc %d, allpages %d, coordinates %d"
          % (len(resolved) - by_route["allpages"] - by_route["coordinates"],
             by_route["allpages"], by_route["coordinates"]))
    print("resolved in total: %d, unresolved: %d" % (len(resolved), len(unresolved)))

    os.makedirs(WIKI, exist_ok=True)
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# npcId\tcacheName\twikiPage\tevidence - mute placed identity -> its own wiki page\n")
        for row in sorted(resolved):
            f.write("\t".join(str(c) for c in row) + "\n")
    with open(UNRESOLVED, "w", encoding="utf-8", newline="\n") as f:
        f.write("# npcId\tcacheName\twhy - mute placed identities this resolver leaves mute\n")
        for row in sorted(unresolved):
            f.write("\t".join(str(c) for c in row) + "\n")
    print("wrote", OUT, "and", UNRESOLVED)


if __name__ == "__main__":
    main()
