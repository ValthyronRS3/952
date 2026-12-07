"""Read-only oracle for Hero > Achievements availability versus selected-tab highlighting."""
import argparse
import hashlib
import json
import sys
from pathlib import Path

sys.dont_write_bytecode = True
import verify_950_components as c

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / 'Valthyron952/resources/native950/beasts-progress-950.properties'
REPORT = ROOT / 'protocol-analysis/achievement-tabs-950-evidence.json'


def derive():
    mapping = json.loads((ROOT / 'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
    inverse = {int(v['opcode950'], 16): int(k, 16) for k, v in mapping.items()}
    scripts, pins = {}, {}
    for sid in [8949, 13316, 7944]:
        raw = c.archive(12, sid)[0]
        instructions, _ = c.cs.decode(raw, inverse, c.cs.WIDTHS950_CLIENT)
        scripts[str(sid)] = c.cs.lines(instructions)
        pins[f'pin.12/{sid}/0'] = hashlib.sha256(raw).hexdigest()
    # 0222 is BIT_TEST (original WIN64 handler1401fef40 uses BT eax,ecx),
    # so each set bit shows its corresponding padlock. This is not ordinal equality.
    assert scripts['8949'] == [
        '0030 getvarbit    11457024', '035e iload        0', '0222              0',
        '0511 push         (0, 1)', '0647 branch_eq    1', '0713 branch       4',
        '0511 push         (0, 0)', '035e iload        1', '00e4              0',
        '0713 branch       3', '0511 push         (0, 1)', '035e iload        1',
        '00e4              0', '0495 return       0']
    assert c.archive(2, 69)[44754] == bytes.fromhex('0100221802000200')  # varp8728 bits0..2
    tabs = []
    for ordinal, (button, background, lock) in enumerate([(12, 13, 15), (17, 18, 20), (22, 30, 32), (23, 35, 37), (24, 25, 27)]):
        row = c.decode(c.archive(3, 1850)[button])
        assert row['onOp'] == [13316, (1850 << 16) | background]
        assert row['onVarpTransmit'] == [8949, ordinal, (1850 << 16) | lock]
        assert row['varpTransmit'] == [8728]
        tabs.append(dict(ordinal=ordinal, button=button, background=background, lock=lock))
    return pins, dict(availability=dict(varbit=44754, parentVarp=8728, bits=[0, 2], meaning='disabled-tab bitmask; zero enables the browsers'), highlightScript=13316, tabs=tabs, scripts=scripts, pins=pins)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(); parser.add_argument('--write', action='store_true'); args = parser.parse_args()
    pins, report = derive()
    text = MANIFEST.read_text(encoding='latin1')
    if args.write:
        # Preserve all existing earned-progress bindings and hand-audited aliases.
        lines = [line for line in text.splitlines() if line.split('=', 1)[0] not in pins]
        lines += [key + '=' + value for key, value in sorted(pins.items())]
        MANIFEST.write_bytes(('\r\n'.join(lines) + '\r\n').encode('latin1'))
        REPORT.write_text(json.dumps(report, indent=2) + '\n')
    else:
        properties = dict(line.split('=', 1) for line in text.splitlines() if '=' in line and not line.startswith('#'))
        for key, value in pins.items():
            assert properties.get(key) == value, key
        assert json.loads(REPORT.read_text()) == report
    print('PASS achievement-tab mask and all five native highlight/lock bindings')
