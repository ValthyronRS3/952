package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.modern.*;
import com.rs.network.protocol.modern950.*;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Real selected-cache Invention actions and typed transactions; account state stays in RAM. */
public final class Native950InventionItemsAcceptance {
 private static int checks,ticks,frames,inputs;
 private static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Fixture f=new Fixture()){test(f);}return null;}).get(90,TimeUnit.SECONDS);
  check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failure");
  System.out.println("PASS: "+checks+" paired-cache Invention checks, "+ticks+" real entity ticks, "+inputs+" encrypted inputs, "+frames+" parsed output frames; no account save/listener.");
 }
 private static void test(Fixture f)throws Exception{
  Native950InventionGizmos.verifyCacheBindings();
  check(Native950InventionItems.augmentedId(4151)==36621,"Reciprocal whip link");
  check(Native950InventionItems.augmentedId(6739)==36543,"Reciprocal hatchet link");
  check(Native950InventionItems.augmentedId(1277)==-1,"Ordinary bronze sword gained augmentation");
  check(Native950InventionItems.kind(36621)==1&&Native950InventionItems.kind(36467)==2&&Native950InventionItems.kind(36543)==3,"Authored gizmo kinds");
  check(Native950InventionItems.capacity(36621)==1&&Native950InventionItems.capacity(36543)==2&&Native950InventionItems.capacity(36467)==2,"Weapon/tool/armour slot capacities");
  Item[] made=new Item[3];
  for(int type=0;type<3;type++){
   f.clear();int shell=Native950InventionGizmos.SHELLS[type],product=Native950InventionGizmos.GIZMOS[type];
   f.p.getInventory().items.set(4,new Item(shell,1));int[] stock=new int[128];stock[0]=40;Native950Invention.restoreMaterials(f.p,stock);
   Native950InventionGizmos.setBoard(f.p,shell,new int[]{0,0,0,0,0});double xp=f.p.getSkills().getXp(Skills.INVENTION);
   check(Native950InventionGizmos.start(f.p,4,shell),"Gizmo action refused");f.run(10);
   Item output=f.p.getInventory().getItem(4);check(output!=null&&output.getId()==product,"Gizmo did not replace selected shell");
   check(output.getInventionData()!=null&&output.getInventionData().getGizmosCount()==1,"Gizmo payload was discarded");
   check(output.getInventionData().getGizmos()[0].getMaterialsUsed().length==5,"Gizmo lost material slots");
   check(Native950Invention.materials(f.p)[0]==15&&f.p.getSkills().getXp(Skills.INVENTION)>xp,"Gizmo cost/XP mismatch");
   Native950ItemState before=Native950ItemState.capture(output);
   check(f.c.deposit(4,product,99).moved==1,"Gizmo bank deposit");check(f.c.withdraw(0,product,99).moved==1,"Gizmo bank withdrawal");
   made[type]=Native950ItemState.copy(f.p.getInventory().getItem(0));
   check(before.equals(Native950ItemState.capture(made[type])),"Gizmo transfer lost nested metadata");
   Native950Save saved=f.c.saveSnapshot("invitems",3217,3258,0);java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
   Native950Save loaded=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),"invitems");
   check(saved.changedSections(loaded).isEmpty(),"Gizmo save round trip lost state");
  }
  f.clear();f.p.getInventory().items.set(0,new Item(4151,1));f.p.getInventory().items.set(1,new Item(36725,2));
  Native950InventionDiscovery.restore(f.p,null);
  check(!Native950InventionItems.augment(f.p,0,4151,1,()->true),"Undiscovered augmentation succeeded");
  check(f.p.getInventory().getItem(1).getAmount()==2,"Rejected research consumed augmentor");
  Native950InventionDiscovery.discoverAll(f.p);
  check(Native950InventionItems.augment(f.p,0,4151,1,()->true),"Known whip augmentation refused");
  Item whip=f.p.getInventory().getItem(0);java.util.UUID identity=Native950ItemState.capture(whip).instanceId();
  check(whip.getId()==36621&&whip.getInventionData().getOriginalItemId()==4151,"Augmented reverse identity missing");
  check(f.p.getInventory().getItem(1).getAmount()==1,"Augmentation consumed wrong quantity");
  f.p.getInventory().items.set(2,made[0]);
  check(Native950InventionItems.install(f.p,2,36720,0,36621),"Compatible gizmo rejected");
  check(identity.equals(Native950ItemState.capture(f.p.getInventory().getItem(0)).instanceId()),"Gizmo attachment changed equipment UUID");
  check(f.p.getInventory().getItem(2)==null&&f.p.getInventory().getItem(0).getInventionData().getGizmosCount()==1,"Attachment quantity/state mismatch");
  Item clone=Native950InventionItems.gizmo(36720,made[0].getInventionData().getGizmos()[0]);f.p.getInventory().items.set(2,clone);
  check(!Native950InventionItems.install(f.p,2,36720,0,36621)&&f.p.getInventory().getItem(2)==clone,"Full one-handed item consumed extra gizmo");
  f.p.getInventory().items.set(3,made[1]);
  check(!Native950InventionItems.install(f.p,3,36722,0,36621)&&f.p.getInventory().getItem(3)==made[1],"Mismatched gizmo consumed");
  f.clear();f.p.getInventory().items.set(0,new Item(6739,1));f.p.getInventory().items.set(1,new Item(36725,1));
  check(Native950InventionItems.augment(f.p,0,6739,1,()->true),"Hatchet augmentation");
  f.p.getInventory().items.set(1,made[2]);check(Native950InventionItems.install(f.p,1,36724,0,36543),"First tool gizmo");
  Item second=Native950InventionItems.gizmo(36724,made[2].getInventionData().getGizmos()[0]);f.p.getInventory().items.set(1,second);
  check(Native950InventionItems.install(f.p,1,36724,0,36543),"Second one-handed tool gizmo");
  check(f.p.getInventory().getItem(0).getInventionData().getGizmosCount()==2,"Tool capacity lost second slot");
  stale(f);routed(f,made[0]);chargePack(f);routedChargePack(f);equipmentExperience(f);gatheringExperience(f);hybridCombat(f,made);
  System.out.println("PASS: generated perks/materials survive native bank/save; reciprocal augmentation, research, compatible installation, UUID retention and capacity/refusal rules");
 }

 private static void hybridCombat(Fixture f,Item[] gizmos)throws Exception{
  Native950InventionDiscovery.discoverAll(f.p);
  for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.RANGE,Skills.MAGIC}){f.p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,99));f.p.getSkills().setLevelWithoutRefresh(skill,99);}
  int[][] pairs={{11235,36609,1},{34158,36631,4},{36168,37563,5},{36171,37565,5},{36173,37567,5},
    {36153,37569,5},{36157,37571,5},{36160,37573,5},{36176,37575,5},{36179,37577,5},{36181,37579,5}};
  for(int[] pair:pairs){
   f.clear();Native950ChargePack.close(f.p);Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
   check(Native950InventionItems.augmentedId(pair[0])==pair[1]&&Native950InventionItems.kind(pair[1])==pair[2],"Exact mixed augmentation pair "+pair[0]);
   check(Native950InventionItems.kind(pair[1]+1)==0,"Uncharged form is not a powered augmentation "+pair[1]);
   f.p.getInventory().items.set(0,new Item(pair[0]));f.p.getInventory().items.set(1,new Item(36725));
   check(Native950InventionItems.augment(f.p,0,pair[0],1,()->true),"Mixed item augmentation "+pair[0]);
   int first=pair[2]==5?1:0;f.p.getInventory().items.set(1,Native950ItemState.copy(gizmos[first]));
   check(Native950InventionItems.install(f.p,1,gizmos[first].getId(),0,pair[1]),"First mixed item gizmo "+pair[1]);
   Item target=f.p.getInventory().getItem(0);
   check(target.getInventionData().getGizmos()[0].getNativeGizmoKind()==first+1,"Installed shell identity persists");
   f.p.getInventory().items.set(1,Native950ItemState.copy(gizmos[0]));
   if(pair[2]==4){
    check(!Native950InventionItems.install(f.p,1,gizmos[0].getId(),0,pair[1]),"Strykebow refuses a second weapon shell");
    f.p.getInventory().items.set(1,Native950ItemState.copy(gizmos[1]));check(Native950InventionItems.install(f.p,1,gizmos[1].getId(),0,pair[1]),"Strykebow armour slot");
   }else if(pair[2]==1){
    check(Native950InventionItems.install(f.p,1,gizmos[0].getId(),0,pair[1]),"Current dark bow holds two weapon shells");
   }else check(!Native950InventionItems.install(f.p,1,gizmos[0].getId(),0,pair[1]),"Defender capacity remains one");
   target=f.p.getInventory().getItem(0);check(Native950InventionItems.validGizmos(target)&&Native950ChargePack.powered(f.p,target),"Mixed equipment receives charge-pack power");
   java.util.List<Item> recovered=Native950InventionAugmented.gizmos(target);
   check(recovered.size()==(pair[2]==5?1:2),"Exact recovered shell count");
   check(recovered.get(0).getId()==gizmos[first].getId(),"Recovered first shell retains weapon/armour identity");
   if(recovered.size()==2)check(recovered.get(1).getId()==gizmos[pair[2]==4?1:0].getId(),"Recovered second shell retains correct identity");
   f.p.getInventory().items.set(1,null);int slot=Native950EquipmentTypes.resolve(pair[1]).slot;
   check(f.c.equip(0,pair[1]).moved==1,"Real equipment transaction preserves hybrid payload");
   Item worn=f.p.getEquipment().getItems().get(slot);check(Native950ChargePack.combatRefusal(f.p)==null,"Hybrid gear no longer rejects combat");
   check(Native950ChargePack.combatUse(f.p)&&Native950ChargePack.charges(f.p)<100000,"Hybrid item drains its real charge pack");
   double before=worn.getInventionData().getXp();com.rs.game.npc.NPC targetNpc=com.rs.game.npc.NPC.createNative950(12353,new WorldTile(3218,3258,0),1);
   Native950InventionExperience.combat(f.p,targetNpc,1000,100,com.rs.game.Hit.HitLook.MELEE_DAMAGE);
   check(worn.getInventionData().getXp()>before,"Hybrid equipment gains combat item XP");
   Native950ItemState saved=Native950ItemState.capture(worn);check(saved.equals(Native950ItemState.capture(saved.materialize(pair[1],1))),"Typed hybrid item-state roundtrip");
   Native950ChargePack.close(f.p);Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,0).encode());
   check(Native950ChargePack.combatRefusal(f.p)!=null,"Empty hybrid charge pack refuses full-stat combat");
  }
 }


 private static void chargePack(Fixture f)throws Exception{
  f.clear();Native950ChargePack.close(f.p);Native950FeatureState.put(f.p,8,null);
  f.p.getInventory().items.set(0,new Item(36389,1));Native950InventionDiscovery.restore(f.p,null);
  check(!Native950ChargePack.install(f.p,0)&&f.p.getInventory().getItem(0)!=null,"Undiscovered pack installed");
  Native950InventionDiscovery.discoverAll(f.p);
  Native950ChargePack.item(f.p,0,36389,"Add to tool belt");
  check(Native950ChargePack.installed(f.p)&&Native950ChargePack.charges(f.p)==100000&&f.p.getInventory().getItem(0)==null,"Pack starting balance/unlock");
  Item duplicate=new Item(36389,1);f.p.getInventory().items.set(0,duplicate);
  check(!Native950ChargePack.install(f.p,0)&&f.p.getInventory().getItem(0)==duplicate&&Native950ChargePack.charges(f.p)==100000,"Duplicate pack granted starter charges");
  f.p.getInventory().items.set(4,new Item(36390,5));
  check(Native950ChargePack.refill(f.p,4,2)==2&&f.p.getInventory().getItem(4).getAmount()==3&&Native950ChargePack.charges(f.p)==106000,"Selected stack refill mismatch");
  Native950InventionDiscovery.restore(f.p,null);check(Native950ChargePack.capacity(f.p)==200000,"Base pack capacity");Native950InventionDiscovery.discoverAll(f.p);
  check(Native950ChargePack.capacity(f.p)==500000,"Researched pack capacity");
  Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,Native950ChargePack.MAX-2500*Native950ChargePack.UNIT).encode());
  check(Native950ChargePack.refill(f.p,4,Integer.MAX_VALUE)==0&&f.p.getInventory().getItem(4).getAmount()==3,"Partial refill wasted charge");
  Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,Native950ChargePack.MAX-6000*Native950ChargePack.UNIT).encode());
  check(Native950ChargePack.refill(f.p,4,Integer.MAX_VALUE)==2&&f.p.getInventory().getItem(4).getAmount()==1&&Native950ChargePack.charges(f.p)==500000,"Maximum refill overflowed/consumed wrong quantity");
  f.clear();Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
  f.p.getInventory().items.set(0,new Item(4151,1));f.p.getInventory().items.set(1,new Item(36725,1));
  check(Native950InventionItems.augment(f.p,0,4151,1,()->true),"Charge fixture augmentation");
  Item whip=f.p.getInventory().getItem(0);f.p.getInventory().items.set(0,null);f.p.getEquipment().getItems().set(3,whip);
  check(Native950ChargePack.combatRefusal(f.p)==null&&Native950ChargePack.powered(f.p,whip),"Powered augmented loadout refused");
  check(Math.abs(Native950ChargePack.rate(f.p,whip)-1)<.0000001,"Cache tier/slot/research drain");
  check(Native950ChargePack.combatUse(f.p)&&Native950ChargePack.charges(f.p)==99994,"Combat interval cost");
  check(Native950ChargePack.combatUse(f.p)&&Native950ChargePack.charges(f.p)==99994,"Same-tick offhand/retaliation double debit");
  f.run(9);check(Native950ChargePack.combatUse(f.p)&&Native950ChargePack.charges(f.p)==99994,"Charge cooldown shorter than10ticks");
  f.run(1);check(Native950ChargePack.combatUse(f.p)&&Native950ChargePack.charges(f.p)==99988,"Charge interval did not renew");
  Native950Save saved=f.c.saveSnapshot("invitems",3217,3258,0).withSkillProgress(Native950SkillProgress.capture(f.p));
  java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
  Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),"invitems");
  check(Arrays.equals(saved.skillProgress().features().get(8),restored.skillProgress().features().get(8)),"Pack balance lost in whole character save");
  Native950ChargePack.close(f.p);Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,Native950ChargePack.UNIT).encode());
  check(!Native950ChargePack.combatUse(f.p)&&Native950ChargePack.charges(f.p)==0,"Short interval created charges/free attack");
  check(Native950ChargePack.combatRefusal(f.p)!=null&&!Native950ChargePack.powered(f.p,whip),"Empty pack silently powered gear");
  f.clear();Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());f.p.getInventory().items.set(4,new Item(36390,6));f.run(2);
  Native950ChargePack.item(f.p,4,36390,"Add X");Item replacement=new Item(36390,6);f.p.getInventory().items.set(4,replacement);
  check(Native950ChargePack.quantity(f.p,(Native950Actions.CountDialogueAction)Native950Actions.decode(120,java.nio.ByteBuffer.allocate(8).putLong(2).array())),"Charge quantity ownership");
  check(f.p.getInventory().getItem(4)==replacement&&Native950ChargePack.charges(f.p)==100000,"Stale AddX consumed replacement");
  f.run(2);Native950ChargePack.item(f.p,4,36390,"Add X");
  check(Native950ChargePack.quantity(f.p,(Native950Actions.CountDialogueAction)Native950Actions.decode(120,java.nio.ByteBuffer.allocate(8).putLong(2).array()))&&Native950ChargePack.charges(f.p)==106000&&f.p.getInventory().getItem(4).getAmount()==4,"Owned AddX did not commit");
  check(!Native950ChargePack.quantity(f.p,(Native950Actions.CountDialogueAction)Native950Actions.decode(120,java.nio.ByteBuffer.allocate(8).putLong(2).array()))&&Native950ChargePack.charges(f.p)==106000,"AddX replay double-spent");
  Native950ChargePack.item(f.p,4,36390,"Add X");check(Native950ChargePack.cancel(f.p)&&!Native950ChargePack.quantity(f.p,(Native950Actions.CountDialogueAction)Native950Actions.decode(120,java.nio.ByteBuffer.allocate(8).putLong(2).array())),"Cancelled AddX remained active");
  Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
  f.p.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canDeleteInventoryItem(int id,int amount){Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,500*Native950ChargePack.UNIT).encode());return true;}});
  check(Native950ChargePack.refill(f.p,4,1)==0&&f.p.getInventory().getItem(4).getAmount()==4&&Native950ChargePack.charges(f.p)==500,"Controller pack mutation overwritten");
  f.p.getControlerManager().forceStop();
  byte[] invalid={9,8,7};Native950FeatureState.put(f.p,8,invalid);f.p.getInventory().items.set(0,new Item(36389,1));
  Native950ChargePack.item(f.p,0,36389,"Add to tool belt");
  check(Arrays.equals(invalid,Native950FeatureState.stored(f.p).get(8))&&f.p.getInventory().getItem(0)!=null&&!Native950ChargePack.installed(f.p),"Invalid economic pack state reset");
  Native950FeatureState.put(f.p,8,null);
  System.out.println("PASS: durable charge pack, selected refills, capacity, fractional drain,10tick ownership, empty power gate, stale/replay/cancel and corruption preservation");
 }

 private static void gatheringExperience(Fixture f)throws Exception{
  Native950InventionTools.verify();f.clear();Native950InventionDiscovery.discoverAll(f.p);
  for(int skill:new int[]{Skills.MINING,Skills.WOODCUTTING}){f.p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,99));f.p.getSkills().setLevelWithoutRefresh(skill,99);}
  for(int base:new int[]{15259,32646,29522,44834,6739,32645,54890,58244,58247}){
   int id=Native950InventionItems.augmentedId(base);check(id>0,"Augmented gathering reciprocal link");
   Item tool=new Item(id,1);com.rs.game.player.actions.invention.InventionData data=new com.rs.game.player.actions.invention.InventionData(0);data.setOriginalItemId(base);tool.setInventionData(data);f.p.getEquipment().getItems().set(3,tool);
   if(base==58247){f.p.getSkills().setXpWithoutRefresh(Skills.WOODCUTTING,Skills.getXPForLevel(Skills.WOODCUTTING,100));f.p.getSkills().setLevelWithoutRefresh(Skills.WOODCUTTING,100);}
   boolean mining=Native950MiningData.pickaxe(base)!=null;int sequence;
   if(mining){Native950Mining.PickaxeDef row=Native950Mining.bestPickaxe(f.p);check(row!=null&&row.itemId==id,"Equipped augmented pickaxe selection");sequence=Native950Mining.animation(row);}
   else{Native950WoodcuttingTables.Hatchet row=Native950Woodcutting.bestHatchet(f.p);check(row!=null&&row.itemId==id,"Equipped augmented hatchet selection");sequence=Native950Woodcutting.animation(row);}
   check(sequence>=0,"Verified augmented tool animation");long refused=Native950EntityMasks.refusals();f.p.setNextAnimation(new com.rs.game.Animation(sequence));
   com.rs.network.protocol.modern950.Native950PlayerMasks.encode(Native950EntityMasks.playerMasks(f.p).build());check(Native950EntityMasks.refusals()==refused,"Augmented tool animation failed real native mask");
  }
  for(int base:new int[]{15259,6739}){
   f.clear();Native950ChargePack.close(f.p);Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
   f.p.getInventory().items.set(0,new Item(base,1));f.p.getInventory().items.set(1,new Item(36725,1));check(Native950InventionItems.augment(f.p,0,base,1,()->true),"Gathering tool augmentation");
   Item item=f.p.getInventory().getItem(0);item.getInventionData().getGizmos()[0]=new com.rs.game.player.actions.invention.InventionData.Gizmo(new com.rs.game.player.actions.invention.InventionData.Perk[]{new com.rs.game.player.actions.invention.InventionData.Perk(14,2),new com.rs.game.player.actions.invention.InventionData.Perk(28,2)},new int[0][]);
   f.run(2);f.button(0,item.getId(),2);f.run(2);item=f.p.getEquipment().getItem(3);check(item!=null&&item.getInventionData()!=null,"Encrypted tool wear");
   boolean mining=base==15259;int skill=mining?Skills.MINING:Skills.WOODCUTTING;
   f.p.setLocation(new WorldTile(mining?3229:3217,mining?3149:3258,0));World.updateEntityRegion(f.p);f.p.loadMapRegions();f.p.setClientHasLoadedMapRegion();f.p.setNextWorldTile(null);f.p.resetMasks();
   com.rs.game.WorldObject object=null;
   if(mining){for(com.rs.game.WorldObject o:World.getRegion(new WorldTile(3229,3148,0).getRegionId(),true).getObjects().values())if(o.getId()==113146&&o.getX()==3229&&o.getY()==3148)object=o;}
   else{outer:for(int region:f.p.getMapRegionsIds())for(com.rs.game.WorldObject o:World.getRegion(region,true).getObjects().values()){
    Native950WoodcuttingTables.Tree row=Native950Woodcutting.row(f.p,o);if(row!=null&&"tree".equals(row.familyName)&&Math.abs(o.getX()-f.p.getX())<30&&Math.abs(o.getY()-f.p.getY())<30){object=o;break outer;}
   }}
   check(object!=null,"Actual gathering object");boolean reached=false;for(int dx=-1;dx<=3&&!reached;dx++)for(int dy=-1;dy<=3&&!reached;dy++){
    WorldTile tile=new WorldTile(object.getX()+dx,object.getY()+dy,object.getPlane());if(!World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),1))continue;
    f.p.setLocation(tile);World.updateEntityRegion(f.p);reached=mining?Native950Mining.inReach(f.p,object):Native950Woodcutting.inReach(f.p,object);
   }
   check(reached,"Actual gathering collision approach");f.p.loadMapRegions();f.p.setClientHasLoadedMapRegion();f.run(2);double beforeCharges=Native950ChargePack.charges(f.p);
   f.object(object,1);for(int i=0;i<40&&item.getInventionData().getXp()==0;i++)f.run(1);
   f.input.walking();f.p.resetWalkSteps();
   check(item.getInventionData().getXp()>0,"Real gathering action did not train augmented tool");
   double baseXp=mining?Native950Mining.lastSwingDamage*Native950Mining.rock(object).xpMultiplier*.4:Native950Woodcutting.row(f.p,object).family().xp();
   check(Math.abs(item.getInventionData().getXp()-Native950InventionExperience.skillXp(skill,baseXp,2))<1e-8,"Gathering base XP/Enlightened ratio");
   check(Native950ChargePack.charges(f.p)<beforeCharges,"Gathering did not consume owned tool charge");
   double prior=item.getInventionData().getXp();Item replacement=Native950ItemState.copy(item);f.p.getEquipment().getItems().set(3,replacement);
   Native950InventionTools.award(f.p,item,skill,1000);check(item.getInventionData().getXp()==prior&&replacement.getInventionData().getXp()==prior,"Stale tool award reached a replacement");
   Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,0).encode());
   check(!Native950InventionTools.use(f.p,replacement.getId(),replacement),"Empty pack authorized augmented gathering");
   Native950InventionTools.award(f.p,replacement,skill,1000);check(replacement.getInventionData().getXp()==prior,"Empty pack awarded gathering XP");
   f.p.getEquipment().getItems().set(3,null);f.p.getInventory().items.set(4,replacement);
   check(Native950InventionTools.selected(f.p,replacement.getId())==null,"Backpack tool incorrectly owned equipped XP");
  }
  f.clear();Native950FeatureState.put(f.p,8,null);
  System.out.println("PASS: nine cache-derived augmented tool profiles and native animation masks; encrypted wear/Mine/Chop drive original gathering Actions, selected tool drain/XP and Enlightened; stale/empty/backpack XP refused");
 }

 private static void equipmentExperience(Fixture f)throws Exception{
  f.clear();Native950ChargePack.close(f.p);Native950FeatureState.put(f.p,8,null);
  for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE}){f.p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,99));f.p.getSkills().setLevelWithoutRefresh(skill,99);}
  Item[] gear=new Item[3];int[] base={4151,11724,11726},slots={3,4,7};
  for(int i=0;i<base.length;i++){
   f.p.getInventory().items.set(0,new Item(base[i],1));f.p.getInventory().items.set(1,new Item(36725,1));
   check(Native950InventionItems.augment(f.p,0,base[i],1,()->true),"XP equipment augmentation");
   gear[i]=f.p.getInventory().getItem(0);
   if(i==0)gear[i].getInventionData().getGizmos()[0]=new com.rs.game.player.actions.invention.InventionData.Gizmo(new com.rs.game.player.actions.invention.InventionData.Perk[]{new com.rs.game.player.actions.invention.InventionData.Perk(14,2),null},new int[0][]);
   f.run(2);f.button(0,gear[i].getId(),2);f.run(2);
   check(f.p.getEquipment().getItem(slots[i])==gear[i]||Native950ItemState.same(f.p.getEquipment().getItem(slots[i]),gear[i]),"Encrypted wear lost item metadata");
   gear[i]=f.p.getEquipment().getItem(slots[i]);
  }
  com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
  Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread());com.rs.game.npc.NPC npc=null;
  try{
   WorldTile home=new WorldTile(3258,3235,0);Native950NpcCombatProfile profile=Native950NpcCombatCatalog.fromRunningCache(12353);
   check(profile!=null,"XP real goblin profile");npc=com.rs.game.npc.NPC.createNative950(12353,home,profile.size);World.addNative950Npc(npc);World.updateEntityRegion(npc);
   boolean reached=false;for(int[] delta:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
    WorldTile tile=new WorldTile(home.getX()+delta[0],home.getY()+delta[1],0);if(!World.isFloorFree(0,tile.getX(),tile.getY(),1))continue;
    f.p.setLocation(tile);World.updateEntityRegion(f.p);if(Native950MeleeReach.canReachAdjacent(f.p,npc)){reached=true;break;}
   }
   check(reached,"XP clear adjacent tile");f.p.setHitpoints(1000);f.p.setNextWorldTile(null);f.p.resetMasks();f.p.loadMapRegions();f.p.setClientHasLoadedMapRegion();
   combat.attach(f.p);combat.register(npc);check(combat.supports(npc),"XP registered current NPC");
   f.view.synchronize(f.p,f.channel,15,true);f.drain();f.attack(npc);f.run(1);
   check(combat.engagedTarget(f.p)==null,"Unpowered encrypted attack was accepted");
   Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
   f.attack(npc);f.run(1);check(combat.engagedTarget(f.p)==npc,"Powered encrypted attack was refused");
   java.lang.reflect.Method damage=Native950MeleeCombat.class.getDeclaredMethod("damage",com.rs.game.Entity.class,com.rs.game.Entity.class,int.class,com.rs.game.Hit.HitLook.class);damage.setAccessible(true);
   java.util.UUID identity=Native950ItemState.capture(gear[0]).instanceId();
   int actual=(Integer)damage.invoke(combat,f.p,npc,1,com.rs.game.Hit.HitLook.MELEE_DAMAGE);check(actual==1,"XP central hit commit");
   double baseXp=Native950InventionExperience.combatXp(profile.hp,actual,Native950MeleeTrainingNpcs.publishedExperience(npc.getId()),false,0);
   check(Math.abs(gear[0].getInventionData().getXp()-baseXp*1.06)<1e-10,"Enlightened per-hit XP");
   check(Math.abs(gear[1].getInventionData().getXp()-baseXp)<1e-10&&Math.abs(gear[2].getInventionData().getXp()-baseXp)<1e-10,"Worn armour per-hit XP or Enlightened leaked across items");
   check(identity.equals(Native950ItemState.capture(gear[0]).instanceId()),"XP changed instance identity");
   double before=gear[0].getInventionData().getXp();
   damage.invoke(combat,f.p,npc,1,com.rs.game.Hit.HitLook.REFLECTED_DAMAGE);
   combat.conjureStrike(f.p,npc,1);
   damage.invoke(combat,f.p,npc,0,com.rs.game.Hit.HitLook.MELEE_DAMAGE);
   check(gear[0].getInventionData().getXp()==before,"Reflected/conjure/miss damage awarded item XP");
   damage.invoke(combat,f.p,npc,1,com.rs.game.Hit.HitLook.RANGE_DAMAGE);
   damage.invoke(combat,f.p,npc,1,com.rs.game.Hit.HitLook.MAGIC_DAMAGE);
   check(Math.abs(gear[0].getInventionData().getXp()-before*3)<1e-10,"Direct ranged/magic hit did not share equipment XP path");
   Native950Save snapshot=f.c.saveSnapshot("invitems",f.p.getX(),f.p.getY(),0);
   java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
   check(snapshot.changedSections((Native950Save)decode.invoke(null,Native950SaveStore.encode(snapshot),"invitems")).isEmpty(),"Fractional per-hit item XP did not persist");
   Native950InventionDiscovery.restore(f.p,null);gear[0].getInventionData().setXp(50000);
   check(Native950ChargePack.itemLevel(f.p,gear[0])==1,"Undiscovered item level cap ignored");
   damage.invoke(combat,f.p,npc,1,com.rs.game.Hit.HitLook.MELEE_DAMAGE);
   check(gear[0].getInventionData().getXp()>50000&&Native950ChargePack.itemLevel(f.p,gear[0])==1,"XP failed to accumulate past research cap");
   Native950InventionDiscovery.discoverAll(f.p);check(Native950ChargePack.itemLevel(f.p,gear[0])==10,"Research did not reveal accumulated item level");
   gear[0].getInventionData().setXp(999999.999);damage.invoke(combat,f.p,npc,1,com.rs.game.Hit.HitLook.MELEE_DAMAGE);
   check(gear[0].getInventionData().getXp()==1000000,"Combat item XP cap exceeded");
   Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,0).encode());int hp=npc.getHitpoints();before=gear[1].getInventionData().getXp();
   check((Integer)damage.invoke(combat,f.p,npc,1,com.rs.game.Hit.HitLook.MELEE_DAMAGE)==0&&npc.getHitpoints()==hp&&gear[1].getInventionData().getXp()==before,"Empty pack allowed damage or item XP");
  }finally{combat.detach(f.p);if(npc!=null)World.removeNative950Npc(npc);f.clear();Native950FeatureState.put(f.p,8,null);}
  System.out.println("PASS: encrypted augmented wear and powered combat admission; actual native central hits award fractional per-item XP/Enlightened, exclude reflection/conjures/misses, persist and obey research/one-million caps");
 }

 private static void routedChargePack(Fixture f){
  f.clear();Native950ChargePack.close(f.p);Native950FeatureState.put(f.p,8,null);Native950InventionDiscovery.discoverAll(f.p);
  f.p.getInventory().items.set(0,new Item(36389,1));f.run(2);f.button(0,36389,1);f.run(2);
  check(Native950ChargePack.installed(f.p)&&Native950ChargePack.charges(f.p)==100000&&f.p.getInventory().getItem(0)==null,"Encrypted Add to tool belt did not install pack");
  f.p.getInventory().items.set(4,new Item(36390,8));f.run(2);f.button(4,36390,1);f.run(2);
  check(Native950ChargePack.charges(f.p)==103000&&f.p.getInventory().getItem(4).getAmount()==7,"Encrypted Add 1 cost/balance mismatch");
  f.button(4,36390,3);f.run(1);f.count(2);f.run(2);
  check(Native950ChargePack.charges(f.p)==109000&&f.p.getInventory().getItem(4).getAmount()==5,"Encrypted Add X did not spend exactly selected quantity");
  f.count(2);f.run(1);check(Native950ChargePack.charges(f.p)==109000&&f.p.getInventory().getItem(4).getAmount()==5,"Encrypted Add X replay double-spent");
  f.button(4,36390,4);f.run(2);
  check(Native950ChargePack.charges(f.p)==124000&&f.p.getInventory().getItem(4)==null,"Encrypted Add all did not consume selected stack");
  f.p.getInventory().items.set(4,new Item(36390,8));f.run(2);f.button(4,36390,3);f.run(1);
  Item replacement=new Item(36390,8);f.p.getInventory().items.set(4,replacement);f.count(2);f.run(2);
  check(Native950ChargePack.charges(f.p)==124000&&f.p.getInventory().getItem(4)==replacement,"Encrypted stale Add X consumed replacement");
  f.button(4,36390,3);f.run(1);f.escape();f.run(1);f.count(2);f.run(2);
  check(Native950ChargePack.charges(f.p)==124000&&f.p.getInventory().getItem(4)==replacement,"Encrypted Escape retained charge claim");
  f.button(4,36390,3);f.run(1);f.count(Long.MAX_VALUE);f.run(2);
  check(Native950ChargePack.charges(f.p)==124000&&f.p.getInventory().getItem(4)==replacement,"Encrypted overflow quantity spent charges");
  f.button(4,36390,3);f.run(1);f.count(-1);f.run(2);
  check(Native950ChargePack.charges(f.p)==124000&&f.p.getInventory().getItem(4)==replacement,"Encrypted negative quantity spent charges");
  Native950FeatureState.put(f.p,8,null);
  System.out.println("PASS: encrypted pack Add to tool belt, Add 1/Add X/Add all, replay, stale source, Escape, overflow and negative quantity");
 }

 private static void routed(Fixture f,Item weaponGizmo){
  f.clear();f.p.getInventory().items.set(0,new Item(4151,1));f.p.getInventory().items.set(1,new Item(36725,2));f.run(2);
  f.use(1,36725,0,4151);f.run(1);
  check(Native950InventionScreens.isOpen(f.p,848)&&!f.p.getDialogueManager().hasDialogue(),"Encrypted Use did not open native augmentation confirmation");
  f.response(1187,8);f.run(1);
  check(f.p.getInventory().getItem(0).getId()==4151,"Foreign interface confirmed augmentation");
  f.response(1188,18);f.run(1);
  check(f.p.getInventory().getItem(0).getId()==4151,"Foreign component confirmed augmentation");
  f.response(848,12);f.run(1);
  check(f.p.getInventory().getItem(0).getId()==4151&&f.p.getInventory().getItem(1).getAmount()==2,"Cancellation consumed items");
  f.use(1,36725,0,4151);f.run(1);Item replacement=new Item(4151,1);f.p.getInventory().items.set(0,replacement);
  f.response(848,21);f.run(2);
  check(f.p.getInventory().getItem(0)==replacement&&f.p.getInventory().getItem(1).getAmount()==2,"Stale confirmation consumed replacement");
  f.use(1,36725,0,4151);f.run(1);f.response(848,21);f.run(2);
  check(f.p.getInventory().getItem(0).getId()==36621&&f.p.getInventory().getItem(1).getAmount()==1,"Encrypted confirmation did not augment exactly once");
  Native950ItemState augmented=Native950ItemState.capture(f.p.getInventory().getItem(0));f.response(848,21);f.run(1);
  check(augmented.equals(Native950ItemState.capture(f.p.getInventory().getItem(0)))&&f.p.getInventory().getItem(1).getAmount()==1,"Confirmation replay mutated inventory");
  Item selected=Native950InventionItems.gizmo(36720,weaponGizmo.getInventionData().getGizmos()[0]);f.p.getInventory().items.set(2,selected);f.run(2);
  f.messages.clear();f.button(2,36720,4);f.run(1);
  // BIG8P2 invention: a built gizmo's Check perks now opens the retail Perks screen (1713) instead of chat text.
  check(Native950InventionInfoUi.isOpen(f.p,Native950InventionInfoUi.PERKS),"Encrypted gizmo Check perks did not open the Perks screen");
  f.use(2,36720,0,36621);f.run(2);
  Item equipped=f.p.getInventory().getItem(0);
  check(f.p.getInventory().getItem(2)==null&&equipped.getInventionData().getGizmosCount()==1,"Encrypted attachment failed");
  check(augmented.instanceId().equals(Native950ItemState.capture(equipped).instanceId()),"Encrypted attachment replaced equipment identity");
  f.messages.clear();f.button(0,36621,3);f.run(1);
  check(Native950InventionCheckUi.isOpen(f.p),"Encrypted augmented Check did not open native1711");
  f.clear();f.p.getInventory().items.set(0,new Item(4151,1));f.p.getInventory().items.set(1,new Item(36725,1));f.run(2);
  Item changed=new Item(4151,1);
  f.p.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canUseItemOnItem(Item a,Item b){f.p.getInventory().items.set(0,changed);return true;}});
  f.use(1,36725,0,4151);f.run(1);
  check(!f.p.getDialogueManager().hasDialogue()&&f.p.getInventory().getItem(0)==changed&&f.p.getInventory().getItem(1)!=null,"Use callback replacement created a new claim");
  f.p.getControlerManager().forceStop();
 }

 private static void stale(Fixture f){
  f.clear();int shell=36719;Item selected=new Item(shell,1);f.p.getInventory().items.set(3,selected);
  int[] stock=new int[128];stock[0]=40;Native950Invention.restoreMaterials(f.p,stock);Native950InventionGizmos.setBoard(f.p,shell,new int[]{0,0,0,0,0});
  check(Native950InventionGizmos.start(f.p,3,shell),"Stale fixture start");f.p.getInventory().items.set(3,new Item(shell,1));f.run(10);
  check(f.p.getInventory().getItem(3).getId()==shell&&Native950Invention.materials(f.p)[0]==40,"Stale action consumed replacement shell");
  f.clear();f.p.getInventory().items.set(0,new Item(shell,1));Native950Invention.restoreMaterials(f.p,stock);Native950InventionGizmos.setBoard(f.p,shell,new int[]{0,0,0,0,0});
  f.p.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canDeleteInventoryItem(int id,int amount){int[] changed=Native950Invention.materials(f.p);changed[0]=41;Native950Invention.restoreMaterials(f.p,changed);return true;}});
  check(Native950InventionGizmos.start(f.p,0,shell),"Callback fixture start");f.run(10);
  check(f.p.getInventory().getItem(0).getId()==shell&&Native950Invention.materials(f.p)[0]==41,"Callback state change overwritten or shell consumed");f.p.getControlerManager().forceStop();
 }
 private static final class Fixture implements AutoCloseable{
  final int[] in={9,5,0,9},out={59,55,50,59};
  final Native950Isaac cipher=new Native950Isaac(out),clientCipher=new Native950Isaac(in);
  final List<String> messages=new ArrayList<>();
  final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(in),new Native950Isaac(out),Thread.currentThread());
  final EmbeddedChannel channel=new EmbeddedChannel(transport);final Player p;final Native950Containers c;final Native950Interactions input;final Native950NpcView view=new Native950NpcView(null,null);
  Fixture(){
   p=Player.createNative950("invitems",new WorldTile(3217,3258,0),channel);p.setActive(true);Native950World.installVarpSink(p);
   World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
   Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops();
   Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
   input=new Native950Interactions(p,channel,new Native950Content(catalog,bank),null,view);input.bootstrap();c=Native950Skilling.containers(p);
   for(int skill:new int[]{Skills.CRAFTING,Skills.SMITHING,Skills.DIVINATION,Skills.INVENTION}){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,99));p.getSkills().setLevelWithoutRefresh(skill,99);}
   Native950InventionDiscovery.discoverAll(p);p.resetMasks();drain();
  }
  void clear(){input.walking();p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.resetMasks();for(int i=0;i<28;i++)p.getInventory().items.set(i,null);p.getBank().bankTabs=new Item[][]{new Item[0]};for(int i=0;i<19;i++)p.getEquipment().getItems().set(i,null);}
  void run(int amount){for(int i=0;i<amount;i++){ticks++;Native950ChargePack.tick(p);com.rs.game.tasks.WorldTasksManager.processTasks();input.beginTick();p.processEntity();p.processEntityUpdate();input.afterMovement();channel.write(Native950Packets.tickEnd());drain();p.resetMasks();}}

  void use(int src,int source,int dst,int target){int hash=(1473<<16)|5;ByteBuf b=Unpooled.buffer(19);b.writeByte((69+clientCipher.getAsInt())&255);
   b.writeByte(src>>>8);b.writeByte(src+128);b.writeByte(source>>>16);b.writeByte(source);b.writeByte(source>>>8);
   b.writeByte(hash>>>8);b.writeByte(hash);b.writeByte(hash>>>24);b.writeByte(hash>>>16);b.writeShort(dst);
   b.writeByte(hash>>>8);b.writeByte(hash);b.writeByte(hash>>>24);b.writeByte(hash>>>16);b.writeMediumLE(target);send(b);}
  void response(int face,int component){ByteBuf b=Unpooled.buffer(7);b.writeByte((101+clientCipher.getAsInt())&255);b.writeInt((face<<16)|component);b.writeByte(255);b.writeByte(127);send(b);}
  void button(int slot,int id,int option){int hash=(1473<<16)|5;int[] opcodes={18,122,89,100,81,126,49,66,31,59};int ui=option==4?7:option==5?8:option;ByteBuf b=Unpooled.buffer(10);b.writeByte((opcodes[ui-1]+clientCipher.getAsInt())&255);b.writeMedium(id);
   b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);send(b);}
  void object(com.rs.game.WorldObject o,int option){int[] opcodes={34,48,24,41,73,79};ByteBuf b=Unpooled.buffer(10);b.writeByte((opcodes[option-1]+clientCipher.getAsInt())&255);b.writeByte(o.getY()+128);b.writeByte(o.getY()>>>8);b.writeInt(o.getId());b.writeByte(o.getX()>>>8);b.writeByte(o.getX()+128);b.writeByte(0);send(b);}
  void attack(com.rs.game.npc.NPC npc){ByteBuf b=Unpooled.buffer(4);b.writeByte((92+clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(npc.getIndex()>>>8);b.writeByte(npc.getIndex()+128);send(b);}
  void count(long amount){ByteBuf b=Unpooled.buffer(9);b.writeByte((120+clientCipher.getAsInt())&255);b.writeLong(amount);send(b);}
  void escape(){ByteBuf b=Unpooled.buffer(1);b.writeByte((11+clientCipher.getAsInt())&255);send(b);}
  void send(ByteBuf bytes){channel.writeInbound(bytes);channel.runPendingTasks();check(transport.drainActions(input::handle)==1,"Encrypted input did not reach router");inputs++;}

  void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try{
   ByteBuf bytes=(ByteBuf)message;while(bytes.isReadable()){
    int op=(bytes.readUnsignedByte()-cipher.getAsInt())&255;if(op>=128)op=((op-128)<<8)|((bytes.readUnsignedByte()-cipher.getAsInt())&255);
    ServerPacket kind=null;for(ServerPacket entry:ServerPacket.values())if(entry.opcode()==op){kind=entry;break;}
    if(kind==null)throw new AssertionError("Unknown frame "+op);int n=kind.size();if(n==-1)n=bytes.readUnsignedByte();else if(n==-2)n=bytes.readUnsignedShort();
    if(n<0||n>bytes.readableBytes())throw new AssertionError("Invalid frame length");byte[] payload=new byte[n];bytes.getBytes(bytes.readerIndex(),payload);messages.add(new String(payload,java.nio.charset.StandardCharsets.ISO_8859_1));bytes.skipBytes(n);frames++;
   }
  }finally{ReferenceCountUtil.release(message);}channel.checkException();if(transport.terminalFailure()!=null)throw new AssertionError("Transport failed");}
  public void close(){p.getActionManager().forceStop();input.close();World.removeNative950Player(p);channel.finishAndReleaseAll();}
 }
}
