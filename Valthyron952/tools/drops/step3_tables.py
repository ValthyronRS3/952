"""Step 3: parse every mapped page's drop section into RS3 drop tables (members world) per NPC identity.

Model (runescape.wiki/w/Drops, /w/Drop_table, /w/Rare_drop_table):
  ALWAYS  rows are dropped on every kill;
  PRE     rows ("pre-roll", "Rolls separately, first") are tried in order before the main table and replace it;
  MAIN    rows form ONE table rolled once (or `rolls` times); unassigned probability is "nothing";
  TERT    tertiary rows roll independently of the main table; rows emitted by one wiki template
          ("similarly classed items", e.g. the three spirit gems) share one exclusive roll;
  charms  are not read here - the pinned per-monster charm table (summoning-charms-950.tsv) owns them.
Sub-tables (herb, seed, talisman, gem/rare/super-rare) are flattened exactly with Fraction arithmetic.
Output: harvest/step3-tables.json (per page+group+version table, rows with provenance and refusals).
"""
import json, os, re, sys, collections, html
from fractions import Fraction as F
sys.path.insert(0, os.path.dirname(__file__))
import wiki_fetch as W, wikitext as T

OUT = W.ROOT + '/harvest'
TEMPLATES = OUT + '/templates'

# ---------------------------------------------------------------- rarity / quantity parsing
def eval_expr(expr):
    """Evaluate a MediaWiki #expr arithmetic expression exactly (ignores a trailing 'round N')."""
    e = re.sub(r'\bround\s+\d+\s*$', '', expr.strip())
    e = re.sub(r'\bround\s+\d+\s*\)', ')', e)
    e = e.replace(',', '')
    if not re.fullmatch(r'[0-9.+\-*/() \t]+', e):
        raise ValueError('unsupported expr ' + expr)
    toks = re.findall(r'\d+\.\d+|\d+|[+\-*/()]', e)
    pos = [0]
    def peek(): return toks[pos[0]] if pos[0] < len(toks) else None
    def take(): t = toks[pos[0]]; pos[0] += 1; return t
    def atom():
        t = take()
        if t == '(':
            v = add(); take(); return v
        if t == '-': return -atom()
        return F(t)
    def mul():
        v = atom()
        while peek() in ('*', '/'):
            op = take(); r = atom(); v = v * r if op == '*' else v / r
        return v
    def add():
        v = mul()
        while peek() in ('+', '-'):
            op = take(); r = mul(); v = v + r if op == '+' else v - r
        return v
    v = add()
    if pos[0] != len(toks): raise ValueError('trailing tokens ' + expr)
    return v

def expand_exprs(text):
    """Replace every {{#expr:...}} with its exact value (as a fraction string)."""
    for _ in range(6):
        changed = False
        for s, e, raw in list(T.find_templates(text)):
            if raw.startswith('{{#expr:'):
                inner = raw[8:-2]
                inner = expand_exprs(inner)
                v = eval_expr(inner)
                text = text[:s] + ('%d/%d' % (v.numerator, v.denominator) if v.denominator != 1 else str(v.numerator)) + text[e:]
                changed = True
                break
        if not changed: break
    return text

def parse_fraction_text(t):
    t = t.strip().replace(',', '').replace(' ', '')
    m = re.fullmatch(r'([0-9.]+)\s*/\s*([0-9.]+(?:/[0-9]+)?)', t)
    if not m: return None
    num = F(m.group(1))
    den_s = m.group(2)
    den = F(den_s.split('/')[0]) / F(den_s.split('/')[1]) if den_s.count('/') == 1 else F(den_s)
    if den <= 0: return None
    return num / den

UNPUBLISHED = {'common', 'uncommon', 'rare', 'very rare', 'unknown', 'varies', 'random', '', 'once', 'n/a', '?'}

def parse_rarity(raw):
    """-> ('always', None) | ('p', Fraction, exact_bool) | ('unpublished', text)."""
    r = raw.strip()
    r = re.sub(r'<ref[^>]*>.*?</ref>', '', r, flags=re.S)
    if r.lower() == 'always': return ('always', None, True)
    try:
        r2 = expand_exprs(r)
    except Exception:
        return ('unpublished', raw, False)
    r2 = r2.strip()
    p = parse_fraction_text(r2)
    if p is None:
        if r2.lower() in UNPUBLISHED: return ('unpublished', raw, False)
        return ('unpublished', raw, False)
    if p <= 0 or p > 1: return ('unpublished', raw, False)
    exact = '.' not in r.replace(',', '') or '#expr' in r
    return ('p', p, exact)

