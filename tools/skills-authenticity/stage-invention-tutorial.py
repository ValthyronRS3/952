from pathlib import Path
import hashlib,json,sys
root=Path(__file__).resolve().parents[2];server=root/'Valthyron952';stage=root/'tools/skills-authenticity/invention-tutorial-stage';base=Path('game/com/rs/game/player/client');baseline={}
def edit(name,pairs,folder=base):
 src=server/folder/name;raw=src.read_bytes();s=raw.decode('latin1').replace('\r\n','\n');baseline[str(folder/name)]=hashlib.sha256(raw).hexdigest()
 for a,b in pairs:
  assert s.count(a)==1,(name,a,s.count(a));s=s.replace(a,b)
 (stage/name).write_bytes(s.replace('\n','\r\n').encode('latin1'))
edit('Native950InventionGuild.java',[
 ('if (id == PARTS_BIN) { p.sendMessage("You search the parts bin, but there is nothing more you need from it."); return; }','if (id == PARTS_BIN) { Native950InventionTutorial.partsBin(p,o); return; }'),
 ('String why = Native950Invention.requirement(p);','String why = Native950Invention.baseRequirement(p);'),
 ('int value = Native950Invention.requirement(p) == null ? 1 : 0;','int door = Native950Invention.baseRequirement(p) == null ? 1 : 0;\n        int stage=Native950InventionTutorial.clientStage(p);\n        int value=door*1000+stage*2+(Native950InventionTutorial.tools(p)?1:0);'),
 ('varbitSmall(DOOR_VARBIT, value)','varbitSmall(DOOR_VARBIT, door)'),
 ('varbitSmall(TUTORIAL_VARBIT, value == 1 ? TUTORIAL_DONE : 0)','varbitSmall(TUTORIAL_VARBIT, stage)'),
 ('p.getTemporaryAttributtes().put(SENT, value);','p.getRealChannel().write(Native950Packets.varbitSmall(30224,Native950InventionTutorial.tools(p)?1:0));\n        p.getTemporaryAttributtes().put(SENT, value);'),
 ('The Invention tutorial is not ported, so a\n * player who has Invention is treated as having finished it: varbit 30233 = 1 (the guild door) and varbit 30223 = 105\n * (the tutorial-complete value the client\'s blueprint list checks, script 12061).','Native950InventionTutorial owns the mandatory introduction and projects only the\n * stages proven by script12061. Existing earned Invention progress is grandfathered.')])
edit('Native950Invention.java',[
 ('public static void analyse(Player p,int id){','public static void analyse(Player p,int id){\n  int lesson=Native950InventionTutorial.junkIndex(id);if(lesson>=0){StringJoiner names=new StringJoiner(", ");int[] gains=Native950InventionTutorial.GAINS[lesson];for(int i=0;i<gains.length;i+=2)names.add(materialName(gains[i])+" x"+gains[i+1]);p.sendMessage("Doc\\\'s tutorial parts yield "+names.toString()+".");return;}'),
 ('if(selected==null||selected.getId()!=id)return false;','if(selected==null||selected.getId()!=id)return false;\n  if(Native950InventionTutorial.junkIndex(id)>=0){Native950InventionTutorial.disassemble(p,id,slot);return true;}'),
 ('public static String requirement(Player p){for','public static String requirement(Player p){String why=baseRequirement(p);return why==null?Native950InventionTutorial.access(p):why;}\n public static String baseRequirement(Player p){for'),
 ('public static boolean startDisassemble(Player p,WorldObject o,int id,int amount){ItemDisassembleData d=disassembly(id);','public static boolean startDisassemble(Player p,WorldObject o,int id,int amount){if(Native950InventionTutorial.junkIndex(id)>=0)return Native950InventionTutorial.disassemble(p,id);if(Native950InventionTutorial.active(p)){p.sendMessage("Disassemble the parts Doc gave you for this lesson.");return false;}ItemDisassembleData d=disassembly(id);'),
 ('why=ownershipRefusal(p,r.product);','why=Native950InventionTutorial.manufactureRefusal(p,r.product);if(why!=null)return why;\n   why=ownershipRefusal(p,r.product);'),
 ('p.getSkills().addXp(Skills.INVENTION,r.inventionXp*r.quantity);','Native950InventionTutorial.award(p,r.inventionXp*r.quantity);Native950InventionTutorial.manufactured(p,r.product);'),
 ('entries.values().removeIf(e->e==null);','for(Native950ItemCatalog.Entry e:Native950InventionTutorial.itemEntries())entries.put(e.id,e);entries.values().removeIf(e->e==null);'),
 ('public static void populateRegion(int region){if(region==11829)','public static void populateRegion(int region){Native950InventionTutorial.populateRegion(region);if(region==11829)')])
