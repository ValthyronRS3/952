from pathlib import Path
import hashlib,json,datetime
root=Path(r'C:\Users\developer\Desktop\950RevTest'); stage=root/'tools/tutorial-island/admission-stage'; backup=root/'backups/skills-authenticity-20260929/support'; manifest=[]
for p in stage.rglob('*'):
 if not p.is_file() or p.suffix not in ('.java','.kt','.properties') or p.name=='Native950Interactions.java': continue
 rel=p.relative_to(stage); target=root/rel
 if p.name=='Native950TutorialCombat.java':p.write_bytes(p.read_bytes().replace(b'six-second death display',b'six-tick death animation'))
 before=target.read_bytes() if target.exists() else None
 if before is not None:
  b=backup/rel
  if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);b.write_bytes(before)
 target.parent.mkdir(parents=True,exist_ok=True); target.write_bytes(p.read_bytes())
 manifest.append({'file':str(rel),'new':before is None,'before':hashlib.sha256(before).hexdigest() if before is not None else None,'after':hashlib.sha256(p.read_bytes()).hexdigest()})
(stage/'published-manifest.json').write_text(json.dumps({'utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'files':manifest},indent=2))
print('\n'.join(x['file'] for x in manifest))
