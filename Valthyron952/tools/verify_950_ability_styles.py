#!/usr/bin/env python3
"""Round-2 evidence oracle for the abilities2 stream: the style dimension of the ability contract.

Read-only over the paired 950 cache. --write regenerates only this stream's own files:
  resources/native950/ability-book-styles-950.properties   (raw-byte SHA-256 pins, verified at startup)
  reports/r2-abilities2-evidence-2026-09-21.json            (derived evidence)
Without --write it asserts that both files still equal the derivation.

What it derives and asserts:
  * the Ranged (6738) and Magic (6740) ability rows this stream registers, field for field;
  * that `Basic Attack` (row 100 of 10147 and 6738) carries no cooldown, level, adrenaline gain or
    animation enum, which is why it is not routed;
  * the Powers page grid components from script 8423 (Melee 1450:3, Ranged 1456:1, Magic 1459:1,
    Defensive 1880:1) - the two already-routed pages validate the derivation;
  * the combat-mode menu on 1430:256 (ops, option mask, no onOp hook);
  * the Classic combat-mode varbit 27168 and the Classic interface-mode varbit 27169 (varp 3680
    bits 20 and 21) and the two client strings in script 9953 that name them;
  * the cooldown overlay contract: 1430 component 71+13(k-1) runs 9524(<self>, 2, -1) onLoad, and
    9525 treats the third argument as the 0..100 progress target it hands to 9526 through varc 3996.
"""
import hashlib, json, sys
from pathlib import Path
WORKTREE = Path(__file__).resolve().parents[1]
ROOT = WORKTREE.parents[3]  # .../950RevTest
sys.path.insert(0, str(ROOT/'tools'))
import verify_950_components as c

SLOTS = 14
SLOT_STRIDE = 13
# Java registry mirror: row -> (struct, name, level, cooldown ticks, kind, cost, gain, anim enum, 8170)
RANGED = {
    1: (14663, 'Piercing Shot', 13, 5, 1, 0, 90, 10112, 1),
    2: (14664, 'Binding Shot', 31, 25, 1, 0, 90, 6714, 1),
    5: (14668, 'Ricochet', 67, 17, 1, 0, 90, 10113, 2),
}
MAGIC = {
    3: (14727, 'Impact', 31, 25, 1, 0, 90, 10089, 1),
    5: (14729, 'Combust', 38, 30, 1, 0, 90, 10085, 1),
    6: (14730, 'Dragon Breath', 19, 12, 1, 0, 90, 6735, 4),
}
SETTINGS_OPS = ['Action Bar Settings', 'Auto-setup Action Bar', 'Clear Action Bar', 'Share Action Bar',
                '---', 'Combat Settings', 'Combat Mode: Full manual', 'Combat Mode: Revolution',
                'Combat Mode: Classic']
# Powers menu 2 page -> (first component of the page root's 8422 call, expected grid component)
POWERS_PAGES = {1: (1450, 0, 3), 2: (1456, 7, 1), 3: (1459, 7, 1), 5: (1880, 7, 1)}


def varbit(files, vid):
    r = c.cs.cache.Reader(files[vid]); out = {'id': vid}
    while True:
        op = r.integer(1)
        if op == 0: break
        if op == 1:
            out['domain'] = r.integer(1)
            out['varp'] = (r.integer(4) & 0x7fffffff) if (r.data[r.pos] & 128) else r.integer(2)
        elif op == 2:
            out['lsb'] = r.integer(1); out['msb'] = r.integer(1)
        elif op == 16:
            out['flag16'] = True
        else:
            raise ValueError('varbit %d unknown opcode %d' % (vid, op))
    return out


def switch_tables(ins, tail):
    cursor = 17; switches = []
    for _ in range(tail[16]):
        count = int.from_bytes(tail[cursor:cursor+2], 'big'); cursor += 2; table = {}
        for _ in range(count):
            key = int.from_bytes(tail[cursor:cursor+4], 'big', signed=True)
            offset = int.from_bytes(tail[cursor+4:cursor+8], 'big', signed=True); cursor += 8; table[key] = offset
        switches.append(table)
    idx = [i for i, (a, b, op, arg, raw) in enumerate(ins) if op == 0x51a]
    return [{k: idx[n] + 1 + v for k, v in t.items()} for n, t in enumerate(switches)]


