import sys,struct
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
from dis950 import Image,EXE_950,fmt
img=Image(EXE_950);target=0x1403f2eb0
for name,base,size,data,ex in img.secs:
 p=0
 while True:
  p=data.find(struct.pack('<Q',target),p)
  if p<0:break
  print('REF',name,hex(base+p),'VTABLE_MINUS_20',hex(base+p-0x20))
  print('TABLE',img.read(base+p-0x20,0x38).hex());p+=1
