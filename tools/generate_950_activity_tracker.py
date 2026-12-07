from pathlib import Path
import sys,hashlib;sys.path.insert(0,'tools');import ribbon_beasts_research as q
root=Path.cwd();pins={};out=['catalog.version=1'];paths={}
def pin(i,g,f):pins[f'{i}/{g}/{f}']=hashlib.sha256(q.c.archive(i,g)[f]).hexdigest()
for book,e in q.c.enum(15492).items():
 categories=q.c.enum(e);out.append('book.%d=%s'%(book,','.join(str(categories[k])for k in sorted(categories))));pin(17,e>>8,e&255)
 for cat in categories.values():
  p=q.c.params(cat);pin(22,cat>>5,cat&31);e2=p.get(8072,-1)
  if e2 in [-1,0xffffffff]:out.append('category.%d='%cat);continue
  vals=q.c.enum(e2);ids=[vals[k]for k in sorted(vals)];out.append('category.%d=%s'%(cat,','.join(map(str,ids))));pin(17,e2>>8,e2&255)
  for struct in ids:
   p2=q.c.params(struct);identifier=p2.get(6413,-1)
   if identifier>0 and identifier!=0xffffffff:paths[identifier]=struct;out.append('path.%d=%d'%(struct,identifier))
   pin(22,struct>>5,struct&31)
out.append('paths='+','.join(map(str,sorted(paths))))
for face in [1854,1855,1895]:
 for cid in q.c.archive(3,face):pin(3,face,cid)
for cid in range(385,396):pin(3,1477,cid)
for sid in [37398,38581]:pin(22,sid>>5,sid&31)
for sid in [9057,9058,9059,9060,9406,9407,8221,8224,8226,8230,8237,15324,15325,13339,13338,13618,13617,13585,13586,13590,13280,8951,9533]:pin(12,sid,0)
for bit in range(44834,44844):pin(2,69,bit)
for bit in [48342,48343]:pin(2,69,bit)
for k,v in sorted(pins.items()):out.append('pin.%s=%s'%(k,v))
(root/'Valthyron952/resources/native950/activity-tracker-950.properties').write_text('\n'.join(out)+'\n',encoding='ascii')
print('Generated',len(paths),'path IDs;',len(pins),'cache pins')