def parse_quantity(raw):
    """-> (low, high, noted, choices or None) or None when not parseable."""
    q = raw.strip()
    q = re.sub(r'<ref[^>]*>.*?</ref>', '', q, flags=re.S)
    noted = '(noted)' in q.lower()
    q = re.sub(r'\(noted\)', '', q, flags=re.I).strip()
    q = q.replace('–', '-').replace('—', '-').replace('&ndash;', '-')
    if q == '': return (1, 1, noted, None)
    try: q = expand_exprs(q)
    except Exception: return None
    parts = [p.strip() for p in re.split(r'[;]|,\s+', q) if p.strip()]
    vals = []
    for p in parts:
        p = p.replace(',', '')
        m = re.fullmatch(r'(\d+)\s*-\s*(\d+)', p)
        if m:
            a, b = int(m.group(1)), int(m.group(2))
            if a > b: a, b = b, a
            vals.append((a, b)); continue
        if re.fullmatch(r'\d+', p): vals.append((int(p), int(p))); continue
        return None
    if not vals: return None
    if len(vals) == 1: return (vals[0][0], vals[0][1], noted, None)
    return (min(v[0] for v in vals), max(v[1] for v in vals), noted, vals)

# ---------------------------------------------------------------- notes
def note_texts(raw, named):
    """Resolve {{DropNote|name=x|text}} / {{F2POnly}} into plain strings."""
    out = []
    if not raw: return out
    for _, _, t in T.find_templates(raw):
        name, pr = T.parse_template(t)
        if name.lower() == 'dropnote':
            txt = pr.get('1', '')
            if not txt and pr.get('name'): txt = named.get(pr['name'], '')
            out.append(clean(txt))
        elif name.lower() in ('f2ponly', 'f2p only'):
            out.append('F2POnly')
        elif name.lower() in ('membersonly', 'members only'):
            out.append('MembersOnly')
    rest = re.sub(r'\{\{.*?\}\}', '', raw, flags=re.S)
    rest = re.sub(r'<ref[^>]*>(.*?)</ref>', r'\1', rest, flags=re.S)
    if clean(rest): out.append(clean(rest))
    return out

def clean(t):
    t = re.sub(r'\[\[(?:[^\]|]*\|)?([^\]]*)\]\]', r'\1', t)
    t = re.sub(r"'''?", '', t)
    t = re.sub(r'<[^>]+>', '', t)
    return re.sub(r'\s+', ' ', html.unescape(t)).strip()

COND = re.compile(r"^(only\b(?!\s+in\s+members)|requires\b|dropped during\b|does not appear\b|guaranteed drop until\b|"
                  r"before \w|during and after\b|during \w|this drop only attempts|untradeable version|book page|"
                  r"the drop rate for any totem|can only be dropped|only obtainable|drops? only\b)", re.I)
F2P_ROW = re.compile(r"(replaced by .* in members'? worlds|^in free[- ]to[- ]play\b|only in free[- ]to[- ]play)", re.I)
MEMBERS_RATE = re.compile(r"(\d+(?:\.\d+)?/[\d,]+(?:\.\d+)?)\s*(?:drop rate\s*)?(?:in|on)\s+members'?\s+worlds", re.I)
STATEFUL = re.compile(r"(numerical order|must be read|already owned|not already|if you have not|once all|until obtained|"
                      r"per player|first kill|kill count|killcount|have not (?:yet )?(?:defeated|completed|obtained))", re.I)
PREROLL_NOTE = re.compile(r"(rolls separately, first|rolled first, separately|rolled before the main)", re.I)

def classify_notes(notes):
    """-> (verdict, detail): include | f2p | conditional | members_rate:<frac> | preroll."""
    verdict = 'include'; detail = []
    for n in notes:
        if n == 'F2POnly': return ('f2p', 'F2POnly')
        if n == 'MembersOnly': continue
        if F2P_ROW.search(n): return ('f2p', n)
        if COND.search(n) or STATEFUL.search(n): return ('conditional', n)
        m = MEMBERS_RATE.search(n)
        if m: verdict = 'members_rate:' + m.group(1)
        if PREROLL_NOTE.search(n) and not verdict.startswith('members'): verdict = 'preroll'
        detail.append(n)
    return (verdict, ' | '.join(detail))

