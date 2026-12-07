from pathlib import Path
import sys,json
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import map950 as m
wanted={92239,92240,110591,111045,111753,117350,117351};found=[]
for p in (Path(m.CACHE)/'5').glob('*.dat'):
 gid=int(p.stem);files=m.archive(5,gid)
 if 0 not in files or not files[0]:continue
 try:locs=m.decode_locs(files[0])
 except Exception:continue
 for oid,x,y,z,shape,rot in locs:
  if oid in wanted:found.append([oid,(gid&127)*64+x,(gid>>7)*64+y,z,shape,rot])
print(found);Path('tools/authenticity-20261001/grace-portal-locations.json').write_text(json.dumps(found,indent=2))
