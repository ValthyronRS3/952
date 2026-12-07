import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
from dis950 import Image,EXE_950,fmt
d=json.loads((root/'protocol-analysis/950-native.json').read_text());img=Image(EXE_950)
zero={p['opcode'] for p in d['tables']['server']['packets'] if p['size']==0}
for h in d['handlers']:
 if h['opcode'] not in zero:continue
 at=int(h['parserTarget'],16);ins=[]
 for i in img.dis(at,700):
  ins.append(fmt(i))
  if i.mnemonic=='ret':break
 print('SERVER',h['opcode'],h['parserTarget']);print('\n'.join(ins))
