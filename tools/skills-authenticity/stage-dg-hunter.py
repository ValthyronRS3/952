from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2]
main=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/dg-hunter-stage'
patches={
'Native950DgFloor.java':[
 ('        rs.resources = r;','        rs.resources = r;\n        // Original generator has one mastyx per ordinary room; exact retail density is unverified.\n        WorldTile hunterTile=freeTile(rs.room,3);if(hunterTile!=null)Native950DgHunter.spawn(this,random.nextInt(10),hunterTile);'),
 ('    void leave(Player p) {','    void leave(Player p) {\n        Native950DgHunter.leave(p);'),
 ('        ended = true;','        ended = true;\n        Native950DgHunter.end(this);')],
'Native950DgFletching.java':[
 ('                int output=r.arrows()?used:r.amount;','                int output=r.arrows()?used:r.amount;\n                Item[] hunterBefore=p.getInventory().items.getItems().clone();'),
 ('                if(r.animation>=0)p.setNextAnimation','                Native950DgHunter.crafted(p,r.id,hunterBefore);\n                if(r.animation>=0)p.setNextAnimation')],
'Native950BDungeoneeringFloorBosses.java':[
 ('Arrays.stream(Native950DgPuzzles.itemIds())).distinct()', 'java.util.stream.IntStream.concat(Arrays.stream(Native950DgPuzzles.itemIds()),Arrays.stream(Native950DgHunter.items()))).distinct()'),
 ('return Native950DgBinds.handlesItem(p,id,option)||','return Native950DgHunter.handles(id,option)||Native950DgBinds.handlesItem(p,id,option)||'),
 ('public void useInventory(Player p,int slot,int id,String option){','public void useInventory(Player p,int slot,int id,String option){if(Native950DgHunter.handles(id,option)){Native950DgHunter.item(p,slot,id,option);return;}'),
 ('Arrays.stream(Native950DgPuzzles.npcIds())).distinct()', 'java.util.stream.IntStream.concat(Arrays.stream(Native950DgPuzzles.npcIds()),Arrays.stream(Native950DgHunter.npcs()))).distinct()'),
 ('return Native950DgPuzzleFishingFerret.examineBait(p,n);','String hunter=Native950DgHunter.examine(p,n);return hunter!=null?hunter:Native950DgPuzzleFishingFerret.examineBait(p,n);'),
 ('public boolean handlesNpc(Player p,NPC n,int op){','public boolean handlesNpc(Player p,NPC n,int op){if(Native950DgHunter.handles(p,n,op))return true;'),
 ('public void interactNpc(Player p,NPC n,int op){','public void interactNpc(Player p,NPC n,int op){if(Native950DgHunter.handles(p,n,op)){Native950DgHunter.use(p,n,op);return;}'),
 ('return Native950DgFloor.acceptsPuzzleItemOnNpc(p,n,itemId);','return Native950DgHunter.knife(p,n,itemId)||Native950DgFloor.acceptsPuzzleItemOnNpc(p,n,itemId);'),
 ('public void useItemOnNpc(Player p,NPC n,int slot,int itemId){','public void useItemOnNpc(Player p,NPC n,int slot,int itemId){if(Native950DgHunter.knife(p,n,itemId)){Native950DgHunter.skin(p,n,slot);return;}'),
 ('public void onLogout(Player p){leave(p);}','public void onLogout(Player p){Native950DgHunter.leave(p);leave(p);}'),
 ('public void worldTick(){runs.entrySet()', 'public void worldTick(){Native950DgHunter.tick();runs.entrySet()'),
 ('public void worldCleared(){runs.clear();}','public void worldCleared(){Native950DgHunter.forget();runs.clear();}'),
 ('public void verifyCacheBindings(){','public void verifyCacheBindings(){Native950DgHunter.verify();')],
'Native950Interactions.java':[
 ('Native950HunterTraps.isGroundLay(action.itemId(),action.option())','(Native950HunterTraps.isGroundLay(action.itemId(),action.option())||Native950DgHunter.ground(action.itemId(),action.option()))'),
 ('Native950HunterTraps.layGround(player,item)','(Native950DgHunter.tier(item.getId())>=0?Native950DgHunter.layGround(player,item):Native950HunterTraps.layGround(player,item))')],
'Native950GroundPickup.java':[
 ('    private static Native950Containers.Result take(Player player,Native950Containers containers,FloorItem item,List<FloorItem> pile,int areaRadius) {','    private static Native950Containers.Result take(Player player,Native950Containers containers,FloorItem item,List<FloorItem> pile,int areaRadius) {\n        if(item!=null&&Native950DgHunter.tier(item.getId())>=0)return Native950DgHunter.pickup(player,containers,item,pile,areaRadius);')],
'Native950DgPass2Acceptance.java':[
 ('            if (only.equals("ringcombat"))','            if (only.equals("hunter")) Native950DgHunterAcceptance.run(w,a,b);\n            if (only.equals("ringcombat"))')],
'Native950DgTasksAcceptance.java':[
 ('saveSnapshot("dg-p2-a",3217,3258,0);','saveSnapshot("dg-p2-a",3217,3258,0).withSkillProgress(Native950SkillProgress.capture(p));'),
 ('        check(saved.changedSections(restored).isEmpty(),"Full character codec preserves earned progress");','        check(saved.changedSections(restored).isEmpty(),"Full character codec preserves earned progress");\n        check(Arrays.equals(Native950DgTasks.bytes(p),restored.skillProgress().features().get(Native950DgTasks.TAG)),"Actual earned task payload survives full character codec");')],
}
for name,replacements in patches.items():
    text=(main/name).read_text(encoding='cp1252')
    for a,b in replacements:
        if text.count(a)!=1:raise Exception((name,a,text.count(a)))
        text=text.replace(a,b)
    (stage/name).write_text(text,encoding='cp1252')
assets=stage/'native950';assets.mkdir(exist_ok=True)
shutil.copy2(root/'protocol-analysis/skills-authenticity-validation-20260929/dg-hunter/dg-hunter-950.properties',assets/'dg-hunter-950.properties')
print('Staged Hunter shared seams against current main; main unchanged')
