from pathlib import Path
import json,re,urllib.parse
root=Path('Valthyron952');out=['# RS3 seven-day accumulation, 16 March 2026. Each row is shop.item=cap,daily addition.','# Only explicit sevenfold before/after stock changes are included; other rates remain unverified.']
pages=json.loads(Path('tools/authenticity-20261001/all-shops-wiki.json').read_text());shops=json.loads((root/'data/items/shops.json').read_text());count=0
for page in pages:
 if 'revisions' not in page:continue
 text=page['revisions'][0]['slots']['main']['content']
 if 'date=16 March 2026' not in text:continue
 text=re.split(r'^\* \{\{UL',text.split('date=16 March 2026',1)[1],maxsplit=1,flags=re.M)[0]
 if 'accumulates over the course of seven days' not in text:continue
 changes={name:(int(old.replace(',','')),int(new.replace(',',''))) for name,old,new in re.findall(r'^\*+\s*([^:\n]+):\s*([\d,]+) → ([\d,]+)',text,re.M)}
 for shop in shops:
  if shop['shopId']<2000 or urllib.parse.unquote(shop['wikiPage'].split('/w/')[1]).replace('_',' ')!=page['title']:continue
  rows=[]
  for item in shop['items']:
   pair=changes.get(item['wikiName'])
   if pair and pair[1]==7*pair[0] and pair[1]==item['amount']:
    rows.append(f"{shop['shopId']}.{item['id']}={pair[1]},{pair[0]}");count+=1
   elif pair:print('OMITTED ambiguous/change',shop['name'],item['wikiName'],pair,item['amount'])
  if rows:out+=['# '+shop['wikiPage']+'?oldid='+str(page['revisions'][0]['revid'])]+rows
(root/'resources/native950/shop-weekly-restock-950.properties').write_text('\n'.join(out)+'\n')
print('Verified weekly rows:',count)
