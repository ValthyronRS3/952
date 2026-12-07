from pathlib import Path
import sys,re,json
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
out=[]
for path in Path(c.CACHE,'22').glob('*.dat'):
 for file,raw in c.archive(22,int(path.stem)).items():
  if b'Archaeology Guild Shop' in raw or b'Auto-screener' in raw or b'Mattock precision' in raw:
   ident=int(path.stem)*32+file
   row={'id':ident,'params':c.params(ident)};out.append(row)
   if 4842 in row['params']:
    row['rows']=[{'index':i,'struct':s,'params':c.params(s)} for i,s in c.enum(row['params'][4842]).items() if s!=4294967295]
target=root/'protocol-analysis/skills-authenticity-validation-20260929/archaeology-shop-cache.json'
target.write_text(json.dumps(out,indent=2),encoding='utf8')
for row in out:print(row['id'],row['params'])