# ---------------------------------------------------------------- section classes
ALWAYS_H = re.compile(r'^(100\s*%.*|always.*|guaranteed.*)$')
TERT_H = re.compile(r'(tertiary|^clues?$|^clue scrolls?$|^universal|^additional tertiary|^secondary drops?$)')
CHARM_H = re.compile(r'^charms?\b')
PRE_H = re.compile(r'pre-?rolls?')
RDT_H = re.compile(r'^(gem drop table|rare drop table|gem and rare drop tables?|rare and gem drop tables?|rare drop tables?)$')
GROUPISH = re.compile(r'(^level\s*\d|\blevels?\s+\d|^drop table \d|version|^floor \d|variant|^id \d|\(\d+\)$|^tier \d)')
GROUP_ALL = re.compile(r'^(all variants|god variants|all versions|all|standard|normal|regular)$')
COND_H = re.compile(r'(wilderness|during |quest|event|daemonheim|dungeoneering|elite dungeon)')
KNOWN_MAIN = {'weapons', 'armour', 'armours', 'weapons and armour', 'weapons and armours', 'runes', 'ammunition',
              'runes and ammunition', 'runes and ammuniton', 'coins', 'other', 'other drops', 'herbs', 'herb drop table',
              'seeds', 'salvage', 'consumables', 'stone spirits', 'spirits', 'wood spirits', 'stone and wood spirits',
              'salvage and stone spirits', 'furniture plans', 'main drops', 'main drop', 'main', 'ingredients',
              'kitchenware', 'books', 'gems', 'ore and bars', 'ores and bars', 'ore', 'ores', 'bars', 'unique',
              'unique drops', 'unique items', 'talismans', 'jewellery', 'materials', 'body parts', 'food', 'equipment',
              'clothing', 'potions', 'gloves', 'hides', 'low value', 'junk', 'alchables', 'currency', 'supplies', 'beads',
              'essence', 'pouches', 'waterskins', 'logs', 'fish', 'resources', 'weapons and ammunition', 'rare drops',
              'rares', 'common', 'uncommon', 'rare', 'seaweed', 'oysters', 'blowpipe components', 'defenders',
              'obsidian equipment', 'drops', 'monster-specific drops', 'boots', 'armour and weapons', 'skilling'}

def heading_text(t):
    t = re.sub(r'\{\{\(m\)\}\}|\{\{[^}]*\}\}', '', t)
    return clean(t).lower().strip(' :')

def classify_heading(t):
    h = heading_text(t)
    if ALWAYS_H.match(h): return 'ALWAYS'
    if CHARM_H.match(h): return 'CHARMS'
    if PRE_H.search(h): return 'PRE'
    if TERT_H.search(h): return 'TERT'
    if RDT_H.match(h): return 'RDT'
    if GROUP_ALL.match(h): return 'GROUPALL'
    if GROUPISH.search(h): return 'GROUP'
    if COND_H.search(h): return 'COND'
    if h in KNOWN_MAIN: return 'MAINKNOWN'
    return 'MAIN'

# ---------------------------------------------------------------- structural sub-tables
def load_template(name):
    p = TEMPLATES + '/Template_' + name.replace(':', '_').replace('/', '_') + '.wikitext'
    return open(p, encoding='utf-8').read() if os.path.exists(p) else None

def structural_subtable(tname):
    """Parse a weight-style sub-table template -> list of (name, weight, total, qtyexpr, members_only) or None."""
    src = load_template(tname)
    if not src: return None
    m = re.search(r'#vardefine:(\w+)\|\{\{#expr:\{\{\{1\}\}\}\s*(?:/|\*\s*1/)\s*(\d+)\}\}', src)
    if not m: return None
    var, total = m.group(1), int(m.group(2))
    rows = []
    for _, _, raw in T.find_templates(src.split('<noinclude>')[0]):
        name, pr = T.parse_template(raw)
        if not name.startswith('DropsLine'): continue
        rr = pr.get('rarity', '')
        w = re.search(r'1/\(?(\d+)\s*\*\s*\{\{#var:' + var + r'\}\}', rr)
        if not w:
            w = re.search(r'1/\(\((\d+)\s*\*\s*\{\{#var:' + var + r'\}\}\)\)', rr)
        if not w: continue
        nn = pr.get('namenotes', '')
        rows.append({'name': pr.get('name'), 'weight': int(w.group(1)), 'quantity': pr.get('quantity', '{{{2|1}}}'),
                     'f2ponly': 'F2POnly' in nn})
    if not rows: return None
    return {'total': total, 'rows': rows}

