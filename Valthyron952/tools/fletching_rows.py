#!/usr/bin/env python
# Generates resources/native950/fletching-recipes-950.tsv from the audit's cache dump
# (reports/fletching-audit/cache-records-main.txt, produced by reports/fletching-audit/FletchingProbe.java).
# Every display id below is a real 950 production record with param 2640 == 19 (Fletching).
# Ticks come from the RuneScape Wiki `ticks` field per family (audit section 7.2); the cache
# stores no timing. Animations reuse the sequences the 910 Fletchables enum already used.
import io, os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'reports', 'fletching-audit', 'cache-records-main.txt')
OUT = os.path.join(ROOT, 'resources', 'native950', 'fletching-recipes-950.tsv')

# Records the fourth pass adds on top of the 108 already-covered ("HAVE") records.
ADD = [
    2861, 2864, 2865, 2866,                                  # Big Chompy Bird Hunting ogre chain
    4160, 13280,                                             # broad ammunition (Slayer unlock)
    4773, 4778, 4783, 4788, 4793, 4798, 4803,                # brutal arrows (Zogre Flesh Eaters)
    4825, 4827,                                              # ogre composite bow
    9418,                                                    # mithril grapple (unf)
    9446,                                                    # teak stock
    10158, 10159,                                            # kebbit bolts
    21353, 21364, 21365,                                     # sagaie shafts / sagaie / bolas
    24122, 24116,                                            # bakriminel shafts and bolts
    25480,                                                   # pearl bolt tips from oyster pearls
    25881, 25883, 25885, 25887, 25889, 25891, 25894,         # off-hand crossbows
    25919, 25921, 25923, 25925, 25927, 25929, 25932,         # two-handed crossbows
    25909, 25910, 25911, 25913, 25914, 25915, 25916,         # off-hand darts
    28465, 31868,                                            # ascension / ascendri bolts
    29617,                                                   # dark arrows
    37744, 37775,                                            # bundle of bamboo / tortle trap
    41575,                                                   # stalker arrows
    41634, 41639, 41644, 41649, 41654, 41659, 41664,
    41669, 41674, 41679, 41684,                              # gem bakriminel bolts
    44365, 44366,                                            # blurite 2h / off-hand (Knight's Sword)
    47470,                                                   # eldritch crossbow
    47549, 47554,                                            # elder shafts / elder headless shafts
    47944,                                                   # wooden spear
    52289, 52299,                                            # splintering / deathspore arrows
    53033, 53038, 53043, 53055, 53060, 53065,                # dinarrows and the anima arrows
    54895, 54897, 54899, 54901, 54903, 54905, 54907,
    54909, 54911, 54913, 58253,                              # wood boxes
    58036, 58041, 58046, 58055, 58064, 58090, 58092,
    58099, 58101, 58106, 58494, 58505, 58516,                # eternal magic / primal band
    63269, 63274, 63279, 63284,                              # orikalkum..elder rune arrows
    63289, 63294, 63299, 63304,                              # orikalkum..elder rune bolts
    63309, 63311, 63313, 63315,                              # orikalkum..elder crossbows
    63317, 63319, 63321, 63323, 63325,                       # 2h crossbows
    63327, 63329, 63331, 63333, 63335, 63337, 63339,         # acadia/eternal bows, off-hand crossbows
    63369, 63371, 63373, 63375, 63377, 63379,                # stocks and unstrung crossbows
    63401, 63403, 63405,                                     # acadia / eternal magic unstrung bows
]

BOLT_TIPS = {45, 46, 9187, 9188, 9189, 9190, 9191, 9192, 9193, 9194, 31867, 25480}
WOOD_BOXES = {54895, 54897, 54899, 54901, 54903, 54905, 54907, 54909, 54911, 54913, 58253}
ANIMA_ARROWS = {53043, 53055, 53060, 53065}
SLOW_HAND = {21353, 21365, 37744, 37775}
# Knife carving sequences already pinned for each wood by the 910 Fletchables enum.
KNIFE_ANIM = {1511: 24938, 1521: 24940, 1519: 24943, 6333: 24940, 1517: 24943, 40285: 24943,
              6332: 24940, 1515: 24943, 1513: 24939, 29556: 24938, 58250: 24939,
              2862: 24938, 47942: 24938, 24121: 24938}
STRING_ANIM = {50: 24945, 54: 24946, 60: 24947, 64: 24948, 63405: 24948, 68: 24949, 72: 24950,
               29736: 24951, 58099: 24951, 4825: 24945,
               48: 24952, 56: 24953, 58: 24954, 62: 24955, 63401: 24955, 66: 24956, 70: 24957,
               29734: 24958, 63403: 24958}
CROSSBOW_ANIM = {9454: 6671, 9456: 6672, 9457: 6673, 9459: 6674, 9461: 6675, 9463: 6676,
                 9465: 6677, 25478: 6677, 63373: 6677, 63375: 6677, 63377: 6677, 63379: 6677,
                 58092: 6677, 35701: 6677}
