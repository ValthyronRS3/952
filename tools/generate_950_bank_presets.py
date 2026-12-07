#!/usr/bin/env python3
"""Derive current18-slot bank presets from CS2 switch tables and pin their nativeUI assets."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
ROOT=Path(__file__).resolve().parents[1]
M=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
INV={int(v['opcode950'],16):int(k,16) for k,v in M.items()}
pins={};scripts={}
def pin(index,group,file):
    raw=c.archive(index,group)[file];pins[f'{index}.{group}.{file}']=hashlib.sha256(raw).hexdigest();return raw
def script(sid):
    raw=pin(12,sid,0);ins,tail=c.cs.decode(raw,INV)
    scripts[sid]={'instructions':c.cs.lines(ins),'footer':tail.hex(),'args':[int.from_bytes(tail[n:n+2],'big') for n in(10,12,14)]}
    return ins,tail
def cases(sid):
    ins,tail=script(sid);assert tail[16]==1
    si=next(i for i,row in enumerate(ins) if row[2]==0x51a);n=int.from_bytes(tail[17:19],'big');pos=19;result={}
    for _ in range(n):
        key=int.from_bytes(tail[pos:pos+4],'big',signed=True);delta=int.from_bytes(tail[pos+4:pos+8],'big',signed=True);pos+=8
        result[key]=ins[si+1+delta:]
    return result
containers=cases(15906);names=cases(15898);inventory=cases(15900);equipment=cases(15902);familiar=cases(15904)
rows=[]
for index in range(1,19):
    row={'slot':index,'inventory':containers[index][0][3][1],'equipment':containers[index][2][3][1],
        'nameVarbit':names[index][0][3]>>8,'inventoryDisabledVarbit':inventory[index][0][3]>>8,
        'equipmentDisabledVarbit':equipment[index][0][3]>>8,'familiarEnabledVarbit':familiar[index][0][3]>>8}
    assert containers[index][0][2]==0x511 and names[index][0][2]==0x30
    for key,size in [('inventory',28),('equipment',19)]:
        raw=pin(2,5,row[key]);assert raw==bytes([2,size>>8,size&255,0]),(row[key],raw.hex())
    rows.append(row)
assert rows[0]['inventory']==706 and rows[-1]['equipment']==951
ui={}
for component,raw in c.archive(3,517).items():
    ui[component]=c.decode(pin(3,517,component));assert ui[component]['_consumed']==len(raw)
assert ui[303]['onLoad']==[6233,-2147483645,-1,28228,'Overwrite']
assert ui[68]['onOp']==[13941,-2147483644,1] and ui[69]['onOp']==[13941,19,1]
# CS8472 proves the current preset-worn layout root283 maps its interactive grid to289.
layout=cases(8472)[(517<<16)|283]
assert layout[6][3]==(0,(517<<16)|289)
for sid in (13746,13748,9313,13940,13945,13372,13373,3855,3857,10754,13942,13943,14388,13946,13944,15927,13939,6963,11905,11906,14395,14402,14397,14390,14391,14392,14393,14394,15929,15897,15861,15895,15922,592,15924,15923,15925,15977,13941,8471,8469,8477,8478):script(sid)
for sid in (13943,13945,13946,592):assert scripts[sid]['args']==[0,0,0]
assert scripts[8471]['args']==[2,0,0]
varbits={22179,22186,22187,26188,24930,39433,45191,45226,45228,49662}
for row in rows:
    varbits.update(row[k] for k in ('nameVarbit','inventoryDisabledVarbit','equipmentDisabledVarbit','familiarEnabledVarbit'))
varEvidence={}
for ident in sorted(varbits):varEvidence[ident]=pin(2,69,ident).hex()
pin(17,8657>>8,8657&255);pin(2,5,741)
report={'rows':rows,'bindings':pins,'vars':varEvidence,'ui':ui,'scripts':scripts,'equipmentPreviewRoot':283,'inventoryGrid':279,'equipmentGrid':289,'mechanicsSource':'https://runescape.wiki/w/Bank_preset','limits':'Preset data are item selectors, never economic copies.18 ordinary presets bound; global familiar preset19 not yet transferred. Live rendering requires validation.'}
(ROOT/'protocol-analysis/bank-presets-950-evidence.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
(ROOT/'Valthyron952/resources/native950/bank-presets-950.json').write_text(json.dumps({'rows':rows,'bindings':pins},indent=2)+'\n',encoding='utf-8')
print(f'PASS18preset slots: {len(pins)} pins, actual switch-table containers and flags, grids279/289')
