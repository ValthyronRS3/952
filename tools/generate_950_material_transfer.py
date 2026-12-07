#!/usr/bin/env python3
"""Paired950 interactive material storage660 and direct slot contract."""
import hashlib,json,sys,struct
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
ROOT=Path(__file__).resolve().parents[1];pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins[f'{i}.{g}.{f}']=hashlib.sha256(raw).hexdigest();return raw
mapping=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950'];inverse={int(v['opcode950'],16):int(k,16) for k,v in mapping.items()}
rows={i:c.decode(pin(3,660,i)) for i in c.archive(3,660)}
assert len(rows)==31 and all(r['_consumed']==r['_len'] for r in rows.values())
assert rows[0]['onLoad']==[8420,43253761,43253773,43253762,43253774,'Material Storage',21218,1007]
assert rows[2]['onLoad']==[14907] and rows[14]['ops']==['Close']
assert rows[8]['onLoad'][-1]=='Withdraw All' and rows[9]['onLoad'][-1]=='Deposit All'
assert rows[28]['optionMask']==rows[30]['optionMask']==2
assert pin(2,5,885).hex()=='02002d00'
assert pin(2,69,47022).hex()=='0100249702101100'
pin(2,60,9367);pin(2,5,93);pin(17,14058>>8,14058&255)
materials=c.cs.cache.enum(14058)
assert len(materials)==47 and materials[0]==49444 and materials[1]==49445
for ident in materials.values():pin(19,ident>>8,ident&255)
for ident in (116438,117403,117404,125134,129017):pin(16,ident>>8,ident&255)
for comp in (732,735):pin(3,1477,comp)
scripts={};decoded={}
for sid in (8420,14907,14908,14909,14910,14911,9234,9235,9236,9237,9239,9240,9241,12092,12093,14683,15057,29,11145,8389,1364):
 ins,tail=c.cs.decode(pin(12,sid,0),inverse);scripts[str(sid)]=c.cs.lines(ins);decoded[sid]=(ins,tail)
# Both660 grids share the exact branch in9239; dynamic child is the actual container slot.
ins,tail=decoded[9239];count=tail[16];at=17;switches=[]
for _ in range(count):
 n=struct.unpack_from('>H',tail,at)[0];at+=2;table={}
 for k in range(n):
  key,offset=struct.unpack_from('>ii',tail,at);at+=8;table[key]=offset
 switches.append(table)
assert switches[0][660<<16|19]==switches[0][660<<16|26]==258
assert any(op==0x30 and arg==47022<<8 for _,_,op,arg,_ in decoded[14683][0])
(ROOT/'Valthyron952/resources/native950/material-transfer-950.properties').write_bytes(('# Native material transfer660, direct slot menus and containers93/885.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))).encode())
evidence=dict(components=rows,scripts=scripts,switches=switches,materials=materials,pins=pins,contract=dict(interface=660,backpackComponent=19,storageComponent=26,close=14,withdrawAll=28,depositAll=30,options=['1','5','10','All','X'],capacityVarbit=47022,capacityFormula='min(45,30+5*upgrade)',localPolicy='Preserve existing full45-type local storage access. Publish visual upgrade3 only while660 is open; no earned qualification or upgrade is saved. Tutorial materials remain accessible through existing workbench menu. Notes and modified materials are not converted.'),source='https://runescape.wiki/w/Material_storage_container')
(ROOT/'protocol-analysis/material-transfer-950-evidence.json').write_text(json.dumps(evidence,indent=2)+'\n',encoding='utf-8')
print('PASS material transfer660:',len(pins),'pins; exact direct slots and five quantity options')
