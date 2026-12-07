import json
from pathlib import Path
j=json.loads(Path('protocol-analysis/950-native.json').read_text())
for key in ('tables','clientFunctions','clientFingerprints'):
 v=j[key];print(key,type(v).__name__,str(v)[:600])