edit('Native950InventionDiscovery.java',[
 ('if (b == null) return "That blueprint is not available.";','if (b == null) return "That blueprint is not available.";\n        why=Native950InventionTutorial.discoveryRefusal(p,b.id);if(why!=null)return why;'),
 ('double awarded = p.getSkills().addXp(Skills.INVENTION, xp(b, quality));','double awarded = Native950InventionTutorial.discovered(p,b.id,xp(b, quality));')])
edit('Native950InventionManufactureUi.java',[
 ('if (!Native950InventionDiscovery.discoveredId(player, recipe.blueprintId))','why=Native950InventionTutorial.manufactureRefusal(player,recipe.product);if(why!=null)return why;\n        if (!Native950InventionDiscovery.discoveredId(player, recipe.blueprintId))'),
 ('int maximum = Native950Invention.uniqueManufacture(recipe.product) ? 1 : 60;','int maximum = Native950InventionTutorial.active(player)||Native950Invention.uniqueManufacture(recipe.product) ? 1 : 60;')])
edit('Native950ChargePack.java',[
 ('return consume(p,slot,PACK,1,new Balance(true,START),"You add the charge pack to your tool belt with 100,000 charges.");','if(Native950InventionTutorial.step(p,Native950InventionTutorial.phase(p)==4)!=null)return false;\n  boolean done=consume(p,slot,PACK,1,new Balance(true,START),"You add the charge pack to your tool belt with 100,000 charges.");if(done)Native950InventionTutorial.installed(p);return done;')])
edit('Native950InventionItems.java',[
 ('Native950InventionBlueprints.verifyCacheBindings();','why=Native950InventionTutorial.augmentRefusal(p,original);if(why!=null)return why;\n  Native950InventionBlueprints.verifyCacheBindings();'),
 ('p.getSkills().addXp(com.rs.game.player.Skills.INVENTION,50);','Native950InventionTutorial.award(p,50);Native950InventionTutorial.augmented(p,original);')])
edit('Native950InventionCheckUi.java',[('publish(p,v);return true;','publish(p,v);Native950InventionTutorial.checked(p,id);return true;')])
edit('Native950InventionGizmos.java',[
 ('static String boardRefusal(Player p, int shellId, int[] chosen) {','static String boardRefusal(Player p, int shellId, int[] chosen) {\n        String lesson=Native950InventionTutorial.gizmoRefusal(p,shellId);if(lesson!=null)return lesson;'),
 ('p.getSkills().addXp(Skills.INVENTION, xp); Native950SkillingPets.experience(p, Skills.INVENTION, xp);\n        p.getTemporaryAttributtes().put(ROLLED, describe(perks));','Native950InventionTutorial.award(p,xp);Native950InventionTutorial.built(p,shellId); Native950SkillingPets.experience(p, Skills.INVENTION, xp);\n        p.getTemporaryAttributtes().put(ROLLED, describe(perks));'),
 ('() -> p.getInventory().getItem(slot) == shell && java.util.Arrays.equals(stock, Native950Invention.materials(p))','() -> p.getInventory().getItem(slot) == shell && boardRefusal(p,shellId,chosen)==null && java.util.Arrays.equals(stock, Native950Invention.materials(p))')])
edit('Native950InventoryDestroy.java',[
 ('if (!OPTION.equalsIgnoreCase(clickedOption))','if(Native950InventionTutorial.protectedItem(player,expectedId))return Offer.refused("Keep this item until you complete Doc\'s Invention tutorial.");\n        if (!OPTION.equalsIgnoreCase(clickedOption))'),
 ('if (plan == null) return Result.refused("There is nothing to destroy.");','if (plan == null) return Result.refused("There is nothing to destroy.");\n        if(Native950InventionTutorial.protectedItem(player,plan.itemId))return Result.refused("Keep this item until you complete Doc\'s Invention tutorial.");')])
edit('Native950InventoryDrop.java',[('if(Native950DaemonheimResources.isDungeonItem(expectedId))','if(Native950InventionTutorial.protectedItem(player,expectedId))return Result.refused("Keep this item until you complete Doc\'s Invention tutorial.");\n        if(Native950DaemonheimResources.isDungeonItem(expectedId))')])
edit('Native950InventionAugmented.java',[
 ('static boolean disassemble(Player p, int slot, int id, BooleanSupplier claim) {','static boolean disassemble(Player p, int slot, int id, BooleanSupplier claim) {\n        if(Native950InventionTutorial.active(p)){p.sendMessage("Only Doc\'s parts can be disassembled during the Invention tutorial.");return false;}'),
 ('static boolean disassembleGizmo(Player p, int slot, int id, BooleanSupplier claim) {','static boolean disassembleGizmo(Player p, int slot, int id, BooleanSupplier claim) {\n        if(Native950InventionTutorial.active(p)){p.sendMessage("Only Doc\'s parts can be disassembled during the Invention tutorial.");return false;}')])
