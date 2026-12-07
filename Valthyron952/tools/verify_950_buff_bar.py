#!/usr/bin/env python3
"""Round-3 evidence oracle for the abilities3 stream: the 950 buff bar, channels and self buffs.

Read-only over the paired 950 cache. --write regenerates only this stream's own files:
  resources/native950/buff-bar-950.properties        (raw-byte SHA-256 pins, verified at startup)
  reports/r3-abilities3-evidence-2026-09-21.json     (derived evidence)
Without --write it asserts that both files still equal the derivation.

What it derives and asserts:
  * the two HUD slots: enum 7716 key 1009 "Buff Bar" -> struct 21313 -> 1477:615 / 1477:617 and key
    1038 "Debuff Bar" -> struct 35747 -> 1477:611 / 1477:613, plus each wrapper's own
    `onLoad [8409, <key>]` self-declaration and setting script 6731, which hides exactly those four;
  * the interfaces behind them: script 11428's own "Testing buff bar" / "Testing debuff bar" pair
    names 284:18 and 291:1, and both bars carry 50 slot components in an 11421/11422 linked list;
  * the entry API: 10624 -> 10625 / 15426, and 11095's read of param 8109 to pick the bar;
  * the countdown API: 4252(struct, ticks) = clock() + ticks*30 written into exactly the variable
    11073(struct) reads, and Anticipation's 6570 + 9379 route;
  * the stack API: 11077(52791) reads player varp 12655;
  * the channel contract: melee rows 4 Flurry and 11 Assault carry 2801=1 with 8884 as the tick
    interval and 8885 as the number of hits after the first, and 3740 as the channel duration;
  * Berserk (row 13) as a self row (8170=3) with the 33-tick 3740 duration and no 2915 animation;
  * that Basic Attack (49531 / 52795) is a key of none of 4252, 6570 or 11073 either.
"""
import hashlib, json, sys
from pathlib import Path
WORKTREE = Path(__file__).resolve().parents[1]
ROOT = WORKTREE.parent  # adjacent cache/tools in 950RevTest
sys.path.insert(0, str(ROOT / 'tools'))
import verify_950_components as c

PINS = WORKTREE / 'resources/native950/buff-bar-950.properties'
EVIDENCE = WORKTREE / 'reports/r3-abilities3-evidence-2026-09-21.json'
ROOT_IFACE = 1477
SLOT_ENUM = 7716
SLOTS = {1009: ('Buff Bar', 21313, 615, 617, 284, 18, 69),
         1038: ('Debuff Bar', 35747, 611, 613, 291, 1, 52)}
ENTRIES = 50
SCRIPTS = [10624, 10625, 15426, 11293, 11294, 11095, 4252, 6570, 9379, 11073, 11077,
           2796, 11421, 11422, 11428, 6731, 8409, 10818, 10626, 10884, 10886, 10885, 17676, 11088, 11094, 17460]
# struct -> (bar side 8109, timer route, expected timer variable, stack varp or None)
DRIVEN = {
    52791: ('Bloodlust', 0, 'none', None, 12655),
    52793: ('Berserk', 0, 'duration', 8387, None),
    14710: ('Anticipation', 0, 'start-then-derive', 3736, None),
    14684: ('Flurry', 0, 'ability', 3746, None),
    14704: ('Assault', 0, 'ability', 3746, None),
    48309: ('Blood Siphon', 0, 'ability', 3746, None),
    48333: ('Necrosis', 0, 'none', None, 10986),
    48334: ('Residual Soul', 0, 'duration', 7246, 11035),
    48335: ('Skeleton Warrior', 0, 'duration', 7231, 10997),
    48336: ('Putrid Zombie', 0, 'duration', 7236, None),
    48337: ('Vengeful Ghost', 0, 'duration', 7241, None),
    48339: ('Living Death', 0, 'duration', 7265, None),
    48340: ('Bone Shield', 0, 'none', None, 11065),
    48341: ('Threads of Fate', 0, 'duration', 7274, None),
    48342: ('Death Invocation', 0, 'duration', 7277, None),
    48343: ('Darkness', 0, 'duration', 7280, None),
    48347: ('Split Soul', 0, 'duration', 7283, None),
    49073: ('Lord of Bones invocation', 0, 'duration', 7349, None),
    32349: ('Phantom Guardian', 0, 'duration', 7795, 11823),
    39622: ('Spectral Scythe', 0, 'duration', 7338, None),
}
# melee enum row -> (struct, name, 2801, 8884 interval, 8885 extra hits, 3740 duration, 8170)
CHANNELS = {4: (14684, 'Flurry', 1, 1, 7, 8, 4), 11: (14704, 'Assault', 1, 2, 3, 8, 1)}
BERSERK_ROW = (13, 14707, 'Berserk', 3, 33)
BASIC_ATTACK = {10147: 49531, 6738: 52795}
VARC_DOMAIN = 2
PLAYER_DOMAIN = 0


