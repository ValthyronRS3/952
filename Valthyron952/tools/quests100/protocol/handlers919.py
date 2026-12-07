"""Read-only: recover the 919 client's server-packet handlers and fingerprint them against 950.

Leads only. A 919 name (upstream OpenNXT data/prot/919/serverProtNames.toml) attached to a 919
handler, and a 950 handler whose normalised instruction shape resembles it, is a candidate - it
proves nothing about the 950 wire layout. Every candidate used by Native950QuestPresentation is
then walked field by field in the 950 parser (dis950.py) and checked against the descriptor size.

Usage: python handlers919.py [--out file.json] [name ...]      (no names: every 919 name)
"""
import bisect, difflib, hashlib, json, re, struct, sys, tomllib
from pathlib import Path

import capstone, pefile

sys.path.insert(0, r"C:\Users\developer\Desktop\950RevTest\tools")
import native_protocol_extractor as ex  # noqa: E402

EXE919 = Path(r"C:\Users\developer\Desktop\AstraNXT\archive919\rs2client.exe")
SHA919 = "c9f91640d04a5651ce62ee09eb577ebbfc6d6dcb90502d24f6c7ead16d54a3e7"
NAMES919 = Path(r"C:\Users\developer\Desktop\AstraNXT\OpenNXT\data\prot\919\serverProtNames.toml")
SIZES919 = Path(r"C:\Users\developer\Desktop\AstraNXT\OpenNXT\data\prot\919\serverProtSizes.toml")
NATIVE950 = Path(r"C:\Users\developer\Desktop\950RevTest\protocol-analysis\950-native.json")
EXE950 = Path(r"C:\Users\developer\Desktop\950RevTest\OpenNXT\data\clients\950\win64\original\rs2client.exe")

cs = capstone.Cs(capstone.CS_ARCH_X86, capstone.CS_MODE_64)
cs.skipdata = True
LEA_RDX = re.compile(r"rdx, \[rip \+ (0x[0-9a-f]+)\]")


def functions(pe):
    ib = pe.OPTIONAL_HEADER.ImageBase
    funcs = sorted((ib + e.struct.BeginAddress, ib + e.struct.EndAddress) for e in pe.DIRECTORY_ENTRY_EXCEPTION)
    return funcs, [f[0] for f in funcs]


def recover_by_descriptor(pe, descriptors):
    """919 binds each handler as lea rdx,[rip+descriptor+8] after building a std::function whose
    vtable is the last lea rax,[rip+X] before it; slot 2 (+16) is _Do_call, as in 950."""
    ib = pe.OPTIONAL_HEADER.ImageBase
    funcs, starts = functions(pe)
    text = next(x for x in pe.sections if x.Name.rstrip(b"\x00") == b".text")
    c = capstone.Cs(capstone.CS_ARCH_X86, capstone.CS_MODE_64)
    c.detail = True
    out = {}
    for addr, size, mn, op in cs.disasm_lite(text.get_data()[:0x700000], ib + text.VirtualAddress):
        if mn != "lea" or not op.startswith("rdx, [rip"):
            continue
        m = LEA_RDX.fullmatch(op)
        if not m:
            continue
        # 950 binds with descriptor+0x10; 919 binds a std::function with descriptor+8.
        target = addr + size + int(m.group(1), 16) - 8
        if target not in descriptors:
            continue
        i = bisect.bisect_right(starts, addr) - 1
        if i < 0 or addr >= funcs[i][1]:
            continue
        start = funcs[i][0]
        before = list(c.disasm(pe.get_data(start - ib, addr - start), start))[-40:]
        loads = [x for x in before if x.mnemonic == "lea" and x.op_str.startswith("rax, [rip")]
        if not loads:
            continue
        load = loads[-1]
        vtable = load.address + load.size + load.operands[1].mem.disp
        dispatch = struct.unpack("<Q", pe.get_data(vtable - ib + 16, 8))[0]
        parser = dispatch
        for x in list(c.disasm(pe.get_data(dispatch - ib, 32), dispatch))[:5]:
            if x.mnemonic == "jmp" and x.operands[0].type == capstone.CS_OP_IMM:
                parser = x.operands[0].imm
                break
            if x.mnemonic in {"call", "ret"}:
                break
        out.setdefault(descriptors[target], parser)
    return out


