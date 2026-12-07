"""Farming wiki pass 2026-09-26: additive data edits in the worktree (run once from temp/farming)."""
import json, re

WT = 'wt/farming/resources/native950/'
b = json.load(open('data/seedbucket.json'))['bucket']
names = {}
for line in open('../../dumps/items.txt', encoding='utf-8'):
    p = line.rstrip('\n').split('\t')
    if len(p) > 1 and p[0].isdigit() and 'noted' not in line:
        names.setdefault(p[1].lower(), int(p[0]))
POT = {'universal': 44022, 'woody': 44023, 'fruity': 44024, 'bushy': 44025, 'leafy': 44026, 'sundry': 44027}
bucket_by_id = {}
for r in b:
    sid = names.get(r['seed'].lower())
    if sid:
        bucket_by_id[sid] = r


def potion(sid):
    r = bucket_by_id.get(sid) or {}
    m = re.search(r'\((\w+)\)', r.get('applicable_growth_potion') or '')
    return POT[m.group(1)] if m else 0


# Infobox Seed potXP = 1.2 for these tree seeds (Acorn ... Calquat tree seed pages, fetched 26 Sep 2026);
# the 120 fruit trees publish 1.
POT12 = {5312, 5313, 5314, 5315, 5316, 5283, 5284, 5285, 5286, 5287, 5288, 5289, 5290, 5317, 31437}


def rw(path):
    raw = open(WT + path, 'rb').read()
    return raw, ('\r\n' if b'\r\n' in raw else '\n')


# ---- crops ----
raw, nl = rw('farming-crops-950.tsv')
lines = raw.decode('utf-8').split(nl)
if lines[-1] == '':
    lines.pop()
assert lines[0].startswith('# seed') and 'growthPotion' not in lines[0]
out = [lines[0] + '\tgrowthPotion\tpotXp']
for l in lines[1:]:
    c = l.split('\t')
    sid = int(c[0])
    while len(c) < 23:
        c.append('-')
    c += [str(potion(sid)), '1.2' if sid in POT12 else '1']
    out.append('\t'.join(c))
NEW = [
    # seed type level produce plantXp harvestXp growMin seeds growth cycles cycleMin checkXp low high maxPicks
    # yieldPerPick regrow sapling seedling watered pay
    [48763, 10, 95, 48771, 400, 259.4, 560, 1, '78-84', 7, 80, 5888.7, 0, 0, 3, 1, 20, 0, 0, 0, '3138:8'],
    [48764, 10, 116, 48773, 920, 2719.6, 560, 1, '102-108', 7, 80, 19401.1, 0, 0, 3, 1, 20, 0, 0, 0, '48588:3'],
    [48718, 5, 99, 48578, 450, 385.1, 400, 1, '64-68', 5, 80, 3957.4, 0, 0, 4, 1, 80, 0, 0, 0, '1977:6'],
    [48716, 5, 105, 48580, 447.8, 540, 400, 1, '86-90', 5, 80, 4774, 0, 0, 4, 1, 80, 0, 0, 0, '48578:3'],
    [48717, 5, 111, 48582, 720, 601.4, 400, 1, '75-79', 5, 80, 7049.7, 0, 0, 4, 1, 80, 0, 0, 0, '48584:4'],
    [48769, 4, 101, 48584, 470, 1048.8, 800, 1, '4-7,70', 5, 160, 22046.3, 0, 0, 3, 2, 40, 48709, 48697, 48703, '43983:6'],
    [48767, 4, 107, 48588, 590, 1339.8, 800, 1, '194-198', 5, 160, 28157.9, 0, 0, 3, 2, 40, 48705, 48693, 48699, '48711:11'],
    [48768, 4, 113, 48586, 810, 1795, 800, 1, '126-129,134', 5, 160, 35057.9, 0, 0, 3, 2, 40, 48707, 48695, 48701, '48771:9'],
    # special patches
    [5317, 12, 83, 0, 199.5, 0, 3840, 1, '8-19', 12, 320, 19301.8, 0, 0, 0, 1, 0, 5375, 5363, 5369, '4012:5+4014:1+9082:1'],
    [31437, 13, 90, 0, 311.4, 0, 3840, 1, '8-19', 12, 320, 23162.1, 0, 0, 0, 1, 0, 32294, 32290, 32292, '21622:25'],
    [48770, 14, 119, 48775, 1000, 0, 2560, 1, '1-4', 4, 640, 60000, 0, 0, 3, 1, 0, 0, 0, 0, '-'],
    [32264, 15, 94, 32270, 50000, 2000, 0, 1, '1', 0, 5, 0, 0, 0, 1, 1, 1440, 0, 0, 0, '-'],
    [12148, 16, 42, 12134, 41, 46, 5, 1, '4', 1, 5, 0, 0, 0, 1, 1, 0, 0, 0, 0, '-'],
    [19922, 17, 54, 19962, 52, 255, 20, 1, '4-7', 4, 5, 0, 0, 0, 1, 1, 0, 0, 0, 0, '-'],
    [19927, 17, 54, 19963, 52, 255, 20, 1, '9-12', 4, 5, 0, 0, 0, 1, 1, 0, 0, 0, 0, '-'],
    [19932, 17, 54, 19964, 52, 255, 20, 1, '14-17', 4, 5, 0, 0, 0, 1, 1, 0, 0, 0, 0, '-'],
    [19897, 18, 58, 19984, 87, 87, 80, 1, '4-7', 4, 20, 0, 52, 80, 0, 1, 0, 0, 0, 0, '19964:3'],
    [19907, 18, 65, 19985, 110, 125, 80, 1, '11-14', 4, 20, 0, 58, 80, 0, 1, 0, 0, 0, 0, '19962:4'],
    [19902, 18, 70, 19986, 135, 152, 80, 1, '18-21', 4, 20, 0, 56, 80, 0, 1, 0, 0, 0, 0, '19963:3'],
    [19912, 18, 76, 19987, 140.5, 160, 80, 1, '25-28', 4, 20, 0, 59, 80, 0, 1, 0, 0, 0, 0, '19969:5'],
    [19917, 18, 80, 19988, 170, 190, 80, 1, '47-50', 4, 20, 0, 62, 80, 0, 1, 0, 0, 0, 0, '19970:5'],
    [19937, 19, 61, 19969, 12, 31.5, 120, 1, '4-9', 6, 20, 236.3, 0, 0, 4, 1, 5, 0, 0, 0, '19962:3'],
    [19942, 19, 77, 19970, 30, 52.5, 120, 1, '15-20', 6, 20, 375, 0, 0, 4, 1, 5, 0, 0, 0, '19969:3'],
]


