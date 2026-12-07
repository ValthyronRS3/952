#!/usr/bin/env python3
"""Pin actual950 Hairdresser/Appearance catalogue; derive basic choices only."""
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
components={i:c.decode(pin(3,1311,i)) for i in c.archive(3,1311)}
assert len(components)==698 and all(x['_consumed']==x['_len'] for x in components.values())
assert components[655]['onLoad']==[6455,1]
assert components[478]['ops']==['Select'] and components[481]['text']=='Apply'
assert components[487]['ops']==['Select'] and components[490]['text']=='Revert'
npc=pin(18,598>>7,598&127);assert b'\x1eTalk to\x00\x20Hair-cut\x00' in npc
nav=struct(21152);assert nav[3455]=='Appearance' and nav[3456]==1311
assert enum(5958)[1]==5989 and enum(5959)[1]==5972
labels=enum(5972);assert labels=={22:'All',1:'Hairstyles',2:'Legacy Hairstyles',3:'Beards',4:'Legacy Beards'}
parents=enum(5961);headers=enum(5960)
categoryHeaders={category:headers[category] for category in [1,2,3,4,22]}
assert categoryHeaders=={1:(1311<<16)|148,2:(1311<<16)|149,3:(1311<<16)|150,4:(1311<<16)|151,22:(1311<<16)|169}
for component in [148,149,150,151,169]:assert components[component]['ops']==['Select'] and components[component]['optionMask']==2
assert components[140]['onOp']==[15000] and components[143]['onOp']==[15005]
hair={0:enum(2338),1:enum(2341)};beards=enum(703);beardnames=enum(2340)
allrows=[];basic=[];kitTypes={}
for ordinal,sid in sorted(enum(5989).items()):
 p=struct(sid);assert p[2531]==1
 allrows.append(dict(ordinal=ordinal,slotRange=[ordinal*3,ordinal*3+2],structure=sid,params=p))
 # The original plain definitions have exactly these three parameters. All
 # token/store/seasonal/gender-specific overrides are deliberately excluded.
 if set(p)!={2531,2532,2772}:continue
 cat=p[2532];logical=p[2772]
 for gender in [0,1]:
  if cat in [1,2]:
   if logical not in hair[gender]:continue
   detail=struct(hair[gender][logical]);kit=detail[788];name=detail[792];part=gender*7
  elif cat==3 and gender==0:kit=beards[logical];name=beardnames[logical];part=1
  else:continue
  basic.append([gender,cat,ordinal,kit,logical,sid,name]);kitTypes[kit]=part
assert len(basic)==95
colours=enum(2345);names=enum(2344);enum(2343);assert sorted(colours)==list(range(25)) and len(set(colours.values()))==25
kits={}
for kid,part in sorted(kitTypes.items()):
 r=c.Reader(pin(2,3,kid));models=[];actual=None
 while True:
  op=r.integer(1)
  if not op:break
  if op==1:actual=r.integer(1)
  elif op==2:
   for _ in range(r.integer(1)):models.append(c.bigsmart(r))
  elif 60<=op<=69:models.append(c.bigsmart(r))
  elif op==3:pass
  elif op in (40,41):
   for _ in range(r.integer(1)):r.integer(2);r.integer(2)
  else:raise ValueError('kit%d opcode%d'%(kid,op))
 assert actual==part and r.pos==len(r.data),(kid,part,actual)
 for model in models:pin(47,model,0)
 kits[kid]=dict(bodyPart=actual,models=models)
for bit in [673,674,678,687,688,40127,34341]:pin(2,69,bit)
for n in [2531,2532,2772,1947,2547,4742,4743,6350,6351,788,792]:pin(2,11,n)
m=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text(encoding='utf-8'))['opcodeMap947to950'];inv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}
# Native registration proves this otherwise-unmapped operation is the player
# head model callback; its one-byte operand is checked against full CS2 bounds.
inv[0x582]=0xfff0;c.cs.NAMES[0xfff0]='950_player_head'
scripts={};undecoded={}
for sid in [6455,6443,3503,6462,6458,6873,6874,6875,6876,6877,6878,6879,6880,6881,7487,7488,7489,7490,7491,7492,7493,7494,6465,6466,6470,6472,6473,6480,6481,6488,6489,7388,10650,10993,13100,13101,1517,6454,8389,1364,15000,15001,15002,15003,15004,15005,9833,13118,7203]:
 raw=pin(12,sid,0)
 try:ins,tail=c.cs.decode(raw,inv);scripts[sid]=c.cs.lines(ins)
 except Exception as e:undecoded[sid]=str(e)
