#!/usr/bin/env python3
"""BIG8 archaeology: build resources/native950/archaeology-collections-950.tsv from the RS3 wiki.

Fetches every collection page (raw wikitext, cached under temp/big8/wiki), parses {{Infobox Collection}}
(collector, archlevel, first, recurring, chronotes, id) and the {{Collections table}} artefact list, and
resolves every item name to a 950 cache id through dumps/items.txt (restored artefacts must be one of the
restored ids in archaeology-artefacts-950.tsv).
Usage: python archaeology_collections_build.py <worktree> <collections.tsv (reports/archaeology-wiki-collections.tsv)>
"""
import os, re, sys, subprocess, urllib.parse, urllib.request

ROOT = r"C:\Users\developer\Desktop\950RevTest"
WIKI = os.path.join(ROOT, "temp", "big8", "wiki")

def wiki(title):
    fn = os.path.join(WIKI, re.sub(r'[?*"<>]', '_', title.replace('/', '_').replace(':', '_').replace(' ', '_')) + ".wikitext")
    if not os.path.exists(fn) or os.path.getsize(fn) == 0:
        url = "https://runescape.wiki/w/" + urllib.parse.quote(title.replace(' ', '_'), safe='/:()') + "?action=raw"
        req = urllib.request.Request(url, headers={"User-Agent": "950RevTest-big8/1.0 (local research)"})
        data = urllib.request.urlopen(req, timeout=60).read()
        with open(fn, "wb") as f: f.write(data)
    return open(fn, encoding="utf-8").read()

def items():
    byname = {}
    for line in open(os.path.join(ROOT, "dumps", "items.txt"), encoding="utf-8"):
        if line.startswith('#'): continue
        c = line.rstrip('\n').split('\t')
        if len(c) < 2 or not c[0].isdigit() or 'noted' in (c[2] if len(c) > 2 else '') or 'lent' in (c[2] if len(c) > 2 else ''): continue
        byname.setdefault(c[1].lower(), []).append(int(c[0]))
    return byname

def field(text, name):
    m = re.search(r'^\|\s*' + name + r'\s*=\s*(.*)$', text, re.M)
    return m.group(1).strip() if m else ''

def unlink(s):
    s = re.sub(r'\[\[(?:[^|\]]*\|)?([^\]]*)\]\]', r'\1', s)
    return s.strip()

def main():
    wt, src = sys.argv[1], sys.argv[2]
    names = sorted({l.split('\t')[0] for l in open(src, encoding='utf-8') if not l.startswith('collection\t')})
    restored = {}
    for line in open(os.path.join(wt, 'resources', 'native950', 'archaeology-artefacts-950.tsv'), encoding='utf-8'):
        if line.startswith('#') or not line.strip(): continue
        c = line.rstrip('\n').split('\t'); restored[c[2].lower()] = int(c[0])
    byname = items()
    def item_id(name):
        ids = byname.get(name.lower())
        return ids[0] if ids else None
    def reward_id(name):
        # The 40-glass Chief Tess rewards cannot fit as loose items. Deliver the
        # paired-cache banknote (dumps/items.txt: 26700, noted; base=23193).
        return 26700 if name.lower() == 'robust glass' else item_id(name)
    out = ["# Archaeology collections (RS3 wiki collection pages, fetched 27 Sep 2026; ids from the 950 cache).",
           "# name\tcollector\tlevel\twikiId\tbonusChronotes\tartefactIds\tfirstRewards(id:qty;..)\trecurringRewards(id:qty;..)"]
    problems = []
    for n in names:
        t = wiki(n)
        collector = unlink(field(t, 'collector'))
        level = re.sub(r'[^0-9]', '', field(t, 'archlevel')) or '0'
        cid = re.sub(r'[^0-9]', '', field(t, 'id')) or '0'
        tab = re.search(r'\{\{Collections table(.*?)\}\}', t, re.S)
        arts, bonus = [], field(t, 'chronotes')
        if tab:
            for part in tab.group(1).split('|'):
                part = part.strip()
                if not part: continue
                if part.startswith('collectionCompletionChronotesBonus'):
                    bonus = part.split('=', 1)[1]; continue
                if '=' in part: continue
                arts.append(part)
        bonus = re.sub(r'[^0-9]', '', bonus) or '0'
        aids = []
        for a in arts:
            i = restored.get(a.lower()) or item_id(a)
            if i is None: problems.append((n, 'artefact', a)); continue
            aids.append(str(i))
        def rewards(section):
            m = re.search(r'===\s*' + section + r'[^=]*===(.*?)(?:===|\Z)', t, re.S)
            res = []
            if not m: return res
            tetra = False
            for line in re.findall(r'\{\{DropsLineArch\|[^\n]*', m.group(1)):
                nm = re.search(r'name=([^|}]*)', line); qt = re.search(r'quantity=([^|}]*)', line); ra = re.search(r'rarity=([^|}]*)', line)
                if not nm: continue
                name = nm.group(1).strip(); q = re.sub(r'[^0-9]', '', qt.group(1) if qt else '1') or '1'
                rarity = (ra.group(1).strip() if ra else 'Always')
                if name.lower() == 'chronotes': continue
                if name.lower().startswith('tetracompass piece'):
                    if not tetra: res.append('0:1'); tetra = True
                    continue
                i = reward_id(name)
                if i is None: problems.append((n, section, name)); continue
                res.append(('%d:%s' % (i, q)) + ('' if rarity.lower() == 'always' else '?'))
            return res
        first, rec = rewards('First completion'), rewards('Recurring completion')
        def infobox(key, qtykey):
            raw = field(t, key)
            if not raw: return []
            m = re.search(r'\[\[([^|\]]*)', raw)
            name = (m.group(1) if m else unlink(raw)).strip()
            name = re.sub(r'^\d+\s+', '', name)
            q = re.sub(r'[^0-9]', '', field(t, qtykey)) if qtykey else ''
            if name.lower() == 'tetracompass piece': return ['0:' + (q or '1')]
            i = reward_id(name)
            if i is None: problems.append((n, key, name)); return []
            return ['%d:%s' % (i, q or '1')]
        if not first: first = infobox('first', None)
        if not rec: rec = infobox('recurring', 'recurringqty')
        first = ['0:1' if r.split(':')[0] in ('49952',) and False else r for r in first]
        out.append('\t'.join([n, collector, level, cid, bonus, ';'.join(aids), ';'.join(first), ';'.join(rec)]))
    with open(os.path.join(wt, 'resources', 'native950', 'archaeology-collections-950.tsv'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(out) + '\n')
    print('collections:', len(names))
    for p in problems: print('UNRESOLVED', *p)

main()