def derive():
    m = json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
    inv = {int(v['opcode950'], 16): int(k, 16) for k, v in m.items()}
    pins = {}

    def pin(i, g, f):
        raw = c.archive(i, g)[f]; pins['%d.%d.%d' % (i, g, f)] = hashlib.sha256(raw).hexdigest(); return raw

    # ---- 1. The ranged and magic rows, field for field --------------------------------------
    rows = {}
    animations = {}
    for book, table, enum_id in (('ranged', RANGED, 6738), ('magic', MAGIC, 6740)):
        catalogue = c.cs.cache.enum(enum_id); pin(17, enum_id >> 8, enum_id & 255)
        for row, (struct, name, level, cooldown, kind, cost, gain, anim, mode) in table.items():
            assert catalogue[row] == struct, (book, row, catalogue.get(row), struct)
            pin(22, struct >> 5, struct & 31); p = c.cs.cache.params(struct)
            for key, value in ((2793, row), (2794, name), (2807, level), (2796, cooldown),
                               (2799, kind), (2915, anim), (8170, mode)):
                assert p.get(key) == value, (name, key, p.get(key), value)
            assert p.get(2798, 0) == cost and p.get(2800, 0) == gain, (name, p.get(2798), p.get(2800))
            # Never register a channelled row: 2801 marks the channel, 8884/8885 its hit counts.
            assert p.get(2801, 0) == 0, (name, 'channelled')
            assert p.get(2811, 0) == 0 and p.get(2812, 0) == 0, (name, 'hand requirement')
            # Combust is the cache's own damage-over-time row (5335), the other five are not.
            assert p.get(5335, 0) == (1 if name == 'Combust' else 0), (name, p.get(5335))
            rows.setdefault(book, {})[str(row)] = {str(k): v for k, v in p.items()}
            raw = pin(17, anim >> 8, anim & 255); enum_rows = c.cs.cache.enum(anim)
            default = int.from_bytes(raw[-5:-1], 'big') if raw[-6] == 4 else None
            sequences = sorted(set(v for v in enum_rows.values() if isinstance(v, int)) | ({default} if default else set()))
            for seq in sequences:
                pin(20, seq >> 7, seq & 127)
            animations[str(anim)] = {'name': name, 'rows': len(enum_rows), 'default': default, 'sequences': sequences}

    # ---- 2. Named abilities that are NOT rows of this cache ---------------------------------
    ranged_names = {v: k for k, v in c.cs.cache.enum(6738).items()}
    magic_names = {v: k for k, v in c.cs.cache.enum(6740).items()}
    absent = {}
    for name, enum_id in (('Fragmentation Shot', 6738), ('Wrack', 6740)):
        table = c.cs.cache.enum(enum_id)
        found = [row for row, struct in table.items() if c.cs.cache.params(struct).get(2794) == name]
        assert not found, (name, found)
        absent[name] = enum_id

    # ---- 2b. The families this stream refuses, with the flag each refusal actually rests on ---
    # The refusals in reports/r2-abilities2-2026-09-21.md section 5 cite cache flags; assert the
    # flags themselves so a report that generalises them (they do NOT share one 8170 mode) fails
    # here instead of being believed. enum -> {row: (name, param, expected value)}.
    REFUSED = {
        # Channelled: struct 2801 marks the channel the one-request-per-swing loop cannot hold.
        10147: {4: ('Flurry', 2801, 1), 11: ('Assault', 2801, 1),
                # Self buffs and charge-ups: three different targeting modes, one shared reason.
                13: ('Berserk', 8170, 3), 6: ('Meteor Strike', 8170, 4), 14: ('Pulverise', 8170, 1),
                # Pulverise is the charge-up flag, not a self row.
                29: ('Bladed Dive', 8170, 4), 7: ('Dive', 8170, 3),
                # Dismember's recasts do not exist; Dismember carries 8366 instead.
                8: ('Dismember', 8366, 1)},
        6738: {4: ('Snipe', 2801, 1), 7: ('Rapid Fire', 2801, 1),
               10: ("Death's Swiftness", 8170, 3), 19: ('Imbue: Shadows', 8170, 3),
               3: ('Escape', 8170, 3), 11: ('Galeshot', 8170, 1)},
        6740: {7: ('Asphyxiate', 2801, 1), 166: ('Concentrated Blast', 2801, 1),
               169: ('Smoke Tendrils', 2801, 1),
               1: ('Runic Charge', 8170, 3), 164: ('Sunshine', 8170, 4),
               2: ('Surge', 8170, 3), 4: ('Chain', 8170, 2), 165: ('Sonic Wave', 8170, 1)},
    }
    refused = {}
    for enum_id, table in REFUSED.items():
        catalogue = c.cs.cache.enum(enum_id)
        for row, (name, param, value) in table.items():
            p = c.cs.cache.params(catalogue[row])
            assert p.get(2794) == name, (enum_id, row, p.get(2794), name)
            assert p.get(param, 0) == value, (name, param, p.get(param), value)
            refused['%d.%d' % (enum_id, row)] = {'name': name, 'param': param, 'value': value,
                                                 '8170': p.get(8170, 0), '2801': p.get(2801, 0),
                                                 '8116': p.get(8116, 0)}
    assert refused['10147.14']['8116'] == 1, refused['10147.14']   # Pulverise is a charge-up
    # Neither recast of Dismember is a row of the melee enum at all.
    melee_names = {c.cs.cache.params(s).get(2794) for s in c.cs.cache.enum(10147).values()}
    assert 'Slaughter' not in melee_names and 'Massacre' not in melee_names, melee_names

    # ---- 3. Basic Attack (row 100) carries no ability fields --------------------------------
    basic_attack = {}
    for enum_id in (10147, 6738):
        struct = c.cs.cache.enum(enum_id)[100]
        pin(22, struct >> 5, struct & 31); p = c.cs.cache.params(struct)
        assert p.get(2793) == 100 and p.get(2799) == 0, (enum_id, p.get(2793), p.get(2799))
        for key in (2796, 2800, 2807, 2915, 2798):
            assert key not in p, (enum_id, 'Basic Attack unexpectedly carries param %d' % key)
        basic_attack[str(enum_id)] = {'struct': struct, 'params': {str(k): v for k, v in p.items()}}

    # ---- 4. Powers page grids from script 8423 ---------------------------------------------
    ins, tail = c.cs.decode(pin(12, 8423, 0), inv)
    lines = c.cs.lines(ins); switches = switch_tables(ins, tail)
    pin(12, 8422, 0)
    grids = {}
    for page, (face, first, grid) in POWERS_PAGES.items():
        target = switches[0][(face << 16) | first]
        # The case stores the grid component into local 5 with the first push it makes.
        pushed = int(lines[target].split('(0, ')[1].rstrip(')'))
        assert lines[target + 1].strip().endswith('istore       5'), (face, lines[target + 1])
        assert pushed == (face << 16) | grid, (face, pushed, (face << 16) | grid)
        grids[str(page)] = {'face': face, 'root': first, 'grid': grid}
        # Each page root component runs 8422 with the same triple the switch keys on.
        comps = c.archive(3, face)
        root = [f for f in comps if c.decode(comps[f]).get('onLoad', [None])[0] == 8422]
        assert len(root) == 1, (face, root)
        onload = c.decode(pin(3, face, root[0]))['onLoad']
        assert onload[1] == (face << 16) | first and onload[4] == page, (face, onload)
        pin(3, face, grid)

    # ---- 5. The combat-mode menu on 1430:256 -----------------------------------------------
    settings = c.decode(pin(3, 1430, 256))
    assert settings['ops'] == SETTINGS_OPS, settings['ops']
    assert settings['optionMask'] == 0x2003FE, hex(settings['optionMask'])
    assert not settings.get('onOp'), settings.get('onOp')

    # ---- 6. Classic combat mode / interface mode varbits ------------------------------------
    varbits = c.archive(2, 69)
    classic_combat = varbit(varbits, 27168); pin(2, 69, 27168)
    classic_interface = varbit(varbits, 27169); pin(2, 69, 27169)
    assert classic_combat['varp'] == 3680 and (classic_combat['lsb'], classic_combat['msb']) == (20, 20), classic_combat
    assert classic_interface['varp'] == 3680 and (classic_interface['lsb'], classic_interface['msb']) == (21, 21), classic_interface
    ins9953, _ = c.cs.decode(pin(12, 9953, 0), inv)
    text9953 = c.cs.lines(ins9953)
    assert text9953[0] == '0030 getvarbit    %d' % (27168 << 8), text9953[0]
    assert "'Action unavailable in Classic Combat Mode.'" in text9953[8], text9953[8]
    assert text9953[14] == '0030 getvarbit    %d' % (27169 << 8), text9953[14]
    assert "'Action unavailable in Classic Interface Mode.'" in text9953[29], text9953[29]
    # Script 8111 hides the bar root, the bar group and the HUD host while Classic combat mode is on.
    ins8111, _ = c.cs.decode(pin(12, 8111, 0), inv)
    text8111 = c.cs.lines(ins8111)
    hidden = [int(text8111[i].split('(0, ')[1].rstrip(')')) for i in (0, 2, 4)]
    assert hidden == [(1430 << 16) | 254, (1430 << 16) | 61, (1430 << 16) | 268], hidden
    assert text8111[9] == '0030 getvarbit    %d' % (27168 << 8), text8111[9]

    # ---- 7. The cooldown overlay contract ---------------------------------------------------
    comps1430 = c.archive(3, 1430)
    overlays = []
    for k in range(SLOTS):
        component = 71 + SLOT_STRIDE * k
        hook = c.decode(pin(3, 1430, component))['onLoad']
        assert hook == [9524, -2147483645, 2, -1], (k, hook)
        overlays.append(component)
    pin(12, 9524, 0)
    ins9525, _ = c.cs.decode(pin(12, 9525, 0), inv)
    t9525 = c.cs.lines(ins9525)
    # 9525 aborts below/at zero, skips the arc above 100 and stores the value in varc 3996.
    assert t9525[105] == '035e iload        2' and t9525[106] == '0511 push         (0, 0)', t9525[105:107]
    assert t9525[109] == '035e iload        2' and t9525[110] == '0511 push         (0, 100)', t9525[109:111]
    assert t9525[116] == '0511 push         (0, 3996)' and t9525[117] == '035e iload        2', t9525[116:118]
    assert t9525[94] == '0511 push         (0, 9526)', t9525[94]
    ins9526, _ = c.cs.decode(pin(12, 9526, 0), inv)
    t9526 = c.cs.lines(ins9526)
    # 9526 walks varc 3995 up to varc 3996 and goes fully transparent (varc 3994 = 255) at 100.
    assert t9526[37] == '0511 push         (0, 3996)', t9526[37]
    assert t9526[50] == '035e iload        3' and t9526[51] == '0511 push         (0, 100)', t9526[50:52]
    assert t9526[54] == '0511 push         (0, 3994)' and t9526[55] == '0511 push         (0, 255)', t9526[54:56]

    report = dict(
        contract=('Style dimension: book type code 1 melee / 5 ranged (enum 6738) / 6 magic (enum 6740) selects the '
                  'requirement skill, the loadout, the Ability-damage form (Strength / Ranged+ammunition tier / '
                  'Magic+spell tier) and the animation enum key (item param 686). Powers pages: Melee 1450:3, '
                  'Ranged 1456:1, Magic 1459:1, Defensive 1880:1 (script 8423 switch on the page root 8422 call). '
                  'Combat mode: 1430:256 ops 7/8/9 with no onOp hook, so each arrives as IF_BUTTON; Classic is '
                  'varbit 27168 (varp 3680 bit 20), named by script 9953 and acted on by 8111. Cooldown overlay: '
                  'run 9524(1430:71+13(k-1), 2, progress) where progress is -1 for none and 1..100 while '
                  'recharging; 9525 stores it in varc 3996 and 9526 walks varc 3995 up to it, going fully '
                  'transparent at 100.'),
        limits=('Revolution has no client-side state at all, so nothing verifies the server\'s Full-manual vs '
                'Revolution choice on the wire; only Classic does. The Combat Settings sub-interface (op 6 of '
                '1430:256) that chooses Revolution\'s slot count and ability kinds is unbound, so those two '
                'numbers are server defaults. The cooldown overlay was verified on the wire and from the client '
                'scripts, never visually. Whether the sweep fills or empties is fixed by 9526 going transparent '
                'at 100; the floor of 1 while recharging is a display-only bound because 9525 draws nothing at 0.'),
        sources=['https://runescape.wiki/w/Ability_damage', 'https://runescape.wiki/w/Revolution',
                 'https://runescape.wiki/w/Piercing_Shot', 'https://runescape.wiki/w/Binding_Shot',
                 'https://runescape.wiki/w/Ricochet', 'https://runescape.wiki/w/Impact',
                 'https://runescape.wiki/w/Combust', 'https://runescape.wiki/w/Dragon_Breath',
                 'https://runescape.wiki/w/Combat_Style_Modernisation'],
        ranged=RANGED, magic=MAGIC, rows=rows, animations=animations, absent=absent,
        basicAttack=basic_attack, powers=grids, settingsOps=SETTINGS_OPS,
        classicCombatVarbit=classic_combat, classicInterfaceVarbit=classic_interface,
        overlayComponents=overlays, pins=pins)
    resources = ('# Current950 ability style (ranged/magic rows, powers grids, combat mode, cooldown overlay) assets;\r\n'
                 '# generated by tools/verify_950_ability_styles.py\r\n'
                 + ''.join(k + '=' + v + '\r\n' for k, v in sorted(pins.items())))
    return {'resources/native950/ability-book-styles-950.properties': resources,
            'reports/r2-abilities2-evidence-2026-09-21.json': json.dumps(report, indent=1) + '\n'}


if __name__ == '__main__':
    for name, text in derive().items():
        path = WORKTREE / name
        if '--write' in sys.argv:
            path.write_bytes(text.encode('utf-8'))
        else:
            assert path.read_bytes() == text.encode('utf-8'), 'Evidence changed: ' + name
    print('PASS current950 ability styles: ranged/magic rows, Powers grids, combat-mode varbits, cooldown overlay contract')
