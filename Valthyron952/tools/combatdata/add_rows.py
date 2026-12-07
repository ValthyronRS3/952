"""Append/replace combatDefs.json and npcstats.json rows for the combatdata stream, preserving the
files' own line endings and indentation byte for byte outside the touched objects."""
import re, sys

DEFS = sys.argv[1]; STATS = sys.argv[2]

# id: (hitpointsEngine, attackDelay, maxHitLp, style, aggressive)  -- RS3 wiki Infobox Monster (Bucket API, 20 Sep 2026)
defs = {
    67:    (150, 4, 120, 'RANGE', False),   # Gnome#Level 42 (ranged, brown): 1500 lp, speed 4, ranged 120
    68:    (150, 4, 120, 'RANGE', False),   # Gnome#Level 42 (ranged, green)
    479:   (160, 4, 128, 'RANGE', False),   # Gnome troop#Tree Gnome Stronghold: 1600 lp, ranged 128
    480:   (160, 4, 128, 'RANGE', False),
    1263:  (382, 5, 510, 'MAGE', True),     # TokHaar-Mej (The Brink of Extinction): 3825 lp, speed 5, magic 510
    1338:  (275, 4, 220, 'RANGE', True),    # Dagannoth (Lighthouse)#Level 77: 2750 lp, ranged 220
    1339:  (275, 4, 220, 'RANGE', True),
    1340:  (275, 4, 220, 'RANGE', True),
    2456:  (280, 4, 224, 'RANGE', True),    # Dagannoth#Ranged (78): 2800 lp, ranged 224
    3259:  (200, 4, 300, 'RANGE', False),   # Barbarian#Aitan: 2000 lp, ranged 300
    5385:  (285, 4, 228, 'MAGE', True),     # Skeleton (Tarn's Lair)#Level 79: 2850 lp, magic 228
    6773:  (550, 6, 220, 'RANGE', True),    # Scabaras ranger: 5500 lp, speed 6, ranged 220
    6776:  (275, 4, 220, 'RANGE', True),    # Scabaras locust: 2750 lp, ranged 220
    6778:  (275, 6, 220, 'RANGE', True),    # Locust ranger: 2750 lp, speed 6, ranged 220
    15461: (165, 4, 400, 'MAGE', False),    # Young grotworm: 1650 lp, magic 400
    15462: (745, 4, 900, 'MAGE', False),    # Grotworm: 7450 lp, magic 900
    19814: (1000, 6, 1083, 'RANGE', False), # Cadarn ranger: 10000 lp, speed 6, ranged 1083
    19816: (1000, 6, 1083, 'RANGE', False),
    19818: (1000, 6, 1083, 'MAGE', False),  # Cadarn magus: 10000 lp, speed 6, magic 1083
    19820: (1000, 6, 1083, 'MAGE', False),
}
# id: (attack, ranged, magic, defence, weaknessAff, meleeAff, rangedAff, magicAff)  -- same wiki rows
stats = {
    67: (1, 30, 1, 30, 90, 70, 60, 50), 68: (1, 30, 1, 30, 90, 70, 60, 50),
    479: (24, 32, 0, 32, 90, 70, 60, 50), 480: (24, 32, 0, 32, 90, 70, 60, 50),
    1263: (70, 1, 85, 85, 90, 50, 70, 60),
    1338: (41, 55, 0, 55, 90, 70, 60, 50), 1339: (41, 55, 0, 55, 90, 70, 60, 50), 1340: (41, 55, 0, 55, 90, 70, 60, 50),
    2456: (1, 56, 1, 56, 90, 70, 60, 50),
    3259: (1, 15, 1, 15, 90, 70, 60, 50),
    5385: (1, 1, 57, 57, 90, 50, 70, 60),
    6773: (41, 55, 0, 55, 90, 70, 60, 50), 6776: (41, 55, 0, 55, 90, 70, 60, 50), 6778: (41, 55, 0, 55, 90, 70, 60, 50),
    15461: (1, 1, 20, 20, 90, 50, 70, 60), 15462: (45, 1, 45, 45, 90, 50, 70, 60),
    19814: (50, 85, 50, 90, 90, 70, 60, 50), 19816: (50, 85, 50, 90, 90, 70, 60, 50),
    19818: (50, 50, 85, 90, 90, 50, 70, 60), 19820: (50, 50, 85, 90, 90, 50, 70, 60),
}

