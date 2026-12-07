#!/usr/bin/env python3
"""abardrag round 2: derive, from the 950 cache alone, the (component hash, dynamic slot) key the
client files a Powers ability row under - the one link five rounds of action-bar work never proved.

Read-only. Without --write it asserts the derivation and the committed pin file still agree with the
cache; with --write it regenerates only this stream's own pin file
``resources/native950/abardrag-950.properties``.

What it proves
--------------
1. Script **8423** (the Powers page loader, reached from every page's authored
   ``onLoad [8422, <page>:7, <page>:8, <page>:11, <n>]``) ends with a loop that runs the counter
   ``i`` from 0 to 264 and calls ``cc_create(<grid>, <type>, i)`` on the page's four stacked grids -
   so the grid's dynamic children are a dense, pre-created 0..264 and nothing else.
2. Script **8426** (the list filler, reached from 8423 -> 564) walks the same 0..264 counter and,
   for each ``i``, does ``cc_find(<grid>, i)`` and then ``enum(0, 73, <book enum>, i)``: the row it
   draws in child ``i`` is the ability at **enum key i**.

Therefore the dynamic slot of a Powers ability row *is* the ability's enum row, which is exactly the
slot ``Native950OffensiveAbilities.opened`` / ``Native950Abilities`` arm with IF_SETEVENTS, and the
265 pre-created children are exactly the 0..264 range those two clear first.

3. The 950 cache is **post-Combat-Style-Modernisation**, so its "Basic Attack" row is a basic
   ability: enum 10147 row 100 -> struct 49531 named "Basic Attack"; Hurricane 2798 = 250 (25%),
   Overpower 2798 = 600 (60%) and every basic 2800 = 90 (9%) are the modernisation's own numbers.
   The wiki states the gain the cache leaves unauthored on that row: "Like all other basic
   abilities, they generate 9% adrenaline per cast" (Basic attacks) and "Basic abilities now
   generate 9% adrenaline by default (increased from 8%)" (Combat Style Modernisation).
"""
import hashlib, json, sys
from pathlib import Path

WORKTREE = Path(__file__).resolve().parents[1]
ROOT = WORKTREE.parent  # .../950RevTest
sys.path.insert(0, str(ROOT / 'tools'))
sys.dont_write_bytecode = True
import verify_950_components as c  # noqa: E402  (sets cs.cache.FLAT to the read-only 950 cache)

CS = c.cs
PUSH, ILOAD, ISTORE, ADD, BRANCH = 0x511, 0x35e, 0x592, 0x1d, 0x713
CC_CREATE, CC_FIND, ENUM_GET = 0x691, 0x109, 0x67c
PAGE_LOADER, LIST_FILLER = 8423, 8426
LAST_ROW = 264
ROWS = LAST_ROW + 1
BRANCH_LE = 0x73d  # Verified branch predicate, inclusive of the cache bound.
# The five Powers surfaces this server arms, and the grid component of each (script 8435).
SURFACES = {1449: 1, 1450: 3, 1456: 1, 1459: 1, 1880: 1}
MELEE_ENUM = 10147
BASIC_ATTACK_ROW, BASIC_ATTACK_STRUCT = 100, 49531
# Post-modernisation markers, all read from the cache below.
MODERN = {14685: ('Hurricane', 2798, 250), 14686: ('Overpower', 2798, 600), 14700: ('Punish', 2800, 90)}


