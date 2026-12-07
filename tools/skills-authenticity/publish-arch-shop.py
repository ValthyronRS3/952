from pathlib import Path
import shutil, subprocess, sys

root=Path(__file__).resolve().parents[2]
subprocess.run([sys.executable,str(root/'tools/skills-authenticity/arch-shop-stage.py')],check=True)
stage=root/'tools/skills-authenticity/arch-shop-stage'
client=root/'Valthyron952/game/com/rs/game/player/client'
backup=root/'backups/skills-authenticity-20260929/root'
for path in stage.glob('*.java'):
    target=client/path.name
    saved=backup/target.relative_to(root)
    if target.exists() and not saved.exists():
        saved.parent.mkdir(parents=True,exist_ok=True)
        shutil.copy2(target,saved)
    shutil.copy2(path,target)
shutil.copy2(stage/'resources/native950/archaeology-guild-shop-950.properties',root/'Valthyron952/resources/native950/archaeology-guild-shop-950.properties')
print('Published native Archaeology Guild Shop against latest shared router')
