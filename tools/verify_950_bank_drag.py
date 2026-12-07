#!/usr/bin/env python3
"""Read-only bank drag audit against the current 950 cache, independent of root-interface layout.

Run with the project's Python runtime. --json prints the evidence, including focused decoded
instructions. CACHE950_PATH can select another flat cache; changed script pins fail explicitly.
No cache, game source, player state, or report files are written.
"""
import argparse
import hashlib
import json
import sys
from pathlib import Path

sys.dont_write_bytecode = True
import cache950 as cache
from verify_950_ui_scripts import decode, lines
from verify_950_lodestones import switches

ROOT = Path(__file__).resolve().parents[1]
PUSH, LOAD, STORE, CALL, FIND = 0x511, 0x35E, 0x592, 0x895, 0x109
BANK = (517 << 16) | 201
GAPS = (517 << 16) | 217
PINS = {
    13353: 'ad51756bcf922d9d5024b5d3017be8415e00e9707d3b93e696a0afa70951182e',
    8917: 'de80e18a056cfe7fbf91b7c2ea93506697008be48437fee8792feb58da8c3cec',
    3714: '8a48eb78eb222b9eed6e7f0e6bdd4974d5a9be13e4d061b441d9be7db8861cca',
    14366: 'e83eed7e3adf94d0af4e641cda12661f61720e54990aeb0f4e11cfca74a66a3b',
    13796: '668fa3ad8504f85a6102d020f12598fc094e2e462c6f8dbc7eceec6f7d37cf5d',
    13798: '6c82ce1618e069e0e2a5e3946e867b7fee8f454119badcd275abed001aae60ed',
    5780: 'a3567e194240805ef9d4b15f341c97be054bc407873f93bad94c7021c605bfa4',
    14364: 'b6b6fd8d1108c5562723a8f9f89dd9af1b39a1d4874e63ecaec807ef7b6b58b2',
    5781: 'c4c104b56727604e9a228dc770bf3d5a4b3cf3308c42d134b30f8576dc6bf96f',
    5785: '04d7e953ae0c8ea695e1e8a7feddac487e2b2da898393170b2ed9eae812b7275',
    5787: 'f5f986f0f825ef1970124233d206d6ebecea97b4e52a443902e6cac5d8531c24',
    5792: '914ed45547cd1f105d7839335deab7ebeb88ce8c6dc7ce3e9fd4884b630f702d',
    3968: 'd74fa898ab28fa68c7be3b275c401002ec7ec6ebcde4bf876a6c2e07cce8a810',
    14362: '696a77a7fe316cd65f6b32a43c5a83461852c6306a967f1abb240681be76668e',
    14365: 'e5e967deff573c98083ad0dd8d3c3be8a2f00cb5930e2d008987cf5c78ea9fe0',
    6794: 'f940a8d5dd744eadbb6e5e1fc4fe710c38a6e8d9eb08d0f460fa23fe4af2cc17',
    5786: '0bc7a9d63f25e28dbb55394098a12e6a098685d7d28f3f2fb9222c697f70fc1c',
    6796: '3ae0e04c98b4253be91956c8627b2a94d81302aacfcf83c70405570511b871f3',
    14367: '81d03c038b588510b52469a691047bb2647bc6a76169a24e6301a5e8f4aae80e',
}
EDGES = {
    8917: [3714], 3714: [14366, 5780, 5785], 14366: [13796],
    13796: [13798], 5780: [14366, 14364, 5781], 5785: [5792, 5787, 5780],
    3968: [6794, 5786], 6794: [14362, 6796], 6796: [5786],
    5786: [14365, 14362], 14365: [13796, 14367], 14362: [13796, 14367],
}


def require(condition, message):
    if not condition:
        raise AssertionError(message)


def subsequence(program, expected, label):
    for at in range(len(program) - len(expected) + 1):
        if program[at:at + len(expected)] == expected:
            return at
    raise AssertionError(label + ': decoded instruction sequence changed')


