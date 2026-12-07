#!/usr/bin/env python3
"""Read-only scan of a NXT client binary for the CS2 opcode registration table.

Pattern observed at 950 0x1400493bd (the pair already documented in
protocol-analysis/ui-scripts-950-evidence.md):

    xor  r9d, r9d               ; argument 4
    mov  r8w, <opcode>          ; argument 3 = the CS2 opcode number
    lea  rdx, [rip + disp]      ; argument 2 = the handler thunk
    lea  rcx, [rsp + X]
    call <registration helper>

Writes nothing to the binary. Emits TSV: opcode, handler VA, site VA, arg4.
"""
import argparse, collections, os, sys
sys.dont_write_bytecode = True
TOOLS = os.environ.get("REV950_TOOLS", r"C:\Users\developer\Desktop\950RevTest\tools")
sys.path.insert(0, TOOLS)
import dis950
import capstone
from capstone import x86

R8W = x86.X86_REG_R8W
R9D = x86.X86_REG_R9D
# The compiler writes the opcode into r8 in whatever width fits, and emits `xor r8d, r8d`
# (or `xor r8w, r8w`) instead of `mov r8w, 0`, so opcode 0 has no immediate at all.
R8 = {x86.X86_REG_R8: 0, x86.X86_REG_R8D: 0, x86.X86_REG_R8W: 0, x86.X86_REG_R8B: 0}
R9 = {x86.X86_REG_R9: 0, x86.X86_REG_R9D: 0, x86.X86_REG_R9W: 0, x86.X86_REG_R9B: 0}


def scan(img):
    rows = []
    for name, sva, vsz, data, ex in img.secs:
        if not ex:
            continue
        window = []
        for i in dis950._disasm_resync(img, data, sva):
            window.append(i)
            if len(window) > 8:
                window.pop(0)
            if i.mnemonic != "call":
                continue
            op = None
            handler = None
            arg4 = None
            site = None
            for j in reversed(window[:-1]):
                if j.mnemonic == "call":
                    break
                if j.mnemonic == "mov" and j.operands and j.operands[0].type == x86.X86_OP_REG \
                        and j.operands[0].reg in R8 and j.operands[1].type == x86.X86_OP_IMM:
                    if op is None:
                        op = j.operands[1].imm & 0xffff
                        site = j.address
                if j.mnemonic == "xor" and j.operands and len(j.operands) == 2 \
                        and j.operands[0].type == x86.X86_OP_REG and j.operands[0].reg in R8 \
                        and j.operands[1].type == x86.X86_OP_REG and j.operands[1].reg == j.operands[0].reg:
                    if op is None:
                        op = 0
                        site = j.address
                if j.mnemonic == "lea" and j.operands and j.operands[0].type == x86.X86_OP_REG \
                        and j.operands[0].reg == x86.X86_REG_RDX \
                        and j.operands[1].type == x86.X86_OP_MEM and j.operands[1].mem.base == x86.X86_REG_RIP:
                    if handler is None:
                        handler = j.address + j.size + j.operands[1].mem.disp
                if j.mnemonic == "xor" and j.operands and len(j.operands) == 2 \
                        and j.operands[0].type == x86.X86_OP_REG and j.operands[0].reg in R9 \
                        and j.operands[1].type == x86.X86_OP_REG and j.operands[1].reg == j.operands[0].reg:
                    if arg4 is None:
                        arg4 = 0
                if j.mnemonic == "mov" and j.operands and j.operands[0].type == x86.X86_OP_REG \
                        and j.operands[0].reg in R9 and j.operands[1].type == x86.X86_OP_IMM:
                    if arg4 is None:
                        arg4 = j.operands[1].imm & 0xff
            if op is not None and handler is not None:
                tgt = i.operands[0].imm if i.operands and i.operands[0].type == x86.X86_OP_IMM else 0
                rows.append((op, handler, site, arg4, tgt))
    return rows


def main():
    a = argparse.ArgumentParser()
    a.add_argument("--rev", default="950")
    a.add_argument("--out")
    args = a.parse_args()
    img = dis950.Image(dis950.EXE_950 if args.rev == "950" else dis950.EXE_947)
    rows = scan(img)
    # The same (opcode in r8, function pointer in rdx) shape occurs in unrelated call sites, so
    # keep only calls to the one helper that dominates: that callee IS the CS2 registration.
    counts = collections.Counter(r[4] for r in rows)
    helper, n = counts.most_common(1)[0]
    rows = [r for r in rows if r[4] == helper]
    rows.sort(key=lambda r: r[2])
    print("# registration helper 0x%x (%d of %d candidate sites)" % (helper, n, sum(counts.values())))
    lines = ["opcode\thandler\tsite\targ4\tcallee"]
    for op, handler, site, arg4, tgt in rows:
        lines.append("0x%04x\t0x%x\t0x%x\t%s\t0x%x" % (op, handler, site, arg4, tgt))
    text = "\n".join(lines) + "\n"
    if args.out:
        open(args.out, "w", encoding="utf-8", newline="\n").write(text)
        print("WROTE", args.out, len(rows), "rows")
    else:
        print(text)
    print("# %d registrations, %d distinct opcodes" % (len(rows), len({r[0] for r in rows})))


if __name__ == "__main__":
    main()
