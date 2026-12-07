#!/usr/bin/env python3
"""Read-only proof of tab-header swaps, separator insertion, and client position maps."""
import hashlib
import json
import sys
from pathlib import Path

sys.dont_write_bytecode = True
import cache950 as cache
from verify_950_ui_scripts import decode
from verify_950_lodestones import switches

ROOT = Path(__file__).resolve().parents[1]
mapping = json.loads((ROOT / 'protocol-analysis/ui-scripts-950-evidence.json').read_text())
inverse = {int(v['opcode950'], 16): int(k, 16) for k, v in mapping['opcodeMap947to950'].items()}
widths = {int(k, 16): v['width'] for k, v in mapping.get('opcodeWidths950', {}).items()}
programs = {}
tails = {}
for script in (9587, 14376, 6788, 6789, 6790, 14372, 14373, 14375, 3714, 3969):
    raw = cache.archive(12, script)[0]
    decoded, tail = decode(raw, inverse, widths)
    programs[script] = [(op, arg) for _, _, op, arg, _ in decoded]
    tails[script] = tail
    print('script %d SHA-256 %s' % (script, hashlib.sha256(raw).hexdigest()))

def contains(script, sequence):
    p = programs[script]
    assert any(p[i:i + len(sequence)] == sequence for i in range(len(p))), (script, sequence)

# Actual icon drag completion forwards target hash, source child, and target child.
contains(9587, [(0x511, (0, 14376)), (0x511, (0, -2147483642)),
                (0x511, (0, -2147483643)), (0x511, (0, -2147483641)),
                (0x511, (2, 'iii')), (0x41a, 0)])
assert (0x895, 6788) in programs[14376]
assert switches(tails[6788])[0] == {(517 << 16) | 165: 1, (517 << 16) | 171: 5, (517 << 16) | 169: 9}
for script in (3714, 3969):
    targets = switches(tails[script])[0]
    for component in (169, 205, 206):
        assert (517 << 16) | component in targets
    assert (517 << 16) | 170 not in targets, 'Tab icons must not intercept drops intended for the header'
contains(6788, [(0x35e, 1), (0x35e, 2), (0x895, 6790)])
contains(6788, [(0x35e, 1), (0x35e, 2), (0x895, 6789)])
# Header swaps write the two original mapped tab IDs into each other's positions.
contains(6789, [(0x35e, 0), (0x35e, 3), (0x895, 14373),
                (0x35e, 1), (0x35e, 2), (0x895, 14373)])
# Separator insertion decrements a forward destination and rotates positions.
contains(6790, [(0x35e, 1), (0x511, (0, 1)), (0x730, 0), (0x592, 1)])
assert (0x895, 6791) in programs[6790] and (0x895, 14373) in programs[6790]
assert {arg >> 8 for op, arg in programs[14373] if op == 0xa2} == set(range(45161, 45175))
assert {arg >> 8 for op, arg in programs[14372] if op == 0x30} == set(range(45161, 45175))
for k in range(14):
    contains(14375, [(0x30, (45175 + k) << 8), (0xa2, (45161 + k) << 8)])
print('PASS: header swaps, separator/All insertion, and working/saved position-map restoration')
