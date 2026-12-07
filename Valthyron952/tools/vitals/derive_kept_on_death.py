"""Round 6 stream vitals: derive resources/native950/kept-on-death-950.tsv from the RS3 wiki's
kept_on_death table (Bucket infobox_item, cached as temp/top50/wiki/r6-survey/kod_all.jsonl).

Identity comes from the wiki infobox (item_id); every id is then NAME-VERIFIED against the 950 cache
dump (dumps/items.txt) and only verified ids are written. A name is verified when the cache name at
that id equals, ignoring case:
  1. the wiki page name or the versioned sub-page name exactly ("Bronze pickaxe"), or
  2. a versioned sub-page rendered the way the cache names versions
     ("Games necklace#(3)" -> "Games necklace (3)", "Torag's platebody#uncharged" -> "Torag's platebody (uncharged)"),
     or the page base of a versioned sub-page ("Cake#slice" base "Cake"), or
  3. the page name without a trailing wiki disambiguator ("Holy grail (item)" -> "Holy grail").
Rows whose wiki value is empty are skipped. Output rows: id <TAB> rule <TAB> cache name.

Usage: python derive_kept_on_death.py <kod_all.jsonl> <dumps/items.txt> <out.tsv>
"""
import collections
import json
import random
import re
import sys

RULES = ('reclaimable', 'always', 'alwaysinclwild', 'never', 'safe', 'dropped')


def norm(s):
    return s.replace('’', "'").strip().lower()


def candidates(sub, page):
    out = set()
    for s in (sub, page):
        if not s:
            continue
        out.add(s)
        if '#' in s:
            base, ver = s.split('#', 1)
            out.add(base)
            out.add(base + ' ' + ver if ver.startswith('(') else base + ' (' + ver + ')')
        m = re.match(r'^(.*) \(([^()]*)\)$', s)
        if m:
            out.add(m.group(1))
    return {norm(c) for c in out}


def main(kod_path, items_path, out_path):
    names = {}
    with open(items_path, encoding='utf-8') as f:
        for line in f:
            p = line.rstrip('\r\n').split('\t')
            if len(p) >= 2 and p[0].isdigit():
                names[int(p[0])] = p[1]
    verified = {}
    how = collections.Counter()
    conflicts = []
    with open(kod_path, encoding='utf-8') as f:
        for line in f:
            r = json.loads(line)
            rule = r.get('kept_on_death')
            sub = r.get('page_name_sub') or ''
            page = r.get('page_name') or ''
            for i in (r.get('item_id') or []):
                nm = names.get(i)
                if nm is None:
                    how['absent from cache'] += 1
                    continue
                if nm == sub or nm == page:
                    kind = 'exact'
                elif norm(nm) in candidates(sub, page):
                    kind = 'variant'
                else:
                    how['name mismatch'] += 1
                    continue
                if rule not in RULES:
                    how['no rule'] += 1
                    continue
                how[kind] += 1
                if i in verified and verified[i][0] != rule:
                    conflicts.append((i, verified[i][0], rule))
                    continue
                verified.setdefault(i, (rule, nm))
    for i, a, b in conflicts:
        verified.pop(i, None)
    with open(out_path, 'w', encoding='utf-8', newline='\n') as out:
        out.write('# Round 6 stream vitals: the RS3 wiki kept_on_death table (Bucket infobox_item), name-verified\n')
        out.write('# against the 950 cache dump by tools/vitals/derive_kept_on_death.py. Columns: item id, wiki rule, cache name.\n')
        out.write('# Rules (wiki "Items Kept on Death"): reclaimable, always (kept outside the Wilderness),\n')
        out.write('# alwaysinclwild (kept everywhere), never, safe (safe-area items, always kept), dropped.\n')
        out.write('# SHA-256 pinned in vitals-950.properties; each row is re-checked against the live cache name before use.\n')
        for i in sorted(verified):
            rule, nm = verified[i]
            out.write('%d\t%s\t%s\n' % (i, rule, nm))
    print('id entries by verification:', dict(how))
    print('conflicting verified ids dropped:', conflicts)
    print('verified unique ids written:', len(verified), dict(collections.Counter(v[0] for v in verified.values())))
    random.seed(950)
    sample = random.sample(sorted(verified), 25)
    print('sample (id, rule, cache name):')
    for i in sample:
        print('  %d\t%s\t%s' % (i, verified[i][0], verified[i][1]))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2], sys.argv[3])
