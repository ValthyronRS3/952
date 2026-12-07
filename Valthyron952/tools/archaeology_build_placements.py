#!/usr/bin/env python
# The 950 map contains no excavation-hotspot placements (see reports/archaeology-map-probe.txt:
# 263 material caches, 17 support objects, 4 "Mystery remains" and nothing else).  It does
# contain every dig site's material caches, so each hotspot is anchored beside a real material
# cache of one of its own materials at its own dig site.  That keeps every hotspot inside the
# retail dig site it belongs to without inventing map coordinates.
#   python tools/archaeology_build_placements.py <out-dir-with-probes> <worktree>
import io, os, re, sys

out_dir, wt = sys.argv[1], sys.argv[2]

def read(path):
    with io.open(path, 'r', encoding='utf-8', errors='replace') as f:
        return [l.rstrip('\r') for l in f.read().split('\n')]

# material item id -> lower-case name, from the generated material table
material_name = {}
for line in read(os.path.join(wt, 'resources', 'native950', 'archaeology-materials-950.tsv')):
    if line.startswith('#') or not line.strip():
        continue
    c = line.split('\t')
    material_name[int(c[1])] = c[2].strip().lower()

# map placements of material caches: (material name) -> [(x, y, plane, region)]
placements = {}
for line in read(os.path.join(out_dir, 'archaeology-map-probe.txt')):
    c = line.split('\t')
    if len(c) < 7 or c[0] != 'cache':
        continue
    m = re.match(r'Material cache \((.+)\)$', c[2])
    if not m:
        continue
    # Region 13365 is the Archaeology Campus teaching microsite, not a dig site: its Third Age iron
    # caches would otherwise pull unrelated dig-site hotspots onto the Campus lawn. Only the two
    # FIXED Campus hotspots below belong there.
    if int(c[6]) == 13365:
        continue
    placements.setdefault(m.group(1).strip().lower(), []).append(
        (int(c[3]), int(c[4]), int(c[5]), int(c[6])))

rows, misses = [], []
by_site = {}
for line in read(os.path.join(wt, 'resources', 'native950', 'archaeology-hotspots-950.tsv')):
    if line.startswith('#') or not line.strip():
        continue
    c = line.split('\t')
    by_site.setdefault(c[11], []).append(c)

# The two third-pass hotspots keep their Archaeology Campus homes so the existing public-station
# routes and Native950WorldAcceptance keep working; Venator remains is ALSO spawned at its real
# Kharid-et anchor below, which is where the wiki places it.
FIXED = {'Centurion remains': (3363, 3393, 0)}
EXTRA = [(13365, 117101, 3363, 3384, 0, 'Venator remains', 'Archaeology Guild excavation site')]

# Which dig sites use each material? A material used by exactly one dig site identifies that
# dig site's regions unambiguously; shared materials (goldrune, samite silk...) do not.
site_materials, material_sites = {}, {}
for site in by_site:
    mats = set()
    for c in by_site[site]:
        for p in c[9].split(';'):
            if p:
                mats.add(material_name.get(int(p.split(':')[0]), ''))
    site_materials[site] = mats
    for m in mats:
        material_sites.setdefault(m, set()).add(site)

# Several wiki "dig site" labels share one material family in the 950 cache (the Orthen and
# Daemonheim tables both use carbon black / compass rose / dragon metal / felt / orgone), so the
# anchor rule is material consistency, not the wiki's dig-site label: every hotspot is placed
# beside a map cache of one of its own materials.
site_regions = {}

for site in sorted(by_site):
    used, home = set(), set()
    pool = [p for m in sorted(site_materials[site]) for p in placements.get(m, [])]
    for c in sorted(by_site[site], key=lambda r: int(r[2])):
        name, ids = c[1], [int(v) for v in c[0].split(',')]
        if name in FIXED:
            x, y, plane = FIXED[name]
            rows.append((((x >> 6) << 8) | (y >> 6), ids[0], x, y, plane, name, site))
            continue
        wanted = [material_name.get(int(p.split(':')[0]), '') for p in c[9].split(';') if p]
        # Most dig-site-specific material first: a shared material such as Third Age iron has caches
        # at several sites and would otherwise drag every hotspot to whichever region scans first.
        wanted.sort(key=lambda m: (len(material_sites.get(m, ())), m))
        spot = None
        for prefer_home in ((True, False) if home else (False,)):
            for mat in wanted:
                for p in placements.get(mat, []):
                    if p in used or (prefer_home and p[3] not in home):
                        continue
                    spot = p
                    break
                if spot:
                    break
            if spot:
                break
        if spot is None:                   # any unused cache placement of this dig site's materials
            for p in pool:
                if p not in used:
                    spot = p
                    break
        if spot is None and pool:          # dig site smaller than its hotspot list: reuse anchors
            spot = pool[len(used) % len(pool)]
        if spot is None:
            misses.append('%s\t%s\tno material cache placed for %s' % (site, name, ','.join(wanted)))
            continue
        used.add(spot)
        x, y, plane, region = spot
        home.add(region)
        rows.append((region, ids[0], x, y, plane, name, site))

rows.extend(EXTRA)
path = os.path.join(wt, 'resources', 'native950', 'archaeology-placements-950.tsv')
rows.sort()
with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
    f.write(u'# Excavation hotspot spawn anchors. The 950 map places no hotspots, so each one is\n')
    f.write(u'# anchored beside a real 950 material-cache placement of one of its own materials at\n')
    f.write(u'# its own dig site (reports/archaeology-map-probe.txt). The runtime does a radial\n')
    f.write(u'# free-tile search from the anchor, so the exact tile is chosen by the map.\n')
    f.write(u'# region\tobjectId\tanchorX\tanchorY\tplane\tname\tdigsite\n')
    for region, oid, x, y, plane, name, site in rows:
        f.write(u'%d\t%d\t%d\t%d\t%d\t%s\t%s\n' % (region, oid, x, y, plane, name, site))
print('placements: %d rows in %d regions -> %s' % (len(rows), len(set(r[0] for r in rows)), path))
for m in misses:
    print('MISS ' + m)