assert not undecoded,undecoded
assert scripts[7492]==['035e iload        0','0895 gosub        10993','0495 return       0']
assert scripts[6465][223:228]==['0511 push         (0, 7492)','035e iload        1',"0511 push         (2, 'i')",'035e iload        3','07f2              0']
assert scripts[6455][51:55]==['0511 push         (0, -1)','0195 setvar       34245376','0511 push         (0, 22)','0895 gosub        10993']
assert scripts[15000]==['0895 gosub        15001','0495 return       0']
for sid in [15001,15004]:assert '0895 gosub        7494' in scripts[sid] and '0895 gosub        7491' in scripts[sid]
assert '01ca getvar       35291648' in scripts[10993]
# 6466 pads3 children toward ordinal*3, then creates only background+text.
# Native child-next returns the first unused child, not a rounded row index.
row=scripts[6466]
assert [i for i,line in enumerate(row) if line.startswith('0691 ')]==[120,126,132,238,461]
assert row[76:79]==['035e iload        7','07b2              0','0592 istore       8']
assert row[110:113]==['0511 push         (0, 3)','051e multiply     0','0592 istore       10']
assert row[133:138]==['035e iload        8','0511 push         (0, 3)','001d add          0','0592 istore       8','0713 branch       -25']
assert row[235:239]==['035e iload        7','0511 push         (0, 5)','035e iload        8','0691              0']
assert row[456:462]==['035e iload        7','0511 push         (0, 4)','035e iload        8','0511 push         (0, 1)','001d add          0','0691              0']
assert row[279:282]==['0511 push         (0, 1)',"0511 push         (2, 'Preview')",'083c              0']
assert scripts[10993].index('0895 gosub        7494')<scripts[10993].index('0895 gosub        7491')
assert [r['ordinal'] for r in allrows]==list(range(153)) and len({r['structure'] for r in allrows})==153
assert all(r['params'][2531]==1 for r in allrows)
slotCases=0
for ordinal in range(153):
 starts=[0]+[3*previous+offset+2 for previous in range(ordinal) for offset in range(3)]
 for first in starts:
  slot=first
  while slot<3*ordinal:slot+=3
  assert 3*ordinal<=slot<=3*ordinal+2 and slot//3==ordinal
  slotCases+=1
first=0;basicSlots=[]
for ordinal in range(7):
 while first<ordinal*3:first+=3
 basicSlots.append(first);first+=2
assert basicSlots==[0,5,7,9,14,16,18]
# Execute the actual6481 selection script against cache-derived filtered/full beard rows.
# This is an independent client-script oracle, not the Java selection implementation.
selectIns,_=c.cs.decode(c.archive(12,6481)[0],inv)
selectProgram=[(op,arg) for _,_,op,arg,_ in selectIns]
assert scripts[7491][279:282]==['01ca getvar       34057216','01ca getvar       34057472','0895 gosub        6481']
assert all(1965 not in v.get('varcTransmit',[]) for v in components.values())
def list_children(rows):
 children={};first=0
 for row in rows:
  while first<row[2]*3:
   for offset in range(3):children[first+offset]=dict(ordinal=-1,role='padding',parent=parents[3],hidden=False)
   first+=3
  children[first]=dict(ordinal=row[2],role='background',parent=parents[3],hidden=False)
  children[first+1]=dict(ordinal=row[2],role='label',parent=parents[3],hidden=False)
  first+=2
 return children

def replay_selection(component,child,children):
 stack=[];locals_={0:component,1:child};vars_={2699:3};active=None;hidden=False;positioned=None;pc=0;steps=0
 while pc<len(selectProgram):
  steps+=1;assert steps<128
  op,arg=selectProgram[pc]
  if op==0x35e:stack.append(locals_[arg])
  elif op==0x511:stack.append(arg[1])
  elif op==0x592:locals_[arg]=stack.pop()
  elif op==0x195:vars_[(arg>>8)&65535]=stack.pop()
  elif op==0x1ca:stack.append(vars_[(arg>>8)&65535])
  elif op==0x647:
   b=stack.pop();a=stack.pop()
   if a==b:pc+=arg
  elif op==0x713:pc+=arg
  elif op==0x495:break
  elif op==0x109:
   slot=stack.pop();parent=stack.pop();active=children.get(slot) if parent==parents[3] and (slot&0xffffffff)<=0xfaff else None
   stack.append(int(active is not None))
  elif op==0x4ed:stack.append(active['parent'])
  elif op==0x67c:
   key=stack.pop();enumid=stack.pop();stack.pop();stack.pop();assert enumid==5961;stack.append(parents[key])
  elif op==0xe4:
   target=stack.pop();value=stack.pop();assert target==(1311<<16)|196;hidden=bool(value)
  elif op in (0x6dc,0x605):stack.append(127 if op==0x6dc else 26)
  elif op in (0x120,0x1e2):stack.append(0)
  elif op==0x166:stack.pop();stack.append(0)
  elif op==0x1d:stack.append(stack.pop()+stack.pop())
  elif op in (0x55,0x7c5):
   for _ in range(5):stack.pop()
   if op==0x7c5:positioned=dict(active)
  elif op==0x4bf:stack.append(int(active['hidden']))
  else:raise AssertionError('Unexpected6481 operation '+hex(op))
  pc+=1
 return dict(hidden=hidden,positioned=positioned,retained=vars_)
