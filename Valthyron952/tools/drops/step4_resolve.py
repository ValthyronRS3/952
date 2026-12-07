"""Step 4: bind each placed identity to one parsed drop table, classify rows, resolve 950 item ids.

Output: harvest/step4-resolved.json with
  tables[key] = {page, revid, timestamp, group, mainRolls, rows[...], refused[...], mainSum, status}
  npcs[]      = {npc, placements, cacheName, pageSub, table, status, reason}
"""
import json, os, re, sys, collections, hashlib
from fractions import Fraction as F
sys.path.insert(0, os.path.dirname(__file__))
import wiki_fetch as W, wikitext as T
from step3_tables import (parse_rarity, parse_quantity, note_texts, classify_notes, clean, rdt_rows, parse_fraction_text)

OUT = W.ROOT + '/harvest'
DUMP = 'C:/Users/developer/Desktop/950RevTest/dumps/items.txt'

def norm(s):
    return re.sub(r'[^a-z0-9]+', ' ', (s or '').lower()).strip()

def load_dump():
    base_by_name = collections.defaultdict(list); note_of = {}; name_of = {}
    for line in open(DUMP, encoding='utf-8', errors='replace'):
        if line.startswith('#'): continue
        f = line.rstrip('\n').split('\t')
        if len(f) < 2 or not f[0].isdigit(): continue
        iid = int(f[0]); name_of[iid] = f[1]; det = f[2] if len(f) > 2 else ''
        m = re.search(r'noted; base=(\d+)', det)
        if m: note_of[int(m.group(1))] = iid
        elif 'lent' not in det and 'placeholder' not in det.lower():
            base_by_name[f[1]].append(iid)
    return base_by_name, note_of, name_of

def level_matches(label, combat):
    """'level 77', 'levels 45, 70, and 71', 'level 72-75 drops' -> does the combat level fall in the label?"""
    for a, b in re.findall(r'(\d+)\s*[-–]\s*(\d+)', label):
        if int(a) <= combat <= int(b): return True
    return str(combat) in re.findall(r'\d+', label)

PAGE_ANCHORS = {}

def load_page_anchors(pages):
    """Every infobox version anchor of each page (Bucket infobox_monster), to tell version tags from drops-only labels."""
    pages = sorted(pages)
    for i in range(0, len(pages), 40):
        chunk = pages[i:i + 40]
        ors = ','.join("{'page_name',%s}" % json.dumps(p) for p in chunk)
        q = "bucket('infobox_monster').select('page_name','version_anchor').where(bucket.Or(%s)).limit(2000).run()" % ors
        for b in W.bucket(q):
            PAGE_ANCHORS.setdefault(b['page_name'], set()).add(norm(b.get('version_anchor') or ''))

def is_version_tag(page, tag):
    t = norm(tag)
    for a in PAGE_ANCHORS.get(page, ()):
        if a and (a == t or t in a or a in t): return True
    return False

