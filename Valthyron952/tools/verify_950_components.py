#!/usr/bin/env python3
"""Independent read-only 950 component boundary/field audit (TOP50 #2, decoder stream).

Derived from the prior independent chatbox verifier, correcting the hook/list split
using ORBS_AND_VARS trigger evidence and actual nonempty trigger fixtures. The new
version-6 widths and aspect-mode header position are checked over their whole cache
families. Opaque extension bytes are preserved; no rendering semantics are inferred.

This revision adds the five native widget types (11, 12, 13, 15, 16) that the previous
audit left partial (143 records). Their block boundaries were established by searching,
for every record, the unique offset at which the known common tail (option mask, keys,
opBase, options, pause text, drag fields, target verb/cursors, mouse-over cursor, params,
25 typed hooks, 5 transmit lists) consumes the record exactly; the layouts below are the
per-type constant that satisfies all records of that type, with the text-bearing types
(12, 13, 16) carrying a bigsmart font, a flag byte and a label string whose length moves
the split, and type 16 carrying two counted arrays (n bytes, m ints). Bytes whose meaning
is not established stay opaque ("native*" fields). Java's decoder is not used by this oracle.

Only --output writes a derived report. Usage (from any directory):
  python -B tools/verify_950_components.py [--cache DIR] [--scripts-evidence FILE] [--output FILE]
"""
import argparse, collections, hashlib, json, os, sys
from pathlib import Path
sys.dont_write_bytecode = True
HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import verify_950_ui_scripts as cs
PROJECT = Path(os.environ.get("REV950_PROJECT", r"C:\Users\developer\Desktop\950RevTest"))
DEFAULT_CACHE = PROJECT / "cache"
# r6 systemsui: pin the shared reader to the 950 cache on IMPORT, not only inside main(). The
# AstraNXT helper defaults FLAT to the 947 cache, so a library import used to read 947 bytes
# (the r6 survey's first component index hashed 1465:11 as 94bb6e9e... instead of 7c8b227a...).
# main() still honours --cache.
cs.cache.FLAT = DEFAULT_CACHE; cs.cache.archive.cache_clear(); cs.cache.reference.cache_clear()
archive = cs.cache.archive

class Reader(cs.cache.Reader):
    def integer(self, width=4, signed=False):
        if self.pos < 0 or self.pos + width > len(self.data):
            raise ValueError("truncated field at %d" % self.pos)
        return super().integer(width, signed)
    def string(self):
        if self.pos >= len(self.data) or 0 not in self.data[self.pos:]:
            raise ValueError("unterminated string at %d" % self.pos)
        return super().string()
    def take(self, n):
        if n < 0 or self.pos + n > len(self.data):
            raise ValueError("truncated block at %d" % self.pos)
        value = self.data[self.pos:self.pos + n]; self.pos += n
        return value

HOOKS11 = ["onLoad", "onMouseOver", "onMouseLeave", "onTargetLeave", "onTargetEnter",
           "onVarpTransmit", "onInvTransmit", "onStatTransmit", "onTimer", "onOp",
           "onUseOnObj", "onMouseRepeat", "onClick", "onClickRepeat", "onRelease",
           "onHold", "onDrag", "onDragComplete", "onScrollWheel", "onVarcTransmit",
           "onVarcstrTransmit", "onHookX"]
HOOKS4 = HOOKS11[:21]
LISTS11 = ["varpTransmit", "invTransmit", "statTransmit", "varcTransmit",
           "varcstrTransmit", "listF", "listG", "listH"]
LISTS4 = LISTS11[:5]

# Native widget layouts (formats 9 and 11 only; no format-6 record of these types exists).
# Fixed byte counts established over every record of the type in this cache; see module doc.
NATIVE_OPAQUE = {11: 6, 15: 10}
NATIVE_TEXT = {12: (33, 10), 13: (39, 86), 16: (5, 86)}   # (prefix, suffix) around font/flag/label
TYPE16_MIDDLE = 87                                          # fixed bytes between the arrays and the font


