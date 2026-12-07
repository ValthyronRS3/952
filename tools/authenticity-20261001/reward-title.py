import sys
from pathlib import Path
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import cache950 as c;import verify_950_lodestones as l;import verify_950_ui_scripts as s
for path in Path('cache/17').glob('*.dat'):
 for fid,b in c.archive(17,int(path.stem)).items():
  if b'triskelion' in b.lower():
   eid=int(path.stem)*256+fid;rows=c.enum(eid);print(eid,[(k,v) for k,v in rows.items() if isinstance(v,str) and 'triskelion' in v.lower()])
ins,tail=l.script(9554);print('\n'.join(s.lines(ins)))
print('INV99',c.archive(2,5).get(99,b'').hex())