def select_rows(page_parsed, anchor, combat, npc=None):
    """Pick the rows of one page that apply to one infobox version. -> (rows, groupLabel, error)."""
    rows = page_parsed.get('rows', [])
    groups = sorted({r['group'] for r in rows if r['group']})
    chosen = ''
    idmap = page_parsed.get('groupIds') or {}
    listed = [g for g in groups if g.split(' / ')[-1] in idmap]
    if groups and listed:
        hit = [g for g in listed if npc in idmap[g.split(' / ')[-1]]]
        rest = [g for g in groups if g not in listed]
        if len(hit) == 1: chosen = hit[0]
        elif not hit and len(rest) == 1: chosen = rest[0]
        else: return None, None, 'page lists ids for %s; id %s maps to %d groups' % (listed, npc, len(hit))
    elif len(groups) == 1:
        chosen = groups[0]
    elif groups:
        a = norm(anchor)
        cands = []
        for g in groups:
            ng = norm(g)
            hit = False
            if a and (ng == a or (len(a) > 2 and a in ng) or (len(ng) > 2 and ng in a)): hit = True
            if not hit and combat is not None and re.search(r'\blevels?\b', g) and level_matches(g, combat): hit = True
            if hit: cands.append(g)
        if len(cands) != 1:
            # Groups that differ by world type or mode, not by identity: the server is a members world and has no
            # hard/story mode state, so the members / normal-mode table applies to every version.
            pref = [g for g in groups if re.search(r'\bmembers\b', g) and 'free' not in g] or \
                   [g for g in groups if 'normal mode' in g] or \
                   [g for g in groups if re.search(r'\b(standard|regular|normal variant)\b', g)]
            if len(pref) == 1: cands = pref
        if len(cands) != 1:
            return None, None, 'page has %d drop-table groups (%s); version "%s" (combat %s) maps to %d' % (
                len(groups), '; '.join(groups)[:200], anchor, combat, len(cands))
        chosen = cands[0]
    out = []
    a = norm(anchor)
    scope = [r for r in rows if not r['group'] or r['group'] == chosen]
    def tag_of(r):
        tag = r.get('tableVersion') or (r.get('params') or {}).get('version', '')
        return clean(tag) if tag else ''
    # A drops-only label that tags EVERY row in scope (e.g. "version=Regular" under "Regular drops") names the whole
    # table, not an infobox version: it cannot exclude anything.
    tags = {tag_of(r) for r in scope}
    whole = len(tags) == 1 and '' not in tags
    page = page_parsed.get('page')
    for r in scope:
        tag = '' if whole else tag_of(r)
        if tag and page in PAGE_ANCHORS and not is_version_tag(page, tag): tag = ''   # drops-only label
        if tag and a and norm(tag) != a and norm(tag) not in a and a not in norm(tag): continue
        if tag and not a: continue
        out.append(r)
    return out, chosen, None

