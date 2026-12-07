#!/usr/bin/env python3
"""Independent read-only 950 component boundary/field audit.

Derived from the prior independent chatbox verifier, correcting the hook/list split
using ORBS_AND_VARS trigger evidence and actual nonempty trigger fixtures. The new
version-6 widths and aspect-mode header position are checked over their whole cache
families. Opaque extension bytes are preserved; no rendering semantics are inferred.
Only --output writes a derived report. Java's decoder is not used by this oracle.
"""
import argparse, collections, hashlib, json, sys
from pathlib import Path
sys.dont_write_bytecode = True
import verify_950_ui_scripts as cs
ROOT = Path(__file__).resolve().parents[1]
cs.cache.FLAT = ROOT / "cache"
archive = cs.cache.archive

class Reader(cs.cache.Reader):
    def integer(self, width=4, signed=False):
        if self.pos < 0 or self.pos + width > len(self.data):
            raise ValueError("truncated field at %d" % self.pos)
        return super().integer(width, signed)

HOOKS11 = ["onLoad", "onMouseOver", "onMouseLeave", "onTargetLeave", "onTargetEnter",
           "onVarpTransmit", "onInvTransmit", "onStatTransmit", "onTimer", "onOp",
           "onUseOnObj", "onMouseRepeat", "onClick", "onClickRepeat", "onRelease",
           "onHold", "onDrag", "onDragComplete", "onScrollWheel", "onVarcTransmit",
           "onVarcstrTransmit", "onHookX"]
HOOKS4 = HOOKS11[:21]
LISTS11 = ["varpTransmit", "invTransmit", "statTransmit", "varcTransmit",
           "varcstrTransmit", "listF", "listG", "listH"]
LISTS4 = LISTS11[:5]


def bigsmart(r):
    return (r.integer(4) & 0x7fffffff) if (r.data[r.pos] & 128) else r.integer(2)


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
    else:
        d["undecodedType"] = True
        d["_consumed"], d["_len"] = r.pos, len(data)
        return d
    if gap is None:
        gap = (5 + (8 if t == 0 else 4 if t == 5 else 0)) if fmt == 6 else ((10 if t in (0, 5) else 6) if fmt in (9,11) else 0)
    d["gapBytes"] = data[r.pos:r.pos + gap].hex()
    r.pos += gap
    om = r.integer(3); d["optionMask"] = om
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


def main():
    parser=argparse.ArgumentParser();parser.add_argument("--output",type=Path);args=parser.parse_args()
    coverage=collections.Counter();remaining=collections.Counter();fixtures={};complete=0;total=0
    selected={(1458,40),(1457,16),(1265,20),(1477,0),(1433,72),(37,0),(37,20),(641,135),(859,25),(15,0),(15,9),(21,6),(729,8)}
    quest={}
    for iface in cs.cache.reference(3):
        for component,raw in archive(3,iface).items():
            total+=1
            row=decode(raw)
            exact=row.get("_consumed")==len(raw)
            key="%s:%s"%(row["format"],row["type"])
            coverage[key+":"+("complete" if exact else "unsupported")]+=1
            if not exact:remaining[key]+=1
            else:complete+=1
            if (iface,component) in selected or iface==859:
                assert exact,(iface,component,row)
                row["sha256"]=hashlib.sha256(raw).hexdigest()
                if (iface,component) in selected:fixtures["%d:%d"%(iface,component)]=row
                if iface==859:quest[str(component)]=row
    assert total==104285 and complete==104142,(total,complete)
    assert fixtures["729:8"]["text"]=="Confirm" and fixtures["729:8"]["ops"]==["Confirm"]
    assert fixtures["729:8"]["optionMask"]==2 and len(fixtures["729:8"]["nativeTextButtonPrefix"])==76
    assert fixtures["1458:40"]["varpTransmit"]==[12219,12219]
    assert fixtures["37:20"]["invTransmit"]==[858]
    assert fixtures["37:0"]["varcTransmit"]==[2224]
    assert fixtures["859:25"]["parent"]==24
    assert fixtures["641:135"]["parent"]==131
    inverse={int(v["opcode950"],16):int(k,16) for k,v in json.loads((ROOT/"protocol-analysis/ui-scripts-950-evidence.json").read_text())["opcodeMap947to950"].items()}
    data=archive(12,6793)[0];ins,tail=cs.decode(data,inverse)
    assert len(ins)==159
    result=dict(total=total,complete=complete,partial=total-complete,coverage=dict(sorted(coverage.items())),remaining=dict(remaining),fixtures=fixtures,
                questCompletion859=quest,script6793=dict(instructions=len(ins),sha256=hashlib.sha256(data).hexdigest()),
                opaqueFields="Prefix and aspect bytes are preserved without asserting rendering semantics.")
    if args.output:args.output.write_text(json.dumps(result,indent=2)+"\n",encoding="utf-8")
    print("PASS total=%d exact=%d partial=%d; script6793=159; remaining=%s"%(total,complete,total-complete,dict(remaining)))

if __name__=="__main__":main()
