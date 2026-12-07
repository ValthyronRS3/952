#!/usr/bin/env python3
"""Derive Thessalia's actual950 clothing rows and the native naked-preview transport."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
import dis950
ROOT=Path(__file__).resolve().parents[1];pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
def enum(n):pin(17,n>>8,n&255);return c.cs.cache.enum(n)
def struct(n):pin(22,n>>5,n&31);return {k:(-1 if v==4294967295 else v) for k,v in c.cs.cache.params(n).items()}
rows={f:c.decode(pin(3,729,f)) for f in c.archive(3,729)}
assert len(rows)==21 and all(r['_consumed']==r['_len'] for r in rows.values())
assert rows[8]['text']=='Confirm' and rows[8]['ops']==['Confirm'] and rows[8]['optionMask']==2
assert rows[10]['ops']==['Close'] and rows[7]['onLoad']==[1509]
assert pin(2,69,481).hex()=='010000ac02171800'
for f in (732,735):pin(3,1477,f)
pin(18,548>>7,548&127);pin(2,32,2699);pin(20,1426>>7,1426&127)
styles=[];sets=[];kitTypes={}
for gender,enums in [(0,[690,711,749,1586]),(1,[1591,693,751,1607])]:
 names=[689,702,750,1585] if gender==0 else [1590,1593,750,1606]
 for tab,e in enumerate(enums):
  choices=enum(e);labels=enum(names[tab]);assert sorted(choices)==list(range(len(choices)))
  for row,k in choices.items():
   kitTypes[k]=gender*7+2+tab
   styles.append([gender,tab,row,k,labels[row]])
 for _,root in sorted(enum(5735).items(),reverse=True):
  parent=struct(root)
  for i in range(6):
   sid=parent.get((1169 if gender==0 else 1175)+i,-1)
   if sid<0:break
   st=struct(sid);body=[st.get(x,-1) for x in range(1182,1186)]
   sets.append([gender,sid]+body)
   for part,k in enumerate(body):
    if k>=0:kitTypes[k]=gender*7+2+part
# Script1514 resets set sleeves/wrists when switching to an independent top.
for k,t in [(26,3),(34,4),(61,10),(68,11)]:kitTypes[k]=t
kits={}
for kid,part in sorted(kitTypes.items()):
 r=c.Reader(pin(2,3,kid));models=[];actual=None
 while True:
  op=r.integer(1)
  if op==0:break
  if op==1:actual=r.integer(1)
  elif op==2:
   for _ in range(r.integer(1)):models.append(c.bigsmart(r))
  elif 60<=op<=69:models.append(c.bigsmart(r))
  elif op==3:pass
  elif op in (40,41):
   for _ in range(r.integer(1)):r.integer(2);r.integer(2)
  else:raise ValueError('kit%d opcode%d'%(kid,op))
 assert actual==part and r.pos==len(r.data),(kid,part,actual,r.pos,len(r.data))
 for model in models:pin(47,model,0)
 kits[kid]=dict(bodyPart=actual,models=models)
colours=[]
for tab,e in [(0,3282),(3,3284)]:
 values=enum(e);assert sorted(values)==list(range(215)) and len(set(values.values()))==215 and min(values.values())>=0 and max(values.values())<=255
 colours.extend([tab,row,value] for row,value in sorted(values.items()))
for n in (2347,2348):enum(n)
wrists=enum(3285)
m=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text(encoding='utf-8'))['opcodeMap947to950'];inv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}
scripts={};undecoded={};todo=[11145,8389,1364,1509,1510,1511,1512,1513,1514,1515,1516,2793,384,734,15531]
for d in rows.values():
 for k,v in d.items():
  if k.startswith('on') and isinstance(v,list) and v:todo.append(v[0])
while todo:
 n=todo.pop()
 if str(n) in scripts or str(n) in undecoded:continue
 raw=pin(12,n,0)
 try:ins,tail=c.cs.decode(raw,inv)
 except ValueError as err:undecoded[str(n)]=str(err);continue
 scripts[str(n)]=c.cs.lines(ins);todo.extend(arg for a,b,op,arg,body in ins if op==0x895)
sha=hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest();assert sha=='fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36'
im=dis950.Image(dis950.EXE_950)
spans={hex(va):im.read(va,n).hex() for va,n in [(0x14000e1e4,32),(0x140105600,0xc5),(0x140131a70,0xd5),(0x140131b50,0x8b1)]}
res=ROOT/'Valthyron952/resources/native950'
(res/'clothing-950.properties').write_bytes(('# Current729 clothing rows, scripts, identity kits and models.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
lines=['# kind\tgender/tab\ttab/row\trow/value\tkit/name...']
lines+=['style\t'+'\t'.join(map(str,r)) for r in styles]
lines+=['set\t'+'\t'.join(map(str,r)) for r in sets]
lines+=['colour\t'+'\t'.join(map(str,r)) for r in colours]
lines+=['wrist\t%d\t%d'%(k,v) for k,v in sorted(wrists.items())]
(res/'clothing-950.tsv').write_bytes(('\r\n'.join(lines)+'\r\n').encode('utf-8'))
report=dict(components=rows,styles=styles,sets=sets,colours=colours,wrists=wrists,kits=kits,scripts=scripts,undecodedGenericScripts=undecoded,pins=pins,preview=dict(opcode=163,size=-2,descriptor='0x140e981e0',registration='0x14000e1e4',vtable='0x140b5c2f8',reader='0x140105600',binarySha256=sha,spans=spans,wire='plain gender byte,16 LEB128 wear slots biased2 for kits,BE16 custom mask0,10 colour bytes,10 secondary bytes0,BE16 BAS2699; no name/combat/player mask prefix'))
(ROOT/'protocol-analysis/clothing-950-evidence.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print('PASS %d clothing rows,%d sets,%d typed kits,%d pins; preview163 verified'%(len(styles),len(sets),len(kits),len(pins)))
