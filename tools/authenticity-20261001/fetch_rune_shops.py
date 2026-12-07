import json,urllib.request,urllib.parse,pathlib,time
root=pathlib.Path('tools/authenticity-20261001')
shops=json.loads(pathlib.Path('Valthyron952/data/items/shops.json').read_text())
ids=set(range(554,567))|{9075,55337,55338,55339,55340,13278}
titles=sorted({urllib.parse.unquote(s['wikiPage'].split('/w/')[1]).replace('_',' ') for s in shops if s['shopId']>=2000 and any(i['id'] in ids for i in s['items'])})
pages=[]
for start in range(0,len(titles),8):
 q={'action':'query','prop':'revisions','rvprop':'ids|timestamp|content','rvslots':'main','format':'json','formatversion':2,'titles':'|'.join(titles[start:start+8]),'redirects':'1'}
 req=urllib.request.Request('https://runescape.wiki/api.php?'+urllib.parse.urlencode(q),headers={'User-Agent':'950RevTest-authenticity/1.0 (local research)'})
 with urllib.request.urlopen(req,timeout=45) as r: data=json.load(r)
 for p in data['query']['pages']:
  pages.append(p)
  if 'revisions' in p:
   content=p['revisions'][0]['slots']['main']['content'];(root/(p['title'].replace(':','_').replace('/','_').replace(' ','_')+'.wikitext')).write_text(content,encoding='utf-8');print(p['title'],p['revisions'][0]['revid'],len(content))
(root/'rune-shops-wiki.json').write_text(json.dumps(pages,indent=2),encoding='utf-8')