STRUCTURAL = ['HerbDropTable', 'UncommonSeedDropTable', 'RareSeedDropTable', 'AllotmentSeedDropTable',
              'TalismanDropTable', 'RareHerbDropTable', 'VineFlowerSeedDropTable']

# Rare drop table (runescape.wiki/w/Rare_drop_table, members, no luck): gem table /128, rare /64, super rare /640.
GEM_TABLE = [('Coins', 63, '250-499'), ('Uncut sapphire', 31, '1'), ('Uncut emerald', 16, '1'), ('Uncut ruby', 8, '1'),
             ('Uncut diamond', 2, '1'), ('Rune javelin', 4, '5'), ('Uncut dragonstone', 1, '1'),
             ('Tooth half of a key', 1, '1'), ('Loop half of a key', 1, '1'), ('@rare', 1, '1')]
RARE_TABLE = [('Uncut dragonstone', F(8, 64), '1'), ('Loop half of a key', F(6, 64), '1'), ('Tooth half of a key', F(6, 64), '1'),
              ('Huge plated rune salvage', F(5, 64), '1 (noted)'), ('Magic logs', F(4, 64), '65-85 (noted)'),
              ('Rune arrowheads', F(4, 64), '110-140'), ('Soft clay', F(4, 64), '35-45 (noted)'),
              ('Small bladed orikalkum salvage', F(2, 64), '1 (noted)'), ('Catalytic anima stone', F(2, 64), '35-45'),
              ('Teak plank', F(2, 64), '45-55 (noted)'), ('Dragon bones', F(2, 64), '35-45 (noted)'), ('Dragon helm', F(2, 64), '1'),
              ('Dragon longsword', F(1, 128), '1'), ('Off-hand dragon longsword', F(1, 128), '1'),
              ('Molten glass', F(4, 64), '45-55 (noted)'), ('Runite stone spirit', F(4, 64), '25-35'),
              ('Raw lobster', F(4, 64), '135-165 (noted)'), ('@superrare', F(4, 64), '1')]
SUPER_RARE_TABLE = [('Cheese+tom batta', F(1, 640), '1'), ('Dragon helm', F(39, 640), '1'), ('Shield left half', F(20, 640), '1'),
                    ('Dragon spear', F(35, 640), '1'), ('Dragon longsword', F(39, 1280), '1'), ('Off-hand dragon longsword', F(39, 1280), '1'),
                    ('Huge plated rune salvage', F(15, 640), '18-22 (noted)'), ('Yew logs', F(20, 640), '675-825 (noted)'),
                    ('Super restore (4)', F(30, 640), '45-55 (noted)'), ('Prayer potion (4)', F(30, 640), '45-55 (noted)'),
                    ('Raw rocktail', F(25, 640), '180-220 (noted)'), ('Mahogany plank', F(15, 640), '270-330 (noted)'),
                    ('Magic seed', F(10, 640), '3-5'), ('Water talisman', F(8, 640), '68-82 (noted)'), ('Battlestaff', F(8, 640), '180-220 (noted)'),
                    ('Hardened dragon bones', F(10, 640), '45-55 (noted)'), ('Onyx bolt tips', F(8, 640), '135-165'), ('Ciku seed', F(8, 640), '1'),
                    ('Golden dragonfruit seed', F(15, 640), '14-16'), ('Uncut diamond', F(25, 640), '45-55 (noted)'),
                    ('Uncut dragonstone', F(10, 640), '45-55 (noted)'), ('Soul rune', F(8, 640), '450-550'),
                    ('Light animica stone spirit', F(20, 640), '270-330'), ('Dark animica stone spirit', F(20, 640), '270-330'),
                    ('Primal stone spirit', F(20, 640), '90-140'), ('Crystal key', F(60, 640), '9-11 (noted)'),
                    ('White berries', F(15, 640), '65-85 (noted)'), ('Ectoplasm', F(20, 640), '270-330'),
                    ('Medium spiky orikalkum salvage', F(20, 640), '3-5 (noted)'), ('Large blunt necronium salvage', F(15, 640), '2 (noted)'),
                    ('Wine of Saradomin', F(8, 640), '14-16 (noted)'), ('Starbloom flower seed', F(25, 640), '5-8'),
                    ('Distraction & Diversion reset token (daily)', F(10, 640), '1'),
                    ('Distraction & Diversion reset token (weekly)', F(10, 640), '1'),
                    ('Distraction & Diversion reset token (monthly)', F(10, 640), '1'), ('Coins', F(8, 640), '7500-12500')]