beardRows=[r for r in basic if r[0]==0 and r[1]==3]
filteredBeards=list_children([r for r in beardRows if 'long' in r[6].lower()]);fullBeards=list_children(beardRows)
assert filteredBeards[423]['ordinal']==141 and filteredBeards[423]['role']=='background'
assert fullBeards[423]['ordinal']==140 and fullBeards[423]['role']=='label'
staleOutline=replay_selection(parents[3],423,fullBeards)
assert not staleOutline['hidden'] and staleOutline['positioned']['ordinal']==140
releasedOutline=replay_selection(parents[3],-1,fullBeards)
assert releasedOutline['hidden'] and releasedOutline['positioned'] is None
# Clearing the parent instead would return early and leave the old visible rectangle behind.
assert not replay_selection(-1,-1,fullBeards)['hidden']
selectionProof=dict(script=6481,replay=7491,retainedComponentVarc=1964,retainedChildVarc=1965,invalidChild=-1,
 filtered=dict(style='Long beard',ordinal=141,slot=423),cleared=dict(ordinal=140,slot=423,role='Medium beard label'),
 oldReplay=staleOutline,correctedReplay=releasedOutline,behavior='Preserve current outline; clear it on any list rebuild instead of replaying a stale child; model and pending style remain unchanged')
im=dis950.Image(dis950.EXE_950);binary=hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest()
assert binary=='fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36'
spans={hex(va):im.read(va,n).hex() for va,n in [(0x14003f4c1,0x60),(0x1401e35c0,0x5a),(0x1401d2760,0xff),(0x140105600,0xc5)]}
assert im.read(0x1401f55c6,7).hex()=='33d2e893780700'
slotNative={hex(va):im.read(va,n).hex() for va,n in [(0x1401f55b8,0x52),(0x14026d000,0xa8),(0x14026d0c5,0x90)]}
slotProof=dict(mode=1,range='ordinal*3 .. ordinal*3+2 inclusive',decode='slot // 3',paddingChildren=3,rowChildren=2,firstCategorySlots=basicSlots,orderedPredecessorCases=slotCases,nativeFirstUnusedChild='0x1401f5520 -> 0x14026ce60',nativeSpans=slotNative)
assert m['0x109']['opcode950']=='0x60b'
assert im.read(0x1401f5b96,7).hex()=='4181f9fffa0000'
selectionProof['nativeFind']=dict(registration='0x140056a76',callback='0x1401f5b70',unsignedMaxChild=0xfaff,spans={hex(va):im.read(va,n).hex() for va,n in [(0x140056a76,0x1f),(0x1401f5b70,0xa4)]})
res=ROOT/'Valthyron952/resources/native950'
(res/'hairdresser-950.properties').write_bytes(('# Actual950 Hairdresser Appearance1311 assets.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
lines=['# kind\tgender\tcategory\tcatalogue ordinal\tkit\tlogical style\tstructure\tname']
lines+=['style\t'+'\t'.join(map(str,r)) for r in basic]
lines+=['colour\t%d\t%d\t%s'%(i,v,names[i]) for i,v in sorted(colours.items())]
(res/'hairdresser-950.tsv').write_bytes(('\r\n'.join(lines)+'\r\n').encode('utf-8'))
evidence=dict(selectionRebuildProof=selectionProof,categoryHeaderComponents=categoryHeaders,categorySwitch=dict(script=7492,body=10993,slots=[-1,0],selectedVarc=2699,initialCategory=22),search=dict(component=140,clearComponent=143,onOp=15000,clearScript=15005,pollScript=15004,storedQueryVarc=6786,ownership="client-local; do not replay text-input hooks"),styleSlotProof=slotProof,interface=1311,npc=598,npcOption=3,modeVarbit=673,modeValue=1,categoryLabels=labels,categoryItemParents=parents,components=components,catalogue=allrows,basic=basic,colours=colours,kits=kits,scripts=scripts,pins=pins,nativeHead=dict(opcode950='0582',registration='0x14003f4c4',callback='0x1401e35c0',implementation='0x1401d2760',semantics='model type3; local preview player identity at context+19fa8, same owner used by packet163',binarySha256=binary,spans=spans))
(ROOT/'protocol-analysis/hairdresser-950-evidence.json').write_bytes((json.dumps(evidence,indent=2).replace('\n','\r\n')+'\r\n').encode('utf-8'))
print('PASS Hairdresser proof: %d components, %d catalogue entries, %d basic rows, %d palette rows, %d pins; head callback verified'%(len(components),len(allrows),len(basic),len(colours),len(pins)))
print('PASS Hairdresser dynamic slot proof: %d ordered predecessor/filter cases; category slots %s'%(slotCases,basicSlots))
print('PASS Hairdresser selection replay: filteredLong423 becomes Mediumlabel; child-1 hides rebuilt outline without changing the model')
