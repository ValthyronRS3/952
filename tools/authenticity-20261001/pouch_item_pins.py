import sys,json,re,hashlib
from pathlib import Path
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()))
import cache950 as c
p=Path('tools/authenticity-20261001');data=json.loads((p/'rune-pouches-wiki.json').read_text());ids=[]
for page in data['query']['pages']:ids+=list(map(int,re.findall(r'^\|id[12]\s*=\s*(\d+)',page['revisions'][0]['slots']['main']['content'],re.M)))
ids += [47661,52329,1763,1767,1765,1771,1773,1769,6955,4622,3188]
lines=[]
for id in sorted(set(ids)):
 raw=c.archive(19,id>>8)[id&255];lines.append('19.'+str(id>>8)+'.'+str(id&255)+'='+hashlib.sha256(raw).hexdigest())
Path('Valthyron952/resources/native950/rune-pouches-950.properties').write_text('count='+str(len(lines))+'\n'+'\n'.join(lines)+'\n')
s=(p/'RunePouchCacheProbe.java').read_text();s=re.sub(r'new int\[\]\{[^}]+\}','new int[]{47661,52329,1763,1767,1765,1771,1773,1769,6955,4622,3188}',s);s=s.replace('RunePouchCacheProbe','RunePouchMaterialsProbe');(p/'RunePouchMaterialsProbe.java').write_text(s)
