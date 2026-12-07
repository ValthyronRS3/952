"""Read-only Army input derivation, including exact native grouped-child resolver bytes."""
import sys,json,hashlib,struct
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,'tools')
import cache950 as cache, verify_950_ui_scripts as scripts, verify_950_lodestones as definitions

exe=Path('OpenNXT/data/clients/950/win64/original/rs2client.exe').read_bytes()
pe=struct.unpack_from('<I',exe,0x3c)[0]
count=struct.unpack_from('<H',exe,pe+6)[0]
optional=pe+24
optional_size=struct.unpack_from('<H',exe,pe+20)[0]
base=struct.unpack_from('<Q',exe,optional+24)[0]
address=0x1401f5ece
relative=address-base
block=None
for n in range(count):
    offset=optional+optional_size+n*40
    virtual_size,virtual_address,raw_size,pointer=struct.unpack_from('<IIII',exe,offset+8)
    if virtual_address<=relative<virtual_address+max(virtual_size,raw_size):
        start=pointer+relative-virtual_address
        block=exe[start:start+12]
assert block==bytes.fromhex('85c07e0883c00fc1e00803d0')
# Exact x86-64 bytes independently match the existing Notes proof:
# test eax,eax; jle +8; add eax,15; shl eax,8; add edx,eax.
# The branch lands immediately after add edx,eax, so group0 uses child directly.
out={'nativeResolver':{'address':hex(address),'bytes':block.hex(),
     'executableSHA256':hashlib.sha256(exe).hexdigest(),
     'instructions':['test eax,eax','jle 0x1401f5eda','add eax,15','shl eax,8','add edx,eax']},
     'select':{'interface':635,'component':13,'groups':[1,2,3,4],'child':1,
     'wireSlots':[(n+15)*256+1 for n in range(1,5)],'option':1},
     'remove':{'components':[20,23,26,29],'slot':-1,'option':1},
     'customise':{'abilityStruct':33965,'option':2},'scripts':{}}
for sid in [15938,7858,18298,18299,6995,8426]:
    raw=cache.archive(12,sid)[0]
    instructions,tail=scripts.decode(raw,definitions.INVERSE,scripts.WIDTHS950_CLIENT)
    out['scripts'][str(sid)]={'sha256':hashlib.sha256(raw).hexdigest(),
        'instructions':list(scripts.lines(instructions)),'switches':definitions.switches(tail)}
Path('protocol-analysis/combat-authenticity-2026-09-30-army-input-proof.json').write_text(json.dumps(out,indent=2),encoding='utf-8')
print('PASS exact950 native resolver: Army Select slots4097/4353/4609/4865, child1')
