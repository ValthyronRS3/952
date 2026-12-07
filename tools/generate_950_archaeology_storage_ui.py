#!/usr/bin/env python3
"""Reproduce the paired950 read-only Archaeology material catalogue UI contract."""
import hashlib,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as c
ROOT=Path(__file__).resolve().parents[1];pins={}
def pin(i,g,f):
 raw=c.archive(i,g)[f];pins[f'{i}.{g}.{f}']=hashlib.sha256(raw).hexdigest();return raw
mapping=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950'];inverse={int(v['opcode950'],16):int(k,16) for k,v in mapping.items()}
rows={i:c.decode(pin(3,477,i)) for i in c.archive(3,477)}
assert len(rows)==22 and all(r['_consumed']==r['_len'] for r in rows.values())
assert rows[0]['onLoad'][5]=='Material Storage'
assert rows[2]['onLoad']==[14949] and rows[2]['onInvTransmit']==[14950] and rows[2]['invTransmit']==[885]
assert rows[11]['ops']==['Close'] and rows[11]['optionMask']==2
assert rows[21]['onOp']==[14958]
for n in [14058,13152]:pin(17,n>>8,n&255)
materials=c.cs.cache.enum(14058);assert len(materials)==47 and materials[0]==49444 and materials[1]==49445
for item in materials.values():pin(19,item>>8,item&255)
assert pin(2,5,885)==bytes.fromhex('02002d00')
for comp in [732,735]:pin(3,1477,comp)
scripts={}
for sid in [8420,14949,14950,14952,14953,14954,14955,14956,14957,14958,14959,29,11145,8389,1364]:
 ins,tail=c.cs.decode(pin(12,sid,0),inverse);scripts[str(sid)]=c.cs.lines(ins)
assert any(op==0x511 and arg==(0,885) for _,_,op,arg,_ in c.cs.decode(c.archive(12,14955)[0],inverse)[0])
assert any(op==0x511 and arg==(0,49444) for _,_,op,arg,_ in c.cs.decode(c.archive(12,14953)[0],inverse)[0])
resource='# Native read-only Archaeology material catalogue477; container885.\r\n'+''.join(k+'='+v+'\r\n' for k,v in sorted(pins.items()))
(ROOT/'Valthyron952/resources/native950/archaeology-storage-ui-950.properties').write_bytes(resource.encode('ascii'))
evidence=dict(interface=477,container=885,components=rows,scripts=scripts,materials=materials,pins=pins,scope='Read-only catalogue and quantity/details; no invented withdrawal controls. Script14953 intentionally excludes tutorial49444/49445. Interactive660 and collection/relic interfaces remain separate.',source='https://runescape.wiki/w/Material_storage_container')
(ROOT/'protocol-analysis/archaeology-storage-ui-950-evidence.json').write_text(json.dumps(evidence,indent=2)+'\n',encoding='utf-8')
print('PASS22components/47materialidentities/45ordinarymaterials/',len(pins),'pins')