def rdt_rows(access, start):
    """Flatten the RDT from `start` ('gem'|'rare'|'superrare') at probability `access`."""
    rows = []
    def walk(table, p, total):
        for name, w, q in table:
            pw = p * (F(w, total) if total else w)
            if name == '@rare': walk(RARE_TABLE, pw, None)
            elif name == '@superrare': walk(SUPER_RARE_TABLE, pw, None)
            else: rows.append((name, pw, q))
    if start == 'gem': walk(GEM_TABLE, access, 128)
    elif start == 'rare': walk(RARE_TABLE, access, None)
    else: walk(SUPER_RARE_TABLE, access, None)
    return rows

# ---------------------------------------------------------------- page parsing
IGNORE = {'DropLogProject', 'Average drop value', 'Anchor', 'Reflist', 'NoCoins', 'Nocoins', 'RuneMetrics', '(m)', 'NamedRef',
          'CiteNews', 'Fact', 'Obsolete', 'Switch infobox', 'HerbDropTableIntro', 'UncommonSeedDropTableIntro',
          'RareSeedDropTableIntro', 'GeneralSeedDropTableIntro', 'AllotmentSeedDropTableIntro', 'TalismanDropTableIntro',
          'TreeSeedDropTableIntro', 'RareHerbDropTableIntro', 'VineFlowerSeedDropTableIntro', 'JadinkoFruitDropTableIntro',
          'DropsTableEnd', 'TableBottom', 'Clear', 'Main', 'See also', 'Members', 'Sic'}
CHARM_T = {'CharmDropTable', 'CharmDataTable', 'EliteDungeonCharmDropTable'}

def drop_sections(text):
    secs = T.sections(text)
    out = []
    for lvl, title, s, e in secs:
        if lvl == 2 and 'drop' in title.lower() and 'source' not in title.lower():
            out.append((title, s, e))
    return out

def tokens(text, s, e):
    """Walk the drop section: yield ('head', level, title) / ('tmpl', raw, name, params) / ('text', str) in order."""
    body = text[s:e]
    heads = [(m.start(), len(m.group(1)), m.group(2)) for m in T.HEADING.finditer(body)]
    tmpls = [(st, raw) for st, en, raw in T.find_templates(body)]
    events = [(p, 0, ('head', l, t)) for p, l, t in heads] + [(p, 1, ('tmpl', raw)) for p, raw in tmpls]
    # prose lines with a chance statement (e.g. "There is a 30/128 chance of rolling the wizard table.")
    for m in re.finditer(r"^''?.*?chance of rolling.*$", body, re.M):
        events.append((m.start(), 2, ('text', m.group(0))))
    events.sort(key=lambda x: (x[0], x[1]))
    for _, _, ev in events:
        if ev[0] == 'tmpl':
            name, pr = T.parse_template(ev[1])
            yield ('tmpl', ev[1], name, pr)
        else:
            yield ev

def named_notes(text):
    out = {}
    for _, _, raw in T.find_templates(text):
        for _, _, inner in [(0, 0, raw)] + list(T.find_templates(raw[2:-2])):
            name, pr = T.parse_template(inner)
            if name.lower() == 'dropnote' and pr.get('name') and pr.get('1'):
                out.setdefault(pr['name'], pr['1'])
    # nested search: DropNote inside DropsLine params
    for m in re.finditer(r'\{\{DropNote\|name=([^|}]+)\|([^{}]*(?:\{\{[^{}]*\}\}[^{}]*)*)\}\}', text):
        out.setdefault(m.group(1).strip(), m.group(2))
    return out

