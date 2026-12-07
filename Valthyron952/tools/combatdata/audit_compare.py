"""Join wiki infobox rows with cache params/authored rows for the ranged/magic audit."""
import json, sys, csv

wiki = json.load(open(sys.argv[1], encoding='utf-8'))
rows = list(csv.DictReader(open(sys.argv[2], encoding='utf-8'), delimiter='\t'))
out = open(sys.argv[3], 'w', encoding='utf-8', newline='')
w = csv.writer(out, delimiter='\t', lineterminator='\n')
w.writerow(['id', 'name', 'rowStyle', 'wikiStyle', 'accepted', 'levelCache', 'levelWiki', 'lpAuthored', 'lpWiki', 'speedCache', 'speedWiki',
            'maxWiki', 'maxCacheParam', 'maxLegacyDisplayed', 'aggrRow', 'aggrWiki', 'defAuthored', 'defWiki', 'offAuthored', 'offWiki', 'wikiPage'])

def num(v):
    try:
        return int(float(str(v).replace(',', '')))
    except Exception:
        return None

def pick(idn, level):
    cands = wiki.get(str(idn)) or []
    if not cands: return None
    for c in cands:
        if num(c.get('combat_level')) == level: return c
    return cands[0]

stats = {'rows': 0, 'withWiki': 0, 'styleMatch': 0, 'speedMatch': 0, 'paramMatch': 0, 'paramWithin10': 0, 'legacyMatch': 0,
         'lpMatch': 0, 'levelMatch': 0, 'aggrMatch': 0, 'paramPresent': 0, 'wikiMaxPresent': 0, 'legacyOver': 0, 'legacyUnder': 0}
for r in rows:
    idn = int(r['id']); level = num(r['level'])
    style = r['style'].upper()
    styleKey = 'p643' if style == 'RANGE' else 'p965' if style in ('MAGE', 'MAGIC') else 'p641'
    param = num(r[styleKey]) if r[styleKey] != 'null' else None
    if r['accepted'] == 'true':
        stats['rows'] += 1
    c = pick(idn, level)
    wikiStyle = wikiSpeed = wikiMax = wikiLp = wikiLevel = wikiAggr = wikiDef = wikiOff = page = None
    if c:
        page = c.get('page_name_sub') or c.get('page_name')
        wikiStyle = (c.get('primary_attack_style') or '') if c.get('primary_attack_style') else ','.join(c.get('attack_style') or [])
        wikiSpeed = num(c.get('attack_rate')); wikiLp = num(c.get('life_points')); wikiLevel = num(c.get('combat_level'))
        wikiAggr = c.get('is_aggressive'); wikiDef = num(c.get('defence_level'))
        if style == 'RANGE':
            wikiMax = num(c.get('ranged_max_hit')); wikiOff = num(c.get('ranged_level'))
        elif style in ('MAGE', 'MAGIC'):
            wikiMax = num(c.get('magic_max_hit')); wikiOff = num(c.get('magic_level'))
        else:
            wikiMax = num(c.get('melee_max_hit')); wikiOff = num(c.get('attack_level'))
    authoredMax = num(r['authoredMaxHit'])
    legacyDisplayed = (authoredMax // 10) * 100 if authoredMax is not None else None
    lpAuthored = num(r['hpEngine']) * 10 if num(r['hpEngine']) is not None else None
    speedCache = num(r['p14']) if r['p14'] != 'null' else None
    off = r['rng'] if style == 'RANGE' else r['mag'] if style in ('MAGE', 'MAGIC') else r['att']
    if r['accepted'] == 'true' and c:
        stats['withWiki'] += 1
        ws = (wikiStyle or '').lower()
        if (style == 'RANGE' and 'range' in ws) or (style in ('MAGE', 'MAGIC') and 'magic' in ws): stats['styleMatch'] += 1
        if wikiSpeed is not None and speedCache == wikiSpeed: stats['speedMatch'] += 1
        if param is not None: stats['paramPresent'] += 1
        if wikiMax is not None and wikiMax > 0:
            stats['wikiMaxPresent'] += 1
            if param is not None and param // 10 == wikiMax: stats['paramMatch'] += 1
            if param is not None and abs(param // 10 - wikiMax) <= 10: stats['paramWithin10'] += 1
            if legacyDisplayed is not None and abs(legacyDisplayed - wikiMax) <= 50: stats['legacyMatch'] += 1
            if legacyDisplayed is not None and legacyDisplayed > wikiMax + 50: stats['legacyOver'] += 1
            if legacyDisplayed is not None and legacyDisplayed < wikiMax - 50: stats['legacyUnder'] += 1
        if wikiLp is not None and lpAuthored == wikiLp: stats['lpMatch'] += 1
        if wikiLevel is not None and wikiLevel == level: stats['levelMatch'] += 1
        if wikiAggr is not None and (str(wikiAggr).lower() in ('true', '1')) == (r['aggressive'] == 'true'): stats['aggrMatch'] += 1
    w.writerow([idn, r['name'], style, wikiStyle, r['accepted'], level, wikiLevel, lpAuthored, wikiLp, speedCache, wikiSpeed, wikiMax,
                (param // 10) if param is not None else None, legacyDisplayed, r['aggressive'], wikiAggr, r['def'], wikiDef, off, wikiOff, page])
out.close()
print(json.dumps(stats, indent=1))