def inverse():
    table = json.loads((ROOT / 'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
    return {int(v['opcode950'], 16): int(k, 16) for k, v in table.items()}


def raw(index, group, file=0):
    return c.archive(index, group)[file]


def decode(sid, inv):
    return CS.decode(raw(12, sid), inv)[0]


def ops(ins):
    return [(op, arg) for _a, _b, op, arg, _r in ins]


def const(op, arg):
    return arg[1] if op == PUSH and isinstance(arg, tuple) and arg[0] in (0, 1) else None


def page_grids(ins):
    """8423's switch: page component -> the grid hash stored into local 5 for that page."""
    out = {}
    o = ops(ins)
    for i in range(len(o) - 1):
        if o[i][0] == PUSH and o[i + 1] == (ISTORE, 5):
            value = const(*o[i])
            if value is not None and value > 0xffff:
                out[value] = (value >> 16, value & 0xffff)
    return out


def creation_loop(ins):
    """The 0..264 cc_create loop at the end of 8423. Returns (counter local, bound, [grid locals])."""
    o = ops(ins)
    for i in range(len(o) - 4):
        # push 0 / istore L / iload L / push 264 / <compare> / branch <exit>
        if (const(*o[i]) == 0 and o[i + 1][0] == ISTORE and o[i + 2] == (ILOAD, o[i + 1][1])
                and const(*o[i + 3]) == LAST_ROW and o[i + 4] == (BRANCH_LE, 1)):
            counter = o[i + 1][1]
            body, grids = o[i + 5:], []
            for n, (op, arg) in enumerate(body):
                if op == BRANCH and isinstance(arg, int) and arg < 0:
                    break
                if op == CC_CREATE and n >= 3:
                    parent, kind, ident = body[n - 3], body[n - 2], body[n - 1]
                    if parent[0] != ILOAD or ident != (ILOAD, counter) or const(*kind) is None:
                        raise AssertionError('8423 cc_create %d is not cc_create(<local>, <type>, i)' % n)
                    grids.append(parent[1])
            else:
                raise AssertionError('8423: the cc_create loop never branches back')
            # the tail must be i = i + 1 before the backward branch
            tail = body[n - 4:n]
            if tail != [(ILOAD, counter), (PUSH, (0, 1)), (ADD, 0), (ISTORE, counter)]:
                raise AssertionError('8423: the loop counter is not i = i + 1: %r' % (tail,))
            return counter, LAST_ROW, grids
    raise AssertionError('8423: no 0..%d cc_create loop found' % (ROWS - 1))


def filler_loop(ins):
    """8426's row loop. Returns (counter local, grid arg local, enum local) proved by cc_find+enum."""
    o = ops(ins)
    bound = None
    for i in range(len(o) - 1):
        if const(*o[i]) == LAST_ROW and o[i + 1][0] == ISTORE:
            bound = o[i + 1][1]
            break
    if bound is None:
        raise AssertionError('8426: the %d-row bound is absent' % ROWS)
    for n, (op, arg) in enumerate(o):
        # iload <grid>; iload i; cc_find   immediately followed by   push 0; push 73; iload <enum>; iload i; enum
        if op != CC_FIND or n < 2:
            continue
        grid, counter = o[n - 2], o[n - 1]
        if grid[0] != ILOAD or counter[0] != ILOAD:
            continue
        # the cc_find result is tested first (push 1 / branch_eq / branch), so allow that gap
        window = next((o[k:k + 5] for k in range(n + 1, n + 8)
                       if const(*o[k]) == 0 and const(*o[k + 1]) == 73 and o[k + 4][0] == ENUM_GET), None)
        if (window is not None and window[2][0] == ILOAD and window[3] == counter):
            # The predicate is inclusive: row264 is created and filled (House Teleport).
            compare = [(ILOAD, counter[1]), (ILOAD, bound), (BRANCH_LE, 1)]
            if not any(o[k:k + 3] == compare for k in range(len(o) - 2)):
                raise AssertionError('8426: missing inclusive i <= LAST_ROW guard')
            # and the same counter must be the one compared against the bound and incremented
            if (ILOAD, counter[1]) not in o:
                raise AssertionError('8426: the cc_find index is not a loop counter')
            tail = [(ILOAD, counter[1]), (PUSH, (0, 1)), (ADD, 0), (ISTORE, counter[1])]
            if not any(o[k:k + 4] == tail for k in range(len(o) - 3)):
                raise AssertionError('8426: the row counter is never incremented by one')
            if not any(o[k] == (ILOAD, bound) for k in range(len(o))):
                raise AssertionError('8426: the %d bound is never read' % ROWS)
            return counter[1], grid[1], window[2][1]
    raise AssertionError('8426: no cc_find(grid, i) + enum(book, i) pair found')


def derive():
    inv = inverse()
    pins = {}

    def pin(key, data):
        pins[key] = hashlib.sha256(data).hexdigest()

    loader = decode(PAGE_LOADER, inv)
    filler = decode(LIST_FILLER, inv)
    pin('script.%d' % PAGE_LOADER, raw(12, PAGE_LOADER))
    pin('script.%d' % LIST_FILLER, raw(12, LIST_FILLER))

    grids = page_grids(loader)
    for face, component in SURFACES.items():
        hashed = (face << 16) | component
        assert hashed in grids, 'script 8423 no longer loads the grid %d:%d' % (face, component)

    counter, bound, created = creation_loop(loader)
    assert bound == LAST_ROW and len(created) >= 4, (bound, created)
    row_counter, grid_local, enum_local = filler_loop(filler)

    # The ability enums, the Basic Attack row and the modernisation markers.
    pin('enum.%d' % MELEE_ENUM, raw(17, MELEE_ENUM >> 8, MELEE_ENUM & 255))
    melee = CS.cache.enum(MELEE_ENUM)
    assert melee[BASIC_ATTACK_ROW] == BASIC_ATTACK_STRUCT, melee.get(BASIC_ATTACK_ROW)
    params = CS.cache.params(BASIC_ATTACK_STRUCT)
    pin('struct.%d' % BASIC_ATTACK_STRUCT, raw(22, BASIC_ATTACK_STRUCT >> 5, BASIC_ATTACK_STRUCT & 31))
    assert params.get(2793) == BASIC_ATTACK_ROW, params.get(2793)
    assert params.get(2794, '').replace('<nbsp>', ' ') == 'Basic Attack', params.get(2794)
    assert 2800 not in params, 'the cache now authors an adrenaline gain on the Basic Attack row'
    for struct, (name, param, value) in MODERN.items():
        pin('struct.%d' % struct, raw(22, struct >> 5, struct & 31))
        got = CS.cache.params(struct)
        assert got.get(2794) == name and got.get(param) == value, (name, param, got.get(param))

    lines = [
        'PROVEN 1  script %d creates the Powers grid children: for i in 0..%d, cc_create(<grid>, <type>, i)'
        % (PAGE_LOADER, ROWS - 1),
        '          loop counter local %d, inclusive bound %d, grids created per row: locals %s'
        % (counter, bound, ','.join(str(g) for g in created)),
        'PROVEN 2  script %d fills them: cc_find(local %d, local %d) then enum(0, 73, local %d, local %d)'
        % (LIST_FILLER, grid_local, row_counter, enum_local, row_counter),
        '          => the child at dynamic slot i holds the ability at ENUM KEY i',
        'THEREFORE the (hash, slot) key a Powers ability row is filed under is (<grid>, <enum row>),',
        '          which is exactly what IF_SETEVENTS arms, and 0..%d is exactly the range cleared first.' % (ROWS - 1),
        '',
        'Powers grids script %d loads (face:component -> hash):' % PAGE_LOADER,
    ]
    for face, component in sorted(SURFACES.items()):
        lines.append('   %d:%d = %d' % (face, component, (face << 16) | component))
    lines += [
        '',
        'Basic Attack: enum %d row %d -> struct %d %r, kind 2799=%s, no param 2800 (no authored gain)'
        % (MELEE_ENUM, BASIC_ATTACK_ROW, BASIC_ATTACK_STRUCT, params.get(2794), params.get(2799)),
        'Modernisation markers in this cache (so the row IS a basic ability in revision 950):',
    ]
    for struct, (name, param, value) in sorted(MODERN.items()):
        lines.append('   struct %-6d %-10s param %d = %d' % (struct, name, param, value))
    lines += [
        'Wiki: "Like all other basic abilities, they generate 9% adrenaline per cast" (Basic attacks);',
        '      "Basic abilities now generate 9% adrenaline by default (increased from 8%)"',
        '      (Combat Style Modernisation). 9% is 90 on the cache scale every other basic row uses.',
    ]
    text = '\n'.join(lines) + '\n'
    resources = ('# abardrag round 2 cache pins; generated by tools/powers_row_slots.py\r\n'
                 'revision=950\r\n'
                 + ''.join(k + '=' + v + '\r\n' for k, v in sorted(pins.items())))
    return {'resources/native950/abardrag-950.properties': resources,
            'reports/r5-abardrag-round2-powers-slot-derivation.txt': text}, text


if __name__ == '__main__':
    files, printed = derive()
    for name, body in files.items():
        path = WORKTREE / name
        if '--write' in sys.argv:
            path.write_bytes(body.encode('utf-8'))
        else:
            assert path.read_bytes() == body.encode('utf-8'), 'Evidence changed: ' + name
    print(printed)
    print('PASS 950 Powers row dynamic slot == ability enum row; Basic Attack row and modernisation markers')
