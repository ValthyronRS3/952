"""Read-only paired-cache trace of Equipment Stats scripts and item combat parameters."""
import hashlib
import sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
import cache950 as cache
import verify_950_lodestones as reader
import verify_950_ui_scripts as cs2

def main():
    out = []
    pins = {}
    for sid in (8453, 8454, 8461, 8463, 8465):
        raw = cache.archive(12, sid)[0]
        pins[f'12.{sid}.0'] = hashlib.sha256(raw).hexdigest()
        ins, tail = reader.script(sid)
        out.append(f'SCRIPT {sid} sha256={hashlib.sha256(raw).hexdigest()} instructions={len(ins)}')
        for i, line in enumerate(cs2.lines(ins)):
            op, arg = ins[i][2:4]
            if op in (0x1ca, 0x195):
                line += f' domain={(arg >> 24) & 255} id={(arg >> 8) & 65535}'
            elif op in (0x30, 0xa2):
                line += f' varbit={(arg >> 8) & 65535}'
            out.append(f'{i:4d} {line}')
        out.append('SWITCHES ' + repr(reader.switches(tail)))
    dest = ROOT / 'protocol-analysis/combat-authenticity-2026-09-30-equipment-stats-scripts.txt'
    dest.write_text('\n'.join(out), encoding='utf-8')
    for vid in (1037,1038,1039,11308,3531,3532,3561,3562,711,3563,3596,712,713,714,11217,715,716,717,718):
        pins[f'2.60.{vid}'] = hashlib.sha256(cache.archive(2,60)[vid]).hexdigest()
    for bid in (22841,22842):
        pins[f'2.69.{bid}'] = hashlib.sha256(cache.archive(2,69)[bid]).hexdigest()
    for enum_id in (6744,7443,12907,12983,13018,13019):
        pins[f'17.{enum_id >> 8}.{enum_id & 255}'] = hashlib.sha256(cache.archive(17,enum_id >> 8)[enum_id & 255]).hexdigest()
    for item in (1205,45528,45529,841,9185,25891,9144,9245,25648,25660,1381,55540,55542,55490,20171,882):
        pins[f'19.{item >> 8}.{item & 255}'] = hashlib.sha256(cache.archive(19,item >> 8)[item & 255]).hexdigest()
    for struct in (14921,14924,14939,14940,14941,14938,19415,14937,48358,48359,14738,14746,14793,14800):
        pins[f'22.{struct >> 5}.{struct & 31}'] = hashlib.sha256(cache.archive(22,struct >> 5)[struct & 31]).hexdigest()
    prop = ROOT / 'Valthyron952/resources/native950/equipment-stats-combat-950.properties'
    prop.write_text('# Current950 Equipment Stats consumers and variable definitions.\ncount='+str(len(pins))+'\n'+'\n'.join(k+'='+v for k,v in sorted(pins.items()))+'\n', encoding='ascii')
    print(dest)
    print(f'{len(pins)} verified pins: {prop}')

if __name__ == '__main__':
    main()
