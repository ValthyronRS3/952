"""Recover server-packet handlers (vtable slot 2 -> parser) and align 950 -> 952 by parser code.

Each server descriptor is bound once by `lea rdx,[desc+0x10]` in a constructor, shortly after
`lea rax,[vtable]`. vtable+0x10 is the dispatch method; a short thunk may tail-jump into the parser.
"""
import bisect, collections, difflib, json, re, struct, subprocess, sys
from prot_align import pdata


def sections(path):
    d = open(path, "rb").read(4096)
    pe = struct.unpack_from("<I", d, 0x3c)[0]
    nsec = struct.unpack_from("<H", d, pe + 6)[0]
    opt = struct.unpack_from("<H", d, pe + 20)[0]
    base = struct.unpack_from("<Q", d, pe + 48)[0]
    out = []
    off = pe + 24 + opt
    for _ in range(nsec):
        vsize, va, rawsize, rawptr = struct.unpack_from("<IIII", d, off + 8)
        out.append((base + va, base + va + rawsize, rawptr, d[off:off + 8].rstrip(b"\0").decode()))
        off += 40
    return base, out


class Image:
    def __init__(self, path):
        self.path = path
        self.data = open(path, "rb").read()
        self.base, self.secs = sections(path)
        self.funcs = pdata(path)
        self.starts = [f[0] for f in self.funcs]

    def read(self, va, n):
        for a, b, raw, _ in self.secs:
            if a <= va < b:
                o = raw + va - a
                return self.data[o:o + n]
        raise ValueError(hex(va))

    def func(self, va):
        i = bisect.bisect_right(self.starts, va) - 1
        return self.funcs[i] if i >= 0 and va < self.funcs[i][1] else None

    def dis(self, a, b):
        out = subprocess.run(["objdump", "-d", "-M", "intel", "--no-show-raw-insn", f"--start-address={a}",
                              f"--stop-address={b}", self.path], capture_output=True, text=True).stdout
        rx = re.compile(r"^\s*([0-9a-f]+):\s+(\S+)\s*([^#]*)(?:#\s*(?:0x)?([0-9a-f]+))?")
        res = []
        for line in out.splitlines():
            m = rx.match(line)
            if m:
                res.append((int(m[1], 16), m[2], m[3].strip(), int(m[4], 16) if m[4] else None))
        return res


def tokens(img, f):
    if f is None:
        return []
    toks = []
    for _, mn, ops, _ in img.dis(f[0], f[1]):
        shape = re.sub(r"0x[0-9a-f]+|\b\d+\b", "N", ops)
        toks.append(mn + " " + shape)
    return toks