def api_rows(raw_call, page):
    """Expand an unknown DropsLine-style template through the wiki API and read the rendered rows."""
    exp = api_expand_cache.get((raw_call, page))
    if exp is None: return None
    rows = []
    for tr in re.findall(r'<tr[^>]*>(.*?)</tr>', exp, re.S):
        nm = re.search(r'<td class="item-col"[^>]*>\s*\[\[([^|\]]+)(?:\|[^\]]*)?\]\]', tr)
        if not nm: continue
        tds = re.findall(r'<td([^>]*)>(.*?)</td>', tr, re.S)
        qty = clean(tds[2][1]) if len(tds) > 2 else '1'
        frac = re.search(r'data-drop-fraction="([^"]+)"', tr)
        rar = frac.group(1) if frac else clean(re.sub(r'<ref.*?</ref>', '', tds[3][1], flags=re.S)) if len(tds) > 3 else ''
        refs = [clean(x) for x in re.findall(r'<ref[^>]*>(.*?)</ref>', tr, re.S)]
        f2p = 'title="Free-to-play only"' in (tds[1][1] if len(tds) > 1 else '')
        rows.append({'name': nm.group(1).strip(), 'quantity': qty, 'rarity': rar, 'notes': (['F2POnly'] if f2p else []) + refs,
                     'members': ('members' in tr.lower() and 'P2P icon' in tr)})
    return rows

api_expand_cache = {}

GROUP_IDS = re.compile(r'<!--\s*The IDs? using this drop table (?:are|is) ([\d,\s]+(?:and\s+\d+)?)\.?\s*-->', re.I)

def group_id_lists(content):
    """Wiki editors sometimes list a drop table's NPC ids in a comment under its heading (e.g. Goblin, table 2)."""
    out = {}
    heads = [(m.start(), m.group(2)) for m in T.HEADING.finditer(content)]
    for m in GROUP_IDS.finditer(content):
        h = [t for s0, t in heads if s0 < m.start()]
        if h:
            out[heading_text(h[-1])] = [int(x) for x in re.findall(r'\d+', m.group(1))]
    return out

