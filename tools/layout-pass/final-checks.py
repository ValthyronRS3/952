import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as l
import verify_950_ui_scripts as cs
out=Path(__file__).resolve().parent
ins,tail=cs.decode(c.archive(12,8709)[0],l.INVERSE,cs.WIDTHS950_CLIENT)
cases=set(l.switches(tail)[1]);enum=set(c.enum(7717).values())
print('CS8709 keys',len(cases),'enum7717 values',len(enum),'enum only',sorted(enum-cases),'serializer only',sorted(cases-enum))
for slot in sorted(enum-cases):
 struct=c.enum(7716).get(slot)
 print('ENUM ONLY',slot,'struct',struct,'params',c.params(struct) if struct else None)
for sid in (8754,8741,8702):
 ins,tail=cs.decode(c.archive(12,sid)[0],l.INVERSE,cs.WIDTHS950_CLIENT)
 print('SCRIPT',sid,'locals int/str/long',[int.from_bytes(tail[p:p+2],'big') for p in (4,6,8)],'args int/str/long',[int.from_bytes(tail[p:p+2],'big') for p in (10,12,14)])
