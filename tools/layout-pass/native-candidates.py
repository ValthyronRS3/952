import sys,json
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
from dis950 import Image,EXE_950,fmt
d=json.loads((root/'protocol-analysis/950-native.json').read_text());img=Image(EXE_950)
img.pe.parse_data_directories(directories=[3]);bounds=[(img.base+e.struct.BeginAddress,img.base+e.struct.EndAddress) for e in img.pe.DIRECTORY_ENTRY_EXCEPTION]
for p in d['tables']['client']['packets']:
 if p['size']!=-2:continue
 for s in d['clientFunctions'].get(str(p['opcode']),[]):
  va=int(s,16);begin,end=next(((a,b) for a,b in bounds if a<=va<b),(va,va+4000))
  name='client'+str(p['opcode'])+'-'+hex(begin)+'.txt'
  (Path(__file__).resolve().parent/name).write_text('\n'.join(fmt(i) for i in img.dis(begin,min(end-begin,20000))),encoding='ascii')
  print(p['opcode'],hex(begin),hex(end),'length',end-begin)
