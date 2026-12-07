import sys
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
from dis950 import Image,EXE_950,fmt
img=Image(EXE_950)
for name,base,size,data,ex in img.secs:
 if not ex:continue
 for pat in (bytes.fromhex('807a1800'),bytes.fromhex('807a1804')):
  p=0
  while True:
   p=data.find(pat,p)
   if p<0:break
   block=img.dis(base+p,210)
   if any(i.mnemonic=='bswap' for i in block):
    print('CANDIDATE',hex(base+p))
    for i in block:print(fmt(i))
   p+=1
