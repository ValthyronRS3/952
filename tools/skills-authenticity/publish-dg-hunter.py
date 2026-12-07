"""Publish validated root35 against current shared seams with once-only backups."""
from pathlib import Path
import shutil,json,hashlib
root=Path(__file__).resolve().parents[2]
stage=root/'tools/skills-authenticity/dg-hunter-stage'
backup=root/'backups/skills-authenticity-20260929/root'
assert not (stage/'published-manifest.json').exists(),'Already published; rebase explicit subsequent edits instead'
manifest=[]
for source in list(stage.glob('*.java'))+list((stage/'native950').glob('*.properties')):
    rel=Path('Valthyron952/game/com/rs/game/player/client')/source.name if source.suffix=='.java' else Path('Valthyron952/resources/native950')/source.name
    dest=root/rel
    if dest.exists():
        prior=backup/rel
        if not prior.exists():prior.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(dest,prior)
    dest.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(source,dest)
    manifest.append({'file':str(rel).replace('\\','/'),'sha256':hashlib.sha256(dest.read_bytes()).hexdigest()})
(stage/'published-manifest.json').write_text(json.dumps(manifest,indent=2))
print('Published',len(manifest),'root35 Hunter source/resource files')
