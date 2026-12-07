#!/usr/bin/env python3
"""Current950 ability book / action bar evidence oracle for the TOP50 abilities stream.

Read-only over the paired 950 cache. --write regenerates only this stream's files:
  resources/native950/ability-book-950.properties   (raw-byte SHA-256 pins, verified at startup)
  reports/top50-abilities-evidence-2026-09-20.json   (derived evidence)
Without --write it asserts that both files still equal the derivation.
"""
import hashlib, json, sys
from pathlib import Path
WORKTREE = Path(__file__).resolve().parents[1]
ROOT = WORKTREE.parents[3]  # .../950RevTest
sys.path.insert(0, str(ROOT/'tools'))
import verify_950_components as c

# Java registry mirror: enum row -> (struct, name, level, cooldown ticks, type, cost, gain, anim enum, target mode 8170 (3 self, 1 single, 4 area), dual, twohand)
MELEE = {
    1: (14678, 'Barge', 65, 34, 1, 0, 90, 10052, 1, 0, 0),
    2: (14679, 'Adaptive Strike', 7, 9, 1, 0, 120, 442, 1, 0, 0),
    3: (14682, 'Backhand', 31, 25, 1, 0, 90, 6692, 1, 0, 0),
    5: (14686, 'Overpower', 15, 50, 4, 600, 0, 6695, 1, 0, 0),
    8: (44244, 'Dismember', 50, 40, 2, 0, 0, 10145, 1, 0, 0),
    9: (14700, 'Punish', 60, 40, 1, 0, 90, 6727, 1, 0, 0),
    10: (14701, 'Fury', 21, 25, 1, 0, 90, 6724, 1, 0, 0),
    12: (14685, 'Hurricane', 37, 34, 2, 250, 0, 10057, 4, 0, 1),
    16: (52781, 'Rend', 18, 17, 1, 0, 90, 9816, 1, 0, 0),
}
DEFENCE = {1: (14710, 'Anticipation', 3, 41, 1, 0, 90, 6698, 3, 0, 0)}
SLOT_COMPONENT_STRIDE = 13
SLOTS = 14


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


def switch_tables(sid, inv):
    ins, tail = c.cs.decode(c.archive(12, sid)[0], inv)
    cursor = 17; switches = []
    for number in range(tail[16]):
        count = int.from_bytes(tail[cursor:cursor+2], 'big'); cursor += 2; table = {}
        for _ in range(count):
            key = int.from_bytes(tail[cursor:cursor+4], 'big', signed=True)
            offset = int.from_bytes(tail[cursor+4:cursor+8], 'big', signed=True); cursor += 8; table[key] = offset
        switches.append(table)
    idx = [i for i, (a, b, op, arg, raw) in enumerate(ins) if op == 0x51a]
    return ins, [{k: idx[n] + 1 + v for k, v in t.items()} for n, t in enumerate(switches)]


