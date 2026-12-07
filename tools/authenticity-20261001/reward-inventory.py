import sys
from pathlib import Path
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import cache950 as c
for k,b in c.archive(2,5).items():
 if k<150 and b[0]==2 and int.from_bytes(b[1:3],'big') in (16,20,24,28,30,40): print(k,int.from_bytes(b[1:3],'big'),b[:8].hex())
