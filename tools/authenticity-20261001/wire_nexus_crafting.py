from pathlib import Path
import shutil
r=Path('Valthyron952/game/com/rs/game/player/client')
for name,old,new in [('Native950Necromancy','        final WorldObject captured = new WorldObject(forge);','        list.add(Native950NexusCrafting.choice(player,forge));\n        final WorldObject captured = new WorldObject(forge);'),('Native950Interactions','        if(Native950Nexus.handles(action.itemId(),itemOption))','        if(Native950NexusCrafting.handles(action.itemId(),itemOption)){Native950NexusCrafting.action(player,action.slot(),action.itemId());observeInventory();return;}\n        if(Native950Nexus.handles(action.itemId(),itemOption))')]:
 p=r/(name+'.java');b=Path('backups/authenticity-20261001')/p
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 s=p.read_text();assert old in s;p.write_text(s.replace(old,new,1))
