import json
from pathlib import Path
p=Path(__file__).resolve().parents[2]/'protocol-analysis/950-native.json'
d=json.loads(p.read_text());print(d.keys())
for k,v in d.items():
 if isinstance(v,dict):print(k,v.keys())
 elif isinstance(v,list):print(k,len(v),v[0] if v else None)
for p in d['tables']['client']['packets']:
 if p['size']==-2:
  print('VARIABLE2',p['opcode'],d['clientFunctions'].get(str(p['opcode'])))
