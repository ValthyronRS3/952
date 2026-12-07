"""Publish a validated root32 overlay, preserving once-only backups."""
from pathlib import Path
import shutil,json,hashlib
root=Path(__file__).resolve().parents[2];stage=root/'tools/skills-authenticity/dg-fletching-stage'
backup=root/'backups/skills-authenticity-20260929/root';manifest=[]
for source in list(stage.glob('*.java'))+list((stage/'resources/native950').glob('*.properties')):
 rel=Path('Valthyron952/game/com/rs/game/player/client')/source.name if source.suffix=='.java' else Path('Valthyron952/resources/native950')/source.name
 dest=root/rel
 if dest.exists():
  target=backup/rel
  if not target.exists():target.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(dest,target)
 dest.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(source,dest)
 manifest.append({'file':str(rel),'sha256':hashlib.sha256(dest.read_bytes()).hexdigest()})
(stage/'published-manifest.json').write_text(json.dumps(manifest,indent=2))
print('Published',len(manifest),'root32 source/resource files')
