import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[3];sys.path.insert(0,str(root/'tools'))
import verify_950_ui_scripts as cs
print(cs.REG950[:2])
m=json.loads((root/'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
for op in ('0x5e6','0x193','0x2b3','0x195','0x6fe'):
 print(op,m.get(op))
