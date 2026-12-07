from pathlib import Path
import shutil,json
R=Path(__file__).resolve().parents[2]
B=R/'backups/tutorial-island/root';B.mkdir(parents=True,exist_ok=True)
def edit(rel,changes):
 p=R/rel
 old=p.read_text(encoding='latin1');s=old
 for a,b in changes:
  assert s.count(a)==1,(rel,a[:100],s.count(a))
  s=s.replace(a,b)
 back=B/rel;back.parent.mkdir(parents=True,exist_ok=True)
 if not back.exists():shutil.copy2(p,back)
 p.write_bytes(s.encode('latin1'))
P='Valthyron952/game/com/rs/game/player/client/'
edit(P+'Native950Interactions.java',[
 ('    void handle(Native950Actions.Action action) {','    void handle(Native950Actions.Action action) {\n        if(Native950TutorialIsland.phase(player)==0) {\n            if(action instanceof Native950Actions.InterfaceAction)Native950TutorialAppearance.handle(player,(Native950Actions.InterfaceAction)action);\n            return;\n        }'),
 ('public void opened(int menu,int page) { Native950Grouping.opened','public void opened(int menu,int page) { Native950TutorialIsland.panelOpened(player,menu,page); Native950Grouping.opened'),
 ('        if (object == null || option < 1 || option > 5) return false;','        if (object == null || option < 1 || option > 5) return false;\n        if(Native950TutorialIsland.handlesObject(player,object,option)||Native950TutorialIslandLessons.handlesObject(player,object,option))return true;'),
 ('        if(Native950Housing.accepts(player,object,pendingSkillOption)){','        if(Native950TutorialIsland.handlesObject(player,object,pendingSkillOption)){Native950TutorialIsland.object(player,object,pendingSkillOption);return;}\n        if(Native950TutorialIslandLessons.handlesObject(player,object,pendingSkillOption)){Native950TutorialIslandLessons.object(player,object,pendingSkillOption);return;}\n        if(Native950Housing.accepts(player,object,pendingSkillOption)){'),
 ('        return Native950InventionTutorial.handlesNpc(npc,option)||','        return Native950TutorialIsland.handlesNpc(npc,option)||Native950TutorialIslandLessons.handlesNpc(player,npc,option)||Native950InventionTutorial.handlesNpc(npc,option)||'),
 ('        if(Native950InventionTutorial.handlesNpc(npc,npcSkillOption)){','        if(Native950TutorialIsland.handlesNpc(npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption)){dialogueNpc=npc;Native950TutorialIsland.interact(player,npc);}return;}\n        if(Native950TutorialIslandLessons.handlesNpc(player,npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption))Native950TutorialIslandLessons.npc(player,npc,npcSkillOption);return;}\n        if(Native950InventionTutorial.handlesNpc(npc,npcSkillOption)){'),
 ('    private int itemOnObjectMode(WorldObject object,int itemId) {','    private int itemOnObjectMode(WorldObject object,int itemId) {\n        if(Native950TutorialIslandLessons.handlesUse(player,itemId,object))return 950;'),
 ('        if(mode==24){','        if(mode==950){Native950TutorialIslandLessons.use(player,action.sourceSlot(),object);}\n        else if(mode==24){'),
 ('        if(Native950FamiliarSpecials.handlesItemPair(action.sourceItemId(),action.targetItemId()))','        if(Native950TutorialIslandLessons.pair(player,action.sourceSlot(),action.targetSlot())){observeInventory();return;}\n        if(Native950FamiliarSpecials.handlesItemPair(action.sourceItemId(),action.targetItemId()))'),
 ('        String itemOption = item.option(cacheOption);','        String itemOption = item.option(cacheOption);\n        if(Native950TutorialIslandLessons.handlesItem(player,action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950TutorialIslandLessons.item(player,action.slot(),itemOption);observeInventory();return;}'),
 ('        bankOpen = true;','        bankOpen = true;\n        Native950TutorialIsland.bankOpened(player);')
])
edit(P+'Native950LodestoneTeleport.java',[
 ('        String refusal = refusal(player,access.now(),false);','        if(!Native950TutorialIsland.mayTeleport(player,arrival)){message(player,"Complete the island lessons before travelling to the mainland.");return false;}\n        String refusal = refusal(player,access.now(),false);'),
 ('            if(!process(player) || !access.clear(arrival)','            if(!Native950TutorialIsland.mayTeleport(player,arrival)||!process(player) || !access.clear(arrival)'),
 ('            player.getControlerManager().magicTeleported(Magic.MAGIC_TELEPORT);','            player.getControlerManager().magicTeleported(Magic.MAGIC_TELEPORT);\n            Native950TutorialIsland.teleported(player,arrival);')
])
edit(P+'Native950Lodestones.java',[
 ('        // This local exploration policy unlocks the client presentation only.','        if(Native950TutorialIsland.active(player)){\n            for(Destination d:destinations())channel.write(Native950Packets.varbitLarge(d.unlockVarbit,Native950TutorialIsland.phase(player)==Native950TutorialIsland.LEAVE&&d.name.equals("Lumbridge")?d.unlockValue:0));\n            return;\n        }\n        // This local exploration policy unlocks the client presentation only.')
])
src=R/'tools/tutorial-island/flow-stage/game/com/rs/game/player/client/Native950TutorialIsland.java'
shutil.copy2(src,R/P/src.name)
print('Integrated root tutorial routes, lesson receipts, native panel progress and final lodestone boundary.')