# The wiki lists a chisel for kebbit bolts; the 950 record stores no tool.
EXTRA_TOOLS = {10158: [1755], 10159: [1755]}
# Ogre arrow shaft is 2 ticks despite the knife; bakriminel bolt shafts are 3 without one.
TICK_OVERRIDES = {2864: 2, 24122: 3}
# Record 25480 is a display-only proxy: same name as item 46 but value 1, no GE category and no
# inventory option, and it carries no param 2989. The real reward is 24x Pearl bolt tips (46).
OUTPUT_OVERRIDES = {25480: 46}


def parse(line):
    f = line.rstrip('\n').split('\t')
    rec = {'have': f[0] == 'HAVE', 'id': int(f[1]), 'name': f[2]}
    rec['out'] = int(re.match(r'->(\d+) ', f[3]).group(1))
    rec['outName'] = f[3].split(' ', 1)[1]
    rec['level'] = int(f[4].split('=')[1])
    rec['qty'] = int(f[5].split('=')[1])
    rec['xp'] = f[6].split('=')[1]
    rec['gate'] = f[8].split('=', 1)[1]
    rec['in'] = [(int(a), int(b)) for b, a in re.findall(r"(\d+)x(\d+)'", f[9])]
    rec['structs'] = [int(s) for s in re.findall(r'struct(\d+)', f[10])]
    rec['tools'] = [int(t) for t in re.findall(r"(\d+)'", f[11])]
    return rec


def ticks(r):
    # Wiki `ticks` fields that the family rules below would get wrong.
    if r['id'] in TICK_OVERRIDES:
        return TICK_OVERRIDES[r['id']]
    if r['id'] in BOLT_TIPS:
        return 4
    if r['id'] == 2861:
        return 2
    if r['id'] in (10158, 10159):
        return 3
    if r['id'] in WOOD_BOXES or r['id'] == 47944:
        return 4
    if r['id'] in ANIMA_ARROWS:
        return 7
    if r['id'] == 21364:
        return 1
    if r['id'] in SLOW_HAND:
        return 3
    if 946 in r['tools']:
        return 3
    lowered = r['outName'].lower()
    if 14981 in r['structs'] and ('bolt' in lowered or 'dart' in lowered):
        return 1
    return 2


def animation(r):
    if 1755 in r['tools'] or r['id'] in EXTRA_TOOLS:
        return 886
    inputs = [i for i, _ in r['in']]
    if 946 in r['tools']:
        for i in inputs:
            if i in KNIFE_ANIM:
                return KNIFE_ANIM[i]
        return 24938
    if 9438 in inputs:
        for i in inputs:
            if i in CROSSBOW_ANIM:
                return CROSSBOW_ANIM[i]
        return 6677
    if 43672 in r['structs']:
        for i in inputs:
            if i in STRING_ANIM:
                return STRING_ANIM[i]
        return 24945
    if 'crossbow (unstrung)' in r['outName'].lower():
        return -1
    if r['id'] in (47470, 21365, 47944):
        return -1
    return 19516


def main():
    rows = {}
    with io.open(SRC, encoding='utf-8') as fh:
        for line in fh:
            if not line.strip():
                continue
            r = parse(line)
            rows[r['id']] = r
    wanted = [r for r in rows.values() if r['have']] + [rows[i] for i in ADD]
    seen = set()
    ordered = []
    for r in sorted(wanted, key=lambda r: r['id']):
        if r['id'] in seen:
            continue
        seen.add(r['id'])
        ordered.append(r)
    missing = [i for i in ADD if i not in rows]
    if missing:
        sys.exit('Unknown records: %s' % missing)
    out = [
        '# Fletching production rows for the 950 cache (fourth pass).',
        '# display\tticks\tanimation\tgate\textra_tools\toutput\tnote',
        '# display     : item id of the 950 production record (param 2640 == 19).',
        '# ticks       : wiki ticks per batch; the engine delay is ticks-1.',
        '# animation   : sequence id, -1 for none.',
        '# gate        : "-" or the record\'s own param 2641/2646 pair, which the reader re-checks.',
        '# extra_tools : tools the wiki requires that the record does not store.',
        '# output      : "-" for the record own reward, or the real item a display-only proxy makes.',
        'version\t1',
    ]
    for r in ordered:
        tools = EXTRA_TOOLS.get(r['id'])
        out.append('%d\t%d\t%d\t%s\t%s\t%s\t%s' % (
            r['id'], ticks(r), animation(r), r['gate'] if r['gate'] else '-',
            ','.join(str(t) for t in tools) if tools else '-',
            OUTPUT_OVERRIDES.get(r['id'], '-'),
            r['outName'] + (' x%d' % r['qty'] if r['qty'] > 1 else '')))
    with io.open(OUT, 'w', encoding='utf-8', newline='\n') as fh:
        fh.write(u'\n'.join(out) + u'\n')
    print('%d rows -> %s' % (len(ordered), OUT))


if __name__ == '__main__':
    main()
