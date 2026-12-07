from pathlib import Path
import runpy
root=Path(__file__).resolve().parents[2]
runpy.run_path(str(root/'tools/skills-authenticity/tetracompass-stage.py'))
stage=root/'tools/skills-authenticity/tetracompass-stage'
for name in ('Native950ArchaeologyCompassUi.java','Native950ArchaeologyCompassAcceptance.java','Native950ArchaeologyTetracompass.java','Native950ArchaeologyWikiPassAcceptance.java','Native950Interactions.java'):
 target=root/'Valthyron952/game/com/rs/game/player/client'/name
 backup=root/'backups/skills-authenticity-20260929/root'/target.relative_to(root)
 if target.exists() and not backup.exists():backup.parent.mkdir(parents=True,exist_ok=True);backup.write_bytes(target.read_bytes())
 target.write_bytes((stage/name).read_bytes())
name='archaeology-compass-ui-950.properties'
(root/'Valthyron952/resources/native950'/name).write_bytes((stage/'resources/native950'/name).read_bytes())
print('Published native996 compass, independent item targets, timed powering and blue excavation progress; Face-north remains under protocol investigation.')
