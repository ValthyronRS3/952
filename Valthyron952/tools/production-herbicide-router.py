from pathlib import Path
p=Path('game/com/rs/game/player/client/Native950Interactions.java');s=p.read_text(encoding='latin1')
for before,after in [
('        if(Native950HerbloreBagUi.handle(player,action)){observeInventory();return;}','        if(Native950HerbicideUi.handle(player,action))return;\n        if(Native950HerbloreBagUi.handle(player,action)){observeInventory();return;}'),
('        if (Native950HerbloreBagUi.closeModal(player)) return;','        if (Native950HerbicideUi.closeModal(player)) return;\n        if (Native950HerbloreBagUi.closeModal(player)) return;'),
('        Native950HerbloreBagUi.tick(player);','        Native950HerbicideUi.tick(player);\n        Native950HerbloreBagUi.tick(player);')]:
 assert s.count(before)==1,before
 s=s.replace(before,after)
Path('tools/production-staged/Native950Interactions.java').write_bytes(s.replace('\n','\r\n').encode('latin1'))