def fingerprinter(pe):
    ib = pe.OPTIONAL_HEADER.ImageBase
    funcs, starts = functions(pe)

    def fp(address):
        i = bisect.bisect_right(starts, address) - 1
        end = funcs[i][1] if i >= 0 and address < funcs[i][1] else address + 0x600
        toks = []
        for addr, size, mn, op in cs.disasm_lite(pe.get_data(address - ib, min(end - address, 16000)), address):
            op = re.sub(r"rip [+-] 0x[0-9a-f]+", "rip DISP", op)
            if mn.startswith("j") or mn == "call":
                if re.fullmatch(r"0x[0-9a-f]+", op):
                    t = int(op, 16)
                    op = ("local:" + str(t - address)) if address <= t < end else "TARGET"
            toks.append(mn + " " + op)
        return toks
    return fp


def main():
    argv = sys.argv[1:]
    outpath = None
    if "--out" in argv:
        i = argv.index("--out")
        outpath = argv[i + 1]
        del argv[i:i + 2]
    raw = EXE919.read_bytes()
    assert hashlib.sha256(raw).hexdigest() == SHA919, "919 client hash differs"
    pe = pefile.PE(data=raw)
    groups = ex.extract_registrar_calls(pe)
    # 919's server descriptors are not a fixed stride (80 bytes to opcode 10, 96 after), so the
    # shared select_table() refuses them; take the one 150..250-entry registrar with opcodes 0..n-1.
    tables = [(k, rows) for k, rows in groups.items() if 150 <= len(rows) <= 250
              and sorted(r["opcode"] for r in rows) == list(range(len(rows)))]
    assert len(tables) == 1, "expected one server registrar"
    registrar, rows = tables[0]
    sizes919 = {r["opcode"]: r["size"] for r in rows}
    parsers = recover_by_descriptor(pe, {int(r["descriptorVA"], 16): r["opcode"] for r in rows})
    names = {int(k): v for k, v in tomllib.loads(NAMES919.read_text())["values"].items()}
    tomlsizes = {int(k): v for k, v in tomllib.loads(SIZES919.read_text())["values"].items()}
    mism = [k for k in sizes919 if tomlsizes.get(k) != sizes919[k]]
    print("919 server registrar %s: %d packets, %d handlers bound; upstream size table mismatches: %d"
          % (hex(registrar), len(rows), len(parsers), len(mism)))
    fp919 = fingerprinter(pe)
    pe950 = pefile.PE(str(EXE950), fast_load=True)
    pe950.parse_data_directories()
    fp950 = fingerprinter(pe950)
    n950 = json.loads(NATIVE950.read_text())
    s950 = {p["opcode"]: p["size"] for p in n950["tables"]["server"]["packets"]}
    h950 = {}
    for h in n950["handlers"]:
        h950.setdefault(h["opcode"], int(h["parserTarget"], 16))
    f950 = {op: fp950(a) for op, a in h950.items()}
    wanted = argv or [names[k] for k in sorted(names)]
    inv = {v: k for k, v in names.items()}
    result = []
    for name in wanted:
        op = inv.get(name)
        if op is None or op not in parsers:
            print("%-28s no 919 handler" % name)
            continue
        fa = fp919(parsers[op])
        scored = []
        for op2, fb in f950.items():
            if not fa or not fb:
                continue
            if 2 * min(len(fa), len(fb)) / (len(fa) + len(fb)) < 0.4:
                continue
            scored.append((difflib.SequenceMatcher(None, fa, fb, autojunk=False).ratio(), op2))
        scored.sort(reverse=True)
        top = scored[:4]
        print("%-28s 919 op %3d size %3s parser %s insns %4d -> %s" % (
            name, op, sizes919[op], hex(parsers[op]), len(fa),
            ", ".join("%d(size %s, %.3f)" % (o, s950[o], r) for r, o in top)))
        result.append({"name": name, "op919": op, "size919": sizes919[op], "parser919": hex(parsers[op]),
                       "candidates950": [{"opcode": o, "size": s950[o], "score": round(r, 4),
                                          "parser": hex(h950[o])} for r, o in top]})
    if outpath:
        Path(outpath).write_text(json.dumps(result, indent=2))


if __name__ == "__main__":
    main()
