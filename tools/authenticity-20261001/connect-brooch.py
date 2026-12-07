from pathlib import Path
import json, shutil
root=Path.cwd(); src=root/'Valthyron952/game'; backup=root/'backups/authenticity-20261001'
def edit(rel,old,new):
 p=src/rel; b=backup/'Valthyron952/game'/rel
 if not b.exists(): b.parent.mkdir(parents=True,exist_ok=True); shutil.copy2(p,b)
 s=p.read_text(); assert old in s, (rel,old); p.write_text(s.replace(old,new),encoding='utf-8')
base='com/rs/game/player/client/'
edit('com/rs/game/player/Skills.java','com.rs.game.player.client.Native950SerenSpirit.xp(player,skill,exp);','com.rs.game.player.client.Native950SerenSpirit.xp(player,skill,exp);\n            com.rs.game.player.client.Native950DivineBlessing.xp(player,skill,exp);')
for file,who,sign in [('Native950NpcView.java','player','&& '),('Native950NpcViewport.java','viewer','|| !')]:
 old=sign+'Native950SerenSpirit.visible('+who+',npc)'
 edit(base+file,old,old+' '+sign+'Native950DivineBlessing.visible('+who+',npc)')
edit(base+'Native950Interactions.java','if(Native950SerenSpirit.handles(clicked,action.option()))','if(Native950DivineBlessing.handles(clicked,action.option())){Native950DivineBlessing.collect(player,clicked,action.option());return;}\n        if(Native950SerenSpirit.handles(clicked,action.option()))')
edit('com/rs/tools/modern/Native950CachePreflight.java','com.rs.game.player.client.Native950BroochOfTheGods.verify();','com.rs.game.player.client.Native950DivineBlessing.verify();')
edit(base+'Native950DivineBlessing.java','static void verify()','public static void verify()')
edit(base+'Native950DndEffigy.java','''            if (slot < 0) {
                for (Effigy e : Effigy.values()) {
                    if (!e.learns(skill) || Native950Dnd.carried(p, e.empty) == 0 || p.getInventory().getFreeSlots() == 0 && Native950Dnd.carried(p, e.empty) > 1) continue;
                    p.getInventory().deleteItem(e.empty, 1);
                    p.getInventory().addItem(e.charged, 1);
                    slot = p.getInventory().getItems().lookupSlot(e.charged); kind = e;''','''            if (slot < 0) {
                slot=Native950BroochOfTheGods.restoreEffigy(p,skill);
                if(slot==-1)return;
                if(slot>=0)kind=Effigy.byItem(p.getInventory().getItem(slot).getId());
            }
            if (slot < 0) {
                for (Effigy e : Effigy.values()) {
                    if (!e.learns(skill) || Native950Dnd.carried(p,e.empty)==0&&!Native950BroochOfTheGods.available(p,e.empty)) continue;
                    boolean activated=Native950Dnd.carried(p,e.empty)>0
                        ? Native950Skilling.exchange(p,new Item[]{new Item(e.empty)},new Item[]{new Item(e.charged)})
                        : Native950BroochOfTheGods.activate(p,e.empty,e.charged);
                    if(!activated)return;
                    slot = p.getInventory().getItems().lookupSlot(e.charged); kind = e;''')
edit(base+'Native950DndEffigy.java','Native950Dnd.carried(p, e.empty) > 0))','Native950Dnd.carried(p, e.empty) > 0 || Native950BroochOfTheGods.available(p,e.empty)))')
rows=json.loads((root/'tools/authenticity-20261001/blessing-material-slots.json').read_text())
out='# Wiki Divine blessing: 99% uniformly across 22 uncommon, 1% across 33 rare.\n'
out+=''.join(str(r['slot'])+'\t'+r['name']+'\t'+('rare' if r['rarity']=='1/3300' else 'uncommon')+'\n' for r in rows)
(root/'Valthyron952/resources/native950/divine-blessing-materials-950.tsv').write_text(out)
