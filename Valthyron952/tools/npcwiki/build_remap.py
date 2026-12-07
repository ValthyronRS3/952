"""Resolve every refused spawns.json id to its current 950 id, or leave it refused.

Evidence for one remap row, all of it required:
  1. the 910 definition's name, from protocol-analysis/id-validity/legacy-910-dump.json;
  2. a 950 cache id carrying that name (dumps/npcs.txt = the installed cache). When no 950
     id still carries it, the wiki's own redirect for that exact title says what the creature
     is called now, and the modern name is used instead;
  3. the RS3 wiki publishing that 950 id under that name through an INFOBOX
     (npc_id / infobox_npc / infobox_monster buckets) - never through a map pin;
  4. a unique winner: the legacy id itself when it still carries the name, else the one
     candidate whose 950 size, combat level and menu options match the 910 row, else a set of
     candidates that are indistinguishable from one another (identical name, size, level and
     options), of which the lowest id is taken. Anything else stays refused.
"""
import collections
import json
import os

import common

HERE = os.path.dirname(os.path.abspath(__file__))


def norm(name):
    return (name or "").strip().lower()


def bare(name):
    n = (name or "").strip()
    if n.endswith(")") and "(" in n:
        n = n[: n.rindex("(")].strip()
    return n.lower()


def wiki_identity():
    """950 id -> {'names': set, 'pages': set} from the INFOBOX buckets only."""
    out = collections.defaultdict(lambda: {"names": set(), "pages": set()})

    def add(i, page, name=None):
        out[i]["pages"].add(page)
        out[i]["names"].add(page)
        if name:
            out[i]["names"].add(name)

    for fname, field, has_name in (("npc_id.json", "id", False),
                                   ("infobox_npc.json", "npc_id", False),
                                   ("infobox_monster.json", "id", True)):
        for r in json.load(open(os.path.join(HERE, "buckets", fname), encoding="utf-8")):
            v = r.get(field)
            for one in (v if isinstance(v, list) else [v]):
                try:
                    i = int(one)
                except (TypeError, ValueError):
                    continue
                add(i, r["page_name"], r.get("name") if has_name else None)
    return out


