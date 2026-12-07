"""Rebuild the 952 client's js5-54 store in the form its texture loader reads.

The client keeps index 54 (mipped PNG textures) locally as decoded pixels:
    u8 mipCount, u32be size, u32be size, then RGBA8 for each level (size>>level squared).
Seeding it with the cache's PNG files makes the loader read PNG bytes as that header and crash on
world entry. This converts every row of a store seeded that way (same KEY/VERSION/CRC, new DATA).

usage: python convert_textures54.py <seeded js5-54.jcache> <output js5-54.jcache> [--limit N]
Resumable: rows already present in the output are skipped.
"""
import io, sqlite3, struct, sys, zlib, time
from multiprocessing import Pool
from PIL import Image
Image.MAX_IMAGE_PIXELS = None

def convert(job):
    key, blob = job
    try:
        if blob[:4] != b"ZLB\x01": return key, None, "not a ZLB row"
        d = zlib.decompress(blob[8:])
        faces = d[0]
        if faces not in (1, 6): return key, None, "format byte %d" % faces
        pos = 1; out = None; w = h = mips = 0
        # One block per face: u8 mipCount, then (u32 length, PNG) per level. Six faces are a cube map;
        # the loader copies size*6 bytes in one go, so the faces follow each other in file order.
        for face in range(faces):
            count = d[pos]; pos += 1
            if face == 0: mips = count
            elif count != mips: return key, None, "face mip counts differ"
            for i in range(count):
                n = struct.unpack_from(">I", d, pos)[0]; png = d[pos + 4:pos + 4 + n]; pos += 4 + n
                im = Image.open(io.BytesIO(png))
                if out is None:
                    w, h = im.size
                    if w != h: return key, None, "not square %dx%d" % (w, h)
                    out = bytearray(struct.pack(">BII", mips, w, h))
                side = w >> i
                if side < 1: return key, None, "level %d below 1px" % i
                im = im.convert("RGBA")
                if im.size != (side, side): im = im.resize((side, side), Image.BILINEAR)
                out += im.tobytes()
        if pos != len(d) or out is None: return key, None, "trailing bytes"
        packed = b"ZLB\x01" + struct.pack(">I", len(out)) + zlib.compress(bytes(out), 1)
        return key, packed, None
    except Exception as e:
        return key, None, repr(e)[:120]

def main():
    src = sqlite3.connect("file:" + sys.argv[1].replace("\\", "/") + "?mode=ro", uri=True, check_same_thread=False)
    dst = sqlite3.connect(sys.argv[2]); dst.execute("PRAGMA synchronous=NORMAL")
    dst.execute("CREATE TABLE IF NOT EXISTS cache(KEY INTEGER PRIMARY KEY, DATA BLOB, VERSION INTEGER, CRC INTEGER)")
    dst.execute("CREATE TABLE IF NOT EXISTS cache_index(KEY INTEGER PRIMARY KEY, DATA BLOB, VERSION INTEGER, CRC INTEGER)")
    if not dst.execute("select count(*) from cache_index").fetchone()[0]:
        dst.executemany("insert into cache_index values(?,?,?,?)", src.execute("select KEY,DATA,VERSION,CRC from cache_index").fetchall()); dst.commit()
    limit = int(sys.argv[sys.argv.index("--limit") + 1]) if "--limit" in sys.argv else None
    have = set(k for (k,) in dst.execute("select KEY from cache"))
    meta = {k: (v, c) for k, v, c in src.execute("select KEY,VERSION,CRC from cache")}
    todo = [k for k in sorted(meta) if k not in have]
    if limit:
        import random; random.seed(7); todo = random.sample(todo, min(limit, len(todo)))
    print("rows", len(meta), "already", len(have), "to do", len(todo), flush=True)
    def jobs():
        for k in todo:
            yield k, src.execute("select DATA from cache where KEY=?", (k,)).fetchone()[0]
    done = bad = 0; t = time.time(); errors = {}
    with Pool(10) as pool:
        for key, packed, err in pool.imap_unordered(convert, jobs(), chunksize=4):
            if packed is None: bad += 1; errors[err.split(" ")[0] + " " + err.split(" ")[1] if " " in err else err] = errors.get(err, 0) + 1; print("SKIP", key, err, flush=True)
            else:
                v, c = meta[key]
                dst.execute("insert or replace into cache(KEY,DATA,VERSION,CRC) values(?,?,?,?)", (key, packed, v, c))
            done += 1
            if done % 500 == 0:
                dst.commit(); print("PROGRESS", done, len(todo), "bad", bad, "%.0fs" % (time.time() - t), flush=True)
    dst.commit(); print("DONE", done, "bad", bad, flush=True)

if __name__ == "__main__":
    main()
