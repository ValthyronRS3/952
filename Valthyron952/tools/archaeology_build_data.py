#!/usr/bin/env python
# Fourth pass: build the runtime Archaeology data files from the committed audit-stage
# probe output (cache identities) and the wiki-derived hotspot table.
#   python tools/archaeology_build_data.py <out-dir-with-probes> <worktree>
# Writes resources/native950/archaeology-hotspots-950.tsv and -materials-950.tsv
# plus reports/archaeology-unresolved.txt listing everything that could not be resolved.
import io, os, re, sys

out_dir, wt = sys.argv[1], sys.argv[2]

def read(path):
    with io.open(path, 'r', encoding='utf-8', errors='replace') as f:
        return f.read().split('\n')

def sections(lines):
    cur, res = None, {}
    for line in lines:
        if line.startswith('### SECTION '):
            cur = line[len('### SECTION '):].split(':')[0].strip()
            res[cur] = []
        elif cur is not None:
            res[cur].append(line)
    return res

items = sections(read(os.path.join(out_dir, 'archaeology-items-probe.txt')))
objects = sections(read(os.path.join(out_dir, 'archaeology-objects-probe.txt')))
recipes = sections(read(os.path.join(out_dir, 'archaeology-recipe-probe.txt')))

# ---- name -> item id -------------------------------------------------------
material_id, damaged_id, soil_id = {}, {}, {}
for line in items['materials-soils-damaged'][1:]:
    c = line.split('\t')
    if len(c) < 4 or not c[2].isdigit():
        continue
    kind, name, iid = c[0], c[1], int(c[2])
    if kind == 'material':
        material_id[name.lower()] = iid
    elif kind == 'damaged':
        damaged_id[name.lower()] = iid
    elif kind == 'soil':
        soil_id.setdefault(name.lower(), iid)

# Soils: the *raw* soil item is the one with no production params (the recipe product
# shares the name). Take them from the screening recipes: 2655 input is the raw soil.
screen = {}
for line in recipes['archaeology-recipes'][1:]:
    c = line.split('\t')
    if len(c) < 11 or not c[0].isdigit():
        continue
    raw = c[10]
    if '2641=64' in raw and '2646=2' in raw:
        m = re.search(r'2655=(\d+)', raw)
        if m:
            screen[c[1].lower()] = int(m.group(1))
soil_id.update(screen)

# ---- material levels (param 771) ------------------------------------------
material_level = {}
for line in recipes['archaeology-level-params'][1:]:
    c = line.split('\t')
    if len(c) < 4 or not c[0].isdigit():
        continue
    material_level[int(c[0])] = (c[1], int(c[3]))
# Imperial iron/Purpleheart wood are tutorial materials the wiki material list omits;
# every 770=27 non-tool item is a material, so seed the name map from the cache params.
for iid, (name, lvl) in material_level.items():
    low = name.lower()
    if 'mattock' in low or 'pickaxe' in low:
        continue
    material_id.setdefault(low, iid)

# ---- hotspot name -> object ids -------------------------------------------
hotspot_objects = {}
for line in objects['hotspot-name-resolution'][1:]:
    c = line.split('\t')
    if len(c) < 5 or not c[2].isdigit():
        continue
    if 'Excavate' not in c[3]:
        continue
    hotspot_objects.setdefault(c[0].lower(), []).append(int(c[2]))

# ---- wiki hotspot table ----------------------------------------------------
join = read(os.path.join(wt, 'reports', 'archaeology-hotspot-join.tsv'))
head = join[0].split('\t')
idx = {name: i for i, name in enumerate(head)}

def num(text, default=None):
    text = (text or '').strip()
    if not text:
        return default
    try:
        return float(text)
    except ValueError:
        return default

rows, unresolved = [], []
for line in join[1:]:
    if not line.strip():
        continue
    c = line.split('\t')
    if len(c) < len(head):
        c += [''] * (len(head) - len(c))
    name = c[idx['name']]
    ids = [int(v) for v in c[idx['cacheObjectIds']].split(',') if v.strip().isdigit()]
    if not ids:
        ids = hotspot_objects.get(name.lower(), [])
    level = num(c[idx['level']])
    successxp = num(c[idx['successxp']])
    failxp = num(c[idx['failxp']])
    artefactxp = num(c[idx['artefactxp']])
    hitpoints = num(c[idx['hitpoints']])
    uncoverxp = num(c[idx['uncoverxp']])

    def weighted(field, lookup):
        pairs, missing = [], []
        for part in (c[idx[field]] or '').split(';'):
            part = part.strip()
            if not part:
                continue
            if ':' in part:
                label, weight = part.rsplit(':', 1)
                try:
                    weight = int(float(weight))
                except ValueError:
                    weight = 0
            elif '/' in part:            # "Imperial iron 1/2" style
                label, frac = part.rsplit(' ', 1)
                try:
                    a, b = frac.split('/')
                    weight = int(round(1000.0 * float(a) / float(b)))
                except ValueError:
                    weight = 0
            else:
                label, weight = part, 0
            label = label.strip()
            if label.lower() in ('always', 'none', ''):
                continue
            iid = lookup.get(label.lower())
            if iid is None:
                missing.append(label)
            else:
                pairs.append((iid, max(1, weight)))
        return pairs, missing

    mats, mat_missing = weighted('materials', material_id)
    arts, art_missing = weighted('artefacts', damaged_id)
    soil = soil_id.get((c[idx['soil']] or '').strip().lower(), 0)

    why = []
    if not ids:
        why.append('no cache object id')
    if level is None or level < 1:
        why.append('no level')
    if successxp is None or artefactxp is None or hitpoints is None or hitpoints < 1:
        why.append('incomplete xp/hitpoints')
    if not mats:
        why.append('no resolvable materials')
    if not arts:
        why.append('no resolvable artefacts')
    if mat_missing:
        why.append('unresolved materials: ' + ','.join(mat_missing))
    if art_missing:
        why.append('unresolved artefacts: ' + ','.join(art_missing))
    if why:
        unresolved.append('%s\t%s' % (name, '; '.join(why)))
        # still emit the row when the only complaint is a partially unresolved table
        if not ids or level is None or level < 1 or successxp is None or artefactxp is None \
                or hitpoints is None or hitpoints < 1 or not mats or not arts:
            continue
    if uncoverxp is None:
        uncoverxp = artefactxp / 2.0
    rows.append((int(level), name, ids, successxp, failxp if failxp is not None else 0.0,
                 artefactxp, uncoverxp, int(hitpoints), soil, mats, arts,
                 c[idx['digsite']].strip(), c[idx['excavationsite']].strip()))