def derive():
    m = json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
    inv = {int(v['opcode950'], 16): int(k, 16) for k, v in m.items()}
    pins = {}
    def pin(i, g, f):
        raw = c.archive(i, g)[f]; pins['%d.%d.%d' % (i, g, f)] = hashlib.sha256(raw).hexdigest(); return raw
    # Ability structs and the two book enums this stream registers.
    structs = {}
    for book, rows, enum_id in (('melee', MELEE, 10147), ('defence', DEFENCE, 6736)):
        catalogue = c.cs.cache.enum(enum_id); pin(17, enum_id >> 8, enum_id & 255)
        for row, (struct, name, level, cooldown, kind, cost, gain, anim, targetmode, dual, twohand) in rows.items():
            assert catalogue[row] == struct, (book, row, catalogue.get(row), struct)
            pin(22, struct >> 5, struct & 31); p = c.cs.cache.params(struct)
            expect = {2793: row, 2794: name, 2807: level, 2796: cooldown, 2799: kind, 2915: anim}
            for k, v in expect.items(): assert p.get(k) == v, (name, k, p.get(k), v)
            # Absent 2798/2800 mean zero cost/gain in the client (Overpower has no 2800; Dismember has 2798=0).
            assert p.get(2798, 0) == cost and p.get(2800, 0) == gain, (name, p.get(2798), p.get(2800))
            assert p.get(8170) == targetmode and p.get(2811, 0) == dual and p.get(2812, 0) == twohand, (name, p.get(8170))
            structs[str(struct)] = {str(k): v for k, v in p.items()}
    # Action bar 1430: slot groups at a stride of 13; the Use sprite, its drop container and the redraw host.
    comps = {}
    for f in c.archive(3, 1430): comps[f] = c.decode(pin(3, 1430, f))
    assert comps[0]['onLoad'] == [8109, 1003] and comps[61]['onLoad'] == [6986, 1430]
    assert comps[61]['varpTransmit'] == [10160] and comps[61]['invTransmit'] == [94]
    slots = []
    for k in range(1, SLOTS + 1):
        base = 62 + SLOT_COMPONENT_STRIDE * (k - 1)
        use, drop, host = comps[base + 4], comps[base + 3], comps[base + 8]
        assert use['ops'] == ['Use'] and use['optionMask'] == 0x200002 and use['onDragComplete'][0] == 7001, k
        assert drop['optionMask'] == 0x200000 and host['onVarpTransmit'][:2] == [5899, k], k
        assert host['varpTransmit'] == [4164, 5861], k
        slots.append({'slot': k, 'use': base + 4, 'drop': base + 3, 'host': base + 8, 'root': base})
    # Script 11797 literal table for bar 1, and the varbit definitions it names.
    ins, tail = c.cs.decode(pin(12, 11797, 0), inv)
    ops = [(op, arg) for a, b, op, arg, raw in ins]; rows = []
    for i in range(len(ops) - 3):
        if ops[i][0] == 0x30 and ops[i+1][0] == 0x30 and ops[i+2][0] == 0x1ca and ops[i+3][0] == 0x495:
            rows.append((ops[i][1] >> 8, ops[i+1][1] >> 8, ops[i+2][1] >> 8))
    assert len(rows) >= SLOTS
    varbits = c.archive(2, 69); bar = []
    for k in range(SLOTS):
        t, i, item = rows[k]
        vt, vi = varbit(varbits, t), varbit(varbits, i); pin(2, 69, t); pin(2, 69, i)
        expect_t = 1747 + 2 * k if k < 12 else 22337 + 2 * (k - 12)
        expect_varp = 739 + k if k < 12 else 4415 + (k - 12)
        expect_item = 823 + k if k < 12 else 4429 + (k - 12)
        assert (t, i, item) == (expect_t, expect_t + 1, expect_item), (k, t, i, item)
        assert vt['varp'] == expect_varp and vi['varp'] == expect_varp and vt.get('domain', 0) == 0, (k, vt, vi)
        assert (vt['lsb'], vt['msb'], vi['lsb'], vi['msb']) == (17, 23, 4, 16), (k, vt, vi)
        bar.append({'slot': k + 1, 'typeVarbit': t, 'idVarbit': i, 'itemVarp': item, 'varp': expect_varp,
                    'typeBits': [17, 23], 'idBits': [4, 16]})
    lock, number = varbit(varbits, 1892), varbit(varbits, 1893); pin(2, 69, 1892); pin(2, 69, 1893)
    assert lock['varp'] == 682 and (lock['lsb'], lock['msb']) == (4, 4)
    assert number['varp'] == 10160 and (number['lsb'], number['msb']) == (0, 4)
    # Script 6995 switch 1: slot type code -> ability enum; 5889 agrees.
    ins6995, sw = switch_tables(6995, inv); pin(12, 6995, 0)
    lines = c.cs.lines(ins6995); types = {}
    for code, target in sw[1].items():
        # The enum id is the first constant the case pushes (the magic case first tests a varbit).
        for line in lines[target:target + 4]:
            if line.startswith('0511 push') and '(0, ' in line:
                value = int(line.split('(0, ')[1].rstrip(')'))
                if value in (10147, 6736, 6737, 6738, 6740, 16973): types[code] = value; break
    assert types[1] == 10147 and types[3] == 6736 and types[4] == 6737 and types[5] == 6738 and types[6] == 6740, types
    ins5889, sw5889 = switch_tables(5889, inv); pin(12, 5889, 0); lines5889 = c.cs.lines(ins5889)
    assert lines5889[sw5889[0][1]] == '0511 push         (0, 10147)' and lines5889[sw5889[0][3]] == '0511 push         (0, 6736)'
    for sid in (8109, 8110, 11634, 7001, 7002, 6986, 11810, 5899, 8426, 8423): pin(12, sid, 0)
    # Per-ability animation enums (keyed by the weapon's item param 686, like 6698/6727) and their authored defaults.
    animations = {}
    for rows in (MELEE, DEFENCE):
        for row, spec in rows.items():
            enum_id = spec[7]; raw = pin(17, enum_id >> 8, enum_id & 255); table = c.cs.cache.enum(enum_id)
            default = int.from_bytes(raw[-5:-1], 'big') if raw[-6] == 4 else None
            sequences = sorted(set(v for v in table.values() if isinstance(v, int)) | ({default} if default else set()))
            for seq in sequences: pin(20, seq >> 7, seq & 127)
            animations[str(enum_id)] = {'name': spec[1], 'rows': len(table), 'bronze2h': table.get(14930), 'default': default, 'sequences': sequences}
    pin(17, 7716 >> 8, 7716 & 255)
    assert c.cs.cache.enum(7716)[1003] == 21277 and c.cs.cache.params(21277)[3505] == (1477 << 16) | 70
    report = dict(
        contract='Action bar 1430 slot k=1..14: Use sprite 66+13(k-1) (op1, mask 0x200002, onDragComplete 7001), drop container 65+13(k-1) (mask 0x200000), host 70+13(k-1) redraw 5899(k,1003). Contents: varbit 1747+2(k-1) (varp 739+(k-1) bits 17..23) = book type, varbit 1748+2(k-1) (bits 4..16) = enum row, varp 823+(k-1) = item; slots 13/14 use varps 4415/4416 (varbits 22337..22340) and 4429/4430. Type 1 -> melee enum 10147, 3 -> Defence enum 6736 (script 6995 switch 1; 5889). Bar lock varbit 1892 (varp 682 bit 4), bar number varbit 1893 (varp 10160 bits 0..4). Mount 1003 -> struct 21277 -> 1477:70.',
        limits='Client opcode 12 (DragAction) emission for a Powers 1450:3 -> 1430 drop is inferred from the drop mask/onDragComplete and the 910 engine, not disassembled; keybind presses have no separate packet in the derived table. Slot cooldown shading (9524/7009 varcs) is not derived.',
        sources=['https://runescape.wiki/w/Adrenaline', 'https://runescape.wiki/w/Action_bar', 'https://runescape.wiki/w/Combat_Style_Modernisation', 'https://runescape.wiki/w/Ability_damage', 'https://runescape.wiki/w/Bloodlust'],
        pins=pins, structs=structs, melee=MELEE, defence=DEFENCE, slots=slots, bar=bar, typeCodes=types, animations=animations)
    resources = '# Current950 ability book and action bar assets; generated by tools/verify_950_ability_book.py\r\n' + ''.join(k + '=' + v + '\r\n' for k, v in sorted(pins.items()))
    return {'resources/native950/ability-book-950.properties': resources,
            'reports/top50-abilities-evidence-2026-09-20.json': json.dumps(report, indent=1) + '\n'}


if __name__ == '__main__':
    for name, text in derive().items():
        path = WORKTREE / name
        if '--write' in sys.argv: path.write_bytes(text.encode('utf-8'))
        else: assert path.read_bytes() == text.encode('utf-8'), 'Evidence changed: ' + name
    print('PASS current950 ability book structs, action bar slots, varbits, type codes and mount pins')