def fmt(v):
    return ('%g' % v) if isinstance(v, float) else str(v)


have = {int(l.split('\t')[0]) for l in lines[1:]}
for r in NEW:
    assert r[0] not in have, r[0]
    out.append('\t'.join(fmt(v) for v in r) + '\t-\t-\t' + str(potion(r[0])) + '\t' + ('1.2' if r[0] in POT12 else '1'))
open(WT + 'farming-crops-950.tsv', 'wb').write((nl.join(out) + nl).encode('utf-8'))

# ---- stages ----
raw, nl = rw('farming-stages-950.tsv')
text = raw.decode('utf-8')
STAGES = """48763	78-84	-1	-	89-94	95-100	101	-1	85
48764	102-108	-1	-	113-118	119-124	125	-1	109
48718	64-68	-1	-	124-127	192-195	248	-1	98
48716	86-90	-1	-	188-191	230-233	246	-1	175
48717	75-79	-1	-	140-143	226-229	247	-1	111
48769	4-7,70	-1	-	66-69	235-238	247	71	62
48767	194-198	-1	-	231-234	243-246	249	199	227
48768	126-129,134	-1	-	190-193	239-242	248	135	130
5317	8-19	20	-	21-31	32-43	44	-1	-1
31437	8-19	20	-	21-31	32-43	44	45	-1
48770	1-4	5	-	-	-	-1	-1	-1
32264	1	-1	-	-	-	-1	-1	1
12148	4	5	-	-	-	-1	-1	-1
19922	4-7	8	19-22	31-33	40-43	-1	-1	-1
19927	9-12	13	23-26	34-36	44-47	-1	-1	-1
19932	14-17	18	27-30	37-39	48-51	-1	-1	-1
19897	4-7	8	-	32-34	44-46	-1	-1	-1
19907	11-14	15	-	35-37	44-46	-1	-1	-1
19902	18-21	22	-	38-40	44-46	-1	-1	-1
19912	25-28	29	-	41-43	44-46	-1	-1	-1
19917	47-50	51	-	54-56	44-46	-1	-1	-1
19937	4-9	-1	-	26-31	38-43	50	-1	10
19942	15-20	-1	-	32-37	44-49	51	-1	21
5318@66572	6,5,5,5	7	-	-	-	-1	-1	-1"""
if not text.endswith(nl):
    text += nl
text += nl.join(STAGES.split('\n')) + nl
open(WT + 'farming-stages-950.tsv', 'wb').write(text.encode('utf-8'))

# ---- patches ----
raw, nl = rw('farming-patches-950.tsv')
text = raw.decode('utf-8')
PATCHES = [(8338, 12), (8382, 12), (8383, 12), (114572, 12), (93367, 13), (114528, 14), (92722, 15),
           (66572, 0, '5318'), (37988, 3, '5100'), (18816, 6), (23760, 16), (56685, 17), (56682, 18), (56683, 18), (56562, 19)]
rows = ['%d\t%d\t-%s' % (p[0], p[1], ('\t' + p[2]) if len(p) > 2 else '') for p in PATCHES]
if not text.endswith(nl):
    text += nl
text = text.replace('# objectId\tfamilyType\tneighbourFlowerPatch', '# objectId\tfamilyType\tneighbourFlowerPatch\t[onlySeeds]')
text += nl.join(rows) + nl
open(WT + 'farming-patches-950.tsv', 'wb').write(text.encode('utf-8'))

# ---- pins ----
existing = set()
for f in ('farming-fourthpass-950.properties', 'farming-construction-assets-950.properties'):
    for l in open(WT + f, encoding='utf-8'):
        if '=' in l and not l.startswith('#'):
            existing.add(l.split('=')[0].strip())
new = [l.split('\t', 1)[1].strip() for l in open('out/pingen.txt') if l.startswith('PIN\t')]
new = [l for l in new if l.split('=')[0] not in existing and not l.endswith('=-')]
raw, nl = rw('farming-fourthpass-950.properties')
text = raw.decode('utf-8')
if not text.endswith(nl):
    text += nl
text += '# Farming wiki pass 2026-09-26: 120-level crops, special patches (spirit, elder, money, crystal, evil turnip,' + nl
text += '# Taverley potato, Wilderness flower, Trollheim herb, Herblore Habitat vines), boosts and growth items.' + nl
text += nl.join(new) + nl
open(WT + 'farming-fourthpass-950.properties', 'wb').write(text.encode('utf-8'))
print('pins added', len(new))
