from pathlib import Path
import hashlib,json,shutil
root=Path(__file__).resolve().parents[2];server=root/'Valthyron952';stage=root/'tools/skills-authenticity/dg-construction-stage';base=Path('game/com/rs/game/player/client')
baseline=json.loads((stage/'baseline.json').read_text());backup=root/'backups/skills-authenticity-20260929/root/pass36';manifest=[]
files={str(base/p.name):p for p in stage.glob('*.java')}
files['resources/native950/dg-construction-950.properties']=stage/'native950/dg-construction-950.properties'
for rel,src in files.items():
 dest=server/rel
 if rel in baseline:assert hashlib.sha256(dest.read_bytes()).hexdigest()==baseline[rel],f'Shared source changed: {rel}'
 elif dest.exists():raise RuntimeError(f'New file already present: {rel}')
for rel,src in files.items():
 dest=server/rel
 if dest.exists():
  saved=backup/rel;assert not saved.exists(),saved;saved.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(dest,saved)
 dest.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(src,dest)
 manifest.append({'path':rel,'sha256':hashlib.sha256(dest.read_bytes()).hexdigest(),'baseline':baseline.get(rel)})
(stage/'published-manifest.json').write_text(json.dumps(manifest,indent=2))
print('Published root36',len(files),'files including coherent76/82 shared seams')
