from pathlib import Path
import json,hashlib
r=Path(r'C:\Users\developer\Desktop\950RevTest');m=r/'tools/tutorial-island/admission-stage/published-manifest.json';j=json.loads(m.read_text());
for e in j['files']:e['after']=hashlib.sha256((r/e['file']).read_bytes()).hexdigest()
p=r/'Valthyron952/game/com/rs/game/player/client/Native950TutorialAdmissionAcceptance.java';j['files'].append({'file':str(p.relative_to(r)),'new':True,'before':None,'after':hashlib.sha256(p.read_bytes()).hexdigest()});m.write_text(json.dumps(j,indent=2))
