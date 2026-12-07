#!/usr/bin/env python3
"""Pin the actual 950 quest-completion scroll and authored Continue-button call graph."""
import hashlib, json, sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as components
import verify_950_ui_scripts as cs
ROOT=Path(__file__).resolve().parents[1]
PINS={}
def pin(index,group,file):
    raw=cs.cache.archive(index,group)[file]
    PINS["%d.%d.%d"%(index,group,file)]=hashlib.sha256(raw).hexdigest()
    return raw
mapping=json.loads((ROOT/"protocol-analysis/ui-scripts-950-evidence.json").read_text())["opcodeMap947to950"]
inverse={int(v["opcode950"],16):int(k,16) for k,v in mapping.items()}
rows={}
for file in cs.cache.archive(3,859):
    raw=pin(3,859,file);row=components.decode(raw)
    assert row["_consumed"]==len(raw)
    rows[str(file)]=row
assert len(rows)==45 and rows["32"]["text"]=="Quest Complete!"
assert rows["39"]["ops"]==["Close"] and rows["44"]["ops"]==["Continue"]
assert rows["39"]["optionMask"]==2 and rows["44"]["optionMask"]==2
assert rows["15"]["onLoad"]==[15493,56295467,56295468,28557,"Continue",1,1,32]
for file in (732,735):pin(3,1477,file)
for sid in (1364,11145,8389,44):pin(12,sid,0)
seen=set();todo=[15493];scripts={}
while todo:
    sid=todo.pop()
    if sid in seen:continue
    seen.add(sid);raw=pin(12,sid,0);ins,tail=cs.decode(raw,inverse)
    scripts[str(sid)]=cs.lines(ins)
    todo.extend(arg for a,b,op,arg,body in ins if op==0x895 and arg not in seen)
assert len(seen)==16
resource=ROOT/"Valthyron952/resources/native950/quest-completion-950.properties"
resource.write_bytes(("# Paired950 quest-completion scroll, central host and authored Continue scripts.\r\n"+"".join(k+"="+v+"\r\n" for k,v in sorted(PINS.items()))).encode("ascii"))
report=dict(interface=859,components=rows,buttonScriptClosure=sorted(seen),scripts=scripts,pins=PINS,
    mounting="Central host1477:735/wrapper732; own870x500 authored root requires870x516 wrapper. Existing native central mount, width scripts and packet encodings reused.",
    controls="39Close and44Continue are static op1 controls with authored mask2; they emit normal950IF_BUTTON1 opcode18, item=-1, slot=-1.",
    content="Write questtitle11 and rewardstext20; hide Davendale crest9. This helper never grants or changes rewards.")
(ROOT/"protocol-analysis/quest-completion-950-evidence.json").write_text(json.dumps(report,indent=2)+"\n",encoding="utf-8")
print("PASS45 fully-decoded components;16 authored-button scripts;",len(PINS),"pins")
