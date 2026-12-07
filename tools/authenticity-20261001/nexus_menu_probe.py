from pathlib import Path
import sys,hashlib
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
for sid in (6468,):
 ins,tail=c.script(sid);Path(f'tools/authenticity-20261001/nexus-menu-{sid}.txt').write_text('\n'.join(str(i)+' '+x for i,x in enumerate(d.lines(ins))))
p=Path('Valthyron952/resources/native950/nexus-950.properties');s=p.read_text().splitlines();s[0]='count=18'
for sid in (6468,2833):s.append(f'12.{sid}.0='+hashlib.sha256(c.cache.archive(12,sid)[0]).hexdigest())
p.write_text('\n'.join(s)+'\n')