def main():
    verdict = common.verdict_fn()
    legacy = common.legacy910()
    modern950 = common.modern950()
    byid, byname = common.dumps_npcs()
    wiki = wiki_identity()
    removed = common.removed_pages()
    redirects = json.load(open(os.path.join(HERE, "name-redirects.json"), encoding="utf-8"))
    overlay_ids = collections.Counter()
    overlay_names = collections.Counter()
    overlay_tiles = set()
    for (i, x, y, p) in common.existing_tables()[0]:
        overlay_ids[i] += 1
        overlay_tiles.add((i, x, y, p))
        if byid.get(i):
            overlay_names[norm(byid[i])] += 1

    # Which subjects the wiki treats as PEOPLE rather than as creatures: a page whose identity
    # comes from {{Infobox NPC}} and not from {{Infobox Monster}}. A person stands in one place,
    # so a second copy is a defect; a creature is population, and more of it is the point.
    monsters = set()
    for r in json.load(open(os.path.join(HERE, "buckets", "infobox_monster.json"), encoding="utf-8")):
        v = r.get("id")
        for one in (v if isinstance(v, list) else [v]):
            try:
                monsters.add(int(one))
            except (TypeError, ValueError):
                pass
    people = set()
    for r in json.load(open(os.path.join(HERE, "buckets", "infobox_npc.json"), encoding="utf-8")):
        v = r.get("npc_id")
        for one in (v if isinstance(v, list) else [v]):
            try:
                people.add(int(one))
            except (TypeError, ValueError):
                pass
    people -= monsters
    person_names = {norm(byid[i]) for i in people if byid.get(i)}

    legacy_rows = collections.defaultdict(list)
    for r in common.spawns_json():
        loc = r["location"]
        legacy_rows[int(r["npcId"])].append((loc["x"], loc["y"], loc["z"]))

    placements = collections.Counter()
    for r in common.spawns_json():
        placements[int(r["npcId"])] += 1
    refused = [i for i in sorted(placements) if verdict(i)[0] not in ("same", "restyled")]
    print("refused ids: %d over %d placements"
          % (len(refused), sum(placements[i] for i in refused)))

    reasons = collections.Counter()
    reason_ids = collections.defaultdict(list)
    resolved = []
    for legacy_id in refused:
        def refuse(why):
            reasons[why] += placements[legacy_id]
            reason_ids[why].append(legacy_id)

        old = legacy.get(legacy_id)
        if old is None:
            refuse("no named 910 definition to say what the creature was")
            continue
        name = (old.get("n") or "").strip()
        if not name or name == "<unnamed>":
            refuse("no named 910 definition to say what the creature was")
            continue

        # What the wiki calls this creature TODAY. The 910 name is only a search key: the wiki
        # keeps the old title as a redirect, so "Tribesman" resolves to "Wandering warrior" and
        # "Ali the Barman" to "Faisal the Barman".
        page = redirects.get(name)
        modern_name = page or name
        source = "910 name" if norm(modern_name) == norm(name) else "wiki redirect %s -> %s" % (name, page)
        cands = list(byname.get(norm(modern_name), []))
        if norm(modern_name) != norm(name):
            cands += [c for c in byname.get(norm(name), []) if c not in cands]
        if not cands:
            cands = list(byname.get(bare(modern_name), []))
        if not cands:
            refuse("no 950 cache id carries the 910 name or its modern wiki name"
                   if page else
                   "no 950 cache id carries the 910 name and the wiki has no page for it")
            continue
        name = modern_name

        exact, loose, gone = [], [], []
        for c in cands:
            ident = wiki.get(c)
            if not ident:
                continue
            named = any(norm(n) == norm(name) or bare(n) == bare(name) for n in ident["names"])
            if all(p in removed for p in ident["pages"]):
                if named:
                    gone.append((c, sorted(ident["pages"])[0], removed[sorted(ident["pages"])[0]]))
                continue
            if any(norm(n) == norm(name) for n in ident["names"]):
                exact.append(c)
            elif any(bare(n) == bare(name) for n in ident["names"]):
                loose.append(c)
        # A page title that only matches after its disambiguator is stripped - "Sheep (black)"
        # for "Sheep" - names a DIFFERENT subject. One such candidate is still an answer; two
        # would be a choice between subjects, which is a guess, so it stays refused.
        confirmed = exact
        fallback = False
        if not confirmed:
            if gone and not loose:
                refuse("the wiki records the creature as removed from the game (%s, %s)"
                       % (gone[0][1], gone[0][2]))
                continue
            if len(loose) != 1:
                refuse("no live wiki infobox publishes a 950 id with exactly that name"
                       if not loose else
                       "ambiguous: only disambiguated wiki pages carry the name")
                continue
            confirmed = loose
            fallback = True

        note = "matched a disambiguated wiki page" if fallback else ""
        if legacy_id in confirmed:
            target = legacy_id
            note = ("same id; the wiki confirms the rename" if source != "910 name"
                    else "same id; the 950 cache still carries the 910 name")
        elif len(confirmed) == 1:
            target = confirmed[0]
        else:
            exact = [c for c in confirmed
                     if modern950.get(c, {}).get("sz") == old.get("sz")
                     and modern950.get(c, {}).get("lv") == old.get("lv")
                     and modern950.get(c, {}).get("op") == old.get("op")]
            if len(exact) == 1:
                target = exact[0]
                note = "unique match on 910 size, level and options"
            else:
                pool = exact or confirmed
                shape = {(modern950.get(c, {}).get("sz"), modern950.get(c, {}).get("lv"),
                          modern950.get(c, {}).get("op")) for c in pool}
                if len(shape) == 1:
                    target = min(pool)
                    note = "%d indistinguishable 950 variants; lowest id taken" % len(pool)
                else:
                    refuse("ambiguous: several distinguishable 950 ids carry the name")
                    continue

        if verdict(target)[0] in ("missing",):
            refuse("resolved target has no usable 950 definition")
            continue
        # A creature a wiki overlay table already places is NOT rescued. The overlay stands on the
        # tile the wiki draws today; the 910 row's tile is years older and, for a creature whose
        # name or fields moved, often wrong - legacy NPC 14889 stands 16 tiles from the overlay's
        # Bryll Thoksdottir, and rescuing it would put a second Bryll in Taverley. Those placements
        # are not lost: the overlay channel places the same creature.
        # A PERSON a wiki overlay already places is not rescued. The overlay stands where the wiki
        # draws the character today; the 910 row's tile is years older and often wrong - legacy
        # NPC 14889 stands 16 tiles from the overlay's Bryll Thoksdottir, and rescuing it would put
        # a second Bryll in Taverley. Matched by cache name as well as by id, because one character
        # can carry several ids. Those placements are not lost: the overlay places the character.
        if target in people or norm(byid[target]) in person_names:
            if target in overlay_ids or norm(byid[target]) in overlay_names:
                rows = max(overlay_ids[target], overlay_names[norm(byid[target])])
                refuse("a wiki overlay table already places this character (%d row%s)"
                       % (rows, "" if rows == 1 else "s"))
                continue
        # For a creature, a second copy is just more population - but not on a tile the overlay
        # already stands the same creature on.
        elif any((target, x, y, p) in overlay_tiles for (x, y, p) in legacy_rows[legacy_id]):
            refuse("a wiki overlay row already stands this creature on the legacy tile")
            continue
        pages = sorted(p for p in wiki[target]["pages"] if p not in removed)
        resolved.append({
            "legacyId": legacy_id,
            "targetId": target,
            "legacyName": (old.get("n") or "").strip(),
            "cacheName": byid[target],
            "placements": placements[legacy_id],
            "page": pages[0],
            "source": source,
            "note": note,
            "verdictWas": verdict(legacy_id)[0],
        })

    print("resolved ids: %d covering %d placements"
          % (len(resolved), sum(r["placements"] for r in resolved)))
    print("still refused, by reason (placements / ids):")
    for k, v in reasons.most_common():
        print("  %-62s %5d / %4d" % (k, v, len(reason_ids[k])))

    json.dump(resolved, open(os.path.join(HERE, "remap-candidates.json"), "w", encoding="utf-8"), indent=1)
    json.dump({k: {"placements": v, "ids": reason_ids[k]} for k, v in reasons.items()},
              open(os.path.join(HERE, "remap-refusals.json"), "w", encoding="utf-8"), indent=1)
    print()
    for r in sorted(resolved, key=lambda r: -r["placements"])[:40]:
        print("  %6d -> %-6d x%-4d %-26s %-26s %s" % (
            r["legacyId"], r["targetId"], r["placements"], r["legacyName"][:26],
            r["cacheName"][:26], r["note"] or r["source"]))


if __name__ == "__main__":
    main()