def packed(value):
    return (value >> 24) & 0xff, (value >> 8) & 0xffff


def switch_tables(ins, tail):
    cursor = 17
    switches = []
    for _ in range(tail[16]):
        count = int.from_bytes(tail[cursor:cursor + 2], 'big'); cursor += 2; table = {}
        for _ in range(count):
            key = int.from_bytes(tail[cursor:cursor + 4], 'big', signed=True)
            offset = int.from_bytes(tail[cursor + 4:cursor + 8], 'big', signed=True)
            cursor += 8; table[key] = offset
        switches.append(table)
    idx = [i for i, (a, b, op, arg, raw) in enumerate(ins) if op == 0x51a]
    return [{k: idx[n] + 1 + v for k, v in t.items()} for n, t in enumerate(switches)]


def derive():
    m = json.loads((ROOT / 'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
    inv = {int(v['opcode950'], 16): int(k, 16) for k, v in m.items()}
    pins = {'revision': '950'}
    scripts = {}

    def pin_iface(face, component):
        raw = c.archive(3, face)[component]
        pins['iface.%d.%d' % (face, component)] = hashlib.sha256(raw).hexdigest()
        return raw

    def pin_struct(struct):
        raw = c.archive(22, struct >> 5)[struct & 31]
        pins['struct.%d' % struct] = hashlib.sha256(raw).hexdigest()
        return raw

    def pin_script(sid):
        raw = c.archive(12, sid)[0]
        pins['script.%d' % sid] = hashlib.sha256(raw).hexdigest()
        if sid not in scripts:
            ins, tail = c.cs.decode(raw, inv)
            scripts[sid] = (ins, c.cs.lines(ins), switch_tables(ins, tail))
        return scripts[sid]

    # ---- 1. The two HUD slots, derived the way every bound slot is --------------------------
    pins['slotenum.%d' % SLOT_ENUM] = hashlib.sha256(c.archive(17, SLOT_ENUM >> 8)[SLOT_ENUM & 255]).hexdigest()
    slot_enum = c.cs.cache.enum(SLOT_ENUM)
    pin_script(8409)
    slots = {}
    for key, (name, struct, wrapper, attach, face, head, components) in SLOTS.items():
        assert slot_enum[key] == struct, (key, slot_enum.get(key), struct)
        pin_struct(struct)
        p = c.cs.cache.params(struct)
        assert p.get(3493) == name, (key, p.get(3493), name)
        assert p.get(3503) == (ROOT_IFACE << 16) | wrapper, (key, p.get(3503))
        assert p.get(3505) == (ROOT_IFACE << 16) | attach, (key, p.get(3505))
        # The wrapper declares this same key itself: onLoad [8409, <key>].
        hook = c.decode(pin_iface(ROOT_IFACE, wrapper)).get('onLoad')
        assert hook == [8409, key], (key, hook)
        pin_iface(ROOT_IFACE, attach)
        slots[str(key)] = {'name': name, 'struct': struct, 'wrapper': '%d:%d' % (ROOT_IFACE, wrapper),
                           'attach': '%d:%d' % (ROOT_IFACE, attach), 'interface': face,
                           'head': head, 'components': components}

    # ---- 2. The interfaces: 11428 names them, 11421/11422 build the list --------------------
    _, lines11428, _ = pin_script(11428)
    text = '\n'.join(lines11428)
    bars = {}
    for key, (name, struct, wrapper, attach, face, head, components) in SLOTS.items():
        bar_hash = (face << 16) | head
        label = 'Testing buff bar' if face == 284 else 'Testing debuff bar'
        assert ('push         (0, %d)' % bar_hash) in text, (face, bar_hash)
        assert ("'%s'" % label) in text, label
        files = c.archive(3, face)
        assert len(files) == components, (face, len(files), components)
        for component in sorted(files):
            pin_iface(face, component)
        assert c.decode(files[head]).get('onLoad')[0] == 11421, (face, head)
        # Every entry slot declares (previous, self, next) through 11422.
        for slot in range(ENTRIES):
            component = head + 1 + slot
            hook = c.decode(files[component]).get('onLoad')
            assert hook is not None and hook[0] == 11422, (face, component, hook)
            assert hook[2] == (face << 16) | component, (face, component, hook)
            assert hook[1] == (face << 16) | (component - 1), (face, component, hook)
        last = c.decode(files[head + ENTRIES]).get('onLoad')
        assert last[3] == -1, (face, last)
        bars[str(face)] = {'head': head, 'entries': ENTRIES, 'components': components}
    pin_script(11421); pin_script(11422); pin_script(2796); pin_script(10818); pin_script(10626)

    # ---- 3. Setting script 6731 hides exactly the two bars ----------------------------------
    _, lines6731, _ = pin_script(6731)
    hidden = sorted({int(l.split('(0, ')[1].rstrip(')')) for l in lines6731
                     if 'push         (0, 967972' in l})
    expected = sorted({(ROOT_IFACE << 16) | n for n in (611, 613, 615, 617)})
    assert hidden == expected, (hidden, expected)
    assert "'Buff timers will no longer be displayed.'" in '\n'.join(lines6731)
    assert "'Buff timers will now be displayed.'" in '\n'.join(lines6731)

    # ---- 4. The entry API -------------------------------------------------------------------
    _, lines10624, _ = pin_script(10624)
    assert 'gosub        15426' in '\n'.join(lines10624), lines10624
    assert 'gosub        10625' in '\n'.join(lines10624), lines10624
    _, lines10625, _ = pin_script(10625)
    assert 'gosub        11293' in '\n'.join(lines10625)
    pin_script(15426); pin_script(11293); pin_script(10884); pin_script(10886)
    _, lines11095, _ = pin_script(11095)
    assert 'push         (0, 8109)' in '\n'.join(lines11095), lines11095
    _, lines11294, _ = pin_script(11294)
    for face in (284, 291):
        assert ('push         (0, %d)' % ((face << 16) | SLOTS[1009 if face == 284 else 1038][5])) in '\n'.join(lines11294)

    # ---- 5. The countdown API: 4252, 6570, 9379 and the variables 11073 reads ---------------
    ins4252, lines4252, sw4252 = pin_script(4252)
    # Prologue: value = clock() + ticks * 30.
    assert lines4252[0].startswith('0389') and lines4252[2].endswith('(0, 30)'), lines4252[:4]
    ins11073, lines11073, sw11073 = pin_script(11073)
    ins6570, lines6570, sw6570 = pin_script(6570)
    ins9379, lines9379, sw9379 = pin_script(9379)
    _, lines11077, sw11077 = pin_script(11077)

    def first_op(ins, start, opcodes, limit=48):
        for j in range(start, min(start + limit, len(ins))):
            op = ins[j][2]
            if op in opcodes:
                return op, ins[j][3]
        return None, None

    timers = {}
    for struct, (name, side, route, variable, stack_varp) in DRIVEN.items():
        pin_struct(struct)
        p = c.cs.cache.params(struct)
        if struct == 48339:
            # Living Death is the dynamic transformation entry: name/description and sprite
            # both resolve the ability struct in player varp11059, not a static2794 param.
            assert p.get(8116) == p.get(8118) == 1
            for script, param in ((11088,2795),(11094,2802)):
                ins, lines, sw = pin_script(script)
                at = sw[0][struct]
                body = ins[at:at+12]
                assert any(op == 0x01ca and packed(arg) == (PLAYER_DOMAIN,11059) for _,_,op,arg,_ in body)
                assert any(op == 0x0511 and arg == (0,param) for _,_,op,arg,_ in body)
            pin_struct(48324)
            assert c.cs.cache.params(48324).get(2794) == name
        else:
            assert p.get(2794) == name, (struct, p.get(2794), name)
        assert p.get(8109, 0) == side, (struct, p.get(8109))
        assert p.get(8114, 0) > 0 and p.get(8115, 0) > 0, (struct, p.get(8114), p.get(8115))
        assert p.get(8112, 0) == (0 if route == 'none' else 1), (struct, route, p.get(8112))
        row = {'name': name, 'side': side, 'route': route, '8114': p.get(8114), '8115': p.get(8115)}
        if stack_varp is not None:
            op, arg = first_op(scripts[11077][0], sw11077[0][struct], {0x01ca, 0x0030})
            assert packed(arg) == (PLAYER_DOMAIN,stack_varp), (struct, packed(arg))
            row['stackVarp'] = stack_varp
        if route == 'none':
            assert struct not in sw11073[0], (struct, 'unexpected bar timer')
            assert p.get(8110, 0) == 1, (struct, 'expected a stack flag')
            op, arg = first_op(scripts[11077][0], sw11077[0][struct], {0x01ca, 0x0030})
            domain, vid = packed(arg)
            assert op == 0x01ca and domain == PLAYER_DOMAIN and vid == stack_varp, (struct, op, domain, vid)
            row['stackVarp'] = vid
        else:
            op, arg = first_op(ins11073, sw11073[0][struct], {0x01ca, 0x0030})
            domain, vid = packed(arg)
            assert op == 0x01ca and domain == VARC_DOMAIN and vid == variable, (struct, domain, vid, variable)
            row['barVariable'] = vid
            written = []
            if route == 'duration':
                op, arg = first_op(ins4252, sw4252[0][struct], {0x0195})
                written.append(packed(arg))
                assert written[0] == (VARC_DOMAIN, variable), (struct, written)
                row['writer'] = '4252'
            elif route == 'ability':
                at = None
                for j in range(sw6570[0][struct], sw6570[0][struct] + 40):
                    if ins6570[j][2] == 0x0195:
                        written.append(packed(ins6570[j][3]))
                        if packed(ins6570[j][3]) == (VARC_DOMAIN, variable):
                            at = j
                    if ins6570[j][2] == 0x0713 and isinstance(ins6570[j][3], int) and ins6570[j][3] > 200:
                        break
                assert (VARC_DOMAIN, variable) in written and at is not None, (struct, written)
                # The channel rows write their bar timer from a LITERAL 8884 x 8885 x 30, which is an
                # independent confirmation of the hit table the registry reads out of the struct.
                literals = [ins6570[j][3][1] for j in range(at - 8, at)
                            if ins6570[j][2] == 0x0511 and ins6570[j][3][0] == 0]
                p6570 = c.cs.cache.params(struct)
                assert literals[-3:] == [p6570.get(8884), p6570.get(8885), 30], (struct, literals, p6570.get(8884), p6570.get(8885))
                row['writer'] = '6570'
                row['writes'] = ['%d' % v for d, v in written]
                row['literalChannelTicks'] = p6570.get(8884) * p6570.get(8885)
            else:
                op, arg = first_op(ins9379, sw9379[0][struct], {0x0195})
                assert packed(arg) == (VARC_DOMAIN, variable), (struct, packed(arg))
                start_op, start_arg = first_op(ins9379, sw9379[0][struct], {0x01ca})
                op, arg = first_op(ins6570, sw6570[0][struct], {0x0195})
                assert packed(arg) == packed(start_arg), (struct, packed(arg), packed(start_arg))
                row['writer'] = '6570+9379'
                row['startVariable'] = packed(start_arg)[1]
        timers[str(struct)] = row

    # ---- 6. The channel rows and Berserk ----------------------------------------------------
    melee = c.cs.cache.enum(10147)
    channels = {}
    for row, (struct, name, channelled, interval, extra, duration, mode) in CHANNELS.items():
        assert melee[row] == struct, (row, melee.get(row), struct)
        pin_struct(struct)
        p = c.cs.cache.params(struct)
        assert p.get(2794) == name and p.get(2801, 0) == channelled, (name, p.get(2801))
        assert p.get(8884, 0) == interval and p.get(8885, 0) == extra, (name, p.get(8884), p.get(8885))
        assert p.get(3740, 0) == duration, (name, p.get(3740))
        assert p.get(8170, 0) == mode, (name, p.get(8170))
        channels[str(row)] = {'struct': struct, 'name': name, 'interval': interval,
                              'hits': extra + 1, 'duration': duration, '8170': mode,
                              'cooldown': p.get(2796), 'cost': p.get(2798), 'level': p.get(2807),
                              'kind': p.get(2799), 'dualWield': p.get(2811, 0), 'pvpScale': p.get(9090, 0)}
    row, struct, name, mode, duration = BERSERK_ROW
    assert melee[row] == struct, (row, melee.get(row), struct)
    pin_struct(struct)
    p = c.cs.cache.params(struct)
    assert p.get(2794) == name and p.get(8170, 0) == mode and p.get(3740, 0) == duration, p
    assert 2915 not in p, (name, 'unexpectedly carries an animation enum')
    berserk = {'row': row, 'struct': struct, 'status': 52793, 'duration': duration,
               'cooldown': p.get(2796), 'cost': p.get(2798), 'level': p.get(2807), 'kind': p.get(2799)}

    # ---- 7. Basic Attack is a key of none of the three timer switches -----------------------
    basic = {}
    for enum_id, struct in BASIC_ATTACK.items():
        assert c.cs.cache.enum(enum_id)[100] == struct, (enum_id, struct)
        pin_struct(struct)
        p = c.cs.cache.params(struct)
        for key in (2796, 2798, 2800, 2807, 2915):
            assert key not in p, (struct, 'Basic Attack unexpectedly carries param %d' % key)
        for sid, table in ((4252, sw4252), (6570, sw6570), (11073, sw11073)):
            assert struct not in table[0], (struct, sid)
        basic[str(enum_id)] = {'struct': struct, 'params': {str(k): v for k, v in p.items()},
                               'absentFrom': [4252, 6570, 11073]}

    evidence = {
        '_note': 'Derived read-only from the paired 950 cache by tools/verify_950_buff_bar.py.',
        'revision': 950,
        'slots': slots,
        'bars': bars,
        'settingScript': {'id': 6731, 'hides': ['%d:%d' % (ROOT_IFACE, n) for n in (611, 613, 615, 617)]},
        'entryApi': {'toggle': 10624, 'add': 10625, 'remove': 15426, 'sideParam': 8109},
        'timerApi': {'duration': 4252, 'abilityStart': 6570, 'derive': 9379, 'read': 11073,
                     'stacks': 11077, 'cyclesPerTick': 30},
        'driven': timers,
        'channels': channels,
        'berserk': berserk,
        'basicAttack': basic,
    }
    return pins, evidence


def main():
    write = '--write' in sys.argv
    pins, evidence = derive()
    body = ('# Current950 buff bar, channelled abilities and self-buff assets;\n'
            '# generated by tools/verify_950_buff_bar.py\n'
            + ''.join('%s=%s\n' % (k, pins[k]) for k in sorted(pins)))
    text = json.dumps(evidence, indent=2, sort_keys=True) + '\n'
    if write:
        PINS.write_text(body)
        EVIDENCE.write_text(text)
        print('wrote %s (%d pins) and %s' % (PINS.name, len(pins) - 1, EVIDENCE.name))
        return 0
    ok = True
    if not PINS.exists() or PINS.read_text() != body:
        print('MISMATCH %s' % PINS); ok = False
    if not EVIDENCE.exists() or EVIDENCE.read_text() != text:
        print('MISMATCH %s' % EVIDENCE); ok = False
    print('%s current950 buff bar: slots, interfaces, entry/timer/stack APIs, channels, Berserk, Basic Attack'
          % ('PASS' if ok else 'FAIL'))
    return 0 if ok else 1


if __name__ == '__main__':
    raise SystemExit(main())
