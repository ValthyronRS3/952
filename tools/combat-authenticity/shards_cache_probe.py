"""Read-only paired950 Storm Shards/Shatter identity and unlock evidence."""
import sys, json, hashlib
from pathlib import Path
sys.dont_write_bytecode = True
sys.path.insert(0, str(Path.cwd() / 'tools'))
import cache950 as c
import verify_950_lodestones as d
import verify_950_ui_scripts as cs

report = {'rows': {k:v for k,v in c.enum(6737).items() if v in (31982,31983)}, 'structs': {}}
for sid in (31982,31983,14675):
    raw=c.archive(22,sid>>5)[sid&31]
    report['structs'][sid]={'params':c.params(sid),'sha256':hashlib.sha256(raw).hexdigest()}
ins,tail=d.script(15411)
report['unlocks']={}
report['items']={}
for item in (35150,35148):
    report['items'][item]={'sha256':hashlib.sha256(c.archive(19,item>>8)[item&255]).hexdigest()}
report['varbit']={'id':28747,'sha256':hashlib.sha256(c.archive(2,69)[28747]).hexdigest()}
report['animation_enums']={sid:{'sha256':hashlib.sha256(c.archive(17,sid>>8)[sid&255]).hexdigest(),'values':c.enum(sid)} for sid in (10236,10237)}
for pos,row in enumerate(ins):
    if row[2]!=0x51a: continue
    table=d.switches(tail)[row[3]]
    for sid in (31982,31983):
        if sid in table:
            start=pos+1+table[sid]
            report['unlocks'][sid]={'switch':pos,'offset':table[sid],'start':start,'instructions':cs.lines(ins[start:start+10])}
Path('protocol-analysis/combat-authenticity-2026-09-30-shards-cache.json').write_text(json.dumps(report,indent=2)+'\n')
print(json.dumps(report,indent=2))
