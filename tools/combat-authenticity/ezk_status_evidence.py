import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).parent))
import ranged_magic_buff_evidence as e
pins={}
def pin(index,group,file=0):
 raw=e.cache.archive(index,group)[file]
 pins[f'{index}.{group}.{file}']=hashlib.sha256(raw).hexdigest()
 return raw
timer={str(s):list(e.cs.lines(e.case(s,51667))) for s in (4252,11073)}
write,read=e.case(4252,51667),e.case(11073,51667)
assert e.ops(write[:1])==[(0x35e,2)] and write[1][2]==0x195
variable=write[1][3]
assert e.ops(read[:2])==[(0x1ca,variable),(0x495,0)]
for id in (51667,51672):pin(22,id>>5,id&31)
for id in (58067,58068):pin(2,69,id)
pin(8,34998)
ins,tail=e.decoder.script(7962)
switches=e.decoder.switches(tail)
at=next(i for i,row in enumerate(ins) if row[2:4]==(0x51a,0))
cases={}
for key,bit,colour in ((152,58068,0),(156,58067,1)):
 start=at+1+switches[0][key]
 body=ins[start:start+7]
 assert e.ops(body[:3])==[(0x511,(0,colour)),(0x30,bit<<8),(0x511,(0,51672))]
 cases[key]=list(e.cs.lines(body))
for id in (4252,11073,7962):pin(12,id)
evidence={'revision':950,'timer_struct':51667,'params':e.cache.params(51667),'timer_variable':variable,
 'timer_varc':(variable>>8)&65535,'timer_cases':timer,'rival_struct':51672,'rival_params':e.cache.params(51672),
 'rival_cases':cases,'colour_role':'local7=0 paints0xCC0000 red target debuff;1 paints0x5A9699 green target buff','pins':pins}
Path('protocol-analysis/combat-authenticity-2026-09-30-ezk-status-proof.json').write_text(json.dumps(evidence,indent=2)+'\n')
print(json.dumps(evidence,indent=2))
