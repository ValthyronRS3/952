import json, sys
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(root/'tools'))
import cache950 as c
from inspect_native947_pending_settings import settings_row
roots=c.enum(14568); menus=c.enum(14569)
paths={}
def visit(row,path):
    f=settings_row(row); name=' / '.join(str(x) for x in f.get(0,[]) or f.get(1,[]))
    path=path+[name or str(row)]
    paths.setdefault(row,path)
    for child in f.get(3,[]): visit(child,path)
for row in roots.values(): visit(row,[])
result=[]
for cat,row in menus.items():
    if row not in paths: continue
    for i,sid in enumerate(settings_row(row).get(2,[])):
        p=c.params(sid)
        result.append(dict(category=cat,dbrow=row,path=paths[row],index=i,slot=i if cat==0 else ((cat+15)<<8)+i,struct=sid,params=p))
out=root/'tools/settings-pass/inventory.json';out.write_text(json.dumps(result,indent=2),encoding='utf-8')
print('ROWS',len(result),'UNIQUE',len({r['struct'] for r in result}))
for row in roots.values(): print('ROOT',row,settings_row(row))
for r in result:
    if r['category'] in (0,1,2,3,4,5,6,7): print(r)
