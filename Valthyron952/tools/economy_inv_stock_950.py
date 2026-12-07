#!/usr/bin/env python3
"""Decode the 950 items-container definitions (cache index 2, group 5) including their default stock.

Input: the raw dump written by tools/EconomyInvRawDump.java (`INV <id> <hex>` lines).
Output: reports/r6-economy-inv-stock-950.tsv - `<id> <size> <obj:num obj:num ...>` for every
container that carries a stock list.

Format (measured over all 951 containers of the 950 cache, 0 decode failures):
  opcode 2  -> size, u16
  opcode 21 -> stock list: count u8, then count x (obj u24, num u16)
  opcode 4  -> older stock list (count u8, count x (obj u16, num u16)); absent from the 950 cache
  opcode 0  -> end
The engine's ItemsContainerDefinitions knows opcodes 2 and 4 only; it skips opcode 21 without
consuming its payload and stops at the first zero byte, which is why it reports no stock.
Usage: python tools/economy_inv_stock_950.py <raw dump> <out.tsv>
"""
import sys

def decode(b):
    i, size, stock = 0, None, None
    while i < len(b):
        op = b[i]; i += 1
        if op == 0:
            if i != len(b): raise ValueError("trailing bytes after terminator")
            return size, stock
        if op == 2:
            size = (b[i] << 8) | b[i + 1]; i += 2
        elif op == 21:
            n = b[i]; i += 1; stock = []
            for _ in range(n):
                stock.append(((b[i] << 16) | (b[i + 1] << 8) | b[i + 2], (b[i + 3] << 8) | b[i + 4])); i += 5
        elif op == 4:
            n = b[i]; i += 1; stock = []
            for _ in range(n):
                stock.append(((b[i] << 8) | b[i + 1], (b[i + 2] << 8) | b[i + 3])); i += 4
        else:
            raise ValueError("unknown opcode %d at %d" % (op, i - 1))
    raise ValueError("no terminator")

def main(src, out):
    total = with_stock = 0
    lines = []
    for line in open(src, encoding="utf-8"):
        if not line.startswith("INV"): continue
        _, cid, hexbytes = line.split()
        size, stock = decode(bytes.fromhex(hexbytes)); total += 1
        if stock:
            with_stock += 1
            lines.append("%s\t%d\t%s\n" % (cid, size, " ".join("%d:%d" % s for s in stock)))
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("# 950 items containers with a default stock list (opcode 21). id\tsize\tobj:num ...  (%d containers decoded, %d with stock)\n" % (total, with_stock))
        f.writelines(lines)
    print("containers=%d withStock=%d" % (total, with_stock))

if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
