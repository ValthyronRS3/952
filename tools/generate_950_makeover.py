#!/usr/bin/env python3
"""Read-only proof for the current Makeover Mage's standard appearance controls."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
ROOT=Path(__file__).resolve().parents[1];pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
rows={}
for f in c.archive(3,900):
 raw=pin(3,900,f);d=c.decode(raw);assert d['_consumed']==len(raw);rows[str(f)]=d
assert len(rows)==74
skin=[9,8,7,0,1,2,3,4,5,6,10,11]
for i,value in enumerate(skin):assert rows[str(i+20)]['onOp']==[2379,-2147483644,-2147483645,(900<<16)|32,value]
for file,gender in ((8,1),(10,1),(13,0),(16,0)):
 assert rows[str(file)]['onOp']==[2376,-2147483644,gender,(900<<16)|13,(900<<16)|8]
assert rows['45']['ops']==['Select'] and rows['48']['text']=='Confirm'
assert rows['73']['ops']==['Close']
assert pin(2,69,485).hex()=='010000ac02000000'
assert pin(2,69,486).hex()=='010000ac02010600'
for npc in (599,2676,11701,11702):pin(18,npc>>7,npc&127)
kits={}
for gender,ids in ((0,[3,14,18,26,34,38,42]),(1,[48,-1,57,65,68,77,80])):
 for part,kid in enumerate(ids):
  if kid<0:continue
  r=c.Reader(pin(2,3,kid));models=[]
  while True:
   op=r.integer(1)
   if op==0:break
   if op==1:assert r.integer(1)==gender*7+part
   elif op==2:
    for _ in range(r.integer(1)):models.append(r.integer(4)&0x7fffffff if r.data[r.pos]&128 else r.integer(2))
   elif 60<=op<=69:models.append(r.integer(4)&0x7fffffff if r.data[r.pos]&128 else r.integer(2))
   else:raise ValueError('Unexpected kit opcode'+str(op))
  assert r.pos==len(r.data)
  for model in models:pin(47,model,0)
  kits[str(kid)]=dict(bodyPart=gender*7+part,models=models)
for f in (732,735):pin(3,1477,f)
m=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950'];inv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}
seen=set();todo=[11145,8389,1364];scripts={};undecoded={}
for row in rows.values():
 for key,v in row.items():
  if key.startswith('on') and isinstance(v,list) and v and isinstance(v[0],int):todo.append(v[0])
while todo:
 sid=todo.pop()
 if sid in seen:continue
 seen.add(sid);raw=pin(12,sid,0)
 try:ins,tail=c.cs.decode(raw,inv)
 except ValueError as error:undecoded[str(sid)]=str(error);continue
 scripts[str(sid)]=c.cs.lines(ins)
 todo.extend(arg for a,b,op,arg,body in ins if op==0x895 and arg not in seen)
(ROOT/'Valthyron952/resources/native950/makeover-950.properties').write_bytes(('# Authored900 controls, standard body kits, models and script closure.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
report=dict(interface=900,components=rows,kits=kits,skinByComponent={str(i+20):v for i,v in enumerate(skin)},scripts=scripts,undecodedScriptBoundaries=undecoded,pins=pins,
 notes='Standard gender+skin only. Preview vars485/486 live in172 bit0/bits1..6. Root1477 central host735/wrapper732. Confirm45 commits; Close73 cancels. Existing Falador population has NPC2676 at2916,3323. Kit identity/model presence proved from cache; rendering remains a real-client check.')
(ROOT/'protocol-analysis/makeover-950-evidence.json').write_text(json.dumps(report,indent=2)+'\n')
print('Unmapped generic-script boundaries:',undecoded)
print('PASS74 exact components;12 standard skin controls;13 typed default kits; %d scripts; %d pins'%(len(scripts),len(pins)))
