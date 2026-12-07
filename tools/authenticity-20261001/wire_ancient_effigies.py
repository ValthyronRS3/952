from pathlib import Path
import sys,shutil,hashlib
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import cache950 as c
root=Path.cwd();base=root/'Valthyron952';backup=root/'backups/authenticity-20261001/Valthyron952'
def edit(rel,old,new):
 p=base/rel;b=backup/rel
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 s=p.read_text();assert old in s,(rel,old);p.write_text(s.replace(old,new))
prefix='game/com/rs/game/player/client/'
edit(prefix+'Native950Interactions.java','if(item!=null&&Native950BroochOfTheGods.inventory','if(item!=null&&Native950AncientEffigies.handles(action.itemId(),item.option(cacheOption))){Native950AncientEffigies.item(player,action.slot(),action.itemId(),item.option(cacheOption));observeInventory();return;}\n        if(item!=null&&Native950BroochOfTheGods.inventory')
edit(prefix+'Native950Interactions.java','    private void observeInventory() {','    private void observeInventory() {\n        Native950AncientEffigies.observe(player);')
edit(prefix+'Native950Interactions.java','    private void sendInventory() {','    private void sendInventory() {\n        Native950AncientEffigies.observe(player);')
edit(prefix+'Native950Containers.java','''        if (source == null || source.getId() != expectedId) return Result.STALE;
        if (!Native950ItemState.capture(source).isEmpty()) {''','''        if (source == null || source.getId() != expectedId) return Result.STALE;
        Native950AncientEffigies.initialize(source);
        if (!Native950ItemState.capture(source).isEmpty()) {''')
edit(prefix+'Native950DndEffigy.java','''        if (level < 30) return Skills.getXPForLevel(skill, level + 1) - Skills.getXPForLevel(skill, level);
        return Math.floor((level * (double) level * level - 2.0 * level * level + 100.0 * level) / 20.0);''','''        return Native950AncientEffigies.lampXp(level);''')
edit('game/com/rs/tools/modern/Native950CachePreflight.java','com.rs.game.player.client.Native950DivineBlessing.verify();','com.rs.game.player.client.Native950DivineBlessing.verify();\n        com.rs.game.player.client.Native950AncientEffigies.verify();')
pins=[(19,id>>8,id&255) for id in range(18778,18784)]+[(19,42459>>8,42459&255),(18,5931>>7,5931&127),(2,35,450)]
lines=[f'{i}.{a}.{f}='+hashlib.sha256(c.archive(i,a)[f]).hexdigest() for i,a,f in pins]
(base/'resources/native950/ancient-effigies-950.properties').write_text('count='+str(len(lines))+'\n'+'\n'.join(lines)+'\n')
print('Ancient effigy hooks and',len(lines),'pins')
