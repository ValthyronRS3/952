import json
from pathlib import Path
m=json.loads(Path('protocol-analysis/ui-scripts-950-evidence.json').read_text())
for k,v in m['registrationAlignment'].items():
 if isinstance(v,dict) and '0x748' in v:print(k,v['0x748'])
