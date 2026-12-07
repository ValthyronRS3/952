import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3];sys.path.insert(0,str(root/'tools'))
import verify_950_ui_scripts as cs
m=json.loads((root/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
for op in ('0x3e8','0x3c2','0x6ae','0x7d8','0x610'):
 row=m[op];new=int(row['opcode950'],16)
 print(op,row,next((tuple(hex(i) if isinstance(i,int) else i for i in r) for r in cs.REG950 if r[0]==new)))
