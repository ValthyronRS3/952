from pathlib import Path
import sys,json,shutil,hashlib
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import cache950 as c
hits=[]
needle=(53921).to_bytes(4,'big')
for p in (Path(c.FLAT)/'17').glob('*.dat'):
 for fid,raw in c.archive(17,int(p.stem)).items():
  if needle in raw:
   eid=(int(p.stem)<<8)|fid
   try: rows=c.enum(eid)
   except Exception:continue
   if 53921 in rows.values():hits.append((eid,rows))
print(hits)
Path('tools/authenticity-20261001/grace-facet-enums.json').write_text(json.dumps(hits,indent=2))
p=Path('Valthyron952/resources/native950/ui-bindings-950.json');b=Path('backups/authenticity-20261001')/p
if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
data=json.loads(p.read_text())
for name,bit,base,start,end in [('grace_porter_disabled',35985,8176,20,20),('dark_facet_of_grace',52157,10709,0,0)]:
 data['vars'][name]={'kind':'varbit','id':bit,'varp':base,'bits':f'{start}..{end}','maxValue':1,'_note':'Paired950 Grace tooltip5828 and capacity17012 -> enchantment12677; pinned in grace-of-the-elves-950.properties.'}
 data['vars'][name+'_base']={'kind':'varp','id':base,'maxValue':2147483647,'_note':'Base of the verified Grace field; VarsManager preserves unrelated bits.'}
p.write_text(json.dumps(data,indent=2)+'\n')
