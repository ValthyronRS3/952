from pathlib import Path
import shutil,json,hashlib
root=Path(__file__).resolve().parents[2];server=root/'Valthyron952';stage=root/'tools/skills-authenticity/invention-tutorial-stage';backup=root/'backups/skills-authenticity-20260929/root/tutorial37'
assert not (stage/'published-manifest.json').exists(),'Already published'
baseline=json.loads((stage/'baseline.json').read_text())
for rel,want in baseline.items():assert hashlib.sha256((server/rel).read_bytes()).hexdigest()==want,rel
manifest=[]
for source in list(stage.glob('*.java'))+list((stage/'native950').glob('*.properties')):
 rel=(Path('game/com/rs/game/player')/source.name if source.name=='Skills.java' else Path('game/com/rs/game/player/client')/source.name) if source.suffix=='.java' else Path('resources/native950')/source.name
 dest=server/rel;prior=backup/rel
 if dest.exists() and not prior.exists():prior.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(dest,prior)
 dest.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(source,dest)
 manifest.append({'file':str(rel).replace('\\','/'),'sha256':hashlib.sha256(dest.read_bytes()).hexdigest()})
(stage/'published-manifest.json').write_text(json.dumps(manifest,indent=2));print('Published root37',len(manifest),'files')
