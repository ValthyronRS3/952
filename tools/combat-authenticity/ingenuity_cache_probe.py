"""Read-only paired950 Ingenuity identity/unlock/status evidence; writes only a project report."""
import sys, json, hashlib
from pathlib import Path
sys.dont_write_bytecode = True
sys.path.insert(0, str(Path.cwd() / 'tools'))
import cache950 as c
import verify_950_lodestones as d
import verify_950_ui_scripts as cs

report = {'rows': {k:v for k,v in c.enum(6737).items() if v in (37199,37203)}, 'structs': {}}
for sid in (37199,37216):
    raw = c.archive(22,sid>>5)[sid&31]
    report['structs'][sid] = {'params': c.params(sid), 'sha256': hashlib.sha256(raw).hexdigest()}
raw=c.archive(19,48341>>8)[48341&255]
report['codex']={'id':48341,'sha256':hashlib.sha256(raw).hexdigest()}
ins,tail=d.script(15411)
case={}
for pos,row in enumerate(ins):
    if row[2]!=0x51a: continue
    table=d.switches(tail)[row[3]]
    for key,offset in table.items():
        if key==37199:
            start=pos+1+offset
            case={'switch':pos,'offset':offset,'start':start,'instructions':cs.lines(ins[start:start+10])}
report['unlock']=case
report['status_scripts']={}
for script in (4252,6570,11073,11077):
    ins,tail=d.script(script);tables=d.switches(tail)
    found=[]
    for pos,row in enumerate(ins):
        if row[2]!=0x51a: continue
        if 37216 in tables[row[3]]:
            offset=tables[row[3]][37216];start=pos+1+offset
            found.append({'switch':pos,'offset':offset,'start':start,'instructions':cs.lines(ins[start:start+16])})
    if found: report['status_scripts'][script]={'sha256':hashlib.sha256(c.archive(12,script)[0]).hexdigest(),'cases':found}
Path('protocol-analysis/combat-authenticity-2026-09-30-ingenuity-cache.json').write_text(json.dumps(report,indent=2)+'\n')
print(json.dumps(report,indent=2))
