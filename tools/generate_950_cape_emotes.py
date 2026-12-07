#!/usr/bin/env python3
"""Derive ordinary Cape emotes from authored legacy roles and exact current definitions."""
import hashlib,json,re,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
import generate_950_npc_combat_animations as a
ROOT=Path(__file__).resolve().parents[1];old=a.v.Packed(ROOT.parent/'Valthyron-PS/data/cache');pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
source=(ROOT/'Valthyron952/game/com/rs/game/player/EmotesManager.java').read_text(encoding='utf-8')
start=source.index('} else if (slotId == 39)');end=source.index('case 9813:',start)
authored={};declined=[]
for block in re.split(r'\bbreak;',source[start:end]):
 ids=list(map(int,re.findall(r'case (\d+):',block)))
 seqs=list(map(int,re.findall(r'new Animation\((\d+)\)',block)))
 gfxs=list(map(int,re.findall(r'new Graphics\((\d+)\)',block)))
 if not ids or len(seqs)!=1 or len(gfxs)!=1:continue
 for item in ids:authored[item]=(seqs[0],gfxs[0])
rows=[];families={}
for line in (ROOT/'Valthyron952/resources/native950/hooded-capes-950.tsv').read_text().splitlines():
 if not line or line.startswith('#'):continue
 f=line.split('\t');cape,hooded=int(f[1]),int(f[2]);candidate=authored.get(cape)
 if candidate is None:declined.append(dict(cape=cape,reason='No single authored animation/effect pair'));continue
 seq,effect=candidate;raw=c.archive(20,seq>>7)[seq&127]
 if raw!=old.archive(20,seq>>7).get(seq&127):declined.append(dict(cape=cape,reason='Changed authored player sequence'));continue
 raw=pin(21,effect>>8,effect&255)
 assert raw==old.archive(21,effect>>8)[effect&255]
 r=c.Reader(raw);deps={}
 for _ in range(2):
  op=r.integer(1);assert op in (1,2);deps[op]=c.bigsmart(r)
 effectseq,model=deps[2],deps[1]
 raw=pin(20,effectseq>>7,effectseq&127);assert raw==old.archive(20,effectseq>>7)[effectseq&127]
 modelraw=pin(47,model,0);playerraw=pin(20,seq>>7,seq&127)
 duration=a.sequence(playerraw)['durationCycles']*10;assert duration>=600
 families[seq]=dict(playerSequence=seq,effect=effect,effectSequence=effectseq,model=model,durationMillis=duration,
                   identicalPlayerSequence=True,identicalEffect=True,identicalEffectSequence=True,
                   identicalModel=old.archive(47,model).get(0)==modelraw)
 for item in (cape,hooded):
  pin(19,item>>8,item&255);rows.append(dict(item=item,sourceCape=cape,sequence=seq,effect=effect,durationMillis=duration,name=f[6] if item==hooded else f[6][7:]))
assert len(rows)==96 and len(families)==24,(len(rows),len(families))
pin(17,3874>>8,3874&255);pin(22,1855>>5,1855&31)
assert c.cs.cache.enum(3874)[37]==1855 and c.cs.cache.params(1855)[1419]=='Cape'
m=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950'];inv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}
scripts={}
for sid in (7990,4717,4718):
 ins,tail=c.cs.decode(pin(12,sid,0),inv);scripts[str(sid)]=c.cs.lines(ins)
 if sid==4718:
  r=c.Reader(tail);r.pos=16;assert r.integer(1)==1
  switch={r.integer(4,True):r.integer(4,True) for _ in range(r.integer(2))};target=2+switch[1855]
  assert ins[target][2:4]==(0x30,1179<<8)
  assert ins[target+1][3]==(0,0) and ins[target+4][3]==(0,0) and ins[target+5][2]==0x495
assert '0511 push         (0, 461)' in scripts['7990']
# Current1179 is varp461 bit8, not the old engine's varp313 and not the locked sprite6563.
assert pin(2,69,1179).hex()=='010001cd02080800';pin(2,60,461)
resources=ROOT/'Valthyron952/resources/native950'
(resources/'cape-emotes-950.properties').write_bytes(('# Current Cape row37 and24 ordinary skill families.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
(resources/'cape-emotes-950.tsv').write_bytes(('# item\tsourceCape\tsequence\teffect\tdurationMillis\r\n'+''.join('%d\t%d\t%d\t%d\t%d\r\n'%(r['item'],r['sourceCape'],r['sequence'],r['effect'],r['durationMillis']) for r in rows)).encode())
report=dict(rows=rows,families=list(families.values()),declined=declined,pins=pins,scripts=scripts,
 unlock='4718 switch1855 -> instruction89 ->varbit1179, varp461 bit8;7990 watches461.',
 role='LegacyEmotesManager authored ordinary cape role + raw player/effect/effect-sequence equality910/950; current normal/hooded families come from paired hooded-capes table and runtimeparam277 identity.',
 scope='24 ordinary skill families,96 worn identities. Base99 requirement and equipped-cape identity. No permanent event/paid unlocks. Changed Construction sequence, multi-stage Dungeoneering, Divination/Archaeology/Necromancy and nonordinary capes remain unavailable. Effect models are current-byte pinned; equality of definitions is not a render test.')
(ROOT/'protocol-analysis/cape-emotes-950-evidence.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print('PASS24skill families/96cape identities;%dpins;unlock1179=>461bit8'%len(pins))