def bigsmart(r):
    return (r.integer(4) & 0x7fffffff) if (r.data[r.pos] & 128) else r.integer(2)


def label_font(r):
    v = bigsmart(r)
    return -1 if v == 32767 else v


def decode(data, gap=None):
    r = Reader(data)
    d = {}
    fmt = r.integer(1)
    if fmt == 255:
        fmt = -1
    d["format"] = fmt
    t = r.integer(1)
    if t & 0x80:
        t &= 0x7F
        d["name"] = r.string()
    d["type"] = t
    d["contentType"] = r.integer(2)
    d["x"] = r.integer(2, signed=True); d["y"] = r.integer(2, signed=True)
    d["w"] = r.integer(2); d["h"] = r.integer(2)
    d["wMode"] = r.integer(1, signed=True); d["hMode"] = r.integer(1, signed=True)
    d["xMode"] = r.integer(1, signed=True); d["yMode"] = r.integer(1, signed=True)
    if fmt >= 5 and (d["wMode"] == 4 or d["hMode"] == 4):
        d["aspectRatioExtension"] = r.integer(4)
    p = r.integer(2); d["parent"] = -1 if p == 65535 else p
    fl = r.integer(1); d["hidden"] = bool(fl & 1); d["noClickThrough"] = bool(fl & 2)
    if t == 0:
        d["scrollW"] = r.integer(2); d["scrollH"] = r.integer(2)
        if fmt < 0: d["noClickThrough"] = bool(r.integer(1))
    elif t == 3:
        d["colour"] = r.integer(4); d["filled"] = r.integer(1); d["transparency"] = r.integer(1)
    elif t in (4,10):
        if t == 10:
            if fmt not in (6,9,11): raise ValueError("unsupported type-10 format")
            d["nativeTextButtonPrefix"] = bytes(r.integer(1) for _ in range(38)).hex()
        d["font"] = bigsmart(r)
        if fmt >= 2:
            d["fontMono"] = r.integer(1)
        d["text"] = r.string()
        d["lineHeight"] = r.integer(1); d["hAlign"] = r.integer(1)
        d["vAlign"] = r.integer(1); d["shadowed"] = r.integer(1)
        d["colour"] = r.integer(4); d["transparency"] = r.integer(1)
        if fmt >= 0: d["maxLines"] = r.integer(1)
    elif t == 5:
        d["graphic"] = r.integer(4, signed=True); d["texture"] = r.integer(2)
        f = r.integer(1); d["tiling"] = bool(f & 1); d["alphaFlag"] = bool(f & 2)
        d["transparency"] = r.integer(1); d["outline"] = r.integer(1)
        d["shadow"] = r.integer(4, signed=True)
        d["flipV"] = r.integer(1); d["flipH"] = r.integer(1); d["colour"] = r.integer(4)
        if fmt >= 3:
            d["spriteClickMask"] = r.integer(1)
    elif t == 6:
        d["model"] = bigsmart(r)
        f = r.integer(1); d["modelFlags"] = f
        if f & 1:
            d["modelOrigin"] = [r.integer(2, signed=True), r.integer(2, signed=True)]
            d["modelAngles"] = [r.integer(2), r.integer(2), r.integer(2)]
            d["modelZoom"] = r.integer(2)
        elif f & 2:
            d["modelOrigin"] = [r.integer(2, signed=True), r.integer(2, signed=True),
                                r.integer(2, signed=True)]
            d["modelAngles"] = [r.integer(2), r.integer(2), r.integer(2)]
            d["modelZoom"] = r.integer(2, signed=True)
        d["animation"] = bigsmart(r)
        if d["wMode"] != 0:
            d["modelW"] = r.integer(2)
        if d["hMode"] != 0:
            d["modelH"] = r.integer(2)
    elif t == 9:
        d["lineWidth"] = r.integer(1); d["colour"] = r.integer(4); d["lineDir"] = r.integer(1)
    elif t in NATIVE_OPAQUE or t in NATIVE_TEXT:
        if fmt not in (9, 11): raise ValueError("unsupported native widget format")
        if t in NATIVE_OPAQUE:
            d["nativeWidgetBlock"] = r.take(NATIVE_OPAQUE[t]).hex()
        else:
            prefix, suffix = NATIVE_TEXT[t]
            d["nativeWidgetPrefix"] = r.take(prefix).hex()
            if t == 16:
                n = r.integer(4); d["nativeType16Bytes"] = r.take(n).hex()
                m = r.integer(2); d["nativeType16Ints"] = [r.integer(4, signed=True) for _ in range(m)]
                d["nativeType16Middle"] = r.take(TYPE16_MIDDLE).hex()
            d["labelFont"] = label_font(r); d["labelFlag"] = r.integer(1); d["label"] = r.string()
            d["nativeWidgetSuffix"] = r.take(suffix).hex()
    else:
        d["undecodedType"] = True
        d["_consumed"], d["_len"] = r.pos, len(data)
        return d
    # The 950 client reads the option mask as a 32-bit big-endian integer for format >= 6 and
    # as a 24-bit one below that (rs2client.exe 0x14034057f vs 0x1403405be, both writing the
    # same local), so the version extension ends one byte earlier than the first reading of
    # this cache assumed. Total consumption is unchanged; only the split and bit 24 move.
    wide = fmt in (6, 9, 11)
    if gap is None:
        gap = (4 + (8 if t == 0 else 4 if t == 5 else 0)) if fmt == 6 else ((9 if t in (0, 5) else 5) if fmt in (9,11) else 0)
    d["gapBytes"] = data[r.pos:r.pos + gap].hex()
    r.pos += gap
    om = r.integer(4) if wide else r.integer(3); d["optionMask"] = om
    rate = r.integer(1); keys = []
    while rate != 0:
        idx = (rate >> 4) - 1
        rate2 = ((rate << 8) | r.integer(1)) & 0xFFF
        keys.append([idx, rate2, r.integer(1, signed=True), r.integer(1, signed=True)])
        rate = r.integer(1)
    if keys:
        d["optionKeys"] = keys
    d["opBase"] = r.string() or None
    mm = r.integer(1); n, cm = mm & 0xF, mm >> 4
    d["ops"] = [r.string() for _ in range(n)] if n else None
    if cm > 0:
        d["opCursor1"] = [r.integer(1), r.integer(2)]
    if cm > 1:
        d["opCursor2"] = [r.integer(1), r.integer(2)]
    d["pauseText"] = r.string() or None
    d["dragDeadZone"] = r.integer(1); d["dragDeadTime"] = r.integer(1); d["dragRender"] = r.integer(1)
    d["targetVerb"] = r.string() or None
    if (om >> 11) & 0x7F:
        d["targetMask"] = r.integer(2); d["targetOverCursor"] = r.integer(2)
        d["targetLeaveCursor"] = r.integer(2)
    if fmt >= 0:
        d["mouseOverCursor"] = r.integer(2)
        params = {}
        for _ in range(r.integer(1)):
            k = r.integer(3); params[k] = r.integer(4, signed=True)
        for _ in range(r.integer(1)):
            k = r.integer(3); r.integer(1); params[k] = r.string()
        if params:
            d["params"] = params
    for name in ((HOOKS4[:10]+HOOKS4[11:]) if fmt < 0 else HOOKS4+(["unknown21", "unknown22", "unknown23", "unknown24"] if fmt in (9,11) else ["unknown21", "unknown22", "unknown23"] if fmt == 6 else [])):
        c = r.integer(1)
        if c:
            args = []
            for _ in range(c):
                k = r.integer(1)
                if k not in (0,1): raise ValueError("bad hook argument")
                args.append(r.integer(4, signed=True) if k == 0 else r.string())
            d[name] = args
    for name in LISTS4:
        c = r.integer(1)
        if c:
            d[name] = [r.integer(4, signed=True) for _ in range(c)]
    d["_consumed"], d["_len"] = r.pos, len(data)
    return d


