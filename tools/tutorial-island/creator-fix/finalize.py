from pathlib import Path
import json,hashlib
r=Path(r'C:\Users\developer\Desktop\950RevTest');p=r/'tools/tutorial-island/creator-fix/manifest.json';j=json.loads(p.read_text());
for e in j:e['after']=hashlib.sha256((r/e['file']).read_bytes()).hexdigest()
p.write_text(json.dumps(j,indent=2))
