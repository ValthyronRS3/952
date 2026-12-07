import sys,hashlib
from pathlib import Path
sys.dont_write_bytecode=True;sys.path.insert(0,'tools');import cache950
from inspect_native947_interface_slots import archive
keys=[(12,s,0) for s in [2526,3873,12377,13749]]
keys += [(22,s>>5,s&31) for s in [40648,52681,25701,25702,41779]]
keys += [(17,e>>8,e&255) for e in [1443,6386,8460,8461,8462,14112]]
keys += [(2,69,b) for b in [49712,47982,60439,28964,28965,41260,41261]]
lines=['# Current2721 compound settings, direct animation-hide bit and font getter evidence.','count='+str(len(set(keys)))]
for idx,arc,file in sorted(set(keys)):
 raw=archive(idx,arc)[file]
 lines.append(f'{idx}.{arc}.{file}={hashlib.sha256(raw).hexdigest()}')
Path('Valthyron952/resources/native950/compound-game-settings-950.properties').write_text('\n'.join(lines)+'\n')
print('Pinned',len(keys),'definitions')
