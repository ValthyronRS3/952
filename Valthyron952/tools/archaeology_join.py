#!/usr/bin/env python3
"""Audit tool: join wiki hotspot data with the 950 cache object ids resolved by
ArchaeologyCacheProbe, producing reports/archaeology-hotspot-join.tsv.

Usage: python archaeology_join.py <objects-probe.txt> <module-hotspots.tsv> <parsed-hotspots.tsv> <out.tsv>
No network access. Inputs are cached s4_wiki fetches and probe output.
"""
import sys, re, collections

probe, module_tsv, parsed_tsv, out = sys.argv[1:5]

# --- cache ids per hotspot name, from the probe's hotspot-name-resolution section ---
excavate = collections.defaultdict(list)   # name -> [ids with Excavate option]
other = collections.defaultdict(list)      # name -> [ids without Excavate]
sec = None
for line in open(probe, encoding='utf-8', errors='replace'):
    line = line.rstrip('\n')
    if line.startswith('### SECTION'):
        sec = line.split(':')[0].split()[-1]
        continue
    if sec != 'hotspot-name-resolution' or not line or line.startswith('hotspot\t'):
        continue
    c = line.split('\t')
    if len(c) < 4:
        continue
    name, ids, opts = c[0], c[2], c[3]
    for i in ids.split(','):
        i = i.strip()
        if not i.isdigit():
            continue
        (excavate if 'Excavate' in opts else other)[name].append(i)

def read_tsv(path):
    rows = {}
    with open(path, encoding='utf-8') as f:
        head = f.readline().rstrip('\n').split('\t')
        for line in f:
            c = line.rstrip('\n').split('\t')
            r = dict(zip(head, c + [''] * (len(head) - len(c))))
            rows.setdefault(r['name'], r)
    return rows

mod = read_tsv(module_tsv)
par = read_tsv(parsed_tsv)

names = sorted(set(mod) | set(par), key=lambda n: (int(par.get(n, {}).get('level') or mod.get(n, {}).get('level') or 999), n))
cols = ['name', 'level', 'successxp', 'failxp', 'artefactxp', 'hitpoints', 'uncoverxp',
        'soil', 'digsite', 'excavationsite', 'cacheObjectIds', 'cacheOtherIds',
        'materials', 'artefacts', 'status']
with open(out, 'w', encoding='utf-8', newline='\n') as f:
    f.write('\t'.join(cols) + '\n')
    for n in names:
        m, p = mod.get(n, {}), par.get(n, {})
        ex = excavate.get(n, [])
        st = 'ok' if len(ex) == 1 else ('multi' if len(ex) > 1 else 'NO-CACHE-OBJECT')
        row = [n,
               p.get('level') or m.get('level', ''),
               m.get('successxp') or p.get('successxp', ''),
               m.get('failxp') or p.get('failxp', ''),
               m.get('artefactxp') or p.get('artefactxp', ''),
               m.get('hitpoints') or p.get('hitpoints', ''),
               p.get('uncoverxp', ''),
               m.get('soil') or p.get('soil', ''),
               p.get('digsite', ''), p.get('excavationsite', ''),
               ','.join(ex), ','.join(other.get(n, [])),
               m.get('materials') or p.get('matrates', ''),
               m.get('artefacts') or p.get('artrates', ''),
               st]
        f.write('\t'.join(x.replace('\t', ' ') for x in row) + '\n')
print('wrote', out, len(names), 'hotspots')
