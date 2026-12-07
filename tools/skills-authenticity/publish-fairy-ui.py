from pathlib import Path
import runpy
root=Path(__file__).resolve().parents[2]
runpy.run_path(str(root/'tools/skills-authenticity/fairy-stage.py'))
stage=root/'tools/skills-authenticity/fairy-stage'
for file in stage.glob('*.java'):
 target=root/'Valthyron952/game/com/rs/game/player/client'/file.name
 backup=root/'backups/skills-authenticity-20260929/root'/target.relative_to(root)
 if target.exists() and not backup.exists():backup.parent.mkdir(parents=True,exist_ok=True);backup.write_bytes(target.read_bytes())
 target.write_bytes(file.read_bytes())
for file in (stage/'resources/native950').iterdir():(root/'Valthyron952/resources/native950'/file.name).write_bytes(file.read_bytes())
print('Published portable fairy-ring784, persistent log/favourites and exact backpack/equipment charges; rebased shared router.')
