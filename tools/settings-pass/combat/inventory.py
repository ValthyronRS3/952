import json
from pathlib import Path
p=Path('tools/settings-pass/combat/cache-settings-2721.json')
r=json.loads(p.read_text())
for x in r['rows']:
 if x['category'] in [15,16,25,26,27,28,29]:
  controls=[s for s in x['settings'] if s['params'].get('7513',3) in [3,4,5,6,7,8,9]]
  print(x['category'],x['fields'].get('0'),len(x['settings']),len(controls))
  for s in x['settings']:
   print(s['slot'],s['id'],s['params'].get('7527',''),s['params'].get('7513',3))
