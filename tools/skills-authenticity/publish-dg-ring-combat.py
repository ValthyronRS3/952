from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[2]
main=root/'Valthyron952/game/com/rs/game/player/client'
assert (main/'Native950DgRing.java').exists(),'Ring78 authority must publish first'
stage=root/'tools/skills-authenticity/dg-ring-combat-stage'
backup=root/'backups/skills-authenticity-20260929/root'
manifest=[]
for source in stage.glob('*.java'):
    target=main/source.name
    if target.exists():
        prior=backup/source.name
        if not prior.exists():prior.write_bytes(target.read_bytes())
    target.write_bytes(source.read_bytes())
    manifest.append({'file':str(target.relative_to(root)).replace('\\','/'),'sha256':hashlib.sha256(target.read_bytes()).hexdigest()})
(stage/'published-manifest.json').write_text(json.dumps(manifest,indent=2))
print('Published',len(manifest),'root34 combat source files')