# The Archaeology Guild tutorial hotspot is not in Module:Skill_calc/Archaeology/data
# (it is not trainable content); its numbers come from the Centurion remains wiki page
# and its object/item identities from the 950 cache.
rows.append((1, 'Centurion remains', [116393], 8.0, 1.0, 80.0, 40.0, 25,
             soil_id.get('senntisten soil', 49516),
             [(49444, 1000), (49445, 1000)], [(49741, 10)],
             'Archaeology Guild excavation site', ''))

rows.sort(key=lambda r: (r[0], r[1]))
path = os.path.join(wt, 'resources', 'native950', 'archaeology-hotspots-950.tsv')
with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
    f.write(u'# Archaeology excavation hotspots, fourth pass.\n')
    f.write(u'# level/successXp/failXp/artefactXp/uncoverXp/hitpoints/material+artefact weights: RS3 wiki\n')
    f.write(u'#   (Module:Skill_calc/Archaeology/data via reports/archaeology-hotspot-join.tsv).\n')
    f.write(u'# objectIds/soilItemId/material ids/artefact ids: verified 950 cache identities.\n')
    f.write(u'# objectIds\tname\tlevel\tsuccessXp\tfailXp\tartefactXp\tuncoverXp\thitpoints\tsoilItemId\tmaterials\tartefacts\tdigsite\n')
    for level, name, ids, sx, fx, ax, ux, hp, soil, mats, arts, site, exsite in rows:
        f.write(u'%s\t%s\t%d\t%s\t%s\t%s\t%s\t%d\t%d\t%s\t%s\t%s\n' % (
            ','.join(str(i) for i in ids), name, level,
            ('%g' % sx), ('%g' % fx), ('%g' % ax), ('%g' % ux), hp, soil,
            ';'.join('%d:%d' % p for p in mats), ';'.join('%d:%d' % p for p in arts),
            site or exsite or 'Unknown'))
print('hotspots: %d rows -> %s' % (len(rows), path))

# ---- materials -------------------------------------------------------------
SEED = [49444, 49445, 49460, 49514]     # existing saved slots 0..3, never reorder
tools = set()
for line in items['mattocks'][1:]:
    c = line.split('\t')
    if len(c) > 1 and c[1].isdigit():
        tools.add(int(c[1]))
ordered = list(SEED)
for iid in sorted(material_level):
    name, lvl = material_level[iid]
    if iid in tools or 'mattock' in name.lower() or 'pickaxe' in name.lower():
        continue
    if iid not in ordered:
        ordered.append(iid)
path = os.path.join(wt, 'resources', 'native950', 'archaeology-materials-950.tsv')
with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
    f.write(u'# Archaeology materials in saved-slot order. APPEND ONLY - slot 0..3 are the\n')
    f.write(u'# third-pass slots and every existing save depends on them.\n')
    f.write(u'# gathering level is the 950 cache param 771 on the material item.\n')
    f.write(u'# slot\titemId\tname\tlevel\n')
    for slot, iid in enumerate(ordered):
        name, lvl = material_level.get(iid, ('?', 1))
        f.write(u'%d\t%d\t%s\t%d\n' % (slot, iid, name, lvl))
print('materials: %d rows -> %s' % (len(ordered), path))

# ---- restored artefact -> chronote value ----------------------------------
restored_id = {}
for line in items['restored-artefacts'][1:]:
    c = line.split('\t')
    if len(c) < 4 or not c[3].isdigit():
        continue
    restored_id[c[0].strip().lower()] = int(c[3])
chrono, missing_chrono = [], 0
for line in read(os.path.join(wt, 'reports', 'archaeology-wiki-artefacts.tsv'))[1:]:
    c = line.split('\t')
    if len(c) < 4:
        continue
    iid = restored_id.get(c[0].strip().lower())
    value = num(c[3])
    if iid is None or value is None or value <= 0:
        missing_chrono += 1
        continue
    chrono.append((iid, int(value), c[0].strip()))
chrono.sort()
path = os.path.join(wt, 'resources', 'native950', 'archaeology-artefacts-950.tsv')
with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
    f.write(u'# Restored artefact -> base chronote value (RS3 wiki Artefacts table).\n')
    f.write(u'# The museum donation bin pays 40% of this value (wiki Museum donation bin).\n')
    f.write(u'# itemId\tchronotes\tname\n')
    for iid, value, name in chrono:
        f.write(u'%d\t%d\t%s\n' % (iid, value, name))
print('chronotes: %d rows (%d wiki artefacts unmatched) -> %s' % (len(chrono), missing_chrono, path))

path = os.path.join(wt, 'reports', 'archaeology-unresolved.txt')
with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
    f.write(u'# hotspot rows dropped or partially resolved when building the runtime TSV\n')
    for line in unresolved:
        f.write(line + u'\n')
print('unresolved: %d -> %s' % (len(unresolved), path))