def collect():
    mapping = json.loads((ROOT / 'protocol-analysis/ui-scripts-950-evidence.json').read_text())
    inverse = {int(v['opcode950'], 16): int(k, 16) for k, v in mapping['opcodeMap947to950'].items()}
    widths = {int(k, 16): v['width'] for k, v in mapping.get('opcodeWidths950', {}).items()}
    scripts, programs, tables = {}, {}, {}
    for sid, expected in PINS.items():
        raw = cache.archive(12, sid)[0]
        digest = hashlib.sha256(raw).hexdigest()
        require(digest == expected, 'Script %d changed: expected %s, actual %s' % (sid, expected, digest))
        decoded, tail = decode(raw, inverse, widths)
        programs[sid] = [(op, arg) for _, _, op, arg, _ in decoded]
        tables[sid] = switches(tail)
        scripts[str(sid)] = {
            'sha256': digest,
            'calls': sorted({arg for _, _, op, arg, _ in decoded if op == CALL}),
            'instructions': ['%d %s' % (i, line) for i, line in enumerate(lines(decoded))],
        }
    for caller, callees in EDGES.items():
        for callee in callees:
            require(callee in scripts[str(caller)]['calls'], '%d no longer calls %d' % (caller, callee))

    # Dynamic 517:201 children receive onDragComplete 8917(source slot, target hash, target slot).
    hook_at = subsequence(programs[13353], [
        (PUSH, (0, 8917)), (PUSH, (0, -2147483643)), (PUSH, (0, -2147483642)),
        (PUSH, (0, -2147483641)), (PUSH, (2, 'iii')), (0x41A, 0),
    ], 'Bank-item drag-complete hook')
    require(tables[3714][0][BANK] == 1, 'Item-on-item branch changed')
    require(tables[3714][0][GAPS] == 7, 'Gap insertion branch changed')
    require(tables[3714][0][(517 << 16) | 165] == 26, 'All-tab branch changed')
    require(tables[3714][0][(517 << 16) | 169] == 30, 'Custom-tab branch changed')
    require(tables[3714][0][(517 << 16) | 15] == 12, 'Backpack drop branch changed')
    require(tables[3714][0][(517 << 16) | 35] == 19, 'Familiar drop branch changed')
    require(tables[3714][0][(517 << 16) | 28] == 48, 'Worn grid drop branch changed')
    require(tables[3714][0][(517 << 16) | 60] == 48, 'Worn panel drop branch changed')

    # Swap captures source actor, writes target's object/count into source, then source into target.
    capture_at = subsequence(programs[14366], [
        (0x36F, 0), (STORE, 2), (0x53D, 0), (STORE, 3),
    ], 'Swap captures original source actor')
    overwrite_at = subsequence(programs[14366], [
        (0x36F, 1), (0x53D, 1), (CALL, 13796),
    ], 'Swap writes target into source actor')
    restore_at = subsequence(programs[14366], [
        (LOAD, 2), (LOAD, 3), (CALL, 13796),
    ], 'Swap writes captured source into target actor')

    # Insert chooses direction, and decrements a forward destination before rotating actors.
    direction_at = subsequence(programs[14364], [
        (PUSH, (0, -1)), (STORE, 2), (LOAD, 1), (PUSH, (0, 1)), (0x730, 0), (STORE, 1),
    ], 'Forward insertion adjusts destination and direction')
    tab_end_at = subsequence(programs[5787], [
        (LOAD, 1), (LOAD, 1), (LOAD, 0), (CALL, 5799), (0x1D, 0),
    ], 'Custom-tab end is its start plus its size')
    tab_insert_at = subsequence(programs[5785], [
        (LOAD, 0), (LOAD, 1), (LOAD, 3), (CALL, 5780),
    ], 'Tab drop inserts at computed end')
    partial_source_at = subsequence(programs[14362], [
        (LOAD, 2), (LOAD, 1), (LOAD, 3), (0x730, 0), (CALL, 13796),
    ], 'Partial withdrawal keeps bank source ID and subtracts moved quantity')
    exhausted_source_at = subsequence(programs[14362], [
        (PUSH, (0, -1)), (PUSH, (0, 0)), (CALL, 13796),
    ], 'Exhausted withdrawal clears bank actor through 13796/13798')
    exchange_source_at = subsequence(programs[14365], [
        (LOAD, 8), (LOAD, 9), (CALL, 13796),
    ], 'Full cross-container exchange replaces the bank actor with the deposited item')

    examples = [
        {'action': 'Swap slot 0 onto slot 2', 'before': ['A', 'B', 'C'], 'after': ['C', 'B', 'A'],
         'wireSourceItem': 'C', 'wireTargetItem': 'A', 'chain': [8917, 3714, 14366, 13796, 13798]},
        {'action': 'Insert slot 2 before gap 0', 'before': ['A', 'B', 'C'], 'after': ['C', 'A', 'B'],
         'wireSourceItem': 'B', 'wireTargetItem': -1, 'chain': [8917, 3714, 5780, 14364]},
        {'action': 'Insert slot 0 before gap 3', 'before': ['A', 'B', 'C'], 'after': ['B', 'C', 'A'],
         'wireSourceItem': 'B', 'wireTargetItem': -1, 'chain': [8917, 3714, 5780, 14364]},
        {'action': 'Move A from tab 1 [A,B] onto tab 2 [C,D]',
         'before': ['A', 'B', 'C', 'D', 'E (main)'], 'after': ['B', 'C', 'D', 'A', 'E (main)'],
         'wireSourceItem': 'B', 'chain': [8917, 3714, 5785, 5780, 14364]},
        {'action': 'Withdraw one unstackable A from a bank count of 3 into empty backpack slot 5',
         'before': {'bank': 'A x3', 'backpack5': None}, 'after': {'bank': 'A x2', 'backpack5': 'A x1'},
         'wireSourceItem': 'A', 'wireTargetItem': 'A', 'chain': [8917, 3714, 3968, 6794, 14362]},
        {'action': 'Withdraw the last A into an empty backpack slot, placeholders off',
         'before': {'bank': 'A x1', 'backpack5': None}, 'after': {'bankActor': 48447, 'backpack5': 'A x1'},
         'wireSourceItem': 48447, 'wireTargetItem': 'A', 'chain': [8917, 3714, 3968, 6794, 14362, 13796, 13798]},
        {'action': 'Exchange bank A x1 with backpack B x1, no existing B bank row',
         'before': {'bank': 'A x1', 'backpack5': 'B x1'}, 'after': {'bank': 'B x1', 'backpack5': 'A x1'},
         'wireSourceItem': 'B (unnoted)', 'wireTargetItem': 'A (noted if enabled)',
         'chain': [8917, 3714, 3968, 5786, 14365]},
    ]
    return {
        'revision': 950, 'cache': str(cache.CACHE), 'verifiedScripts': len(scripts),
        'method': 'Fresh cache archive decode, exact SHA-256 pins, call edges, switch cases, instruction subsequences.',
        'scope': 'Bank script behavior; native sender timing is corroborated by the existing native drag audit and encrypted-input acceptances. Examples are derived actor transformations, not a running UI capture.',
        'anchors': {'13353DragHook': hook_at, '14366Capture': capture_at, '14366OverwriteSource': overwrite_at,
                    '14366WriteTarget': restore_at, '14364ForwardDirection': direction_at,
                    '5787TabEnd': tab_end_at, '5785InsertAtTabEnd': tab_insert_at,
                    '14362PartialSource': partial_source_at, '14362ExhaustedSource': exhausted_source_at,
                    '14365ExchangeSource': exchange_source_at},
        'examples': examples, 'scripts': scripts,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--json', action='store_true', help='Print complete read-only evidence JSON')
    args = parser.parse_args()
    report = collect()
    if args.json:
        print(json.dumps(report, indent=2))
        return
    print('PASS: %d bank drag scripts; exact hooks, branches, actor mutation and tab-end insertion verified' % report['verifiedScripts'])
    for sid, row in report['scripts'].items():
        print('script %s SHA-256 %s' % (sid, row['sha256']))
    for example in report['examples']:
        print('%s: %s -> %s; native source actor=%s' % (
            example['action'], example['before'], example['after'], example['wireSourceItem']))


if __name__ == '__main__':
    main()