def safe_decode(raw):
    try:
        return decode(raw), None
    except (ValueError, IndexError) as ex:
        return {"format": raw[0] if raw[0] != 255 else -1, "type": raw[1] & 0x7f, "_consumed": -1, "_len": len(raw)}, str(ex)


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--cache",type=Path,default=DEFAULT_CACHE)
    parser.add_argument("--scripts-evidence",type=Path,default=None,help="ui-scripts evidence JSON supplying the opcode map (default: reports/ then protocol-analysis/)")
    parser.add_argument("--output",type=Path)
    args=parser.parse_args()
    cs.cache.FLAT = args.cache; cs.cache.archive.cache_clear(); cs.cache.reference.cache_clear()
    coverage=collections.Counter();remaining=collections.Counter();fixtures={};complete=0;total=0;errors=collections.Counter()
    selected={(1458,40),(1457,16),(1265,20),(1477,0),(1433,72),(37,0),(37,20),(641,135),(859,25),(15,0),(15,9),(21,6),(729,8),
              # native widget fixtures (one per layout family, plus hook/list carriers)
              (190,17),(1223,17),(105,225),(1498,6),(1438,18),(590,7),(1475,41),(590,12),(1438,13),(828,6),(1026,3),(1055,11),(280,3),(300,14)}
    quest={}; native=collections.Counter()
    for iface in cs.cache.reference(3):
        for component,raw in archive(3,iface).items():
            total+=1
            row,err=safe_decode(raw)
            exact=row.get("_consumed")==len(raw)
            key="%s:%s"%(row["format"],row["type"])
            coverage[key+":"+("complete" if exact else "unsupported")]+=1
            if not exact:
                remaining[key]+=1
                if err: errors[err.split(" at ")[0]]+=1
            else:complete+=1
            if row["type"] in (11,12,13,15,16) and exact: native[key]+=1
            if (iface,component) in selected or iface==859:
                assert exact,(iface,component,row,err)
                row["sha256"]=hashlib.sha256(raw).hexdigest()
                if (iface,component) in selected:fixtures["%d:%d"%(iface,component)]=row
                if iface==859:quest[str(component)]=row
    assert total==104285,(total,)
    assert fixtures["729:8"]["text"]=="Confirm" and fixtures["729:8"]["ops"]==["Confirm"]
    assert fixtures["729:8"]["optionMask"]==2 and len(fixtures["729:8"]["nativeTextButtonPrefix"])==76
    assert fixtures["1458:40"]["varpTransmit"]==[12219,12219]
    assert fixtures["37:20"]["invTransmit"]==[858]
    assert fixtures["37:0"]["varcTransmit"]==[2224]
    assert fixtures["859:25"]["parent"]==24
    assert fixtures["641:135"]["parent"]==131
    # Native widget layouts: the late record (options, hooks, lists) becomes readable.
    f=fixtures["190:17"]; assert f["type"]==12 and f["label"]=="Show Locked" and f["labelFont"]==-1 and f["labelFlag"]==1 and f["ops"]==["Select"] and f["opCursor1"]==[0,46] and f["onLoad"]==[10642,-2147483645] and f["onMouseRepeat"][1].startswith("Filter quests you cannot start"),f
    f=fixtures["1223:17"]; assert f["type"]==12 and f["label"]=="" and f["ops"]==["Select"],f
    f=fixtures["105:225"]; assert f["type"]==13 and f["labelFont"]==207 and f["label"]=="" and f["ops"]==["Enter Text"] and f["onOp"]==[15029] and f["unknown22"]==[20894,"event_text",-2147483647],f
    f=fixtures["1498:6"]; assert f["type"]==13 and f["labelFont"]==207 and f["unknown22"]==[20646,-2147483647],f
    f=fixtures["1438:18"]; assert f["type"]==16 and len(f["nativeType16Bytes"])==20 and len(f["nativeType16Ints"])==10 and f["labelFont"]==-1 and f["label"]=="" and f["onLoad"]==[3391,-2147483645],f
    f=fixtures["590:7"]; assert f["type"]==16 and f["nativeType16Bytes"]=="" and f["nativeType16Ints"]==[] and f["onLoad"]==[3391,-2147483645] and f["unknown23"][0]==3553,f
    f=fixtures["1475:41"]; assert f["type"]==16 and len(f["nativeType16Ints"])==10 and f["labelFont"]==207 and f["unknown23"]==[20510,-2147483647,-2147483646],f
    f=fixtures["590:12"]; assert f["type"]==15 and f["nativeWidgetBlock"]=="00000000050028002801" and f["onLoad"]==[18270,-2147483645] and f["onVarpTransmit"]==[18271,-2147483645] and f["varpTransmit"]==[461,11456,11471],f
    f=fixtures["1438:13"]; assert f["type"]==15 and f["onLoad"]==[18270,-2147483645],f
    f=fixtures["828:6"]; assert f["type"]==15 and f["nativeWidgetBlock"]=="000027100800b000b001",f
    f=fixtures["1026:3"]; assert f["type"]==11 and f["format"]==9 and f["nativeWidgetBlock"]=="000000000105" and f["onLoad"][0]==16791 and f["ops"] is None,f
    f=fixtures["1055:11"]; assert f["type"]==11 and f["onLoad"][0]==16886,f
    f=fixtures["280:3"]; assert f["type"]==11 and f["format"]==9 and f["nativeWidgetBlock"]=="000000000002",f
    f=fixtures["300:14"]; assert f["type"]==15 and f["format"]==9 and f["nativeWidgetBlock"]=="00000000000001000300",f
    # The extension is five bytes now that the option mask takes the sixth (client-derived).
    for key in ("190:17","105:225","1438:18","590:12","1026:3"):
        assert fixtures[key]["gapBytes"] in ("ffffffff00",) or fixtures[key]["type"] in (12,13,16),fixtures[key]["gapBytes"]
    wide=[k for k,f in fixtures.items() if f.get("optionMask",0)>0xffffff]
    assert fixtures["1438:18"]["optionMask"]>0xffffff and fixtures["1438:18"]["type"]==16,(wide,)
    assert complete==104285 and not remaining,(complete,dict(remaining),dict(errors))
    evidence=args.scripts_evidence
    if evidence is None:
        for candidate in (HERE.parent/"reports/ui-scripts-950-evidence.json", PROJECT/"protocol-analysis/ui-scripts-950-evidence.json"):
            if candidate.is_file(): evidence=candidate; break
    scripts=json.loads(evidence.read_text())
    inverse={int(v["opcode950"],16):int(k,16) for k,v in scripts["opcodeMap947to950"].items()}
    widths950={int(k,16):v["width"] for k,v in scripts.get("opcodeWidths950",{}).items()}
    data=archive(12,6793)[0];ins,tail=cs.decode(data,inverse,widths950)
    assert len(ins)==159
    result=dict(total=total,complete=complete,partial=total-complete,coverage=dict(sorted(coverage.items())),remaining=dict(remaining),
                nativeWidgetTypes=dict(sorted(native.items())),
                nativeWidgetLayouts=dict(opaqueBlockBytes=NATIVE_OPAQUE,textBearing={str(k):dict(prefix=v[0],suffix=v[1]) for k,v in NATIVE_TEXT.items()},type16Middle=TYPE16_MIDDLE,
                    method="unique tail-consumption split per record; constant per type; label length moves the split; type 16 counts n (bytes) and m (ints) explain the 194/244 records"),
                fixtures=fixtures,questCompletion859=quest,script6793=dict(instructions=len(ins),sha256=hashlib.sha256(data).hexdigest(),scriptsEvidence=str(evidence)),
                opaqueFields="Prefix, aspect and native widget bytes are preserved without asserting rendering semantics; label font/flag/text are decoded because their encoding (bigsmart, byte, NUL string) moves the record boundary.")
    if args.output:args.output.write_text(json.dumps(result,indent=2)+"\n",encoding="utf-8")
    print("PASS total=%d exact=%d partial=%d; native widgets=%s; script6793=159; remaining=%s"%(total,complete,total-complete,dict(native),dict(remaining)))

if __name__=="__main__":main()
