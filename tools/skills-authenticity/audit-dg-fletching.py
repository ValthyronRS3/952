import sys,json,re,collections
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
out=root/'protocol-analysis/skills-authenticity-validation-20260929/dg-fletching'
wiki=out.parent/'wiki';items={r['id']:r for r in json.loads((out/'items.json').read_text())}
def field(text,key):
 m=re.search(r'^\|\s*'+re.escape(key)+r'\s*=\s*([^\n]*)',text,re.M|re.I);return m.group(1).strip() if m else ''
def slug(title):return re.sub('[^a-zA-Z0-9-]','_',title)
rows=[]
for cat in range(6881,6894):
 for display in c.enum(cat).values():
  item=items[display];p=item['params'];name=item['name'];title=name
  shaft=cat<=6890 and (display==17742 or 25982<=display<=25990)
  if shaft:title='Arrow shaft (Dungeoneering)'
  if display==17747:title='Headless arrow (Dungeoneering)'
  meta=json.loads((wiki/(slug(title)+'.json')).read_text());text=meta['parse']['wikitext']['*']
  if text.startswith('#REDIRECT'):raise ValueError(title+' is redirect')
  amount=p.get('2653',1);xp=p['2697']/10*amount
  level=p['2645'];output=17742 if shaft else display
  ticks=int(field(text,'ticks') or 4) if not shaft else 4
  second=field(text,'ticks2') if not shaft else ''
  note=field(text,'ticksnote') if not shaft else ''
  first=int(second) if second and 'first' in note else ticks
  single=int(second) if second and ('single' in note or note=='1') else first
  expected=field(text,'skill1exp') if not shaft else ''
  if expected and abs(float(expected)-xp)>.00001:print('XP CONFLICT',title,xp,expected)
  if not shaft and field(text,'skill1lvl') and int(field(text,'skill1lvl'))!=level:print('LEVEL CONFLICT',title,level,field(text,'skill1lvl'))
  row=dict(category=cat,display=display,id=output,name=name,level=level,xp=xp,amount=amount,input=p['2655'],second=p.get('2656',0),ticks=ticks,first=first,single=single,timingPublished=bool(field(text,'ticks')) and not shaft,source=meta['source'],revision=meta['parse']['revid'])
  row['animation']=13225+(display-16867)//2 if cat==6893 and (display-16867)%2==0 and display>=16867 else 13235+(display-16317)//2 if cat==6893 else 1248 if cat<=6890 else -1
  if shaft:
   row['first']=row['single']=1
   row['timingPolicy']='Wiki ticks blank; retained legacy first1/repeat4, not verified retail cadence'
  if display==16321:row['levelPolicy']='Cache and overview26; individual recipe28; retain corroborated26'
  if shaft and display==17742:row['xpPolicy']='Cache and Wiki prose0.3 per shaft x15=4.5; recipe infobox2.5 conflicts'
  rows.append(row)
(out/'recipes-audit.json').write_text(json.dumps(rows,indent=2))
for key,count in collections.Counter((r['ticks'],r['first'],r['single'],r['timingPublished']) for r in rows).items():print('TIMING ticks/first/single/published',key,count)
for r in rows:
 if r['category'] in (6881,6891,6892,6893):print(r['id'],r['name'],'xp',r['xp'],'ticks',r['ticks'],r['first'],r['single'])
for n in (6879,6880):print('ROOT',n,c.enum(n))
print('recipes',len(rows))
