#!/usr/bin/env python3
"""Harvest revision-pinned RS3 Wiki infobox values for review, never executable boss profiles.

python tools/bosses/harvest_wiki_profile.py --page 'Corporeal Beast' --output corp-review.json
Use --api-json with a saved action=query API response for reproducible/offline review.
Unknown/missing values remain explicit. Cache identity, animations, timing, flags and
form mapping must be reviewed against the dossier and paired cache before profiles.tsv.
"""
import argparse
import datetime
import json
import re
import urllib.parse
import urllib.request
from pathlib import Path

FIELDS = {
    'lifePoints': 'lifepoints', 'level': 'level', 'size': 'size', 'speedTicks': 'speed',
    'maxMelee': 'max_melee', 'maxRanged': 'max_ranged', 'maxMagic': 'max_magic',
    'maxNecro': 'max_necromancy', 'maxSpecial': 'max_spec',
    'accMelee': 'acc_melee', 'accRanged': 'acc_ranged', 'accMagic': 'acc_magic',
    'accNecro': 'acc_necromancy', 'armour': 'armour', 'affWeakness': 'aff_weakness',
    'affMelee': 'aff_melee', 'affRanged': 'aff_ranged', 'affMagic': 'aff_magic',
    'attackLevel': 'attack', 'defenceLevel': 'defence',
}

def split_top(text):
    """Split only pipes outside nested templates and wikilinks."""
    parts, start, braces, links, at = [], 0, 0, 0, 0
    while at < len(text):
        token = text[at:at+2]
        if token == '{{': braces += 1; at += 2; continue
        if token == '}}': braces -= 1; at += 2; continue
        if token == '[[': links += 1; at += 2; continue
        if token == ']]': links -= 1; at += 2; continue
        if text[at] == '|' and braces == 0 and links == 0:
            parts.append(text[start:at]); start = at+1
        at += 1
    parts.append(text[start:])
    return parts

def infoboxes(wikitext):
    rows = []
    for match in re.finditer(r'\{\{\s*Infobox (?:Monster|NPC)\b', wikitext, re.I):
        start, at, depth = match.start(), match.start()+2, 1
        while at < len(wikitext) and depth:
            token = wikitext[at:at+2]
            if token == '{{': depth += 1; at += 2
            elif token == '}}': depth -= 1; at += 2
            else: at += 1
        if depth: raise ValueError('Unclosed monster infobox')
        row = {}
        for parameter in split_top(wikitext[start+2:at-2])[1:]:
            if '=' not in parameter: continue
            name, value = parameter.split('=', 1)
            name = name.strip().lower()
            if name in row: raise ValueError('Duplicate infobox parameter: '+name)
            row[name] = value.strip()
        rows.append(row)
    if not rows: raise ValueError('No monster/NPC infobox present; inspect the page/transclusions manually')
    return rows

def integer(raw):
    clean = re.sub(r'<!--.*?-->', '', raw, flags=re.S).replace(',', '').strip()
    return int(clean) if re.fullmatch(r'\d+', clean) else None

def harvest(api):
    pages = api.get('query', {}).get('pages', [])
    if isinstance(pages, dict): pages = list(pages.values())
    if len(pages) != 1 or not pages[0].get('revisions'): raise ValueError('API response must contain one existing page and revision')
    page = pages[0]; revision = page['revisions'][0]
    slot = revision.get('slots', {}).get('main', {})
    text = slot.get('content', slot.get('*', revision.get('*')))
    if not isinstance(text, str): raise ValueError('API response omitted revision content')
    forms = []
    for box in infoboxes(text):
        versions = sorted({int(n) for k in box for n in re.findall(r'^lifepoints(\d+)$', k)})
        for version in versions or [None]:
            suffix = '' if version is None else str(version)
            numeric, unresolved = {}, {}
            for output, wiki in FIELDS.items():
                raw = box.get(wiki+suffix, box.get(wiki))
                value = None if raw is None else integer(raw)
                if value is None: unresolved[output] = raw
                else: numeric[output] = value
            forms.append({'version': version, 'name': box.get('name'+suffix, box.get('name', page['title'])),
                          'wikiIdRaw': box.get('id'+suffix, box.get('id')), 'numericCandidates': numeric,
                          'requiresReview': unresolved, 'rawInfobox': box})
    return {'status': 'REVIEW_REQUIRED', 'page': page['title'], 'revid': revision['revid'],
            'revisionTimestamp': revision.get('timestamp'),
            'source': 'https://runescape.wiki/w/'+urllib.parse.quote(page['title'].replace(' ', '_'))+'?oldid='+str(revision['revid']),
            'retrievedAt': datetime.datetime.now(datetime.timezone.utc).isoformat(), 'forms': forms,
            'requiredReview': ['Map each wiki form to a real combat-sized NPC in the paired 950 cache.',
                               'Verify/cache-pin all identities and acknowledge parameter disagreements.',
                               'Supply cited attack, death and respawn timing plus statuses and presentation.',
                               'Do not replace unknowns with zero or automatically copy these candidates into profiles.tsv.']}

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--page', required=True); parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--api-json', type=Path)
    args = parser.parse_args()
    if args.api_json:
        api = json.loads(args.api_json.read_text(encoding='utf-8-sig'))
    else:
        query = urllib.parse.urlencode({'action':'query', 'format':'json', 'formatversion':'2',
                                      'prop':'revisions', 'rvprop':'ids|timestamp|content', 'rvslots':'main', 'titles':args.page})
        request = urllib.request.Request('https://runescape.wiki/api.php?'+query,
                                         headers={'User-Agent':'Native950BossProfileReview/1.0 (revision-pinned research)'})
        with urllib.request.urlopen(request, timeout=45) as response: api = json.load(response)
    result = harvest(api)
    if result['page'].replace('_', ' ').casefold() != args.page.replace('_', ' ').casefold():
        raise ValueError('Returned page differs from requested title; inspect the redirect before proceeding')
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
    print(str(args.output)+': '+str(len(result['forms']))+' candidate form(s), revision '+str(result['revid'])+', review required')
if __name__ == '__main__': main()
