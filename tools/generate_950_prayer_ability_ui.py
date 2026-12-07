#!/usr/bin/env python3
"""Pin current prayer dynamic children and the first supported defensive ability."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
ROOT=Path(__file__).resolve().parents[1]
m=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
inv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}

def generate(name,faces,sids,structs,enums,extra):
 pins={};scripts={};components={}
 def pin(i,g,f):
  raw=c.archive(i,g)[f];pins['%d.%d.%d'%(i,g,f)]=hashlib.sha256(raw).hexdigest();return raw
 for face in faces:
  components[str(face)]={}
  for f in c.archive(3,face):
   raw=pin(3,face,f);d=c.decode(raw);components[str(face)][str(f)]=d
 for sid in sids:
  ins,tail=c.cs.decode(pin(12,sid,0),inv);scripts[str(sid)]=c.cs.lines(ins)
 for s in structs:pin(22,s>>5,s&31)
 for e in enums:pin(17,e>>8,e&255)
 for args in extra:pin(*args)
 (ROOT/('Valthyron952/resources/native950/'+name+'.properties')).write_bytes(('# Derived current950 UI and behavior source pins.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
 return dict(pins=pins,scripts=scripts,components=components,structs={str(s):c.cs.cache.params(s) for s in structs},enums={str(e):c.cs.cache.enum(e) for e in enums})
prayer=generate('prayer-ui-950',(1457,1458),(1236,7819,1237,12006,12233,12003,12004,7083),(37670,37671,21291),(7716,),[(3,1477,136)])
assert prayer['components']['1458']['40']['_consumed']==len(c.archive(3,1458)[40])
assert prayer['components']['1457']['16']['_consumed']==len(c.archive(3,1457)[16])
assert prayer['components']['1458']['40']['onVarpTransmit']==[1236,(1458<<16)|40]
assert prayer['components']['1457']['16']['onVarpTransmit']==[1236,(1457<<16)|16]
assert prayer['structs']['37670'][8124]==(1458<<16)|40 and prayer['structs']['37671'][8124]==(1457<<16)|16
assert prayer['scripts']['1236'][:2]==['035e iload        0','0895 gosub        7819']
prayer['contract']='1236 ->7819 ->1237 preserves parent;12233 creates type5 child catalog-row under that parent;12004 sets operation1. Siblings39/15 are separate decorative sprites. Supported operations need only bit1 mask2; action-bar dragging remains unavailable.'
ability=generate('abilities-950',(1880,1449),(8422,8423,564,8426,8437,8448,11910,17698,17699,15973,12422,16472,17452,17444,17454,11852),(14710,21290),(6736,6698,7716),[(2,60,679),(2,69,36453),(3,1477,268)])
assert ability['components']['1880']['6']['onLoad']==[8422,(1880<<16)|7,(1880<<16)|8,(1880<<16)|11,5]
assert ability['components']['1449']['6']['onLoad']==[8422,(1449<<16)|7,(1449<<16)|8,(1449<<16)|11,12]
assert ability['structs']['21290'][3505]==(1477<<16)|268
assert c.cs.cache.enum(7716)[39]==21290
params=c.cs.cache.params(14710)
assert params[2794]=='Anticipation' and params[2793]==1 and params[2796]==41 and params[2800]==90 and params[2807]==3
assert '<col=ffffff>10%</col>' in params[2795] and '<col=ffffff>10.2s</col>' in params[2795]
assert c.cs.cache.enum(6736)[1]==14710
for seq in sorted(set(c.cs.cache.enum(6698).values())):
 raw=c.archive(20,seq>>7)[seq&127];ability['pins']['20.%d.%d'%(seq>>7,seq&127)]=hashlib.sha256(raw).hexdigest()
# Persist sequence pins added after the UI data.
(ROOT/'Valthyron952/resources/native950/abilities-950.properties').write_bytes(('# Current Anticipation and native defensive UI source pins.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(ability['pins'].items()))).encode())
ability['contract']='Powers Defence1880:1; sidebar Defence1449:1. 8426 reads struct2793 as dynamic child and sets Activate op1. 6736 child1=>14710. 2915=>enum6698 keyed by current weapon combat struct (item686), values are sequences. No copied historic role IDs.'
ability['mechanics']='2796=41 ticks;17698/17699/15973/12422 convert ticks*6/10 =>24.6s. 2800=90 adrenaline units per17452,679 is0..1000. Authored description explicitly says10% reduction and10.2s=>17ticks. Param3740=16 is retained as an unresolved differing duration field, not used as17. No claim of full EOC, actionbar, global cooldown, cooldown overlays or automatic offensive ability support.'
for name,data in [('prayer-ui-950',prayer),('abilities-950',ability)]:
 (ROOT/('protocol-analysis/'+name+'-evidence.json')).write_text(json.dumps(data,indent=2)+'\n',encoding='utf-8')
 print('PASS',name,len(data['pins']),'pins')
