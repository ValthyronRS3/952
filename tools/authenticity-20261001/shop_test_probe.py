from pathlib import Path
import json
p=Path('Valthyron952');shops={s['shopId']:s for s in json.loads((p/'data/items/shops.json').read_text())};routes=json.loads((p/'resources/native950/shops-950.json').read_text())
for r in routes:
 if r['shopId']<2000:
  print('ROUTE',r);s=shops[r['shopId']];print({k:v for k,v in s.items() if k!='items'});print('ITEMS',s['items'][:5])
