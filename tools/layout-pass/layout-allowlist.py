import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
out=Path(__file__).resolve().parent
packed=json.loads((out/'packed-layout-vars.json').read_text());metadata=json.loads((out/'layout-metadata.json').read_text())
entries={}
for r in packed:
 e=entries.setdefault(r['base'],{'mask':0,'roles':set(),'bits':set()});e['mask']|=((1<<(r['end']-r['start']+1))-1)<<r['start'];e['roles'].add('packed layout position/size/relationship/visibility/alpha');e['bits'].add(r['bit'])
for r in metadata:
 if r['domain']!=2 or r.get('definitionRaw')!='030004020700':continue
 # Only script-proven layout metadata writes, plus the last selected custom slot read on opening.
 if not r['write'] and not(r['script']==8748 and r['base']==8372):continue
 e=entries.setdefault(r['base'],{'mask':0,'roles':set(),'bits':set()});e['mask']|=0xffffffff if 'bit' not in r else ((1<<(r['end']-r['start']+1))-1)<<r['start'];e['roles'].add('metadata CS'+str(r['script']))
 if 'bit' in r:e['bits'].add(r['bit'])
rows=[]
for base,e in sorted(entries.items()):
 raw=c.archive(2,62)[base]
 rows.append({'varc':base,'mask':hex(e['mask']),'roles':sorted(e['roles']),'bits':sorted(e['bits']),'definitionRaw':raw.hex(),'definitionSha256':hashlib.sha256(raw).hexdigest()})
(out/'layout-allowlist-candidate.json').write_text(json.dumps({'status':'read-only candidate; verify generic integer codec and excluded layout controls before production','cache':2721,'entries':rows},indent=2),encoding='utf-8')
print('packed bases',len(set(r['base'] for r in packed)),'total candidate bases',len(rows),'metadata additions',sorted(set(entries)-set(r['base'] for r in packed)))
print('partial masks',[(r['varc'],r['mask']) for r in rows if r['mask']!='0xffffffff'])
