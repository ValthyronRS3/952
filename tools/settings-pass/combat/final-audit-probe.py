import sys,json
from pathlib import Path
sys.dont_write_bytecode=True;sys.path.insert(0,'tools');import cache950
from inspect_native947_interface_slots import params,enum,archive
import verify_950_ui_scripts as cs
out=Path('tools/settings-pass/combat/final-audit');out.mkdir(exist_ok=True)
m=json.loads(Path('protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950'];iv={int(v['opcode950'],16):int(k,16) for k,v in m.items()}
def read(sid):
 i,t=cs.decode(archive(12,sid)[0],iv,cs.WIDTHS950_CLIENT)
 (out/('cs'+str(sid)+'.txt')).write_text('\n'.join(cs.lines(i))+'\nFOOTER '+t.hex())
 return i,t
for sid in [3873,12377]:
 i,t=read(sid);print('SCRIPT',sid,'\n'+'\n'.join(cs.lines(i)))
i,t=read(2526);pos=17;tab={};n=int.from_bytes(t[pos:pos+2],'big');pos+=2
for _ in range(n):
 k=int.from_bytes(t[pos:pos+4],'big',signed=True);v=int.from_bytes(t[pos+4:pos+8],'big',signed=True);pos+=8;tab[k]=2+v
for sid in [40648,52681,25701,25702,41779]:
 p=params(sid);print('STRUCT',sid,p)
 if p.get(7514):print('ENUM',p[7514],enum(p[7514]))
 b=tab[sid];ends=[x for x in tab.values() if x>b];e=min(ends) if ends else len(i)
 print('GETTER','\n'+'\n'.join(cs.lines(i[b:e])))
for sid in list(range(52272,52278))+list(range(44673,44688)):
 print('NOTICE',sid,params(sid))