def eol_of(data):
    return b'\r\n' if data.count(b'\r\n') * 2 > data.count(b'\n') else b'\n'

def append_objects(path, objects, exists):
    data = open(path, 'rb').read()
    nl = eol_of(data)
    end = data.rstrip()
    assert end.endswith(b']'), path
    body = end[:-1].rstrip()
    assert body.endswith(b'}'), path
    added = 0
    for obj in objects:
        idn = int(re.search(rb'"npcId": (\d+)', obj).group(1))
        if exists(data, idn):
            continue
        body += b',' + nl + obj.replace(b'\n', nl)
        added += 1
    data = body + nl + b']' + nl
    open(path, 'wb').write(data)
    return added, nl

def def_object(idn, row):
    hp, delay, mx, style, aggr = row
    return ('  {\n    "npcId": %d,\n    "combatDefinition": {\n      "hitpoints": %d,\n      "attackAnim": -1,\n      "defenceAnim": -1,\n'
            '      "deathAnim": -1,\n      "attackDelay": %d,\n      "deathDelay": 4,\n      "respawnDelay": 50,\n      "maxHit": %d,\n'
            '      "attackStyle": "%s",\n      "attackGfx": -1,\n      "attackProjectile": -1,\n      "aggressivenessType": "%s"\n    }\n  }'
            % (idn, hp, delay, mx, style, 'AGGRESSIVE' if aggr else 'PASSIVE')).encode()

def stat_object(idn, s):
    return ('  {\n    "npcId": %d,\n    "stats": {\n      "attackLevel": %d,\n      "rangeLevel": %d,\n      "magicLevel": %d,\n      "defenceLevel": %d,\n'
            '      "weaknessAffinity": %d,\n      "meleeAffinity": %d,\n      "rangeAffinity": %d,\n      "magicAffinity": %d\n    }\n  }' % ((idn,) + s)).encode()

def has_def(data, idn):
    return re.search(rb'"npcId": %d,\r?\n\s*"combatDefinition"' % idn, data) is not None

def has_stat(data, idn):
    return re.search(rb'"npcId": %d,\r?\n\s*"stats"' % idn, data) is not None

added, nl = append_objects(DEFS, [def_object(i, defs[i]) for i in sorted(defs)], has_def)
print('combatDefs.json: appended', added, 'rows, eol', nl)

# stats: replace existing objects in place, append the rest
data = open(STATS, 'rb').read()
nl = eol_of(data)
replaced = 0
for idn, s in sorted(stats.items()):
    pat = re.compile(rb'("npcId": %d,\r?\n\s*"stats": \{\r?\n)(.*?)(\r?\n\s*\}\r?\n\s*\})' % idn, re.S)
    m = pat.search(data)
    if not m:
        continue
    fields = ['attackLevel', 'rangeLevel', 'magicLevel', 'defenceLevel', 'weaknessAffinity', 'meleeAffinity', 'rangeAffinity', 'magicAffinity']
    inner = m.group(2)
    for name, value in zip(fields, s):
        inner, n = re.subn(rb'"%s": -?\d+' % name.encode(), b'"%s": %d' % (name.encode(), value), inner)
        assert n == 1, (idn, name)
    data = data[:m.start(2)] + inner + data[m.end(2):]
    replaced += 1
open(STATS, 'wb').write(data)
added, nl = append_objects(STATS, [stat_object(i, stats[i]) for i in sorted(stats)], has_stat)
print('npcstats.json: replaced', replaced, 'appended', added, 'eol', nl)