def parse_page(page, content):
    idlists = group_id_lists(content)
    text = T.strip_comments(content)
    named = named_notes(text)
    result = {'page': page, 'groups': [], 'warnings': []}
    secs = drop_sections(text)
    if not secs:
        result['warnings'].append('no drops section'); return result
    rows = []           # every emitted row carries its group path and section class
    unknown = []
    for title, s, e in secs:
        path = []        # stack of (level, title, class)
        if len(secs) > 1:
            # Several "==Level 6 drops==" style sections: each h2 section is its own version group.
            path = [(2, title, 'CHARMS' if CHARM_H.match(heading_text(title)) else 'GROUP')]
        table_version = ''
        prose_chance = None
        # determine which headings have children (group candidates)
        heads = [(len(m.group(1)), m.group(2)) for m in T.HEADING.finditer(text[s:e])]
        has_child = set()
        for i, (l, t) in enumerate(heads):
            if i + 1 < len(heads) and heads[i + 1][0] > l: has_child.add((l, t, i))
        hi = -1
        for ev in tokens(text, s, e):
            if ev[0] == 'head':
                hi += 1
                lvl, t = ev[1], ev[2]
                while path and path[-1][0] >= lvl: path.pop()
                cls = classify_heading(t)
                if any(x[0] == lvl and x[1] == t and x[2] == hi for x in has_child) and cls in ('MAIN', 'GROUP'):
                    cls = 'GROUP'
                if cls == 'MAINKNOWN': cls = 'MAIN'
                path.append((lvl, t, cls)); prose_chance = None; table_version = ''
                continue
            if ev[0] == 'text':
                m = re.search(r'([\d,.]+/[\d,.]+) chance of rolling', ev[1])
                if m: prose_chance = parse_fraction_text(m.group(1))
                continue
            _, raw, name, pr = ev
            group = ' / '.join(heading_text(p[1]) for p in path if p[2] == 'GROUP')
            sect = next((p[2] for p in reversed(path) if p[2] not in ('GROUP', 'GROUPALL')), 'MAIN')
            sect_title = next((heading_text(p[1]) for p in reversed(path) if p[2] not in ('GROUP', 'GROUPALL')), '')
            if any(p[2] == 'COND' for p in path): sect = 'COND'
            base = {'group': group, 'section': sect, 'sectionTitle': sect_title, 'tableVersion': table_version}
            if name == 'DropsTableHead':
                table_version = clean(pr.get('version', '')); continue
            if name == 'DropsTableBottom':
                table_version = ''; continue
            if name in IGNORE or name.startswith('#'): continue
            if name in CHARM_T:
                rows.append(dict(base, kind='charms', template=name)); continue
            if name == 'DropsLine':
                rows.append(dict(base, kind='line', params=pr, template='DropsLine', prose=None)); continue
            if name in STRUCTURAL:
                st = structural_subtable(name)
                if st is None:
                    rows.append(dict(base, kind='refused', template=name, reason='sub-table template not parseable')); continue
                rows.append(dict(base, kind='subtable', template=name, params=pr, sub=st)); continue
            if name in ('GeneralSeedDropTable', 'TreeSeedDropTable'):
                rows.append(dict(base, kind='seedmodule', template=name, params=pr)); continue
            if name == 'GemDropTable':
                rows.append(dict(base, kind='gem', template=name, params=pr)); continue
            if name == 'Rare drop table':
                rows.append(dict(base, kind='rdt', template=name, params=pr)); continue
            if name == 'DropsLineSpiritGems':
                rows.append(dict(base, kind='static', template=name, params=pr, lines=[
                    {'name': 'Spirit sapphire', 'quantity': '1', 'rarity': pr.get('rarity') or pr.get('Rarity') or '5/2000'},
                    {'name': 'Spirit emerald', 'quantity': '1', 'rarity': pr.get('rarity') or pr.get('Rarity') or '3/2000'},
                    {'name': 'Spirit ruby', 'quantity': '1', 'rarity': pr.get('rarity') or pr.get('Rarity') or '2/2000'}])); continue
            if name == 'BeginnerWeaponsDropLines':
                rows.append(dict(base, kind='static', template=name, params=pr, lines=[
                    {'name': 'Chargebow', 'quantity': '1', 'rarity': '1/200'},
                    {'name': 'Staff of air', 'quantity': '1', 'rarity': '1/200'}])); continue
            if name == 'DropsLineMimic':
                rows.append(dict(base, kind='refused', template=name, reason='universal drop behind a time gate (Mimic kill token); not modelled')); continue
            if name == 'DropsLineEffigy':
                rows.append(dict(base, kind='refused', template=name, reason='rate depends on effigies owned (only endpoints published)')); continue
            if name.startswith('DropsLine') or 'drop' in name.lower() or 'Drop' in name:
                rows.append(dict(base, kind='api', template=name, raw=raw, params=pr)); continue
            unknown.append(name)
    result['rows'] = rows
    result['named'] = named
    result['groupIds'] = idlists
    if unknown: result['warnings'].append('ignored templates: ' + ', '.join(sorted(set(unknown))))
    return result

def main():
    ident = json.load(open(OUT + '/step1-identities.json'))
    revs = json.load(open(OUT + '/step2-revisions.json'))
    pages = {}
    for t, meta in revs.items():
        if not meta: continue
        p = OUT + '/pages/' + re.sub(r'[\\/:*?"<>|]', '_', t) + '.wikitext'
        pages[t] = (meta, open(p, encoding='utf-8').read())
    parsed = {t: parse_page(t, c) for t, (m, c) in pages.items()}
    # expand every API-template call once (batched)
    calls = sorted({(r['raw'], t) for t, pp in parsed.items() for r in pp.get('rows', []) if r.get('kind') == 'api'})
    by_page = collections.defaultdict(list)
    for raw, t in calls: by_page[t].append(raw)
    for t, raws in by_page.items():
        exp = W.expand(raws, title=t)
        for raw, x in zip(raws, exp): api_expand_cache[(raw, t)] = x
    for t, pp in parsed.items():
        for r in pp.get('rows', []):
            if r.get('kind') == 'api':
                r['lines'] = api_rows(r['raw'], t)
    json.dump({'parsed': parsed, 'revisions': revs}, open(OUT + '/step3-parsed.json', 'w'), indent=0, default=str)
    kinds = collections.Counter(r['kind'] for pp in parsed.values() for r in pp.get('rows', []))
    print('pages parsed', len(parsed), 'row kinds', dict(kinds))
    warn = collections.Counter(w for pp in parsed.values() for w in pp['warnings'])
    for k, v in warn.most_common(30): print('  %4d %s' % (v, k[:150]))

if __name__ == '__main__':
    main()
