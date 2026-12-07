import json, urllib.request, urllib.parse, pathlib
root=pathlib.Path('tools/authenticity-20261001')
titles=[base+suffix for base in ['Small rune pouch','Large rune pouch','Grasping rune pouch'] for suffix in ['']+[' ('+c+')' for c in ['red','blue','yellow','green','purple','orange','pink','black']]]
q={'action':'query','prop':'revisions','rvprop':'ids|timestamp|content','rvslots':'main','format':'json','formatversion':2,'titles':'|'.join(titles)}
r=urllib.request.Request('https://runescape.wiki/api.php?'+urllib.parse.urlencode(q),headers={'User-Agent':'950RevTest-authenticity/1.0 (local research)'})
with urllib.request.urlopen(r,timeout=45) as response: data=json.load(response)
(root/'rune-pouches-wiki.json').write_text(json.dumps(data,indent=2),encoding='utf-8')
for p in data['query']['pages']:
 if 'revisions' in p:
  text=p['revisions'][0]['slots']['main']['content']
  (root/(p['title'].replace(' ','_')+'.wikitext')).write_text(text,encoding='utf-8')
  print(p['title'], p['revisions'][0]['revid'],len(text))
