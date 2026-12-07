import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
import cache950
import verify_950_ui_scripts as cs
from inspect_native947_pending_settings import settings_row
from inspect_native947_interface_slots import enum,params

menus=enum(14569)
roots=enum(14568)
result={"roots":roots,"rows":[]}
for category,rowid in menus.items():
    try: row=settings_row(rowid)
    except Exception: continue
    result['rows'].append(dict(category=category,id=rowid,fields=row,settings=[
        dict(slot=(i if category==0 else ((category+15)<<8)+i),id=s,params=params(s))
        for i,s in enumerate(row.get(2,[]))]))
out=Path(__file__).resolve().parents[1]/'tools/settings-pass/combat/cache-settings-2721.json'
out.parent.mkdir(parents=True,exist_ok=True)
out.write_text(json.dumps(result,indent=2),encoding='utf-8')
for row in result['rows']:
    print(row['category'],row['id'],row['fields'].get(0),row['fields'].get(1),row['fields'].get(3))
root=Path(__file__).resolve().parents[1]
mapping=json.loads((root/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
inv={int(v['opcode950'],16):int(k,16) for k,v in mapping.items()}
from inspect_native947_interface_slots import archive
for sid in [2929,2957,2970,2991,2992,5590,5591,2830,20385,20386,2510,2513,5181,7909,9395,16146,2523,14946,18935,5178,2912,7961,18933,2973,2524,2526]:
    ins,tail=cs.decode(archive(12,sid)[0],inv,cs.WIDTHS950_CLIENT)
    (out.parent/('cs'+str(sid)+'.txt')).write_text('\n'.join(cs.lines(ins))+'\nFOOTER '+tail.hex(),encoding='utf-8')

ins,tail=cs.decode(archive(12,2526)[0],inv,cs.WIDTHS950_CLIENT)
pos=17;tables=[]
for _ in range(tail[16]):
    n=int.from_bytes(tail[pos:pos+2],'big');pos+=2;tab={}
    for _ in range(n):
        k=int.from_bytes(tail[pos:pos+4],'big',signed=True)
        v=int.from_bytes(tail[pos+4:pos+8],'big',signed=True);pos+=8;tab[k]=v
    tables.append(tab)
bindings=[]
for row in result['rows']:
    if row['category'] not in [15,16,25,26,27,28,29]: continue
    for setting in row['settings']:
        sid=setting['id'];offset=tables[0].get(sid)
        if offset is None: code=[]
        else:
            begin=2+offset;end=begin
            while end<len(ins):
                end+=1
                if ins[end-1][2]==0x495:break
            code=cs.lines(ins[begin:end])
        bindings.append(dict(row=setting['slot'],id=sid,label=setting['params'].get(7527,setting['params'].get(5390)),code=code))
(out.parent/'combat-reader-bindings.json').write_text(json.dumps(bindings,indent=2),encoding='utf-8')
