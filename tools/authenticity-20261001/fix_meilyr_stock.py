from pathlib import Path
import json,sys,hashlib,shutil,re
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path('tools').resolve()))
import cache950 as cache
root=Path('Valthyron952')
def backup(p):
 d=Path('backups/authenticity-20261001')/p
 if not d.exists():
  d.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,d)
paths=[root/'data/items/shops.json',root/'resources/native950/shops-950.json',root/'resources/native950/shops-batch2-950.properties',root/'tests/modern947/Native950ShopBatch2DataTest.java']
for p in paths: backup(p)
shops=json.loads(paths[0].read_text());routes=json.loads(paths[1].read_text())
assert not any(s['shopId']==2198 for s in shops)
ids=[32665,229,15362,227,15363,48960,48961,233,221,15364,235,225,239]
stock=[]
for ident,line in zip(ids,re.findall(r'\{\{StoreLine\|([^\n]+)\}\}',Path('tools/authenticity-20261001/Meilyr_Clan_Store.wikitext').read_text())):
 fields=dict(x.split('=',1) for x in line.split('|') if '=' in x)
 buy=int(fields['buy']) if fields['buy'].isdigit() else -1
 stock.append(dict(id=ident,amount=int(fields['stock']),price=int(fields['sell']),wikiName=fields['name'],wikiSell=int(fields['sell']),wikiBuy=buy,noBuyback=buy<=0))
assert len(stock)==13
for s in shops:
 if s['shopId']<2000 and 'npcIds' in s: s['npcIds']=[n for n in s['npcIds'] if n not in [20285,20286]]
shops.append(dict(shopId=2198,name='Meilyr Clan Store',npcIds=[20285,20286],items=stock,currency='GP',isGeneralStore=False,wikiPage='https://runescape.wiki/w/Meilyr_Clan_Store'))
for r in routes:
 if any(n in [20285,20286] for n in r['npcIds']):
  assert all(n in [20285,20286] for n in r['npcIds']);r['shopId']=2198
paths[0].write_text(json.dumps(shops,indent=2)+'\n');paths[1].write_text(json.dumps(routes,indent=2)+'\n')
known=set()
for name in ['shops-batch2','shopsfix','shops3','economy']:
 known.update(re.findall(r'^(\d+\.\d+\.\d+)=',(root/('resources/native950/'+name+'-950.properties')).read_text(),re.M))
added=[]
for idx,ident,shift in [(19,i,8) for i in ids]+[(18,i,7) for i in [20285,20286]]:
 key=f'{idx}.{ident>>shift}.{ident&((1<<shift)-1)}'
 if key not in known:
  raw=cache.archive(idx,ident>>shift)[ident&((1<<shift)-1)];added.append(key+'='+hashlib.sha256(raw).hexdigest());known.add(key)
with paths[2].open('a') as f: f.write('\n# Meilyr Clan Store, wiki revision 37120822 (2026 stock).\n'+'\n'.join(added)+'\n')
s=paths[3].read_text().replace('assertEquals(195, count)','assertEquals(196, count)').replace('assertEquals(2421 + 46, rows)','assertEquals(2421 + 46 + 13, rows)').replace('assertEquals(255, merchants)','assertEquals(257, merchants)').replace('"Trade", "Shop", "Trade-Co-op"','"Trade", "Shop", "Trade-Co-op", "Open shop"').replace('assertEquals(1432 + economyItemPins, pins.size())',f'assertEquals({len(known)-105} + economyItemPins, pins.size())')
paths[3].write_text(s)
print('Meilyr rows',len(stock),'new pins',added,'combined pins',len(known))
