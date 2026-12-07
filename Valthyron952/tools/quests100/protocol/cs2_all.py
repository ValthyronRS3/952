"""Read-only: decode every 950 client script once (index 12) and pickle it for searching.

Uses the complete round-3 decoder (Valthyron952/tools/death2/cs2_decode_950.py). Instructions are
(start, end, opcode947-or-NATIVE950|op950, arg). Usage:
  python cs2_all.py build <pickle>
  python cs2_all.py refs <pickle> <int> [<int> ...]     scripts pushing any of these ints
  python cs2_all.py show <script> [...]
"""
import pickle, sys
sys.dont_write_bytecode = True
sys.path.insert(0, r"C:\Users\developer\Desktop\950RevTest\Valthyron952\tools\death2")
import cs2_decode_950 as d  # noqa: E402

PUSH = 0x511


def build(path):
    out = {}
    for sid in d.reference(12):
        try:
            ins, _ = d.decode(d.script(sid))
        except Exception:
            ins = d.partial(d.script(sid))
        out[sid] = ins
    pickle.dump(out, open(path, "wb"))
    print("decoded", len(out))


def refs(path, values):
    allins = pickle.load(open(path, "rb"))
    values = set(values)
    for sid, ins in sorted(allins.items()):
        hit = [a[1] for _, _, op, a in ins if op == PUSH and isinstance(a, tuple) and a[0] == 0 and a[1] in values]
        if hit:
            print(sid, sorted(set(hit)))


if __name__ == "__main__":
    cmd = sys.argv[1]
    if cmd == "build":
        build(sys.argv[2])
    elif cmd == "refs":
        refs(sys.argv[2], [int(x) for x in sys.argv[3:]])
    elif cmd == "show":
        for s in sys.argv[2:]:
            d.show(int(s))