def expand_rows(rows, named, page):
    """Turn parsed rows into classified drop rows: dict(kind, group, name, qty, p, rarityText, notes, source)."""
    final = []; refused = []; gid = [0]
    def newgroup(): gid[0] += 1; return 'g%d' % gid[0]
    def line_row(name, qty, rar, notes_raw, members, sect, stitle, group, template, rolls=''):
        notes = []
        for n in notes_raw: notes.extend(note_texts(n, named) if '{{' in n else ([clean(n)] if clean(n) else []))
        verdict, detail = classify_notes(notes)
        src = {'section': stitle, 'rarityText': rar, 'quantityText': qty, 'template': template, 'notes': detail}
        if name is None or name.strip() == '':
            refused.append(dict(src, name=name, reason='row without an item name')); return
        name = clean(name)
        if re.match(r'^(Sealed )?[Cc]lue scroll \((medium|hard|elite|master)\)$', name):
            refused.append(dict(src, name=name, reason='clue tier without a native Treasure Trail (only easy trails exist)')); return
        if verdict == 'f2p':
            refused.append(dict(src, name=name, reason='free-to-play only row (server is a members world)')); return
        if verdict == 'conditional':
            refused.append(dict(src, name=name, reason='conditional drop not modelled: ' + detail[:200])); return
        kind_r = parse_rarity(rar)
        if verdict.startswith('members_rate:'):
            p = parse_fraction_text(verdict.split(':', 1)[1]); kind_r = ('p', p, True)
        if name.lower() == 'nothing':
            if kind_r[0] == 'p' and sect in ('MAIN', 'RDT'):
                final.append(dict(kind='NOTHING', group='main', name='Nothing', p=kind_r[1], exact=kind_r[2], src=src, rolls=rolls))
            return
        if kind_r[0] == 'unpublished':
            refused.append(dict(src, name=name, reason='rate not published ("%s")' % clean(rar)[:40], mainMass=(sect in ('MAIN', 'RDT')))); return
        q = parse_quantity(qty)
        if q is None:
            refused.append(dict(src, name=name, reason='quantity not parseable ("%s")' % qty[:40])); return
        if kind_r[0] == 'always':
            final.append(dict(kind='ALWAYS', group='always', name=name, qty=q, p=F(1), exact=True, src=src)); return
        p = kind_r[1]
        if verdict == 'preroll' or sect == 'PRE':
            final.append(dict(kind='PRE', group=newgroup(), name=name, qty=q, p=p, exact=kind_r[2], src=src)); return
        if sect in ('MAIN', 'RDT'):
            final.append(dict(kind='MAIN', group='main', name=name, qty=q, p=p, exact=kind_r[2], src=src, rolls=rolls)); return
        if sect == 'ALWAYS':
            final.append(dict(kind='TERT', group=group or newgroup(), name=name, qty=q, p=p, exact=kind_r[2], src=src)); return
        if sect == 'TERT':
            final.append(dict(kind='TERT', group=group or newgroup(), name=name, qty=q, p=p, exact=kind_r[2], src=src)); return
        if sect == 'CHARMS':
            return
        refused.append(dict(src, name=name, reason='unclassified section ' + sect))

    for r in rows:
        sect = r['section']; stitle = r['sectionTitle']; k = r['kind']
        if k == 'charms': continue
        if sect == 'CHARMS': continue
        if sect == 'COND':
            nm = (r.get('params') or {}).get('name') or '(' + r.get('template', '') + ')'
            refused.append({'name': clean(nm), 'reason': 'location/activity-restricted section "%s" not modelled' % stitle,
                            'section': stitle, 'template': r.get('template', '')})
            continue
        if k == 'seedmodule':
            pr = r['params']
            acc = parse_fraction_text(expand_safe(pr.get('1', '')))
            if acc is None:
                refused.append({'name': '(' + r['template'] + ')', 'reason': 'seed table access chance missing', 'section': stitle, 'template': r['template']}); continue
            seeds = seed_module_rows(r['template'], acc, pr)
            if seeds is None:
                refused.append({'name': '(' + r['template'] + ')', 'reason': 'seed module arguments not usable', 'section': stitle, 'template': r['template'], 'mainMass': True}); continue
            g = newgroup() if sect in ('TERT', 'ALWAYS') else None
            for name, p, q in seeds:
                line_row(name, str(q), '%d/%d' % (p.numerator, p.denominator), [], '', sect, stitle, g, r['template'])
            continue
        if k == 'refused':
            refused.append({'name': '(' + r['template'] + ')', 'reason': r['reason'], 'section': stitle, 'template': r['template']}); continue
        if k == 'line':
            pr = r['params']
            line_row(pr.get('name'), pr.get('quantity', ''), pr.get('rarity', ''),
                     [pr.get('raritynotes', ''), pr.get('namenotes', ''), pr.get('quantitynotes', '')],
                     pr.get('members', ''), sect, stitle, None, 'DropsLine', pr.get('rolls', ''))
            continue
        if k in ('static', 'api'):
            lines = r.get('lines')
            if lines is None:
                refused.append({'name': '(' + r['template'] + ')', 'reason': 'template could not be expanded', 'section': stitle, 'template': r['template']}); continue
            g = newgroup() if sect in ('TERT', 'ALWAYS') else None
            for ln in lines:
                notes_raw = list(ln.get('notes', [])) if k == 'api' else []
                line_row(ln['name'], ln.get('quantity', '1'), ln.get('rarity', ''), notes_raw, '', sect, stitle, g, r['template'])
            continue
        if k == 'subtable':
            pr = r['params']; st = r['sub']
            acc = parse_fraction_text(expand_safe(pr.get('1', '')))
            if acc is None:
                refused.append({'name': '(' + r['template'] + ')', 'reason': 'sub-table access chance missing', 'section': stitle, 'template': r['template']}); continue
            qparam = pr.get('2', '1'); noted = (pr.get('noted', '').lower() == 'yes')
            g = newgroup() if sect in ('TERT', 'ALWAYS') else None
            for sr in st['rows']:
                if sr['f2ponly']: continue
                q = sr['quantity']
                q = q.replace('{{{2|1}}}', qparam).replace('{{#var:noted}}', '(noted)' if noted else '').strip()
                p = acc * F(sr['weight'], st['total'])
                line_row(sr['name'], q, '%d/%d' % (p.numerator, p.denominator), [], '', sect, stitle, g, r['template'])
            continue
        if k in ('gem', 'rdt'):
            pr = r['params']
            if pr.get('override') or pr.get('rolls'):
                refused.append({'name': '(' + r['template'] + ')', 'reason': 'multi-roll gem/rare drop table access (%s) not modelled' % clean(pr.get('override', pr.get('rolls', '')))[:120], 'section': stitle, 'template': r['template'], 'mainMass': k == 'gem'})
                continue
            acc = parse_fraction_text(expand_safe(pr.get('1', '')))
            if acc is None:
                refused.append({'name': '(' + r['template'] + ')', 'reason': 'rare drop table access chance not published', 'section': stitle, 'template': r['template']}); continue
            if k == 'gem':
                target = sect if sect in ('TERT',) else 'MAIN'
                g = newgroup() if target == 'TERT' else None
                for name, p, q in rdt_rows(acc, 'gem'):
                    line_row(name, q, '%d/%d' % (p.numerator, p.denominator), [], '', target, stitle or 'gem drop table', g, 'GemDropTable')
            else:
                g = newgroup()
                for name, p, q in rdt_rows(acc, 'rare'):
                    line_row(name, q, '%d/%d' % (p.numerator, p.denominator), [], '', 'TERT', stitle or 'rare drop table', g, 'Rare drop table')
            for extra, start in (('rdt', 'rare'), ('srdt', 'superrare')):
                if k == 'gem' and pr.get(extra) or (k == 'rdt' and extra == 'srdt' and pr.get(extra)):
                    a2 = parse_fraction_text(expand_safe(pr.get(extra)))
                    if a2 is None: continue
                    g = newgroup()
                    for name, p, q in rdt_rows(a2, start):
                        line_row(name, q, '%d/%d' % (p.numerator, p.denominator), [], '', 'TERT', 'rare drop table (bonus)', g, r['template'] + ':' + extra)
            continue
    return final, refused

