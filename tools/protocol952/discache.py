"""One-time full .text disassembly per client, stored as text + address/offset index for fast range reads."""
import array, mmap, os, re, subprocess, bisect

RX = re.compile(r"^\s*([0-9a-f]+):\s+(\S+)\s*([^#]*?)\s*(?:#\s*(?:0x)?([0-9a-f]+).*)?$")


class DisCache:
    def __init__(self, path, text_lo, text_hi, cache_prefix):
        self.txt = cache_prefix + ".dis"
        self.idx = cache_prefix + ".idx"
        if not os.path.exists(self.idx):
            self._build(path, text_lo, text_hi)
        a = array.array("Q"); o = array.array("Q")
        with open(self.idx, "rb") as f:
            n = int.from_bytes(f.read(8), "little")
            a.fromfile(f, n); o.fromfile(f, n)
        self.addrs, self.offs = a, o
        self.fh = open(self.txt, "rb")
        self.mm = mmap.mmap(self.fh.fileno(), 0, access=mmap.ACCESS_READ)

    def _build(self, path, lo, hi):
        p = subprocess.Popen(["objdump", "-d", "-M", "intel", "--no-show-raw-insn", f"--start-address={lo}",
                              f"--stop-address={hi}", path], stdout=subprocess.PIPE, text=True, bufsize=1 << 20)
        a = array.array("Q"); o = array.array("Q")
        pos = 0
        with open(self.txt, "wb") as out:
            for line in p.stdout:
                m = RX.match(line)
                if not m:
                    continue
                rec = f"{m[1]}\t{m[2]}\t{m[3]}\t{m[4] or ''}\n".encode()
                a.append(int(m[1], 16)); o.append(pos)
                out.write(rec); pos += len(rec)
        p.wait()
        with open(self.idx, "wb") as f:
            f.write(len(a).to_bytes(8, "little")); a.tofile(f); o.tofile(f)

    def range(self, lo, hi):
        i = bisect.bisect_left(self.addrs, lo)
        j = bisect.bisect_left(self.addrs, hi)
        out = []
        for k in range(i, j):
            s = self.offs[k]
            e = self.offs[k + 1] if k + 1 < len(self.offs) else len(self.mm)
            ad, mn, ops, t = self.mm[s:e].decode().rstrip("\n").split("\t")
            out.append((int(ad, 16), mn, ops, int(t, 16) if t else None))
        return out
