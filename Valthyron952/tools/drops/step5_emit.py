"""Step 5: write the pinned, provenance-carrying resource resources/native950/drops-950.tsv and the
harvest ledger reports/r6-drops-harvest-2026-09-22.tsv from harvest/step4-resolved.json.

Record types (tab separated):
  T key page revid timestamp group mainRolls mainScale refusedRows refusedMainMass
  N npcId key placements wikiVersion cacheName
  R key kind group itemId qtyLow qtyHigh choices probability name section rarityText
  F npcId placements status reason            (no usable wiki table: the 910 table stays, flagged)
kind: ALWAYS | PRE | MAIN | TERT. MAIN rows with itemId 0 are the page's explicit "Nothing" slot.
probability: exact "num/den" (both < 2^53) or a 17-digit decimal after the <=3% main-table rescale.
"""
import json, os, re, sys, collections, datetime
from fractions import Fraction as F
sys.path.insert(0, os.path.dirname(__file__))
import wiki_fetch as W

WT = 'C:/Users/developer/Desktop/950RevTest/temp/top50/wt/r6-drops/'
OUT = W.ROOT + '/harvest'

def prob(p):
    p = F(p)
    if p.denominator < 2 ** 53 and p.numerator < 2 ** 53: return '%d/%d' % (p.numerator, p.denominator)
    return repr(float(p))

def tsv(s):
    return re.sub(r'[\t\r\n]+', ' ', str(s)).strip()

def main():
    d = json.load(open(OUT + '/step4-resolved.json'))
    tables = d['tables']; npcs = d['npcs']
    used = {}
    for n in npcs:
        if n['status'] == 'wiki': used.setdefault(n['table'], []).append(n)
    keys = {}
    for i, k in enumerate(sorted(used)): keys[k] = 't%d' % (i + 1)
    lines = []
    lines.append('# 950 NPC drop tables harvested from the RS3 wiki (runescape.wiki) for placed attackable identities.')
    lines.append('# Generator: tools/drops/step1..step5 (r6 drops stream, %s). Raw fetches: temp/top50/wiki/r6-drops/api-cache.' % datetime.date.today())
    lines.append('# Model (wiki Drops / Drop table / Rare drop table): ALWAYS rows every kill; PRE rows tried in order before the')
    lines.append('# main table (a hit replaces it); ONE MAIN roll per mainRolls (unassigned probability = nothing; itemId 0 = the')
    lines.append('# page\'s explicit "Nothing"); each TERT group rolled once, rows inside a group mutually exclusive.')
    lines.append('# Members world: free-to-play-only rows removed. Conditional/state rows are refused (see the harvest ledger).')
    lines.append('# Charms are NOT here (summoning-charms-950.tsv). Every itemId and npcId is pinned in drops-950.properties.')
    lines.append('# T key page revid timestamp group mainRolls mainScale refusedRows refusedMainMass')
    lines.append('# N npcId key placements wikiVersion cacheName')
    lines.append('# R key kind group itemId qtyLow qtyHigh choices probability name section rarityText')
    lines.append('# F npcId placements status reason')
    for k in sorted(used, key=lambda x: keys[x]):
        t = tables[k]
        lines.append('\t'.join(['T', keys[k], tsv(t['page']), str(t['revid']), tsv(t['timestamp']), tsv(t['group'] or '-'),
                                str(t['mainRolls']), tsv(t['mainScale']), str(len(t['refused'])), '%.6f' % t['mainRefusedMass']]))
        for n in sorted(used[k], key=lambda n: n['npc']):
            lines.append('\t'.join(['N', str(n['npc']), keys[k], str(n['placements']), tsv(n['pageSub']), tsv(n['cacheName'])]))
        order = {'ALWAYS': 0, 'PRE': 1, 'MAIN': 2, 'NOTHING': 2, 'TERT': 3}
        for r in sorted(t['rows'], key=lambda r: (order[r['kind']], r['group'] if r['kind'] == 'TERT' else '')):
            kind = 'MAIN' if r['kind'] == 'NOTHING' else r['kind']
            q = r['qty']
            choices = ';'.join('%d-%d' % (a, b) if a != b else str(a) for a, b in q[3]) if q and len(q) > 3 and q[3] else '-'
            lines.append('\t'.join(['R', keys[k], kind, r['group'], str(r['itemId']), str(q[0]), str(q[1]), choices, prob(r['p']),
                                    tsv(r['name']), tsv(r['src'].get('section') or '-'), tsv(r['src'].get('rarityText') or '-')]))
    fb = collections.Counter()
    for n in sorted(npcs, key=lambda n: (-n['placements'], n['npc'])):
        if n['status'] == 'wiki': continue
        fb[n['status']] += 1
        lines.append('\t'.join(['F', str(n['npc']), str(n['placements']), n['status'], tsv(n.get('reason') or '')]))
    with open(WT + 'resources/native950/drops-950.tsv', 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(lines) + '\n')
    # ledger: every refused row with its reason, per table, plus per-identity binding
    led = ['# r6 drops harvest ledger: every wiki row NOT shipped, with the reason, and every identity binding.',
           'record\ttable\tpage\tnpcOrRow\treason']
    for k in sorted(used, key=lambda x: keys[x]):
        t = tables[k]
        for r in t['refused']:
            led.append('\t'.join(['refused', keys[k], tsv(t['page']), tsv(r.get('name')), tsv(r.get('reason'))]))
    for n in sorted(npcs, key=lambda n: (-n['placements'], n['npc'])):
        led.append('\t'.join(['identity', keys.get(n.get('table'), '-'), tsv(n.get('pageSub') or '-'), '%d %s (%d placements)' % (n['npc'], tsv(n['cacheName']), n['placements']),
                              n['status'] + ('' if n['status'] == 'wiki' else ': ' + tsv(n.get('reason') or ''))]))
    with open(WT + 'reports/r6-drops-harvest-2026-09-22.tsv', 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(led) + '\n')
    items = sorted({r['itemId'] for k in used for r in tables[k]['rows'] if r['itemId']} |
                   {r['baseId'] for k in used for r in tables[k]['rows'] if r.get('baseId')})
    npc_ids = sorted(n['npc'] for n in npcs if n['status'] == 'wiki')
    with open(OUT + '/pin-ids.txt', 'w') as f:
        f.write('\n'.join(['item %d' % i for i in items] + ['npc %d' % i for i in npc_ids]) + '\n')
    print('tables', len(used), 'rows', sum(len(tables[k]['rows']) for k in used), 'npcs', len(npc_ids), 'items', len(items), 'fallback', dict(fb))
    print('bytes', os.path.getsize(WT + 'resources/native950/drops-950.tsv'))

if __name__ == '__main__':
    main()