def bindings(img, table):
    base = int(table["descriptorBaseVA"], 16)
    stride, count = table["stride"], table["count"]
    t = next(s for s in img.secs if s[3] == ".text")
    p = subprocess.Popen(["objdump", "-d", "-M", "intel", "--no-show-raw-insn", f"--start-address={t[0]}",
                          f"--stop-address={t[1]}", img.path], stdout=subprocess.PIPE, text=True, bufsize=1 << 20)
    rx = re.compile(r"^\s*([0-9a-f]+):\s+lea\s+rdx,\[rip[+-]0x[0-9a-f]+\]\s+#\s*(?:0x)?([0-9a-f]+)")
    sites = []
    for line in p.stdout:
        if "lea" not in line or "rdx,[rip" not in line:
            continue
        m = rx.match(line)
        if not m:
            continue
        tgt = int(m[2], 16)
        if base <= tgt < base + stride * count and (tgt - base) % stride == 0x10:
            sites.append(((tgt - base) // stride, int(m[1], 16)))
    p.wait()
    out = {}
    for op, site in sites:
        f = img.func(site)
        if f is None:
            continue
        before = [x for x in img.dis(max(f[0], site - 0x60), site)][-12:]
        loads = [x for x in before if x[1] == "lea" and x[2].startswith("rax,[rip") and x[3]]
        if not loads:
            continue
        vt = loads[-1][3]
        dispatch = struct.unpack("<Q", img.read(vt + 16, 8))[0]
        parser = dispatch
        for a, mn, ops, tg in img.dis(dispatch, dispatch + 32)[:5]:
            if mn == "jmp" and re.fullmatch(r"(?:0x)?[0-9a-f]+(?:\s*<.*>)?", ops):
                parser = int(re.match(r"(?:0x)?([0-9a-f]+)", ops)[1], 16)
                break
            if mn in ("call", "ret"):
                break
        out.setdefault(op, dict(op=op, site=site, vtable=vt, dispatch=dispatch, parser=parser))
    return out


def main(t950p, c950, t952p, c952, out):
    def server(p):
        t = json.load(open(p)); t.sort(key=lambda x: x["count"]); return t[1]
    T = {950: server(t950p), 952: server(t952p)}
    I = {950: Image(c950), 952: Image(c952)}
    B, TOK, SZ = {}, {}, {}
    for b in (950, 952):
        B[b] = bindings(I[b], T[b])
        SZ[b] = {p["opcode"]: p["size"] for p in T[b]["packets"]}
        TOK[b] = {op: tokens(I[b], I[b].func(v["parser"])) for op, v in B[b].items()}
        print(b, "bound", len(B[b]), "of", T[b]["count"], file=sys.stderr)
    # order alignment on binding sites (constructors are emitted in a stable source order)
    order = {b: sorted(B[b], key=lambda op: B[b][op]["site"]) for b in (950, 952)}
    sm = difflib.SequenceMatcher(None, [SZ[950][o] for o in order[950]], [SZ[952][o] for o in order[952]], autojunk=False)
    by_order = {}
    for blk in sm.get_matching_blocks():
        for i in range(blk.size):
            by_order[order[950][blk.a + i]] = (order[952][blk.b + i], blk.size)
    rows = []
    used = set()
    pairs = []
    cache = {}
    for o in B[950]:
        for n in B[952]:
            if SZ[950][o] != SZ[952][n]:
                continue
            x, y = TOK[950][o], TOK[952][n]
            if not x or not y or abs(len(x) - len(y)) > max(len(x), len(y)) * 0.6:
                s = 0.0
            else:
                s = difflib.SequenceMatcher(None, x, y, autojunk=False).ratio()
            pairs.append((s, o, n))
    best = collections.defaultdict(list)
    for s, o, n in pairs:
        best[o].append((s, n))
    for o in best:
        best[o].sort(reverse=True)
    # greedy by score, order agreement as bonus
    ranked = sorted(pairs, key=lambda t: (t[0] + (0.05 if by_order.get(t[1], (None,))[0] == t[2] else 0)), reverse=True)
    match, used_o, used_n = {}, set(), set()
    for s, o, n in ranked:
        if o in used_o or n in used_n or s < 0.6:
            continue
        match[o] = (n, s); used_o.add(o); used_n.add(n)
    for o in sorted(SZ[950]):
        n, s = match.get(o, (None, 0.0))
        second = next((sc for sc, nn in best.get(o, []) if nn != n), 0.0)
        agree = by_order.get(o, (None,))[0] == n and n is not None
        conf = "none" if n is None else ("high" if (s >= 0.97 and s - second >= 0.05) or (s >= 0.9 and agree) else
                                         "medium" if s >= 0.8 or agree else "low")
        rows.append(dict(op950=o, size=SZ[950][o], op952=n, parserScore=round(s, 3), runnerUp=round(second, 3),
                         orderAgrees=agree, confidence=conf,
                         parserLen950=len(TOK[950].get(o, [])), parserLen952=len(TOK[952].get(n, [])) if n is not None else 0))
    unmatched = [dict(op952=n, size=SZ[952][n]) for n in sorted(set(SZ[952]) - used_n)]
    json.dump(dict(rows=rows, unmatched952=unmatched), open(out, "w"), indent=1)
    print(collections.Counter(r["confidence"] for r in rows), "unmatched952", len(unmatched))


if __name__ == "__main__":
    main(*sys.argv[1:6])


def order_report(t950p, c950, t952p, c952):
    def server(p):
        t = json.load(open(p)); t.sort(key=lambda x: x["count"]); return t[1]
    T = {950: server(t950p), 952: server(t952p)}
    I = {950: Image(c950), 952: Image(c952)}
    B = {b: bindings(I[b], T[b]) for b in (950, 952)}
    SZ = {b: {p["opcode"]: p["size"] for p in T[b]["packets"]} for b in (950, 952)}
    order = {b: sorted(B[b], key=lambda op: B[b][op]["site"]) for b in (950, 952)}
    sm = difflib.SequenceMatcher(None, [SZ[950][o] for o in order[950]], [SZ[952][o] for o in order[952]], autojunk=False)
    print("ratio", sm.ratio())
    for tag, i1, i2, j1, j2 in sm.get_opcodes():
        print(tag, i1, i2, j1, j2, [SZ[950][o] for o in order[950][i1:i2]][:12], [SZ[952][o] for o in order[952][j1:j2]][:12])
    json.dump({str(b): [dict(op=o, size=SZ[b][o], site=hex(B[b][o]["site"]), func=hex(I[b].func(B[b][o]["site"])[0])) for o in order[b]] for b in (950, 952)}, open("order.json", "w"), indent=0)
