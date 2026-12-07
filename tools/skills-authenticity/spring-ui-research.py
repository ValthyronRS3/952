from pathlib import Path
import sys,json
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
matches=[]
for path in Path(c.CACHE,'3').glob('*.dat'):
    face=int(path.stem)
    for child,raw in c.archive(3,face).items():
        if any(s in raw.lower() for s in (b'spring cleaner',b'quick upgrade',b'springs used')):
            matches.append((face,child))
print(json.dumps(matches))
sys.path.insert(0,str(root/'Valthyron952/tools/retaliate'))
import _cache950 as d
decoded={str(i):d.decode_component(raw) for i,raw in c.archive(3,1615).items()}
out=root/'protocol-analysis/skills-authenticity-validation-20260929/spring-ui-1615.json'
out.write_text(json.dumps(decoded,indent=2,default=str),encoding='utf8')
for key,row in decoded.items():
    shown={k:v for k,v in row.items() if v and (k in ('text','options','ops','eventMask','parent','onLoad','onVarpTransmit','varpTransmit') or k.startswith('onOp'))}
    if shown:print(key,json.dumps(shown))
