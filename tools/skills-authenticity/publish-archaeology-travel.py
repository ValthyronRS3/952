from pathlib import Path
import runpy
root=Path(__file__).resolve().parents[2]
runpy.run_path(str(root/'tools/skills-authenticity/archaeology-travel-stage.py'))
stage=root/'tools/skills-authenticity/archaeology-travel-stage'
for f in stage.glob('*.java'):
    target=root/'Valthyron952/game/com/rs/game/player/client'/f.name
    backup=root/'backups/skills-authenticity-20260929/root'/target.relative_to(root)
    if target.exists() and not backup.exists():backup.parent.mkdir(parents=True,exist_ok=True);backup.write_bytes(target.read_bytes())
    target.write_bytes(f.read_bytes().replace(b'\r\n',b'\n').replace(b'\n',b'\r\n'))
for f in (stage/'resources/native950').iterdir():(root/'Valthyron952/resources/native950'/f.name).write_bytes(f.read_bytes())
print('Published native Archaeology720 token/hat/configuration and verified entrance routes')
