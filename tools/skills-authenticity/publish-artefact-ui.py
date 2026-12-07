from pathlib import Path
import runpy
root=Path(__file__).resolve().parents[2]
runpy.run_path(str(root/'tools/skills-authenticity/artefact-ui-stage.py'))
stage=root/'tools/skills-authenticity/artefact-stage'
for name in ('Native950ArchaeologyArtefactUi.java','Native950ArchaeologyArtefactUiAcceptance.java','Native950ArchaeologyItems.java','Native950ArchaeologyUi.java'):
 target=root/'Valthyron952/game/com/rs/game/player/client'/name
 backup=root/'backups/skills-authenticity-20260929/root'/target.relative_to(root)
 if target.exists() and not backup.exists():backup.parent.mkdir(parents=True,exist_ok=True);backup.write_bytes(target.read_bytes())
 target.write_bytes((stage/name).read_bytes())
for name in ('archaeology-artefact-ui-950.properties','archaeology-artefact-ui-950.tsv'):
 (root/'Valthyron952/resources/native950'/name).write_bytes((stage/'resources/native950'/name).read_bytes())
print('Published native Artefact Information694, item routes, lifetime refresh and1071pins')
