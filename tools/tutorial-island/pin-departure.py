from pathlib import Path
import sys,hashlib
sys.path.insert(0,str(Path.cwd()/'tools'))
import cache950 as c
p=Path('Valthyron952/resources/native950/tutorial-island-lessons-950.properties')
s=p.read_text();lines=[x for x in s.splitlines() if not x.startswith('count=')]
for id in [1511,317,323,1933,1931,1929,1925]:
 key=f'19.{id>>8}.{id&255}'
 if not any(x.startswith(key+'=') for x in lines):lines.append(key+'='+hashlib.sha256(c.archive(19,id>>8)[id&255]).hexdigest())
n=sum(1 for x in lines if x and not x.startswith('#'))
p.write_text('count='+str(n)+'\n'+'\n'.join(lines)+'\n')
print('Pins',n)
