"""Read the paired cache's achievement definitions without modifying the cache."""
import collections
import json
import sys
from pathlib import Path

sys.dont_write_bytecode = True
from cache950 import archive

ROOT = Path(__file__).resolve().parents[1]


class Reader:
    def __init__(self, data):
        self.data, self.pos = data, 0

    def n(self, size=1):
        if self.pos + size > len(self.data):
            raise ValueError('truncated')
        value = int.from_bytes(self.data[self.pos:self.pos + size], 'big')
        self.pos += size
        return value

    def smart(self):
        return self.n(2) - 32768 if self.data[self.pos] >= 128 else self.n()

    def bigsmart(self):
        return self.n(4) & 0x7fffffff if self.data[self.pos] >= 128 else self.n(2)

    def string(self):
        end = self.data.index(0, self.pos)
        value = self.data[self.pos:end].decode('cp1252')
        self.pos = end + 1
        return value

    def versioned_string(self):
        assert self.n() == 0
        return self.string()


def decode(data, ident):
    r, row = Reader(data), {'id': ident}
    while True:
        offset, op = r.pos, r.n()
        if op == 0:
            assert r.pos == len(data), (ident, r.pos, len(data))
            return row
        if op == 1:
            row['name'] = r.versioned_string()
        elif op == 4:
            row['sprite'] = r.bigsmart()
        elif op in (3, 6, 16, 26):
            row[{3: 'category', 6: 'order', 16: 'subcategory', 26: 'group'}[op]] = r.n(2)
        elif op == 5:
            row[str(op)] = r.n()
        elif op in (17, 19, 27):
            row[str(op)] = True
        elif op in (18, 29, 31, 37, 38):
            row[str(op)] = r.n()
        elif op == 32:
            row[str(op)] = r.n(3)
        elif op in (28, 30):
            row[str(op)] = [(r.smart() if op == 30 else r.n()) for _ in range(r.n())]
        elif op in (11, 15, 20, 21):
            row[str(op)] = [r.n(3) for _ in range(r.smart())]
        elif op in (8, 12):
            row[str(op)] = [dict(mode=r.n(), target=r.n(), text=r.versioned_string(),
                                 ids=[r.n(2) for __ in range(r.smart())]) for _ in range(r.smart())]
        elif op in (9, 10, 13, 14, 33, 35):
            row[str(op)] = [dict(mode=r.n(), target=r.bigsmart(), text=r.versioned_string(),
                                 ids=[r.n(3 if op in (33, 35) else 2) for __ in range(r.smart())])
                           for _ in range(r.smart())]
        elif op in (23, 25, 34, 36):
            row[str(op)] = [dict(mode=r.n(), id=r.n(3 if op in (34, 36) else 2),
                                 width=r.n(), text=r.versioned_string(), bit=r.n()) for _ in range(r.smart())]
        elif op == 2:
            row['descriptions'] = [(r.n(), r.versioned_string()) for _ in range(r.n())]
        elif op == 7:
            row['reward'] = r.versioned_string()
        else:
            row['unknown'] = {'opcode': op, 'offset': offset, 'tail': data[offset:].hex()}
            return row


def main():
    rows = [decode(data, int(path.stem) * 128 + file)
            for path in sorted((ROOT / 'cache/57').glob('*.dat'), key=lambda p: int(p.stem))
            for file, data in sorted(archive(57, int(path.stem)).items())]
    out = ROOT / 'protocol-analysis/achievements-950'
    out.mkdir(exist_ok=True)
    (out / 'catalogue.json').write_text(json.dumps(rows, indent=2) + '\n', encoding='utf8')
    counts = collections.Counter(row['unknown']['opcode'] for row in rows if 'unknown' in row)
    print('Definitions:', len(rows), 'Decoded:', len(rows) - sum(counts.values()), 'Unknown:', counts)
    for op in counts:
        examples = [row for row in rows if row.get('unknown', {}).get('opcode') == op][:3]
        for row in examples:
            print(row['id'], row.get('name'), row['unknown'])


if __name__ == '__main__':
    main()
