from pathlib import Path
import sys,hashlib,shutil
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import cache950 as c
base=Path('Valthyron952');backup=Path('backups/authenticity-20261001/Valthyron952')
def edit(rel,old,new):
 p=base/rel;b=backup/rel
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 text=p.read_text();assert old in text,(rel,old);p.write_text(text.replace(old,new))
p='game/com/rs/game/player/client/Native950Interactions.java'
edit(p,'if(Native950CrystalTrees.handles(object,option))return true;','if(Native950Triskelion.handles(object,option))return true;\n        if(Native950CrystalTrees.handles(object,option))return true;')
edit(p,'if(Native950CrystalTrees.handles(object,pendingSkillOption)){','if(Native950Triskelion.handles(object,pendingSkillOption)){Native950Triskelion.object(player,object);return;}\n        if(Native950CrystalTrees.handles(object,pendingSkillOption)){')
edit(p,'if(item!=null&&Native950AncientEffigies.handles','if(item!=null&&Native950Triskelion.handles(action.itemId(),item.option(cacheOption))){Native950Triskelion.item(player,action.slot(),action.itemId(),item.option(cacheOption));observeInventory();return;}\n        if(item!=null&&Native950AncientEffigies.handles')
edit(p,'if(Native950InventionScreens.handle(player,action))return;','if(Native950TriskelionUi.handle(player,action))return;\n        if(Native950InventionScreens.handle(player,action))return;')
edit(p,'Native950InventionScreens.tick(player);','Native950TriskelionUi.tick(player);\n        Native950InventionScreens.tick(player);')
edit('game/com/rs/tools/modern/Native950CachePreflight.java','com.rs.game.player.client.Native950AncientEffigies.verify();','com.rs.game.player.client.Native950AncientEffigies.verify();\n        com.rs.game.player.client.Native950Triskelion.verify();')
items=[1631,1632,42009,42010,18778,28547,28548,28549,28550,28537,28539,28541,28543,28545,5302,5303,5304,48768,48764,5288,5289,5290,15259,6739,1513,1514,989,985,987,5315,5316,44813,57174,44814,44815,219,220,3051,3052,2485,2486,217,218,211,212,6571,993,1617,1618,1619,1620,12160,12163]
# Pin certificate counterparts used by the reward chest's note toggle.
items+= [28538,28540,28542,28544,28546,15260,6740,990,986,988,6572,994]
pins=set((19,i>>8,i&255) for i in items);pins.add((16,84472>>8,84472&255));pins.update((3,168,k) for k in c.archive(3,168));pins.update((12,s,0) for s in [150,1334,15104,15105,15106,8420,11145,6548]);pins.update([(2,69,47707),(2,5,99)])
lines=[f'{i}.{g}.{f}='+hashlib.sha256(c.archive(i,g)[f]).hexdigest() for i,g,f in sorted(pins)]
(base/'resources/native950/triskelion-950.properties').write_text('count='+str(len(lines))+'\n'+'\n'.join(lines)+'\n')
print('Triskelion hooks and',len(lines),'cache pins')