# Module:GeneralSeedDropTable data (revision cached under harvest/templates). Keys are "level*10" thresholds.
GENERAL_SEEDS = {
    485: [('Potato seed', 4, F(368, 1000)), ('Onion seed', 4, F(276, 1000)), ('Cabbage seed', 4, F(184, 1000)),
          ('Tomato seed', 3, F(92, 1000)), ('Sweetcorn seed', 3, F(46, 1000)), ('Strawberry seed', 2, F(23, 1000)),
          ('Watermelon seed', 2, F(11, 1000))],
    728: [('Barley seed', 4, F(200, 1000)), ('Hammerstone seed', 3, F(200, 1000)), ('Asgarnian seed', 3, F(200, 1000)),
          ('Jute seed', 2, F(100, 1000)), ('Grapevine seed', 4, F(100, 1000)), ('Yanillian seed', 2, F(100, 1000)),
          ('Krandorian seed', 2, F(50, 1000)), ('Wildblood seed', 1, F(50, 1000))],
    850: [('Marigold seed', 1, F(376, 1000)), ('Nasturtium seed', 1, F(249, 1000)), ('Rosemary seed', 1, F(161, 1000)),
          ('Woad seed', 1, F(119, 1000)), ('Limpwurt seed', 1, F(95, 1000))],
    947: [('Redberry seed', 1, F(400, 1000)), ('Cadavaberry seed', 1, F(280, 1000)), ('Dwellberry seed', 1, F(200, 1000)),
          ('Jangerberry seed', 1, F(80, 1000)), ('Whiteberry seed', 1, F(29, 1000)), ('Poison ivy seed', 1, F(11, 1000))],
    995: [('Guam seed', 1, F(320, 1068)), ('Marrentill seed', 1, F(218, 1068)), ('Tarromin seed', 1, F(149, 1068)),
          ('Harralander seed', 1, F(101, 1068)), ('Ranarr seed', 1, F(69, 1068)), ('Toadflax seed', 1, F(47, 1068)),
          ('Irit seed', 1, F(32, 1068)), ('Spirit weed seed', 1, F(69, 1068)), ('Avantoe seed', 1, F(21, 1068)),
          ('Kwuarm seed', 1, F(15, 1068)), ('Snapdragon seed', 1, F(10, 1068)), ('Cadantine seed', 1, F(7, 1068)),
          ('Lantadyme seed', 1, F(5, 1068)), ('Dwarf weed seed', 1, F(3, 1068)), ('Torstol seed', 1, F(2, 1068))],
    99999: [('Bittercap mushroom spore', 1, F(500, 1000)), ('Cave nightshade seed', 1, F(300, 1000)), ('Cactus seed', 1, F(200, 1000))]}