edit('Native950InventionDisassembleUi.java',[('if(p==null||slot<0||slot>=28)return false;','if(p==null||slot<0||slot>=28)return false;\n        if(Native950InventionTutorial.active(p)){p.sendMessage("Only Doc\'s parts can be disassembled during the Invention tutorial.");return false;}')])
edit('Native950Toolbelt.java',[('public static boolean has(Player p,int id){if(p==null||!p.isNative950())return false;','public static boolean has(Player p,int id){if(p==null||!p.isNative950())return false;if(id==36367||id==36368)return Native950InventionTutorial.tools(p);')])
edit('Native950XpLamps.java',[
 ('if(skill==Skills.INVENTION&&Native950Invention.requirement(p)!=null){p.sendMessage(Native950Invention.requirement(p));return true;}','if(skill==Skills.INVENTION&&!Native950InventionTutorial.mayGainXp(p)){p.sendMessage("Complete Doc\'s Invention tutorial before using an Invention XP lamp.");return true;}\n        if(skill==Skills.INVENTION&&Native950Invention.requirement(p)!=null){p.sendMessage(Native950Invention.requirement(p));return true;}'),
 ('||(skill==Skills.INVENTION&&Native950Invention.requirement(p)!=null))','||(skill==Skills.INVENTION&&(!Native950InventionTutorial.mayGainXp(p)||Native950Invention.requirement(p)!=null)))')])
edit('Native950DndTearsOfGuthix.java',[('for (int s = 0; s < Skills.SKILL_COUNT; s++) {','for (int s = 0; s < Skills.SKILL_COUNT; s++) {\n            if(s==Skills.INVENTION&&!Native950InventionTutorial.mayGainXp(p))continue;')])
edit('Native950QDeathPlateauLamps.java',[('&& p.getSkills().getLevelForXp(Skills.DIVINATION) >= 80;','&& p.getSkills().getLevelForXp(Skills.DIVINATION) >= 80 && Native950InventionTutorial.mayGainXp(p);')])
edit('Native950Interactions.java',[
 ('return Native950Runespan.handlesNpc(npc,option) //','return Native950InventionTutorial.handlesNpc(npc,option)||Native950Runespan.handlesNpc(npc,option) //'),
 ('if(Native950HousingCommunityUi.handlesNpc(npc,npcSkillOption))','if(Native950InventionTutorial.handlesNpc(npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption)){dialogueNpc=npc;Native950InventionTutorial.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;observeInventory();}return;}\n        if(Native950HousingCommunityUi.handlesNpc(npc,npcSkillOption))')])
edit('Skills.java',[
 ('public double addXp(int skill, double exp, boolean activateShb, boolean usePrismatic) {','public double addXp(int skill, double exp, boolean activateShb, boolean usePrismatic) {\n        if(player.isNative950()&&skill==INVENTION&&!com.rs.game.player.client.Native950InventionTutorial.mayGainXp(player))return 0;'),
 ('public double addNative950RewardXp(int skill,double exp) {','public double addNative950RewardXp(int skill,double exp) {\n        if(player.isNative950()&&skill==INVENTION&&!com.rs.game.player.client.Native950InventionTutorial.mayGainXp(player))return 0;')],Path('game/com/rs/game/player'))
(stage/'baseline.json').write_text(json.dumps(baseline,indent=2))
sys.path.insert(0,str(root/'tools'));from cache950 import archive
pins={}
def pin(i,a,f):pins[f'{i}.{a}.{f}']=hashlib.sha256(archive(i,a)[f]).hexdigest()
for n in list(range(36367,36375))+[2468,36599,29313,36389,36725,36719,36720]:pin(19,n>>8,n&255)
for n in [22151,22152,22153,25106]:pin(18,n>>7,n&127)
for n in [100877,100873,100874]:pin(16,n>>8,n&255)
for n in [12061,12654]:pin(12,n,0)
for n in [30223,30224,30233]:pin(2,69,n)
p=stage/'native950/invention-tutorial-950.properties';p.parent.mkdir(exist_ok=True);p.write_text('# Doc tutorial raw cache bindings\ncount='+str(len(pins))+'\n'+'\n'.join(k+'='+v for k,v in pins.items())+'\n')
print('Root37 tutorial staged',len(baseline),'sources',len(pins),'pins')
