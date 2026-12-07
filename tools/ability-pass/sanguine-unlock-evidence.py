import sys, hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(root/'tools'))
import cache950 as c
import dis950 as d
print('struct.53444',c.params(53444))
for idx,group,file,label in [(22,53444>>5,53444&31,'struct.53444'),(2,69,62141,'varbit.62141'),(19,63964>>8,63964&255,'item.63964')]:
    raw=c.archive(idx,group)[file]
    print(label,hashlib.sha256(raw).hexdigest(),raw.hex() if idx==2 else '')
img=d.Image(d.EXE_950)
for address,length in [(0x1400a9482,0x44),(0x140339fce,0x19),(0x14033a11a,0x1c),(0x14033a265,0x32)]:
    for ins in img.dis(address,length): print(d.fmt(ins))
print(img.read(0x140b78e78,55).split(b'\0')[0].decode())
