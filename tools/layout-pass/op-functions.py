import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
from dis950 import Image,EXE_950,fmt
import verify_950_lodestones as l
img=Image(EXE_950)
registry={int(r.split('\t')[0],16):int(r.split('\t')[1],16) for r in (root/'Valthyron952/reports/r3-decoder3-cs2-registry-950.tsv').read_text().splitlines()[1:]}
for norm in (0x784,):
 raw=next((r for r,n in l.INVERSE.items() if n==norm),norm);va=registry[raw]
 print('NORMALIZED',hex(norm),'RAW',hex(raw),'VA',hex(va))
 for i in img.dis(va,256):
  print(fmt(i))
  if i.mnemonic=='ret':break
