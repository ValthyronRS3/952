from pathlib import Path
import shutil,runpy
root=Path.cwd();backup=root.parent/'backups/skills-authenticity-20260929/production'
names=['Native950DndHerbyWerby.java','Native950Interactions.java','Native950GroundPickup.java','Native950BankExtras.java','Native950InventoryDestroy.java']
for name in names:
 p=root/'game/com/rs/game/player/client'/name;b=backup/p.relative_to(root)
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
# Regenerate patches from the latest source, preserving other agents' current changes.
runpy.run_path('tools/production-stage-herb-shop.py')
runpy.run_path('tools/production-stage-herb-hooks.py')
for name in names:shutil.copy2(root/'tools/production-staged'/name,root/'game/com/rs/game/player/client'/name)
p=Path('tools/Native950HerbloreBagAcceptance.java');s=p.read_text(encoding='latin1').replace('run(f);}return null;','run(f);}bankMenu();return null;').replace('destroy(f);merchant(f);bankMenu();','destroy(f);merchant(f);')
p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
print('Published current-source Herb bag hooks; backups retained.')