TREE_SEEDS = [('Magic seed', 1, 220000), ('Yew seed', 1, 82000), ('Maple seed', 1, 33000)]

def seed_module_rows(template, access, pr):
    """Exact re-implementation of Module:GeneralSeedDropTable / Module:TreeSeedDropTable (members rows)."""
    out = []
    if template == 'GeneralSeedDropTable':
        try: combat = int(clean(pr.get('level', ''))) * 10
        except ValueError: return None
        prev = 0
        for key in sorted(GENERAL_SEEDS):
            if key <= combat: rate = F(key - prev, combat)
            else: rate = F(combat - prev, combat)
            if rate == 0: break
            for name, q, w in GENERAL_SEEDS[key]: out.append((name, access * rate * w, q))
            if key > combat: break
            prev = key
        return out
    try: value = int(clean(pr.get('2', '')).replace(',', ''))
    except ValueError: return None
    total = F(0)
    for name, q, dv in TREE_SEEDS:
        if dv // value == 0: continue
        rate = F(1, 3) * F(1, dv // value); total += rate
        out.append((name, access * rate, q))
    out.append(('Watermelon seed', access * (1 - total), 1))
    return out

def expand_safe(t):
    from step3_tables import expand_exprs
    try: return expand_exprs(t)
    except Exception: return t

def main():
    ident = json.load(open(OUT + '/step1-identities.json'))
    data = json.load(open(OUT + '/step3-parsed.json'))
    parsed = data['parsed']; revs = data['revisions']
    base_by_name, note_of, name_of = load_dump()
    load_page_anchors({c['page_name'] for r in ident for c in (r['exact'] or r['candidates'])})
    tables = {}; npcs = []
    per_npc_rows = {}
    for r in ident:
        cands = r['exact'] or r['candidates']
        rec = {'npc': r['npc'], 'placements': r['placements'], 'cacheName': r['cacheName'], 'refusal': r['refusal']}
        if not cands:
            npcs.append(dict(rec, status='nowiki', reason='no wiki infobox names this id')); continue
        if r['cacheName'] in ('<unnamed>', 'null', ''):
            npcs.append(dict(rec, status='nowiki', reason='the 950 definition has no name; identity cannot be checked')); continue
        results = []
        for c in cands:
            pp = parsed.get(c['page_name'])
            if not pp or 'rows' not in pp or not pp['rows']:
                results.append((c, None, None, None, 'page has no parseable drops section')); continue
            rows, group, err = select_rows(pp, c.get('version_anchor') or '', c.get('combat_level'), r['npc'])
            if err: results.append((c, None, None, None, err)); continue
            fin, ref = expand_rows(rows, pp.get('named', {}), c['page_name'])
            results.append((c, group, fin, ref, None))
        ok = [x for x in results if x[4] is None]
        if not ok:
            npcs.append(dict(rec, status='unparsed', pageSub=cands[0]['page_name_sub'], reason=results[0][4])); continue
        sigs = {json.dumps([(f['kind'], f['name'], str(f['p']), f.get('qty')) for f in x[2]], default=str) for x in ok}
        if len(sigs) > 1:
            npcs.append(dict(rec, status='ambiguous', pageSub=' | '.join(x[0]['page_name_sub'] for x in ok),
                             reason='id appears on %d wiki versions with different drop tables' % len(ok))); continue
        c, group, fin, ref, _ = ok[0]
        key = c['page_name'] + ('#' + group if group else '')
        sig = hashlib.sha1(sigs.pop().encode()).hexdigest()[:8]
        key = key + '@' + sig
        if key not in tables:
            meta = revs.get(c['page_name']) or {}
            tables[key] = {'page': c['page_name'], 'group': group, 'revid': meta.get('revid'), 'timestamp': meta.get('timestamp'),
                           'rows': fin, 'refused': ref}
        npcs.append(dict(rec, status='wiki', pageSub=c['page_name_sub'], table=key))
    # item resolution: infobox_item by page name
    names = sorted({row['name'] for t in tables.values() for row in t['rows'] if row['kind'] != 'NOTHING'})
    info = collections.defaultdict(list)
    for i in range(0, len(names), 40):
        chunk = names[i:i + 40]
        ors = ','.join("{'page_name',%s}" % json.dumps(n) for n in chunk)
        q = "bucket('infobox_item').select('page_name','page_name_sub','item_name','item_id').where(bucket.Or(%s)).limit(1000).run()" % ors
        try:
            for b in W.bucket(q): info[b['page_name']].append(b)
        except Exception as e:
            print('bucket error', e, chunk[:3])
    # Version rows (e.g. "Prayer potion (4)" on page "Prayer potion") are found by their in-game item_name.
    missing = [n for n in names if not info.get(n)]
    for i in range(0, len(missing), 40):
        chunk = missing[i:i + 40]
        ors = ','.join("{'item_name',%s}" % json.dumps(n) for n in chunk)
        q = "bucket('infobox_item').select('page_name','page_name_sub','item_name','item_id').where(bucket.Or(%s)).limit(1000).run()" % ors
        try:
            for b in W.bucket(q):
                if b.get('item_name') in chunk: info[b['item_name']].append(b)
        except Exception as e:
            print('bucket error', e, chunk[:3])
    resolved = {}
    for n in names:
        rows = info.get(n, [])
        disp = [b.get('item_name') for b in rows if b.get('item_name')] or [n]
        ids = [x for b in rows for x in (b.get('item_id') or [])]
        # The infobox version whose in-game name equals the drop's name wins (e.g. "Spirit sapphire"
        # #inactive 30447, not #active "Spirit sapphire (a)" 30453).
        same_name_ids = [x for b in rows if b.get('item_name') == n for x in (b.get('item_id') or [])]
        exact = base_by_name.get(n, [])
        cands = []
        for dn in dict.fromkeys([n] + disp):
            cands += base_by_name.get(dn, [])
        cands = list(dict.fromkeys(cands))
        both = [x for x in same_name_ids if x in exact] or [x for x in ids if x in exact] or [x for x in ids if x in cands]
        if n == 'Coins': resolved[n] = {'id': 995, 'how': 'coins (pinned currency)'}
        elif both: resolved[n] = {'id': both[0], 'how': 'wiki infobox id %d matches the 950 dump name "%s"' % (both[0], name_of[both[0]])}
        elif len(cands) == 1: resolved[n] = {'id': cands[0], 'how': 'unique 950 dump name "%s" (wiki infobox ids %s)' % (name_of[cands[0]], ids[:4])}
        elif ids and not cands: resolved[n] = {'id': None, 'how': 'not in the 950 cache by name (wiki ids %s)' % ids[:4]}
        elif not cands: resolved[n] = {'id': None, 'how': 'no 950 item with this name'}
        else: resolved[n] = {'id': None, 'how': 'ambiguous 950 name (%s), wiki ids %s' % (cands[:6], ids[:6])}
    for t in tables.values():
        keep = []
        for row in t['rows']:
            if row['kind'] == 'NOTHING':
                row['itemId'] = 0; row['baseId'] = 0; row['qty'] = (0, 0, False, None); row['how'] = 'explicit "Nothing" slot'
                keep.append(row); continue
            rv = resolved.get(row['name'])
            if not rv or rv['id'] is None:
                t['refused'].append(dict(row['src'], name=row['name'], reason='item unresolved: ' + (rv['how'] if rv else 'no lookup'),
                                         mainMass=row['kind'] == 'MAIN', p=str(row['p'])))
                continue
            iid = rv['id']; noted = row['qty'][2]
            if noted:
                if iid in note_of: row['itemId'] = note_of[iid]
                elif iid == 995 or name_of.get(iid) and False: row['itemId'] = iid
                else:
                    t['refused'].append(dict(row['src'], name=row['name'], reason='noted form of %d not in the 950 cache' % iid, mainMass=row['kind'] == 'MAIN'))
                    continue
            else: row['itemId'] = iid
            row['baseId'] = iid; row['how'] = rv['how']
            keep.append(row)
        t['rows'] = keep
        main = [r for r in t['rows'] if r['kind'] in ('MAIN', 'NOTHING')]
        rset = {(re.sub(r'\D', '', r.get('rolls') or '') or '1') for r in main}
        t['mainRolls'] = 1
        if len(rset) > 1: t['status'] = 'refused'; t['statusReason'] = 'main rows declare different roll counts %s' % sorted(rset)
        elif rset: t['mainRolls'] = int(rset.pop())
        s = sum((r['p'] for r in main), F(0))
        lost = sum((F(x['p']) if isinstance(x.get('p'), str) else F(0) for x in t['refused'] if x.get('mainMass') and x.get('p')), F(0))
        t['mainSum'] = str(s); t['mainSumFloat'] = float(s); t['mainRefusedMass'] = float(lost)
        t['mainScale'] = '1'
        if t.get('status') != 'refused':
            total = s + lost
            if total > F(103, 100):
                t['status'] = 'refused'; t['statusReason'] = 'main-table rates sum to %.4f (> 1.03): page structure not understood' % float(total)
            else:
                t['status'] = 'ok'
                if total > 1:
                    # Published rates that overshoot 1 by at most 3% (rounded 1/x rarities, small wiki inconsistencies)
                    # are scaled by 1/sum so exactly one main-table slot is rolled; recorded per table.
                    scale = 1 / total
                    for r in main: r['p'] = r['p'] * scale
                    t['mainScale'] = '%d/%d' % (scale.numerator, scale.denominator)
                    t['mainSum'] = str(sum((r['p'] for r in main), F(0))); t['mainSumFloat'] = float(sum((r['p'] for r in main), F(0)))
        for g in {r['group'] for r in t['rows'] if r['kind'] == 'TERT'}:
            gs = sum((r['p'] for r in t['rows'] if r['group'] == g), F(0))
            if gs > 1:
                t['status'] = 'refused'; t['statusReason'] = 'tertiary group sums to %.3f' % float(gs)
    for n in npcs:
        if n.get('status') == 'wiki' and tables[n['table']].get('status') != 'ok':
            n['status'] = 'tablerefused'; n['reason'] = tables[n['table']].get('statusReason')
    json.dump({'tables': tables, 'npcs': npcs, 'items': resolved}, open(OUT + '/step4-resolved.json', 'w'), indent=1, default=str)
    st = collections.Counter(n['status'] for n in npcs); pl = collections.Counter()
    for n in npcs: pl[n['status']] += n['placements']
    print('identities', len(npcs), {k: (v, pl[k]) for k, v in st.items()})
    print('tables', len(tables), collections.Counter(t.get('status') for t in tables.values()))
    print('items', len(resolved), 'resolved', sum(1 for v in resolved.values() if v['id']))
    un = collections.Counter(v['how'].split(' (')[0] for v in resolved.values() if not v['id'])
    print('unresolved reasons', un.most_common(8))

if __name__ == '__main__':
    main()
