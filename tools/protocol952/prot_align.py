"""Align 950 packet opcodes to 952 opcodes by the code that uses each packet descriptor.

For every opcode, find the functions (bounded by .pdata) that reference its descriptor with a
RIP-relative operand. Each such function is fingerprinted by its mnemonic sequence. A 950 opcode is
matched to the 952 opcode with the same size whose referencing functions are most similar.
"""
import bisect, collections, difflib, json, re, struct, subprocess, sys
from prot_extract import pe_sections


def pdata(path):
    base, secs = pe_sections(path)
    s = next(x for x in secs if x["name"] == ".pdata")
    data = open(path, "rb").read()
    # find raw pointer
    d = data[:4096]
    pe = struct.unpack_from("<I", d, 0x3c)[0]
    nsec = struct.unpack_from("<H", d, pe + 6)[0]
    opt = struct.unpack_from("<H", d, pe + 20)[0]
    off = pe + 24 + opt
    for i in range(nsec):
        if d[off:off + 8].rstrip(b"\0") == b".pdata":
            vsize, va, rawsize, rawptr = struct.unpack_from("<IIII", d, off + 8)
            break
        off += 40
    funcs = []
    for i in range(0, vsize - 11, 12):
        b, e, _ = struct.unpack_from("<III", data, rawptr + i)
        if b and e > b:
            funcs.append((base + b, base + e))
    funcs.sort()
    return funcs


def disasm(path):
    base, secs = pe_sections(path)
    t = next(s for s in secs if s["name"] == ".text")
    p = subprocess.Popen(["objdump", "-d", "-M", "intel", "--no-show-raw-insn",
                          f"--start-address={t['va']}", f"--stop-address={t['va'] + t['vsize']}", path],
                         stdout=subprocess.PIPE, text=True, bufsize=1 << 20)
    rx = re.compile(r"^\s*([0-9a-f]+):\s+(\S+)\s*([^#]*)(?:#\s*(?:0x)?([0-9a-f]+))?")
    for line in p.stdout:
        m = rx.match(line)
        if m:
            yield int(m[1], 16), m[2], m[3].strip(), (int(m[4], 16) if m[4] else None)


def analyse(path, tables):
    funcs = pdata(path)
    starts = [f[0] for f in funcs]
    ranges = []
    for side, t in tables.items():
        b = int(t["descriptorBaseVA"], 16)
        ranges.append((side, b, t["stride"], t["count"]))
    refs = {side: collections.defaultdict(set) for side in tables}
    fn_mn = collections.defaultdict(list)
    fn_of = lambda a: (lambda i: funcs[i] if i >= 0 and a < funcs[i][1] else None)(bisect.bisect_right(starts, a) - 1)
    cur = None
    buf = []
    all_mn = {}
    for addr, mn, ops, target in disasm(path):
        f = fn_of(addr)
        if f != cur:
            if cur is not None:
                all_mn[cur] = buf
            cur, buf = f, []
        if f is None:
            continue
        # normalised token: mnemonic + operand shape (registers kept, constants/addresses dropped)
        shape = re.sub(r"0x[0-9a-f]+|\b\d+\b", "N", ops)
        shape = re.sub(r"(?<=\[)rip[+-]N(?=\])", "RIP", shape)
        buf.append(mn + " " + shape)
        if target is not None and "rip" in ops:
            for side, b, stride, count in ranges:
                if b <= target < b + stride * count:
                    refs[side][(target - b) // stride].add(f)
    if cur is not None:
        all_mn[cur] = buf
    return refs, all_mn


def main(t950p, c950, t952p, c952, out):
    def tabs(p):
        t = json.load(open(p))
        t.sort(key=lambda x: x["count"])
        return {"client": t[0], "server": t[1]}
    T = {950: tabs(t950p), 952: tabs(t952p)}
    A = {}
    for build, path in ((950, c950), (952, c952)):
        A[build] = analyse(path, T[build])
        print(build, {s: len(v) for s, v in A[build][0].items()}, "functions", len(A[build][1]), file=sys.stderr)
    result = {}
    for side in ("client", "server"):
        sizes = {b: {p["opcode"]: p["size"] for p in T[b][side]["packets"]} for b in (950, 952)}
        refs = {b: A[b][0][side] for b in (950, 952)}
        # usage counts: functions referencing many descriptors are generic; down-weight them
        fcount = {b: collections.Counter(f for fs in refs[b].values() for f in fs) for b in (950, 952)}

        def sig(b, op):
            fs = sorted(f for f in refs[b].get(op, ()) if fcount[b][f] <= 2)
            return [A[b][1].get(f, []) for f in fs]

        sigs = {b: {op: sig(b, op) for op in sizes[b]} for b in (950, 952)}

        def score(a, c):
            if not a or not c:
                return 0.0
            best = 0.0
            for x in a:
                for y in c:
                    if abs(len(x) - len(y)) > max(len(x), len(y)) * 0.5:
                        continue
                    sm = difflib.SequenceMatcher(None, x, y, autojunk=False)
                    best = max(best, sm.ratio())
            return best

        pairs = []
        for o in sizes[950]:
            for n in sizes[952]:
                if sizes[950][o] != sizes[952][n]:
                    continue
                pairs.append((score(sigs[950][o], sigs[952][n]), o, n))
        pairs.sort(reverse=True)
        used_o, used_n, match = set(), set(), {}
        for s, o, n in pairs:
            if o in used_o or n in used_n or s < 0.5:
                continue
            # margin: next best for o among remaining
            match[o] = (n, s)
            used_o.add(o); used_n.add(n)
        rows = []
        for o in sorted(sizes[950]):
            cands = sorted(((s, n) for s, oo, n in pairs if oo == o), reverse=True)
            second = next((s for s, n in cands if n != match.get(o, (None,))[0]), 0.0)
            n, s = match.get(o, (None, 0.0))
            rows.append(dict(op950=o, size=sizes[950][o], op952=n, score=round(s, 3), runnerUp=round(second, 3),
                             confidence=("high" if n is not None and s >= 0.9 and s - second >= 0.1 else
                                         "medium" if n is not None and s >= 0.75 else "low" if n is not None else "none")))
        new = sorted(set(sizes[952]) - used_n)
        result[side] = dict(rows=rows, unmatched952=[dict(op952=n, size=sizes[952][n]) for n in new])
    json.dump(result, open(out, "w"), indent=1)
    for side in result:
        c = collections.Counter(r["confidence"] for r in result[side]["rows"])
        print(side, dict(c), "unmatched 952:", len(result[side]["unmatched952"]))


if __name__ == "__main__":
    main(*sys.argv[1:6])
