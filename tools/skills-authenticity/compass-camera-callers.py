from pathlib import Path
import sys, struct
sys.dont_write_bytecode = True
root = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(root / 'tools'))
import verify_950_lodestones as v
import verify_950_ui_scripts as d
for path in (root / 'cache/12').glob('*.dat'):
    sid = int(path.stem)
    try:
        ins, tail = v.script(sid)
    except Exception:
        continue
    hits = [n for n, row in enumerate(ins)
            if (row[2] == 0x0895 and row[3] in (420, 421))
            or (row[2] == 0x0511 and row[3] in ((0, 420), (0, 421)))
            or (row[2] == 0x01c2 and row[3] in (33901312, 33901568))]
    if hits:
        print('SCRIPT', sid, 'HEADER', struct.unpack('>I6H', tail[:16]), 'length', len(ins))
        for n in hits:
            print('HIT', n)
            for line in d.lines(ins[max(0, n-7):min(len(ins), n+10)]):
                print(line)
