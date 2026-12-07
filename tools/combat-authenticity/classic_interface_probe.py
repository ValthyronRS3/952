import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c,verify_950_lodestones as d,verify_950_ui_scripts as cs
ins,tail=cs.decode(c.archive(12,2526)[0],d.INVERSE,cs.WIDTHS950_CLIENT)
tables=d.switches(tail);found=[]
for at,row in enumerate(ins):
 if row[2]!=0x51a or 41667 not in tables[row[3]]:continue
 table=tables[row[3]];start=at+1+table[41667];end=min([at+1+v for v in table.values() if v>table[41667]]+[len(ins)])
 found=ins[start:end]
assert found[0][2:4]==(0x30,27169<<8)
raw=c.archive(2,69)[27169];assert raw.hex()=='01000e6002151500'
result={'setting_struct':41667,'params':c.params(41667),'script':2526,'case':cs.lines(found),'varbit':27169,'varp':3680,'bit':21,'raw':raw.hex(),'sha256':hashlib.sha256(raw).hexdigest(),'script_sha256':hashlib.sha256(c.archive(12,2526)[0]).hexdigest(),'note':'Classic/Legacy Interface setting, separate from Combat27168 bit20 and combined27170 bits20..21.'}
Path('protocol-analysis/combat-authenticity-2026-09-30-classic-interface-proof.json').write_text(json.dumps(result,indent=2)+'\n')
print(json.dumps(result,indent=2))
