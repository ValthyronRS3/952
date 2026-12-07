import sys,struct
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
from dis950 import Image,EXE_950,fmt
img=Image(EXE_950)
for target in (0x1403f2dd0,0x1403f2d10):
 print('TARGET',hex(target))
 for name,base,size,data,ex in img.secs:
  if not ex:continue
  p=0
  while True:
   p=data.find(b'\xe8',p)
   if p<0 or p+5>len(data):break
   if base+p+5+struct.unpack_from('<i',data,p+1)[0]==target:
    print('CALL',hex(base+p))
    for i in img.dis(base+p-16,64):print(fmt(i))
   p+=1
