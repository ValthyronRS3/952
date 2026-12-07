#!/usr/bin/env python3
"""Derive ordinary item-on-item dye recipes from complete source recipe templates.
Legacy ItemRecolor grants loyalty colours incorrectly; it is never a recipe source.
Cached source pages and hashes make generation reproducible without network access.
"""
import hashlib,json,re,sys,urllib.request
from pathlib import Path
sys.dont_write_bytecode=True
import cache950
ROOT=Path(__file__).resolve().parents[1]
CACHE=ROOT/'protocol-analysis/wiki-dyes'
CACHE.mkdir(exist_ok=True)
items={'Red dye':1763,'Yellow dye':1765,'Blue dye':1767,'Orange dye':1769,'Green dye':1771,'Purple dye':1773,'Pink dye':6955,'Black mushroom ink':4622,'Brown dye':57170,'Vial':229,'Whitefish':11808,'Goblin mail':288,'Wizard hat':579,'Black wizard hat':1017,'Wizard robe top':577,'Black wizard robe top':581}
for colour,id in zip(('red','yellow','blue','orange','green','purple','pink','black'),(1007,1023,1021,1031,1027,1029,6959,1019)):items['Cape ('+colour+')']=id
for colour,id in zip(('Red','Yellow','Blue','Orange','Green','Purple','Pink','Black','White'),(9054,9056,287,286,9057,9058,9059,9055,11791)):items[colour+' goblin mail']=id
names={}
for line in (ROOT/'dumps/items.txt').read_text(encoding='utf-8-sig').splitlines():
 f=line.split('\t')
 if not f[0].isdigit():continue # dump's ID header and comments are not items
 assert len(f)>=3, line
 names[int(f[0])]=(f[1],f[2])
for name,id in items.items():
 expected='Cape' if name.startswith('Cape (') else name
 assert names[id][0]==expected and not names[id][1],(name,id,names[id])

def recipe_boxes(text):
 # Match balanced templates rather than truncating at a nested template's closing braces.
 for match in re.finditer(r'\{\{Infobox Recipe\b',text,re.I):
  depth=1;start=match.end();end=start
  for token in re.finditer(r'\{\{|\}\}',text[start:]):
   depth+=1 if token.group()=='{{' else -1
   if depth==0:
    end=start+token.start();break
  assert depth==0, 'Unclosed recipe template'
  block=text[start:end]
  fields={k.strip().lower():v.strip() for k,v in re.findall(r'^\|([^=\n]+)=([^\n]*)',block,re.M)}
  yield fields

products=[k for k in items if k.startswith('Cape (') or k.endswith(' goblin mail')]+['Orange dye','Green dye','Purple dye','Brown dye','Wizard hat','Black wizard hat','Wizard robe top','Black wizard robe top']
rows=[];sources=[];excluded=[]
for name in products:
 url='https://runescape.wiki/w/'+name.replace(' ','_')
 path=CACHE/(name.replace(' ','_')+'.txt')
 if not path.exists() or '--refresh' in sys.argv:
  text=urllib.request.urlopen(urllib.request.Request(url+'?action=raw',headers={'User-Agent':'950RevTest-local-content-audit/1.0'}),timeout=20).read().decode('utf-8')
  path.write_text(text,encoding='utf-8')
 else:text=path.read_text(encoding='utf-8')
 sources.append(dict(url=url,sha256=hashlib.sha256(text.encode()).hexdigest()))
 for fields in recipe_boxes(text):
  if fields.get('output1')!=name:continue
  if fields.get('facility') or fields.get('tool'):
   excluded.append(dict(product=name,reason='Requires facility or tool',facility=fields.get('facility'),tool=fields.get('tool')));continue
  skill=fields.get('skill',fields.get('skill1','No'))
  if skill.lower() not in ('no','crafting') or fields.get('skill1lvl','1')!='1':continue
  def series(prefix):return [fields[k] for k in sorted(fields,key=lambda k:int(k[len(prefix):]) if re.fullmatch(prefix+r'\d+',k) else 9999) if re.fullmatch(prefix+r'\d+',k)]
  mats=series('mat');outputs=series('output')
  if len(mats)!=2 or any(m not in items for m in mats+outputs):continue
  if any(v!='1' for k,v in fields.items() if re.fullmatch(r'(mat|output)\d+qty',k)):continue
  xp=0.0 if skill.lower()=='no' else float(fields.get('skill1exp','0'))
  row=dict(input=[items[m] for m in mats],output=[items[o] for o in outputs],xp=xp,source=url,names=mats+outputs)
  assert row['xp'] in (0,2.5),row
  key=tuple(sorted(row['input']))
  previous=next((r for r in rows if tuple(sorted(r['input']))==key),None)
  if previous:
   assert previous['output']==row['output'] and previous['xp']==row['xp'],(previous,row)
  else:rows.append(row)
# Independent family assertions catch omissions and the skill=No/stale skill1exp trap.
capes=[r for r in rows if r['names'][2].startswith('Cape (')]
assert len(capes)==56 and all(r['xp']==2.5 for r in capes),len(capes)
black=[r for r in capes if r['output'][0]==1019]
assert len(black)==7 and all(r['output']==[1019,229] for r in black)
assert sum(r['output']==[57170] for r in rows)==3
assert all(r['xp']==0 for r in rows if r not in capes)
assert not any(11791 in r['output'] for r in rows),'White goblin mail requires Aggie'
pins={};identities={}
for id in sorted(set(i for r in rows for field in ('input','output') for i in r[field])):
 raw=cache950.archive(19,id>>8)[id&255];pins[str(id)]=hashlib.sha256(raw).hexdigest();identities[str(id)]=names[id][0]
result=dict(description='Ordinary source-verified dye mixing and exact selected-item recolours. Facility recipes, loyalty/treasure dyes and stateful pouch/amulet transformations excluded.',sources=sources,excluded=excluded,rows=rows,pins=pins,identities=identities)
(ROOT/'Valthyron952/resources/native950/dyes-950.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8')
print('PASS',len(rows),'recipes;',len(pins),'current950 item pins;',len(sources),'wiki pages')
for name in products: print(name,sum(r['output'][0]==items[name] for r in rows))