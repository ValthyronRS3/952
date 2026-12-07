import sys,json,re,collections
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as cache
out=root/'protocol-analysis/skills-authenticity-validation-20260929/dg-crafting';wiki=out.parent/'wiki'
items={r['id']:r for r in json.loads((out/'items.json').read_text())}
categories=list(range(6898,6919))+[3910,3911]+list(range(5181,5189))
def field(t,k):
 m=re.search(r'^\|[ \t]*'+re.escape(k)+r'[ \t]*=[ \t]*([^\r\n]*)',t,re.M|re.I);return m.group(1).strip() if m else ''
rows=[]
for category in categories:
 for display in cache.enum(category).values():
  item=items[display];p=item['params'];title=item['name'];slug=re.sub('[^a-zA-Z0-9-]','_',title)
  meta=json.loads((wiki/(slug+'.json')).read_text());text=meta['parse']['wikitext']['*']
  assert not text.upper().startswith('#REDIRECT'),title
  level=p['2645'];xp=p['2697']/10;material=p['2655'];amount=p.get('2665',1);thread=p.get('2651',0)
  ticks=int(field(text,'ticks') or (2 if category==6898 else 3))
  first=ticks;single=ticks;second=field(text,'ticks2');note=field(text,'ticksnote')
  if second:
   if 'first' in note:first=int(second)
   if 'single' in note:single=int(second)
  for key,value in [('skill1lvl',level),('skill1exp',xp)]:
   actual=field(text,key)
   if actual and abs(float(actual)-value)>.00001:print('CONFLICT',title,key,'cache',value,'wiki',actual)
  named={field(text,'mat'+str(i)):int(field(text,'mat'+str(i)+'qty') or 1) for i in range(1,4) if field(text,'mat'+str(i))}
  if named.get(items[material]['name'])!=amount:print('INPUT CONFLICT',title,items[material]['name'],amount,named)
  if thread and named.get(items[thread]['name'],named.get(items[thread]['name']+' (Dungeoneering)'))!=1:print('THREAD CONFLICT',title,items[thread]['name'],named)
  animation=13742 if category==6898 else 13245+(category-6899) if 6899<=category<=6908 else 25594
  if category<6000:animation=-1
  rows.append(dict(category=category,display=display,id=display,name=title,level=level,xp=xp,input=material,amount=amount,thread=thread,ticks=ticks,first=first,single=single,timingPublished=bool(field(text,'ticks')),source=meta['source'],revision=meta['parse']['revid'],animation=animation))
(out/'recipes-audit.json').write_text(json.dumps(rows,indent=2))
print('TIMINGS',collections.Counter((r['ticks'],r['first'],r['single'],r['timingPublished']) for r in rows))
print('RECIPES',len(rows),'THREADS',collections.Counter(r['thread'] for r in rows))
