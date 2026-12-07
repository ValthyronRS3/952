import json
from pathlib import Path
j=json.loads(Path('protocol-analysis/950-native.json').read_text())
for op in (2,25,35,54,65):
 print(op,j['clientFunctions'].get(str(op)),str(j['clientFingerprints'].get(str(op)))[:1400])
