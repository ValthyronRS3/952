import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as cs
out=Path(__file__).resolve().parent
ins,tail=cs.decode(c.archive(12,8709)[0],l.INVERSE,cs.WIDTHS950_CLIENT);switches=l.switches(tail)
pc=next(i for i,x in enumerate(ins) if x[2]==0x51a and x[3]==0)
bank=pc+1+switches[0][8];sp=bank+1
assert ins[bank][2:4]==(0x35e,1) and ins[sp][2]==0x51a
bits={r['bit']:r for r in json.loads((out/'packed-layout-vars.json').read_text())}
lines=['layoutSlot\tvarc\tshift\tmask\tvarbit\tcs8709pc']
for key,offset in sorted(switches[ins[sp][3]].items()):
 start=sp+1+offset;writes=[(i,ins[i][3]>>8) for i in range(start,start+17) if ins[i][2]==0xa2]
 assert len(writes)==8
 i,b= writes[1];r=bits[b];assert r['domain']==2
 lines.append('\t'.join(map(str,[key,r['base'],r['start'],((1<<(r['end']-r['start']+1))-1)<<r['start'],b,i])))
(out/'active-visibility.tsv').write_text('\n'.join(lines)+'\n',encoding='utf-8')
print('\n'.join(lines[:8]));print('rows',len(lines)-1)
