"""Read-only paired950 Reprisal ability and UI census. No generated production pins."""
import hashlib
import json
import sys
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'))
import cache950 as cache
import verify_950_lodestones as decoder
import verify_950_ui_scripts as cs
import verify_950_components as components

def case(sid,key):
    ins,tail=decoder.script(sid)
    tables=decoder.switches(tail)
    found=[]
    for i,(_,_,opcode,operand,_) in enumerate(ins):
        if opcode != 0x51a or key not in tables[operand]: continue
        table=tables[operand]
        start=i+1+table[key]
        end=min([i+1+v for v in table.values() if i+1+v>start]+[len(ins)])
        found.append({'switch_instruction':i,'body':list(cs.lines(ins[start:end]))})
    return found

evidence={'revision':950,'struct':33650,'params':cache.params(33650),
          'constitution_enum6737_row33':cache.enum(6737).get(33),'scripts':{},'pins':{}}
for sid in (6570,9379,4252,11073,11077,10886,15411,6995,8426,6506,6583):
    raw=cache.archive(12,sid)[0]
    evidence['pins'][f'12.{sid}.0']=hashlib.sha256(raw).hexdigest()
    evidence['scripts'][str(sid)]=case(sid,33650)
for index,group,file in ((22,33650>>5,33650&31),(17,6737>>8,6737&255),(2,69,32628),(2,69,32613),(19,37630>>8,37630&255),(8,799,0),(3,1430,66)):
    try:
        evidence['pins'][f'{index}.{group}.{file}']=hashlib.sha256(cache.archive(index,group)[file]).hexdigest()
    except Exception as error: evidence['pins'][f'{index}.{group}.{file}']=str(error)
evidence['unlock_varbit32628_raw']=cache.archive(2,69)[32628].hex()
evidence['target_varbit32613_raw']=cache.archive(2,69)[32613].hex()
evidence['actionbar_use_component']=components.decode(cache.archive(3,1430)[66])
evidence['counter']='No8110 stack flag and no11077/10886 exact case. No invented damage counter.'
evidence['recast_click']='1430:66 has option1 Use,mask2097154, no onOp/onClick and only onDragComplete7001. Generic cooldown arc is presentation; direct click has no per-ability script veto. This does not substitute for actual GUI/keybind validation.'
out=ROOT/'protocol-analysis/combat-authenticity-2026-09-30-reprisal24-cache.json'
out.write_text(json.dumps(evidence,indent=2)+'\n',encoding='utf-8')
print(json.dumps(evidence,indent=2))
