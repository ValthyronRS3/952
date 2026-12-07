import struct, zlib, bz2, lzma, os, sys, json
CACHE = os.environ.get('RC', r'C:/Users/harry/Desktop/ValthyronRS3333/ValthyronRS3/cache')
def container(idx, g):
    p = f'{CACHE}/{idx}/{g}.dat'
    if not os.path.isfile(p): return None
    d = open(p,'rb').read()
    c = d[0]; n = struct.unpack('>I', d[1:5])[0]
    if c == 0: return d[5:5+n]
    u = struct.unpack('>I', d[5:9])[0]; body = d[9:9+n]
    if c == 1: return bz2.decompress(b'BZh1'+body)
    if c == 2: return zlib.decompress(body[10:], -15)
    if c == 3:
        props = body[:5]
        lc = props[0] % 9; r = props[0] // 9; lp = r % 5; pb = r // 5
        ds = struct.unpack('<I', props[1:5])[0]
        dec = lzma.LZMADecompressor(lzma.FORMAT_RAW, filters=[{'id':lzma.FILTER_LZMA1,'lc':lc,'lp':lp,'pb':pb,'dict_size':ds}])
        return dec.decompress(body[5:], u)
    raise Exception('comp %d'%c)
_ref = {}
def ref(idx):
    if idx in _ref: return _ref[idx]
    b = container(255, idx); p = 0
    proto = b[p]; p += 1
    if proto >= 6: p += 4
    flags = b[p]; p += 1
    def sm():
        nonlocal p
        if proto >= 7:
            if b[p] & 0x80:
                v = struct.unpack('>I', b[p:p+4])[0] & 0x7fffffff; p += 4
            else:
                v = struct.unpack('>H', b[p:p+2])[0]; p += 2
        else:
            v = struct.unpack('>H', b[p:p+2])[0]; p += 2
        return v
    n = sm(); ids = []; acc = 0
    for i in range(n): acc += sm(); ids.append(acc)
    if flags & 1: p += 4*n
    p += 4*n
    if flags & 8: p += 4*n
    if flags & 2: p += 64*n
    if flags & 4: p += 8*n
    p += 4*n
    counts = [sm() for _ in ids]
    files = {}
    for g, c in zip(ids, counts):
        a = 0; f = []
        for k in range(c): a += sm(); f.append(a)
        files[g] = f
    _ref[idx] = files
    return files
def group(idx, g):
    d = container(idx, g)
    if d is None: return None
    fids = ref(idx).get(g)
    if not fids: return {}
    if len(fids) == 1: return {fids[0]: d}
    stripes = d[-1]
    tp = len(d) - 1 - stripes*len(fids)*4
    sizes = [0]*len(fids); chunks = []
    for s in range(stripes):
        a = 0; row = []
        for i in range(len(fids)):
            a += struct.unpack('>i', d[tp:tp+4])[0]; tp += 4
            row.append(a); sizes[i] += a
        chunks.append(row)
    out = [bytearray() for _ in fids]; p = 0
    for row in chunks:
        for i, l in enumerate(row):
            out[i] += d[p:p+l]; p += l
    return {fid: bytes(o) for fid, o in zip(fids, out)}
def struct_def(sid):
    g = group(22, sid >> 5)
    if not g or (sid & 31) not in g: return None
    b = g[sid & 31]; p = 0; out = {}
    while p < len(b):
        op = b[p]; p += 1
        if op == 0: break
        if op == 249:
            n = b[p]; p += 1
            for _ in range(n):
                s = b[p]; p += 1
                k = (b[p]<<16)|(b[p+1]<<8)|b[p+2]; p += 3
                if s:
                    e = b.index(0, p); out[k] = b[p:e].decode('latin1'); p = e+1
                else:
                    out[k] = struct.unpack('>i', b[p:p+4])[0]; p += 4
        else: raise Exception('struct op %d'%op)
    return out
