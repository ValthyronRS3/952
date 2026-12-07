from pathlib import Path
import json,shutil
r=Path(__file__).resolve().parents[2]
for row in json.loads((r/'tools/tutorial-island/lessons-stage/shared-seams.json').read_text()):
 p=r/'Valthyron952'/row['path'];s=p.read_text(encoding='latin1');assert s.count(row['old'])==1,row['path']
 b=r/'backups/tutorial-island/root'/'Valthyron952'/row['path'];b.parent.mkdir(parents=True,exist_ok=True)
 if not b.exists():shutil.copy2(p,b)
 p.write_bytes(s.replace(row['old'],row['new']).encode('latin1'))
p=r/'Valthyron952/game/com/rs/game/player/client/Native950Interactions.java';s=p.read_text(encoding='latin1')
a='if (saved == null) containers.seedStarterItems();';assert s.count(a)==1
p.write_bytes(s.replace(a,'if (saved == null) { if (!Native950TutorialIsland.active(player)) containers.seedStarterItems(); }').encode('latin1'))
print('Merged four lesson receipt/XP seams and fresh-account starter supply guard.')
