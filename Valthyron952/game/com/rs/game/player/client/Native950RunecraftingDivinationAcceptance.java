package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.ControlerManager;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.content.RuneCrafting;
import com.rs.game.player.actions.divination.*;
import com.rs.game.player.actions.divination.DivinationConvert.ConvertMode;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Actual paired-cache original-action acceptance; no listener or player-save writes. */
public final class Native950RunecraftingDivinationAcceptance {
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950Runecrafting.verifyCacheBindings();Native950Divination.verifyCacheBindings();
  final boolean pauseOnly=args.length>1&&"--harvest-pause".equals(args[1]);
  Native950World.getInstance().execute(()->{try(Fixture fixture=new Fixture()){if(pauseOnly)fixture.checkHarvestPause();else fixture.check();}return null;}).get(120,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Native scheduler failed");
  if(pauseOnly){System.out.println("PASS: natural wandering wisp stays stationary through native movement ticks for two harvesters; failed starts do not pause; movement cancellation releases only its owner; final stop restores wander; removed NPC leases retire");return;}
  System.out.println("PASS: 15 ordinary rune altars (incl. Time and Ourania); 13 actual-map altar entrances/exits; the 14 keyless Abyss rifts; every talisman/tiara/staff/omni/wicked-hood/elemental key; 13 cache-read tiara bindings; 6 pouch families with capacity, one-type storage, degradation and repair; the soul charger and altar; 6 combination runes with the binding necklace; the level 99-126 multiplier boundaries; the version-5 save block; 13 Divination tiers (12 colonies plus Elder); all3 conversion modes; original action/XP; fullbag, overflow, controller, approach, stale target and movement cancellation checks");
 }
 private static final class Fixture implements AutoCloseable {
  final com.rs.network.modern.Native950GameTransport transport=new com.rs.network.modern.Native950GameTransport(()->0,()->0,Thread.currentThread());final EmbeddedChannel channel=new EmbeddedChannel(transport);final Player p=Player.createNative950("rcdiv-probe",new WorldTile(3217,3258,0),channel);
  final Native950Containers containers;WorldObject object;NPC npc;
  Fixture(){p.setActive(true);Native950World.installVarpSink(p);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();p.resetMasks();
   List<Native950ItemCatalog.Entry> catalog=new ArrayList<>();Set<Integer> seen=new LinkedHashSet<>();
   for(List<Native950ItemCatalog.Entry> source:Arrays.asList(Native950Runecrafting.itemEntries(),Native950Divination.itemEntries()))
    for(Native950ItemCatalog.Entry entry:source)if(seen.add(entry.id))catalog.add(wearable(entry));
   for(int id:OUTFITS)if(seen.add(id)){Native950ItemCatalog.Entry entry=Native950CacheItems.entry(id);if(entry!=null)catalog.add(wearable(entry));}
   containers=new Native950Containers(p,new Native950ItemCatalog(catalog));Native950Skilling.attach(p,containers);
  }
  /** Runecrafter and master runecrafter robes plus one ethereal outfit: worn, never exchanged. */
  static final int[] OUTFITS={21484,21485,21486,21487,21516,21517,21518,21519,32342,32343,32344,32345,32346};
  /**
   * The live catalog resolves equipment capability from Native950EquipmentTypes
   * (Native950ItemCatalog.withLegacyDrops); this fixture assembles its catalog by hand, so it
   * applies the same resolution. Without it Native950Containers refuses every state in which a
   * tiara, talisman staff, wicked hood, binding necklace or runecrafter robe is worn.
   */
  static Native950ItemCatalog.Entry wearable(Native950ItemCatalog.Entry entry){
   Native950EquipmentTypes.Type type=entry==null?null:Native950EquipmentTypes.resolve(entry.id);
   if(type==null||entry.equipSlot>=0)return entry;
   int option=0;for(int candidate=1;candidate<=5;candidate++)if(type.isWearOption(candidate)){option=candidate;break;}
   if(option==0)return entry;
   String[] options=new String[5];for(int i=0;i<options.length;i++)options[i]=entry.option(i+1);
   // Merge round 2: skill/divination brought in rows whose equipment type reports a wear slot the
   // item menu itself does not name (the entry carries no Wear/Wield string at that index).
   // Native950ItemCatalog.Entry refuses that pairing, so those rows stay non-wearable here, which
   // is what the live catalogue does with them too.
   String named=options[option-1];
   if(named==null||!("Wear".equalsIgnoreCase(named)||"Wield".equalsIgnoreCase(named)))return entry;
   return new Native950ItemCatalog.Entry(entry.id,entry.name,entry.stackable,options,type.slot,option);
  }
  void check()throws Exception{
   checkBoons();checkActionLifecycle();checkSavvy();checkNecrotic();checkArmadyl();checkProgressDrops();checkEternal();checkGlovesAndRing();checkAnima();checkAbyssMage();checkTimeRuins();checkGuild();checkExpansive();
   for(Native950Runecrafting.Altar altar:Native950Runecrafting.Altar.values()){
    clear();object=new WorldObject(altar.objectId,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);level(Skills.RUNECRAFTING,altar.level);
    require(Native950Runecrafting.handles(object,1)&&Native950Runecrafting.handles(object,3)&&!Native950Runecrafting.handles(object,2),"Wrong950altar options "+altar);
    require(!Native950Runecrafting.start(p,object),"Craft without essence "+altar);give(7936,28);
    require(Native950Runecrafting.start(p,object),"Craft refused "+altar);double xp=p.getSkills().getXp(Skills.RUNECRAFTING);
    for(int i=0;i<3;i++)tick();require(p.getInventory().getAmountOf(7936)==0,"Essence not consumed "+altar);
    require(altar.randomOutput()?assorted()==28:p.getInventory().getAmountOf(altar.rune)>=28,"Rune exchange "+altar);
    require(p.getSkills().getXp(Skills.RUNECRAFTING)>xp,"Rune XP "+altar);
    if(altar.pureOnly){clearItems();give(1436,1);require(!Native950Runecrafting.start(p,object),"Normal essence accepted "+altar);}
    if(altar.level>1){clearItems();give(7936,1);level(Skills.RUNECRAFTING,altar.level-1);require(!Native950Runecrafting.start(p,object),"Rune level gate "+altar);}
   }
   clear();object=new WorldObject(2478,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);level(Skills.RUNECRAFTING,1);give(1436,1);
   p.getInventory().items.set(1,new Item(556,Integer.MAX_VALUE));double xp=p.getSkills().getXp(Skills.RUNECRAFTING);
   require(Native950Runecrafting.start(p,object),"Overflow setup");for(int i=0;i<3;i++)tick();
   require(p.getInventory().getAmountOf(1436)==1&&p.getInventory().getAmountOf(556)==Integer.MAX_VALUE&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Rune overflow destroyed essence/awardedXP");
   clearItems();give(1436,1);require(Native950Runecrafting.start(p,object),"Stale setup");World.removeObject(object);object=null;tick();require(p.getInventory().getAmountOf(1436)==1&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Removed altar still crafted");
   for(WispInfo info:WispInfo.values()){
    clear();level(Skills.DIVINATION,info.getLevel());npc=NPC.createNative950Diagnostic(info.getNpcId(),p.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);
    require(Native950Divination.definition(npc,1)==info&&!Native950Divination.isHarvestable(npc,2),"Wisp identity "+info);
    if(info.getLevel()>1){level(Skills.DIVINATION,info.getLevel()-1);require(!Native950Divination.startHarvest(p,npc,1),"Wisp level gate "+info);level(Skills.DIVINATION,info.getLevel());}
    require(Native950Divination.startHarvest(p,npc,1),"Harvest refused "+info);require(p.getActionManager().getAction() instanceof DivinationHarvest,"OriginalHarvest not reused");xp=p.getSkills().getXp(Skills.DIVINATION);
    for(int i=0;i<10;i++)tick();require(p.getInventory().getAmountOf(info.getEnergyId())>0&&p.getSkills().getXp(Skills.DIVINATION)>xp,"No harvest energy/XP "+info);
    xp=p.getSkills().getXp(Skills.DIVINATION);World.removeNative950Npc(npc);npc=null;for(int i=0;i<3;i++)tick();require(p.getSkills().getXp(Skills.DIVINATION)==xp&&!p.getActionManager().hasSkillWorking(),"Stale wisp reward");
    object=new WorldObject(87306,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
    for(ConvertMode mode:ConvertMode.values()){
     clearItems();give(info.getMemoryId(),1);give(info.getEnergyId(),10);int before=p.getInventory().getAmountOf(info.getEnergyId());xp=p.getSkills().getXp(Skills.DIVINATION);
     require(Native950Divination.startConvert(p,object,mode),"Convert refused "+info+" "+mode);require(p.getActionManager().getAction() instanceof DivinationConvert,"OriginalConvert not reused");for(int i=0;i<4;i++)tick();
     require(p.getInventory().getAmountOf(info.getMemoryId())==0&&p.getSkills().getXp(Skills.DIVINATION)>xp,"Convert consumed/XP "+info+" "+mode);
     require(mode==ConvertMode.CONVERT_TO_ENERGY?p.getInventory().getAmountOf(info.getEnergyId())>before:p.getInventory().getAmountOf(info.getEnergyId())==before-(mode==ConvertMode.CONVERT_TO_MORE_XP?5:0),"Mode energy policy "+mode);
    }
    if(info!=WispInfo.PALE){clearItems();give(info.getEnrichedMemoryId(),1);give(info.getEnergyId(),10);require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_MORE_XP),"Enriched setup");for(int i=0;i<4;i++)tick();require(p.getInventory().getAmountOf(info.getEnrichedMemoryId())==0&&p.getInventory().getAmountOf(info.getEnergyId())==0,"Enriched cost must be10");}
    clearItems();give(info.getMemoryId(),1);require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_MORE_XP),"No-energy fallback refused");for(int i=0;i<4;i++)tick();require(p.getInventory().getAmountOf(info.getMemoryId())==0,"No-energy fallback did not convert");
   }
   clear();level(Skills.DIVINATION,99);npc=NPC.createNative950Diagnostic(18150,p.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);
   p.addWalkSteps(p.getX(),p.getY()+1,1,false);require(!Native950Divination.startHarvest(p,npc,1),"Started while approaching");p.resetWalkSteps();
   for(int i=0;i<28;i++)p.getInventory().items.set(i,new Item(1436,1));require(!Native950Divination.startHarvest(p,npc,1),"Fullbag harvest admitted");
   clearItems();p.getInventory().items.set(0,new Item(29313,Integer.MAX_VALUE));xp=p.getSkills().getXp(Skills.DIVINATION);require(!Native950Divination.startHarvest(p,npc,1),"Overflow harvest admitted");require(p.getSkills().getXp(Skills.DIVINATION)==xp,"Overflow harvest XP");
   clearItems();require(Native950Divination.startHarvest(p,npc,1),"Movement setup");xp=p.getSkills().getXp(Skills.DIVINATION);p.addWalkSteps(p.getX(),p.getY()+1,1,false);tick();p.resetWalkSteps();require(!p.getActionManager().hasSkillWorking()&&p.getSkills().getXp(Skills.DIVINATION)==xp,"Movement harvest reward");
   clearItems();Item[] outputs={new Item(29313,1),new Item(29384,1)};for(int i=0;i<27;i++)p.getInventory().items.set(i,new Item(1436,1));require(!Native950Skilling.giveItems(p,outputs)&&p.getInventory().getAmountOf(29313)==0,"Partial fullbag grant");
   clearItems();p.getInventory().items.set(0,new Item(29313,Integer.MAX_VALUE));require(!Native950Skilling.giveItems(p,outputs)&&p.getInventory().getAmountOf(29384)==0,"Partial overflow grant");
   clearItems();checkHarvestPause();checkTravel();checkAbyss();checkKeys();checkTiaras();checkPouches();checkSoul();checkCombination();checkMultipliers();checkSavedState();
   clearItems();Controller denial=new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){return id!=29384;}};
   Field f=ControlerManager.class.getDeclaredField("controler");f.setAccessible(true);f.set(p.getControlerManager(),denial);f=ControlerManager.class.getDeclaredField("inited");f.setAccessible(true);f.setBoolean(p.getControlerManager(),true);
   require(!Native950Skilling.giveItems(p,outputs)&&p.getInventory().getAmountOf(29313)==0&&p.getInventory().getAmountOf(29384)==0,"Controller refused memory after granting energy");
  }
  void checkActionLifecycle()throws Exception{
   clear();level(Skills.RUNECRAFTING,99);object=new WorldObject(2478,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);give(1436,1);
   require(Native950Runecrafting.start(p,object),"Rune action cancellation setup");com.rs.game.player.actions.Action cancelled=p.getActionManager().getAction();p.getActionManager().forceStop();double xp=p.getSkills().getXp(Skills.RUNECRAFTING);
   require(cancelled.processWithDelay(p)==-1&&p.getInventory().getAmountOf(1436)==1&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Cancelled altar callback awarded");
   require(Native950Runecrafting.start(p,object),"Rune controller setup");Field field=ControlerManager.class.getDeclaredField("controler");field.setAccessible(true);field.set(p.getControlerManager(),new Controller(){public void start(){}});for(int i=0;i<3;i++)tick();
   require(p.getInventory().getAmountOf(1436)==1&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Controller changed during altar craft");field.set(p.getControlerManager(),null);
   clear();level(Skills.DIVINATION,99);npc=NPC.createNative950Diagnostic(18150,p.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);
   Native950Divination.HarvestJourney harvest=new Native950Divination.HarvestJourney(npc,WispInfo.PALE);require(harvest.start(p),"Harvest stop setup");harvest.stop(p);xp=p.getSkills().getXp(Skills.DIVINATION);
   require(harvest.harvest(p)==-1&&p.getInventory().getAmountOf(29313)==0&&p.getSkills().getXp(Skills.DIVINATION)==xp&&Native950Divination.activeHarvestPauses()==0,"Stopped harvest callback awarded or retained pause");
   Native950Divination.HarvestJourney attacked=new Native950Divination.HarvestJourney(npc,WispInfo.PALE);require(attacked.start(p),"Harvest combat setup");p.setAttackedBy(npc);p.setAttackedByDelay(com.rs.utils.Utils.currentTimeMillis()+10000);
   require(attacked.harvest(p)==-1&&p.getInventory().getAmountOf(29313)==0,"Combat harvesting awarded");attacked.stop(p);p.setAttackedBy(null);p.setAttackedByDelay(0);
   clear();object=new WorldObject(87306,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);give(29384,1);Native950Divination.ConvertJourney convert=new Native950Divination.ConvertJourney(object,ConvertMode.CONVERT_TO_XP);
   require(convert.start(p),"Conversion stop setup");convert.stop(p);require(convert.convert(p)==-1&&p.getInventory().getAmountOf(29384)==1,"Stopped conversion callback consumed memory");clear();
   System.out.println("PASS:stopped altar/harvest/conversion callbacks, controller replacement and combat cannot grant rewards or retain wisp pause");
  }
  void checkBoons()throws Exception{
   List<Native950Divination.Boon> recipes=Native950Divination.boonRecipes();require(recipes.size()==12,"Expected12 boon tiers (11 ordinary plus Elder)");int alternatives=0;
   for(Native950Divination.Boon recipe:recipes)for(int energy:recipe.energyIds()){
    clear();Native950Divination.restoreBoons(p,null);level(Skills.DIVINATION,recipe.level);give(energy,recipe.cost);Item selected=p.getInventory().getItem(0);
    require(Native950Divination.isWeavable(energy,1)&&!Native950Divination.isWeavable(energy,2),"Cache Weave option "+energy);
    require(!Native950Divination.weaveChoices(p,0,energy,1).isEmpty(),"Boon missing from Weave choices");double xp=p.getSkills().getXp(Skills.DIVINATION);
    require(p.getActionManager().setAction(new Native950Divination.WeaveBoon(0,selected,recipe.cost,recipe)),"Boon craft refused "+recipe.name);for(int i=0;i<11;i++)tick(); // SKILLS15 divination: wiki boon ticks 10
    require(Native950Divination.boons(p)[recipe.index]&&p.getInventory().getAmountOf(energy)==0&&p.getSkills().getXp(Skills.DIVINATION)>xp,"Boon unlock/cost/XP "+recipe.name);
    give(energy,recipe.cost);xp=p.getSkills().getXp(Skills.DIVINATION);require(!p.getActionManager().setAction(new Native950Divination.WeaveBoon(0,p.getInventory().getItem(0),recipe.cost,recipe)),"Duplicate boon consumed again");
    require(p.getInventory().getAmountOf(energy)==recipe.cost&&p.getSkills().getXp(Skills.DIVINATION)==xp,"Duplicate boon changed state");alternatives++;
   }
   Native950Divination.Boon recipe=recipes.get(0);int energy=recipe.energyIds()[0];clear();Native950Divination.restoreBoons(p,null);level(Skills.DIVINATION,recipe.level-1);give(energy,recipe.cost);
   require(!p.getActionManager().setAction(new Native950Divination.WeaveBoon(0,p.getInventory().getItem(0),recipe.cost,recipe)),"Boon level gate");level(Skills.DIVINATION,recipe.level);
   clearItems();give(energy,recipe.cost-1);require(!p.getActionManager().setAction(new Native950Divination.WeaveBoon(0,p.getInventory().getItem(0),recipe.cost-1,recipe)),"Boon cost gate");
   clearItems();give(energy,recipe.cost);Native950Divination.WeaveBoon cancelled=new Native950Divination.WeaveBoon(0,p.getInventory().getItem(0),recipe.cost,recipe);
   require(p.getActionManager().setAction(cancelled),"Cancelled boon setup");p.getActionManager().forceStop();require(cancelled.processWithDelay(p)==-1&&!Native950Divination.boons(p)[1]&&p.getInventory().getAmountOf(energy)==recipe.cost,"Retained cancelled action awarded boon");
   Native950Divination.WeaveBoon stale=new Native950Divination.WeaveBoon(0,p.getInventory().getItem(0),recipe.cost,recipe);require(p.getActionManager().setAction(stale),"Stale boon setup");p.getInventory().items.set(0,new Item(energy,recipe.cost));for(int i=0;i<3;i++)tick();
   require(!Native950Divination.boons(p)[1]&&p.getInventory().getAmountOf(energy)==recipe.cost,"Replaced same-ID energy stack consumed");
   clearItems();give(energy,recipe.cost);p.getInventory().getItem(0).setCharges(1);require(!p.getActionManager().setAction(new Native950Divination.WeaveBoon(0,p.getInventory().getItem(0),recipe.cost,recipe)),"Modified energy accepted");
   clearItems();give(energy,recipe.cost);Controller denial=new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){return false;}};
   Field field=ControlerManager.class.getDeclaredField("controler");field.setAccessible(true);field.set(p.getControlerManager(),denial);field=ControlerManager.class.getDeclaredField("inited");field.setAccessible(true);field.setBoolean(p.getControlerManager(),true);
   require(p.getActionManager().setAction(new Native950Divination.WeaveBoon(0,p.getInventory().getItem(0),recipe.cost,recipe)),"Controller denial setup");for(int i=0;i<3;i++)tick();require(!Native950Divination.boons(p)[1]&&p.getInventory().getAmountOf(energy)==recipe.cost,"Controller rejection charged/unlocked boon");
   field=ControlerManager.class.getDeclaredField("controler");field.setAccessible(true);field.set(p.getControlerManager(),null);
   clear();Native950Divination.restoreBoons(p,null);level(Skills.DIVINATION,10);object=new WorldObject(87306,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   give(29385,1);double before=p.getSkills().getXp(Skills.DIVINATION);require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_XP),"Before boon conversion");for(int i=0;i<4;i++)tick();double ordinary=p.getSkills().getXp(Skills.DIVINATION)-before;
   boolean[] flags=new boolean[12];flags[1]=true;Native950Divination.restoreBoons(p,flags);give(29385,1);before=p.getSkills().getXp(Skills.DIVINATION);require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_XP),"After boon conversion");for(int i=0;i<4;i++)tick();double boosted=p.getSkills().getXp(Skills.DIVINATION)-before;
   require(Math.abs(boosted-ordinary*1.1)<0.00001,"Boon conversion boost not exactly10percent");clear();Native950Divination.restoreBoons(p,null);
   System.out.println("PASS:12 paired950 boon recipes, "+alternatives+" cache energy alternatives, exact costs, level gates, duplicate prevention, cancelled/stale/modified stack rejection, controller refusal and10percent conversion boost");
  }
  void checkHarvestPause(){
   clear();level(Skills.DIVINATION,99);npc=NPC.createNative950Diagnostic(18150,p.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);npc.setNative950Wander(5);
   require((com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npc.getId()).movementCapabilities&NPC.NORMAL_WALK)!=0,"Actual Pale wisp is not an ordinary walker");
   npc.addWalkSteps(npc.getX()+1,npc.getY(),1,false);for(int i=0;i<28;i++)p.getInventory().items.set(i,new Item(1436,1));
   require(!Native950Divination.startHarvest(p,npc,1)&&npc.getNative950Wander()==5&&npc.hasWalkSteps()&&Native950Divination.activeHarvestPauses()==0,"Failed start modified wandering");clearItems();
   com.rs.network.modern.Native950GameTransport secondTransport=new com.rs.network.modern.Native950GameTransport(()->0,()->0,Thread.currentThread());
   EmbeddedChannel secondChannel=new EmbeddedChannel(secondTransport);Player other=Player.createNative950("second-harvester",npc.transform(0,-1,0),secondChannel);
   other.setActive(true);Native950World.installVarpSink(other);World.addNative950Player(other,2);World.updateEntityRegion(other);other.loadMapRegions();other.setClientHasLoadedMapRegion();other.resetMasks();
   other.getSkills().setLevelWithoutRefresh(Skills.DIVINATION,99);other.getSkills().setXpWithoutRefresh(Skills.DIVINATION,Skills.getXPForLevel(Skills.DIVINATION,99));
   Native950Skilling.attach(other,new Native950Containers(other,new Native950ItemCatalog(Native950Divination.itemEntries())));
   try{
    require(Native950Divination.startHarvest(p,npc,1)&&Native950Divination.startHarvest(other,npc,1),"Two-harvester setup failed");
    require(npc.getNative950Wander()==0&&!npc.hasWalkSteps()&&Native950Divination.activeHarvestPauses()==1,"Shared pause did not clear old path");WorldTile origin=new WorldTile(npc);
    for(int i=0;i<20;i++){npc.processNative950Movement();tick();other.getActionManager().process();other.resetMasks();secondChannel.flush();secondChannel.runPendingTasks();Object out;while((out=secondChannel.readOutbound())!=null)ReferenceCountUtil.release(out);}
    require(npc.matches(origin)&&p.getActionManager().hasSkillWorking()&&other.getActionManager().hasSkillWorking()&&p.getInventory().getAmountOf(29313)>0&&other.getInventory().getAmountOf(29313)>0,"Native NPC movement interrupted harvesting");
    p.addWalkSteps(p.getX(),p.getY()+1,1,false);tick();p.resetWalkSteps();require(!p.getActionManager().hasSkillWorking()&&npc.getNative950Wander()==0,"First cancellation released other harvester's pause");
    for(int i=0;i<10;i++){npc.processNative950Movement();other.getActionManager().process();other.resetMasks();}
    require(npc.matches(origin)&&other.getActionManager().hasSkillWorking(),"Second harvester lost stationary target");
    other.getActionManager().forceStop();other.getActionManager().forceStop();require(npc.getNative950Wander()==5&&!npc.hasWalkSteps()&&Native950Divination.activeHarvestPauses()==0,"Last/idempotent stop did not restore wander");
    clearItems();for(int i=0;i<28;i++)other.getInventory().items.set(i,null);
    require(Native950Divination.startHarvest(p,npc,1)&&Native950Divination.startHarvest(other,npc,1),"Removed-target setup failed");World.removeNative950Npc(npc);tick();other.getActionManager().process();
    require(!p.getActionManager().hasSkillWorking()&&!other.getActionManager().hasSkillWorking()&&Native950Divination.activeHarvestPauses()==0,"Removed wisp retained harvest owners");
    secondChannel.flush();secondChannel.runPendingTasks();Object out;while((out=secondChannel.readOutbound())!=null)ReferenceCountUtil.release(out);require(secondTransport.terminalFailure()==null&&secondChannel.isActive(),"Second harvester transport failed");
   }finally{other.getActionManager().forceStop();World.removeNative950Player(other);Native950Skilling.detach(other);secondChannel.finishAndReleaseAll();clear();}
  }
  void checkTravel(){
   clear();
   for(Native950RunecraftingTravel.Gateway gateway:Native950RunecraftingTravel.Gateway.values()){
    clearItems();move(gateway.outside());WorldObject ruins=gateway.ruins();World.getRegion(ruins.getRegionId(),true);
    require(Native950Mining.current(ruins)&&Native950Runecrafting.handles(ruins,1),"Missing actual950 ruins "+gateway);
    require(!Native950Runecrafting.start(p,ruins),"Ruins accepted without talisman "+gateway);give(gateway.talisman,1);
    require(Native950Runecrafting.start(p,ruins)&&p.getNextWorldTile().matches(gateway.inside()),"Ruins destination "+gateway+" player="+p+" reach="+Native950Mining.inReach(p,ruins)+" stationary="+Native950Runecrafting.stationary(p)+" walk="+p.getNextWalkDirection()+" teleport="+p.hasTeleported()+" talisman="+p.getInventory().getAmountOf(gateway.talisman));
    move(gateway.inside());require(World.isFloorFree(p.getPlane(),p.getX(),p.getY()),"Blocked altar arrival "+gateway);
    WorldObject portal=gateway.portal();World.getRegion(portal.getRegionId(),true);require(Native950Mining.current(portal),"Missing actual950 exit "+gateway);
    boolean adjacent=false;for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){WorldTile t=portal.transform(d[0],d[1],0);if(!World.isFloorFree(t.getPlane(),t.getX(),t.getY()))continue;move(t);if(Native950Mining.inReach(p,portal)){adjacent=true;break;}}
    require(adjacent,"No portal access "+gateway);clearItems();
    require(Native950Runecrafting.start(p,portal)&&p.getNextWorldTile().matches(gateway.outside()),"Exit destination "+gateway);
    move(gateway.outside());
   }
  }
  /** The fourteen inner-ring Abyss rifts: no key at all, and every arrival is the gateway's own. */
  void checkAbyss(){
   clearItems();unequip();
   for(Native950RunecraftingAbyss.Rift rift:Native950RunecraftingAbyss.Rift.values()){
    WorldObject door=rift.object();World.getRegion(door.getRegionId(),true);
    require(Native950Mining.current(door)&&Native950Runecrafting.handles(door,1)&&!Native950Runecrafting.handles(door,2),"Missing actual950 Abyss rift "+rift);
    // A type-4 wall decoration is used from the tile it stands on, then from its free neighbours.
    boolean adjacent=false;
    for(int[] d:new int[][]{{0,0},{1,0},{-1,0},{0,1},{0,-1},{1,1},{-1,-1},{1,-1},{-1,1}}){
     WorldTile t=door.transform(d[0],d[1],0);
     if(!World.isFloorFree(t.getPlane(),t.getX(),t.getY()))continue;
     move(t);if(Native950RunecraftingAbyss.inReach(p,door)){adjacent=true;break;}
    }
    require(adjacent,"No Abyss rift access "+rift);
    require(!Native950Mining.inReach(p,door),"A rift is a wall decoration; the ground-object reach must not admit it");
    // The Abyss is the keyless route: the backpack and the equipment are both empty here.
    require(Native950Runecrafting.start(p,door)&&p.getNextWorldTile().matches(rift.destination()),"Abyss rift destination "+rift);
    move(rift.destination());
    require(World.isFloorFree(p.getPlane(),p.getX(),p.getY()),"Blocked Abyss arrival "+rift);
    if(rift.gateway!=null)require(rift.destination().matches(rift.gateway.inside()),"Abyss arrival differs from the gateway arrival "+rift);
    drain();
   }
  }
  /** Every rune the Ourania altar can produce, counted in the backpack. */
  int assorted(){int total=0;for(int[] row:Native950RunecraftingOurania.runes())total+=p.getInventory().getAmountOf(row[0]);return total;}
  /** The XP actually credited for a base award, i.e. the account rate and the level curve applied once. */
  WorldObject placed(int id,WorldTile at){World.getRegion(at.getRegionId(),true);List<WorldObject> all=World.getRegion(at.getRegionId()).getAllObjects();if(all!=null)for(WorldObject o:all)if(o.getId()==id&&o.getX()==at.getX()&&o.getY()==at.getY()&&o.getPlane()==at.getPlane())return o;return null;}
  WorldTile beside(WorldObject o){int size=Math.max(o.getDefinitions().getSizeX(),o.getDefinitions().getSizeY());for(int d=1;d<=2;d++)for(int dx=-d;dx<size+d;dx++)for(int dy=-d;dy<size+d;dy++){WorldTile t=new WorldTile(o.getX()+dx,o.getY()+dy,o.getPlane());if(dx>=0&&dx<size&&dy>=0&&dy<size)continue;if(!World.isFloorFree(t.getPlane(),t.getX(),t.getY()))continue;move(t);if(Native950Mining.inReach(p,o))return t;}return null;}
  void checkNecrotic()throws Exception{
   clear();Native950RunecraftingPouches.restore(p,Native950RunecraftingPouches.defaults());
   WorldObject entry=placed(Native950RunecraftingNecrotic.ENTRY_PORTAL,Native950RunecraftingNecrotic.ENTRY);require(entry!=null,"Dark portal placement");
   require(beside(entry)!=null,"Dark portal reach");require(Native950RunecraftingNecrotic.start(p,entry,1),"Dark portal refused");
   require(Native950RunecraftingNecrotic.INSIDE.matches(p.getNextWorldTile()),"Dark portal destination "+p.getNextWorldTile());move(Native950RunecraftingNecrotic.INSIDE);
   for(Native950RunecraftingNecrotic.Altar altar:Native950RunecraftingNecrotic.Altar.values()){
    WorldObject o=placed(altar.objectId,altar.tile);require(o!=null,"Necromantic altar placement "+altar);
    require(Native950Runecrafting.handles(o,1)&&!Native950Runecrafting.handles(o,3),"Necromantic altar option "+altar);
    require(beside(o)!=null,"Necromantic altar reach "+altar);clearItems();
    level(Skills.RUNECRAFTING,70);give(7936,5);require(!Native950Runecrafting.start(p,o,1),"Pure essence accepted at "+altar);clearItems();
    if(altar.level>1){level(Skills.RUNECRAFTING,altar.level-1);give(Native950RunecraftingNecrotic.IMPURE_ESSENCE,5);require(!Native950Runecrafting.start(p,o,1),"Level gate "+altar);clearItems();}
    level(Skills.RUNECRAFTING,70);give(Native950RunecraftingNecrotic.IMPURE_ESSENCE,10);double expected=scaled(altar.xp*10),xp=p.getSkills().getXp(Skills.RUNECRAFTING);
    require(Native950Runecrafting.start(p,o,1),"Necrotic craft refused "+altar);for(int i=0;i<3;i++)tick();
    require(p.getInventory().getAmountOf(Native950RunecraftingNecrotic.IMPURE_ESSENCE)==0,"Impure essence not consumed "+altar);
    int made=p.getInventory().getAmountOf(altar.rune);int floor=altar==Native950RunecraftingNecrotic.Altar.SPIRIT?60:altar==Native950RunecraftingNecrotic.Altar.BONE?20:10;
    require(made>=floor&&(altar!=Native950RunecraftingNecrotic.Altar.MIASMA||made==10),"Necrotic multiples "+altar+" made "+made);
    require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-expected)<0.0001,"Necrotic XP excludes Savvy "+altar);
   }
   clearItems();WorldObject exit=placed(Native950RunecraftingNecrotic.EXIT_PORTAL,Native950RunecraftingNecrotic.EXIT);require(exit!=null&&beside(exit)!=null,"Exit portal");
   require(Native950RunecraftingNecrotic.start(p,exit,1)&&Native950RunecraftingNecrotic.OUTSIDE.matches(p.getNextWorldTile()),"Exit portal destination");
   move(new WorldTile(3217,3258,0));clear();
  }
  void checkArmadyl()throws Exception{
   clear();object=new WorldObject(2478,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   level(Skills.RUNECRAFTING,71);give(7936,10);give(Native950Runecrafting.DUST_OF_ARMADYL,6);
   require(!Native950Runecrafting.startArmadyl(p,object),"Armadyl level gate");
   level(Skills.RUNECRAFTING,72);double expected=scaled(10*6*Native950Runecrafting.savvyMultiplier(p)),xp=p.getSkills().getXp(Skills.RUNECRAFTING);
   require(Native950Runecrafting.startArmadyl(p,object),"Armadyl craft refused");for(int i=0;i<3;i++)tick();
   require(p.getInventory().getAmountOf(Native950Runecrafting.ARMADYL_RUNE)==42,"Armadyl runes at 72 = 7 per dust: "+p.getInventory().getAmountOf(Native950Runecrafting.ARMADYL_RUNE));
   require(p.getInventory().getAmountOf(Native950Runecrafting.DUST_OF_ARMADYL)==0&&p.getInventory().getAmountOf(7936)==4,"Armadyl uses one essence per dust");
   require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-expected)<0.0001,"Armadyl XP");
   clearItems();give(7936,3);require(!Native950Runecrafting.startArmadyl(p,object),"Armadyl without dust");clear();
  }
  void checkProgressDrops()throws Exception{
   clear();int synapse=Native950RunecraftingProgress.SYNAPSE,ilme=Native950RunecraftingProgress.ILME_THREAD,thread=Native950RunecraftingProgress.MAGICAL_THREAD;
   object=new WorldObject(2478,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   level(Skills.RUNECRAFTING,110);Native950RunecraftingProgress.write(p,new int[]{9990,0,0});Native950RunecraftingProgress.enteredViaAbyss(p,true);give(7936,20);
   require(Native950Runecrafting.start(p,object),"Abyss craft refused");for(int i=0;i<3;i++)tick();
   require(p.getInventory().getAmountOf(synapse)==1&&Native950RunecraftingProgress.read(p)[0]==10,"Synapse after 10,000 Abyss essence at 110");
   clearItems();Native950RunecraftingProgress.enteredViaAbyss(p,false);level(Skills.RUNECRAFTING,105);Native950RunecraftingProgress.write(p,new int[]{0,7490,0});give(7936,20);
   require(Native950Runecrafting.start(p,object),"Temple craft refused");for(int i=0;i<3;i++)tick();
   require(p.getInventory().getAmountOf(ilme)==1&&Native950RunecraftingProgress.read(p)[2]==1,"Ilme's thread after 7,500 temple essence at 105");
   clearItems();give(7936,20);Native950RunecraftingProgress.write(p,new int[]{0,7490,1});require(Native950Runecrafting.start(p,object),"Temple craft 2");for(int i=0;i<3;i++)tick();
   require(p.getInventory().getAmountOf(ilme)==0,"Ilme's thread is obtained once only");
   clearItems();level(Skills.RUNECRAFTING,104);Native950RunecraftingProgress.write(p,new int[]{0,0,0});give(7936,20);require(Native950Runecrafting.start(p,object),"Temple craft 3");for(int i=0;i<3;i++)tick();
   require(Native950RunecraftingProgress.read(p)[1]==0,"Ilme essence counts only from level 105");
   clearItems();Native950RunecraftingProgress.enteredViaAbyss(p,true);Native950RunecraftingProgress.crafted(p,0,544,Native950BossRandom.scripted(0.5));require(p.getInventory().getAmountOf(thread)==1,"Thread at full odds");
   Native950RunecraftingProgress.crafted(p,0,1,Native950BossRandom.scripted(0.5));require(p.getInventory().getAmountOf(thread)==1,"Thread odds scale with essence");
   Native950RunecraftingProgress.enteredViaAbyss(p,false);Native950RunecraftingProgress.crafted(p,0,544,Native950BossRandom.scripted(0.0));require(p.getInventory().getAmountOf(thread)==1,"No thread outside the Abyss");
   clear();object=new WorldObject(Native950RunecraftingOurania.ALTAR,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   for(int i=0;i<27;i++)give(1438+2*(i%10),1);give(synapse,1);
   require(Native950Runecrafting.itemOnAltar(p,object,synapse)&&p.getInventory().getAmountOf(synapse)==1,"Synapse needs room for every Ourania rune");
   clearItems();give(synapse,1);require(Native950Runecrafting.itemOnAltar(p,object,synapse),"Ourania synapse refused");
   int total=0;for(int[] row:Native950RunecraftingOurania.runes())total+=p.getInventory().getAmountOf(row[0]);
   require(p.getInventory().getAmountOf(synapse)==0&&total==250&&p.getInventory().getAmountOf(thread)==1,"Ourania synapse gives 250 runes and a thread: "+total);
   Native950RunecraftingProgress.write(p,new int[]{0,0,0});clear();
  }
  void runFor(int ticks){for(int i=0;i<ticks&&p.getActionManager().getAction()!=null;i++)tick();}
  void checkEternal()throws Exception{
   clear();int wand=58505,meagre=58507,unf=Native950RunecraftingEternal.UNFINISHED;
   object=new WorldObject(2478,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   level(Skills.RUNECRAFTING,99);give(wand,1);give(7936,20);require(Native950Runecrafting.itemOnAltar(p,object,wand)&&p.getInventory().getAmountOf(wand)==1,"Wand imbue level gate 100");
   level(Skills.RUNECRAFTING,100);double xp=p.getSkills().getXp(Skills.RUNECRAFTING);
   require(Native950Runecrafting.itemOnAltar(p,object,wand)&&p.getInventory().getAmountOf(unf)==1&&p.getInventory().getAmountOf(wand)==0,"Imbue start");
   runFor(200);require(p.getInventory().getAmountOf(7936)==0&&p.getInventory().getAmountOf(unf)==1&&Native950RunecraftingProgress.readAll(p)[6]==200,"Interrupted imbue keeps 200 progress: "+Native950RunecraftingProgress.readAll(p)[6]);
   give(7936,25);require(Native950Runecrafting.itemOnAltar(p,object,unf),"Resume imbue");runFor(200);
   require(Native950RunecraftingProgress.readAll(p)[6]==450&&p.getInventory().getAmountOf(unf)==1,"Second interruption at 450");
   give(7936,7);require(Native950Runecrafting.itemOnAltar(p,object,unf),"Resume imbue 2");runFor(200);
   require(p.getInventory().getAmountOf(meagre)==1&&p.getInventory().getAmountOf(unf)==0&&p.getInventory().getAmountOf(7936)==2,"Imbued to meagre using 50 essence");
   require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-scaled(4500))<0.01,"Wand tier XP 4,500: "+(p.getSkills().getXp(Skills.RUNECRAFTING)-xp));
   require(Native950RunecraftingProgress.readAll(p)[3]==-1,"Project cleared");
   clearItems();give(58494,1);give(7936,5);level(Skills.RUNECRAFTING,103);require(Native950Runecrafting.itemOnAltar(p,object,58494)&&p.getInventory().getAmountOf(58494)==1,"Staff imbue level gate 104");
   clearItems();give(58513,1);require(Native950Runecrafting.itemOnAltar(p,object,58513)&&p.getInventory().getAmountOf(58513)==1,"Saturated weapon cannot be imbued at a rune altar");
   World.removeObject(object);object=new WorldObject(Native950RunecraftingOurania.ALTAR,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   xp=p.getSkills().getXp(Skills.RUNECRAFTING);require(Native950Runecrafting.itemOnAltar(p,object,58513),"Ascend start");runFor(400);
   int runes=0;for(int[] row:Native950RunecraftingOurania.runes())runes+=p.getInventory().getAmountOf(row[0]);
   require(p.getInventory().getAmountOf(unf)==0&&p.getInventory().getAmountOf(58513)==0&&runes==50,"Ascended wand destroyed with 50 runes at 103: "+runes);
   require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-scaled(22500))<0.01,"Wand ascension XP 22,500");
   Native950RunecraftingProgress.write(p,new int[]{0,0,0});clear();
  }
  void checkGlovesAndRing()throws Exception{
   clear();object=new WorldObject(2478,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,new Item(12863,1));level(Skills.RUNECRAFTING,10);give(1436,10);
   double xp=p.getSkills().getXp(Skills.RUNECRAFTING);require(Native950Runecrafting.start(p,object),"Glove craft");for(int i=0;i<3;i++)tick();
   require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-scaled(100))<0.0001,"Air runecrafting gloves double air XP");
   int[] all=Native950RunecraftingProgress.readAll(p);require(all[7]==10,"Glove charges spent: "+all[7]);all[7]=995;Native950RunecraftingProgress.write(p,all);
   clearItems();give(1436,10);xp=p.getSkills().getXp(Skills.RUNECRAFTING);require(Native950Runecrafting.start(p,object),"Glove craft 2");for(int i=0;i<3;i++)tick();
   require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-scaled(75))<0.0001&&p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_HANDS)==null,"Gloves crumble after 1,000 essence");
   clearItems();p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,new Item(12864,1));give(1436,5);xp=p.getSkills().getXp(Skills.RUNECRAFTING);
   require(Native950Runecrafting.start(p,object),"Wrong gloves craft");for(int i=0;i<3;i++)tick();require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-scaled(25))<0.0001,"Water gloves do not double air runes");
   p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,null);
   clearItems();level(Skills.RUNECRAFTING,1);p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_RING,new Item(Native950RunecraftingProgress.RING_OF_IMBUING,1));give(1436,20);
   require(Native950Runecrafting.start(p,object),"Ring craft");for(int i=0;i<3;i++)tick();require(p.getInventory().getAmountOf(556)==22,"Ring of imbuing +10% runes: "+p.getInventory().getAmountOf(556));
   p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_RING,null);Native950RunecraftingProgress.write(p,new int[Native950RunecraftingProgress.readAll(p).length]);Native950RunecraftingProgress.project(p,-1,0,0,0);clear();
  }
  void checkAnima()throws Exception{
   clear();object=new WorldObject(2478,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);level(Skills.RUNECRAFTING,1);
   give(1436,10);give(Native950RunecraftingProgress.ELEMENTAL_ANIMA,6);give(Native950RunecraftingProgress.CATALYTIC_ANIMA,3);double xp=p.getSkills().getXp(Skills.RUNECRAFTING);
   require(Native950Runecrafting.start(p,object),"Anima craft");for(int i=0;i<3;i++)tick();
   require(p.getInventory().getAmountOf(556)>=22&&p.getInventory().getAmountOf(Native950RunecraftingProgress.ELEMENTAL_ANIMA)==0,"Elemental anima stones +2 runes each: "+p.getInventory().getAmountOf(556));
   require(p.getInventory().getAmountOf(Native950RunecraftingProgress.CATALYTIC_ANIMA)==3,"Catalytic stones untouched by air runes");
   require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-scaled(50))<0.0001,"Anima stones give no extra XP");
   clear();level(Skills.RUNECRAFTING,99);require(!Native950SkillcapePerks.runecrafting(p),"No cape worn");
   p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CAPE,new Item(9765,1));require(Native950SkillcapePerks.runecrafting(p),"Runecrafting cape perk worn");
   p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CAPE,null);clear();
  }
  void checkAbyssMage()throws Exception{
   clear();Native950RunecraftingAbyssMage.populateRegion(Native950RunecraftingAbyssMage.HOME.getRegionId());Native950RunecraftingAbyssMage.populateRegion(Native950RunecraftingAbyssMage.HOME.getRegionId());
   NPC mage=null;int count=0;for(NPC n:World.getNPCs())if(n!=null&&n.getId()==Native950RunecraftingAbyssMage.MAGE&&n.matches(Native950RunecraftingAbyssMage.HOME)){mage=n;count++;}
   require(mage!=null&&count==1,"Mage of Zamorak placed once: "+count);npc=mage;
   require(Native950RunecraftingAbyssMage.handles(mage,4)&&!Native950RunecraftingAbyssMage.handles(mage,1),"Mage Teleport option");
   move(new WorldTile(3106,3556,0));level(Skills.PRAYER,70);p.getPrayer().restorePrayer(700);require(p.getPrayer().getPrayerpoints()>0,"Prayer setup");
   require(Native950RunecraftingAbyssMage.teleport(p,mage),"Mage teleport refused");
   require(Native950RunecraftingSkills15Abyss.outerLanding(p.getNextWorldTile())&&p.getPrayer().getPrayerpoints()==0,"Abyss arrival (outer ring) and prayer drained"); // SKILLS15: the inner-ring landing was an approximation; the wiki puts players in the outer ring
   move(new WorldTile(3217,3258,0));clear();
  }
  void checkExpansive()throws Exception{
   clear();Native950FeatureState.put(p,Native950RunecraftingExpansive.TAG,null);Native950RunecraftingPouches.restore(p,Native950RunecraftingPouches.defaults());
   object=new WorldObject(2478,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   int sign=Native950RunecraftingExpansive.SIGN,ilme=Native950RunecraftingExpansive.ILME;
   level(Skills.RUNECRAFTING,104);give(sign,1);give(24374,1);give(48025,2);give(50692,10);
   require(Native950Runecrafting.isAltarItem(object,sign),"Sign is an altar item");
   require(Native950Runecrafting.itemOnAltar(p,object,sign)&&p.getInventory().containsItem(sign,1)&&!p.getInventory().containsItem(Native950RunecraftingExpansive.EXTERIOR,1),"Exterior level gate 105");
   level(Skills.RUNECRAFTING,105);double xp=p.getSkills().getXp(Skills.RUNECRAFTING);
   require(Native950Runecrafting.itemOnAltar(p,object,sign),"Exterior start");runFor(100);
   require(Native950RunecraftingExpansive.read(p)[0]==20&&p.getInventory().containsItem(sign,1),"Exterior interrupted at 20: "+Native950RunecraftingExpansive.read(p)[0]);
   require(Native950Runecrafting.itemOnAltar(p,object,sign),"Exterior resume");runFor(200);
   require(p.getInventory().containsItem(Native950RunecraftingExpansive.EXTERIOR,1)&&!p.getInventory().containsItem(sign,1)&&!p.getInventory().containsItem(50692,1),"Shielded pouch exterior made");
   require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-scaled(50))<0.01,"Exterior 50 XP: "+(p.getSkills().getXp(Skills.RUNECRAFTING)-xp));
   give(ilme,1);give(Native950RunecraftingExpansive.MAGICAL_THREAD,100);require(Native950Runecrafting.itemOnAltar(p,object,ilme),"Cord start");runFor(260);
   require(p.getInventory().containsItem(Native950RunecraftingExpansive.CORD,1)&&!p.getInventory().containsItem(ilme,1),"Expansive pouch cord made");
   give(Native950RunecraftingExpansive.HOOD,1);give(5509,1);give(5510,1);give(5513,1);give(5514,1);give(24204,1);
   require(!Native950RunecraftingExpansive.combine(p,Native950RunecraftingExpansive.HOOD,5509)&&p.getInventory().containsItem(Native950RunecraftingExpansive.HOOD,1),"Degraded large pouch refused");
   p.getInventory().deleteItem(5513,1);give(5512,1);
   require(Native950RunecraftingExpansive.combine(p,5509,Native950RunecraftingExpansive.HOOD)&&p.getInventory().containsItem(Native950RunecraftingExpansive.HUNGRY,1)&&!p.getInventory().containsItem(24204,1),"Hungry dimensional pouch (degraded massive accepted)");
   int target=Native950RunecraftingExpansive.read(p)[3];require(target>=2&&target<=54,"Hunger 2-54: "+target);
   give(1438,1);require(Native950RunecraftingExpansive.combine(p,1438,Native950RunecraftingExpansive.HUNGRY)&&Native950RunecraftingExpansive.read(p)[4]==1,"Feed an air talisman");
   int fed=1,rounds=0;while(!p.getInventory().containsItem(Native950RunecraftingExpansive.SATED,1)&&rounds++<20){
    int n=Math.min(10,p.getInventory().getFreeSlots());give(1456,n);require(Native950RunecraftingExpansive.combine(p,Native950RunecraftingExpansive.HUNGRY,1456),"Feed death talismans");
    int left=p.getInventory().getAmountOf(1456);fed+=n-left;p.getInventory().deleteItem(1456,left);}
   require(p.getInventory().containsItem(Native950RunecraftingExpansive.SATED,1)&&fed==target,"Sated after exactly "+target+" talismans: "+fed);
   require(Native950Runecrafting.itemOnAltar(p,object,Native950RunecraftingExpansive.CORD),"Sealed start");runFor(510);
   require(p.getInventory().containsItem(Native950RunecraftingExpansive.SEALED,1)&&!p.getInventory().containsItem(Native950RunecraftingExpansive.SATED,1),"Sealed expansive pouch made");
   int slot=p.getInventory().getItems().getThisItemSlot(Native950RunecraftingExpansive.SEALED);
   require(Native950RunecraftingExpansive.option(p,slot,Native950RunecraftingExpansive.SEALED,"Unseal")&&p.getInventory().containsItem(Native950RunecraftingExpansive.BOTTOMLESS,1),"Unsealed");
   int fill=Native950RunecraftingExpansive.read(p)[5];require(fill>=3&&fill<=44,"Fill 3-44: "+fill);
   for(int i=0;i<fill;i++)require(Native950RunecraftingExpansive.feedBottomless(p),"Essence swallowed "+i);
   require(p.getInventory().containsItem(Native950RunecraftingExpansive.EXPANSIVE,1)&&!Native950RunecraftingExpansive.feedBottomless(p),"Expansive pouch made");
   clear();
  }
  void checkGuild()throws Exception{
   clear();WorldObject roof=placed(Native950RunecraftingGuild.ROOF_PORTAL,Native950RunecraftingGuild.ROOF_PORTAL_TILE);
   require(roof!=null,"roof portal placed");move(new WorldTile(3102,3151,3));require(Native950Mining.inReach(p,roof),"roof portal reach");require(Native950RunecraftingGuild.handles(roof,1),"roof handles");require(Native950Runecrafting.start(p,roof,1),"roof start");require(Native950RunecraftingGuild.GUILD_ARRIVAL.matches(p.getNextWorldTile()),"Guild portal in");
   move(Native950RunecraftingGuild.GUILD_ARRIVAL);WorldObject back=placed(Native950RunecraftingGuild.GUILD_PORTAL,Native950RunecraftingGuild.GUILD_PORTAL_TILE);
   move(new WorldTile(1696,5463,2));require(back!=null&&Native950Mining.inReach(p,back)&&Native950Runecrafting.start(p,back,1)&&Native950RunecraftingGuild.ROOF_ARRIVAL.matches(p.getNextWorldTile()),"Guild portal out");
   clear();p.setMoneyPouchValue(0);level(Skills.RUNECRAFTING,80);
   require(Native950RunecraftingGuild.replaceMedium(p)&&p.getInventory().containsItem(5510,1),"Korvak replaces the medium pouch");
   require(!Native950RunecraftingGuild.replaceMedium(p),"Only one medium pouch");
   require(!Native950RunecraftingGuild.buy(p,Native950RunecraftingPouches.Pouch.LARGE),"Large pouch needs coins");
   p.setMoneyPouchValue(80000);
   require(Native950RunecraftingGuild.buy(p,Native950RunecraftingPouches.Pouch.LARGE)&&p.getMoneyPouchValue()==55000,"Large pouch 25,000: "+p.getMoneyPouchValue());
   require(Native950RunecraftingGuild.buy(p,Native950RunecraftingPouches.Pouch.GIANT)&&p.getMoneyPouchValue()==5000,"Giant pouch 50,000");
   require(!Native950RunecraftingGuild.buy(p,Native950RunecraftingPouches.Pouch.GIANT),"Only one giant pouch");
   int giant=p.getInventory().getItems().getThisItemSlot(5514);p.getInventory().getItems().set(giant,new Item(5515,1));
   require(Native950RunecraftingGuild.repairFee(p)==12000,"Giant repair fee "+Native950RunecraftingGuild.repairFee(p));
   require(!Native950RunecraftingGuild.repairAll(p)&&p.getInventory().containsItem(5515,1),"Repair refused without the fee");
   p.setMoneyPouchValue(12000);
   require(Native950RunecraftingGuild.repairAll(p)&&p.getInventory().containsItem(5514,1)&&p.getMoneyPouchValue()==0,"Korvak repair charged 12,000");
   clear();int region=Native950RunecraftingGuild.DARK_MAGE_TILE.getRegionId();World.getRegion(region,true);
   Native950RunecraftingGuild.populateRegion(region);Native950RunecraftingGuild.populateRegion(region);
   int count=0;for(NPC n:World.getNPCs())if(n!=null&&n.getId()==Native950RunecraftingGuild.DARK_MAGE&&n.matches(Native950RunecraftingGuild.DARK_MAGE_TILE))count++;
   require(count==1,"Dark mage placed once: "+count);
   move(new WorldTile(3217,3258,0));clear();
  }
  void checkTimeRuins()throws Exception{
   clear();int region=Native950RunecraftingTime.RUINS_TILE.getRegionId();World.getRegion(region,true);
   Native950RunecraftingTime.populateRegion(region);Native950RunecraftingTime.populateRegion(region);
   WorldObject ruins=null;int count=0;for(WorldObject o:World.getRegion(region).getSpawnedObjects())if(o.getId()==Native950RunecraftingTime.RUINS&&o.matches(Native950RunecraftingTime.RUINS_TILE)){ruins=o;count++;}
   require(ruins!=null&&count==1,"Time ruins placed once: "+count);
   require(beside(ruins)!=null,"Time ruins reach");require(Native950Runecrafting.start(p,ruins,1)&&Native950RunecraftingTime.INSIDE.matches(p.getNextWorldTile()),"Time ruins entry");
   move(Native950RunecraftingTime.INSIDE);WorldObject portal=placed(Native950RunecraftingTime.EXIT_PORTAL,Native950RunecraftingTime.EXIT_TILE);
   require(portal!=null&&beside(portal)!=null&&Native950Runecrafting.start(p,portal,1)&&Native950RunecraftingTime.OUTSIDE.matches(p.getNextWorldTile()),"Time temple exit portal");
   World.removeObject(ruins);move(new WorldTile(3217,3258,0));clear();
  }
  void checkSavvy()throws Exception{
   int[][] table={{1,100},{24,100},{25,175},{34,175},{35,250},{59,250},{60,300},{69,300},{70,350},{94,350},{95,375},{104,375},{105,400},{110,400}};
   for(int[] row:table){level(Skills.RUNECRAFTING,row[0]);require(Math.abs(Native950Runecrafting.savvyMultiplier(p)*100-row[1])<0.0001,"Savvy runecrafting at "+row[0]);}
   clear();level(Skills.RUNECRAFTING,25);object=new WorldObject(2478,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);give(7936,10);
   double expected=scaled(5*10*1.75),xp=p.getSkills().getXp(Skills.RUNECRAFTING);
   require(Native950Runecrafting.start(p,object),"Savvy craft refused");for(int i=0;i<3;i++)tick();
   require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-expected)<0.0001,"Savvy altar XP at 25: expected "+expected);
   clear();
  }
  double scaled(double base){
   double before=p.getSkills().getXp(Skills.RUNECRAFTING);int level=p.getSkills().getLevel(Skills.RUNECRAFTING);
   p.getSkills().addXp(Skills.RUNECRAFTING,base);double delta=p.getSkills().getXp(Skills.RUNECRAFTING)-before;
   p.getSkills().setXpWithoutRefresh(Skills.RUNECRAFTING,before);p.getSkills().setLevelWithoutRefresh(Skills.RUNECRAFTING,level);
   return delta;
  }
  /** Wear an item in the slot its verified 950 equipment type names; any other slot is refused. */
  void equip(int id){
   Native950ItemCatalog.Entry type=Native950Skilling.itemType(p,id);
   require(type!=null&&type.equipSlot>=0,"Unwearable or uncatalogued 950 equipment "+id);
   p.getEquipment().getItems().set(type.equipSlot,new Item(id,1));p.resetMasks();
  }
  void unequip(){for(int slot=0;slot<p.getEquipment().getItems().getSize();slot++)p.getEquipment().getItems().set(slot,null);p.resetMasks();}
  /** The cache menu index that carries this caption, so no pouch option order is assumed. */
  int pouchOption(int itemId,String caption){
   com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(itemId);
   if(d!=null&&d.inventoryOptions!=null)for(int i=0;i<d.inventoryOptions.length;i++)if(caption.equalsIgnoreCase(d.inventoryOptions[i]))return i+1;
   return -1;
  }
  WorldObject altarOf(Native950RunecraftingTravel.Gateway gateway){
   for(Native950Runecrafting.Altar altar:Native950Runecrafting.Altar.values())
    if(altar.name().equals(gateway.name()))return new WorldObject(altar.objectId,10,0,p.getX()+1,p.getY(),p.getPlane());
   return new WorldObject(Native950RunecraftingSoul.ALTAR,10,0,p.getX()+1,p.getY(),p.getPlane());
  }
  /** Every alternative altar key the wiki lists, and the elemental talisman's restricted scope. */
  void checkKeys(){
   move(new WorldTile(3217,3258,0));
   for(Native950RunecraftingTravel.Gateway g:Native950RunecraftingTravel.Gateway.values()){
    clearItems();unequip();
    require(!Native950RunecraftingTravel.hasKey(p,g),"Ruins opened without any key "+g);
    give(g.talisman,1);require(Native950RunecraftingTravel.hasKey(p,g),"Matching talisman refused "+g);
    clearItems();give(Native950RunecraftingTravel.OMNI_TALISMAN,1);require(Native950RunecraftingTravel.hasKey(p,g),"Omni-talisman refused "+g);
    clearItems();equip(g.tiara);require(Native950RunecraftingTravel.hasKey(p,g),"Matching tiara refused "+g);
    equip(Native950RunecraftingTravel.OMNI_TIARA);require(Native950RunecraftingTravel.hasKey(p,g),"Omni-tiara refused "+g);
    unequip();equip(g.staff);require(Native950RunecraftingTravel.hasKey(p,g),"Matching talisman staff refused "+g);
    equip(Native950RunecraftingTravel.OMNI_STAFF);require(Native950RunecraftingTravel.hasKey(p,g),"Omni talisman staff refused "+g);
    unequip();equip(Native950RunecraftingTravel.WICKED_HOOD);Native950RunecraftingHood.restore(p,Native950RunecraftingHood.DEFAULT_UNLOCKS);
    boolean automatic=g==Native950RunecraftingTravel.Gateway.AIR||g==Native950RunecraftingTravel.Gateway.MIND;
    require(Native950RunecraftingTravel.hasKey(p,g)==automatic,"Wicked hood default attunement "+g);
    give(g.talisman,1);give(Native950RunecraftingTravel.WICKED_HOOD,1);require(Native950RunecraftingHood.feed(p,0,g.talisman,1,Native950RunecraftingTravel.WICKED_HOOD),"Hood refused the talisman "+g);
    require(p.getInventory().getAmountOf(g.talisman)==(automatic?1:0),"Hood absorption "+g+"; air and mind are attuned from the start and charge nothing");
    require(Native950RunecraftingTravel.hasKey(p,g),"Attuned wicked hood refused "+g);
    unequip();clearItems();WorldObject ruins=g.ruins();
    require(Native950RunecraftingTravel.isEntryItem(Native950RunecraftingTravel.ELEMENTAL_TALISMAN,ruins)==g.elemental,"Elemental talisman scope "+g);
    require(Native950RunecraftingTravel.isEntryItem(g.talisman,ruins)&&Native950RunecraftingTravel.isEntryItem(g.tiara,ruins),"Ruins item keys "+g);
    require(!Native950RunecraftingTravel.isEntryItem(g.staff,ruins),"A wielded staff is not a used item "+g);drain();
   }
   Native950RunecraftingHood.restore(p,Native950RunecraftingHood.DEFAULT_UNLOCKS);
   Native950RunecraftingTravel.Gateway air=Native950RunecraftingTravel.Gateway.AIR;
   clearItems();unequip();move(air.outside());WorldObject ruins=air.ruins();World.getRegion(ruins.getRegionId(),true);
   give(Native950RunecraftingTravel.ELEMENTAL_TALISMAN,1);
   require(!Native950Runecrafting.start(p,ruins),"Elemental talisman opened the ruins' own Enter option");
   require(Native950Runecrafting.itemOnAltar(p,ruins,Native950RunecraftingTravel.ELEMENTAL_TALISMAN)
     &&p.getNextWorldTile().matches(air.inside()),"Elemental talisman used on the ruins");
   require(p.getInventory().getAmountOf(Native950RunecraftingTravel.ELEMENTAL_TALISMAN)==1,"Entry consumed the talisman");
   move(air.inside());
   Native950RunecraftingTravel.Gateway cosmic=Native950RunecraftingTravel.Gateway.COSMIC;
   clearItems();move(cosmic.outside());WorldObject cosmicRuins=cosmic.ruins();World.getRegion(cosmicRuins.getRegionId(),true);
   give(Native950RunecraftingTravel.ELEMENTAL_TALISMAN,1);
   require(!Native950Runecrafting.itemOnAltar(p,cosmicRuins,Native950RunecraftingTravel.ELEMENTAL_TALISMAN),"Elemental talisman opened a non-elemental temple");
   require(p.getNextWorldTile()==null,"Refused elemental entry still teleported");
   clearItems();give(Native950RunecraftingTravel.OMNI_TALISMAN,1);
   require(Native950Runecrafting.start(p,cosmicRuins)&&p.getNextWorldTile().matches(cosmic.inside()),"Omni-talisman entry");
   move(cosmic.inside());clearItems();unequip();
  }
  /** All thirteen tiara bindings, read out of the cache recipe params rather than a local table. */
  void checkTiaras(){
   move(new WorldTile(3217,3258,0));
   List<Native950RunecraftingTiaras.Row> rows=Native950RunecraftingTiaras.rows();
   require(rows.size()==Native950RunecraftingTravel.Gateway.values().length,"Expected one tiara row per gateway, got "+rows.size());
   for(Native950RunecraftingTravel.Gateway gateway:Native950RunecraftingTravel.Gateway.values()){
    Native950RunecraftingTiaras.Row row=Native950RunecraftingTiaras.row(gateway.tiara);
    require(row!=null&&row.talisman==gateway.talisman&&row.level==1,"Tiara row "+gateway);
    clear();object=altarOf(gateway);World.spawnObject(object);level(Skills.RUNECRAFTING,1);
    require(Native950Runecrafting.isAltarItem(object,Native950RunecraftingTiaras.BLANK_TIARA)
      &&Native950Runecrafting.isAltarItem(object,row.talisman),"Binding items not admitted "+gateway);
    give(Native950RunecraftingTiaras.BLANK_TIARA,1);double xp=p.getSkills().getXp(Skills.RUNECRAFTING);
    require(!Native950Runecrafting.itemOnAltar(p,object,Native950RunecraftingTiaras.BLANK_TIARA),"Bound without a talisman "+gateway);
    require(p.getInventory().getAmountOf(Native950RunecraftingTiaras.BLANK_TIARA)==1&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Refused binding consumed the blank "+gateway);
    clearItems();give(row.talisman,1);xp=p.getSkills().getXp(Skills.RUNECRAFTING);
    require(!Native950Runecrafting.itemOnAltar(p,object,row.talisman),"Bound without a blank tiara "+gateway);
    require(p.getInventory().getAmountOf(row.talisman)==1&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Refused binding consumed the talisman "+gateway);
    give(Native950RunecraftingTiaras.BLANK_TIARA,1);double expected=scaled(row.xp);xp=p.getSkills().getXp(Skills.RUNECRAFTING);
    require(Native950Runecrafting.itemOnAltar(p,object,Native950RunecraftingTiaras.BLANK_TIARA),"Tiara binding refused "+gateway);
    require(p.getInventory().getAmountOf(row.tiara)==1&&p.getInventory().getAmountOf(Native950RunecraftingTiaras.BLANK_TIARA)==0
      &&p.getInventory().getAmountOf(row.talisman)==0,"Tiara binding exchange "+gateway);
    require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-expected)<0.0001,"Tiara XP "+gateway+" expected base "+row.xp);
    int wrong=row.talisman==1438?1448:1438;clearItems();give(Native950RunecraftingTiaras.BLANK_TIARA,1);give(wrong,1);
    xp=p.getSkills().getXp(Skills.RUNECRAFTING);
    require(!Native950Runecrafting.itemOnAltar(p,object,Native950RunecraftingTiaras.BLANK_TIARA),"Wrong-element talisman bound "+gateway);
    require(p.getInventory().getAmountOf(wrong)==1&&p.getInventory().getAmountOf(Native950RunecraftingTiaras.BLANK_TIARA)==1
      &&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Wrong-element attempt consumed items "+gateway);drain();
   }
   clear();
  }
  /** Pouch levels, capacities, one-type-at-a-time storage, degradation, repair and altar draw. */
  /** Retain the exact charged pouch when clearing essence between operations; contents are bound to its UUID. */
  void clearPouchItems(Native950RunecraftingPouches.Pouch pouch){
   Item held=null;for(Item item:p.getInventory().items.getItems())if(item!=null&&pouch.holds(item.getId())){held=item;break;}
   clearItems();if(held==null)give(pouch.id,1);else p.getInventory().items.set(0,held);
  }
  void checkPouches(){
   move(new WorldTile(3217,3258,0));clear();
   int[] capacities={3,6,9,12,18,70},levels={1,25,50,75,90,105};
   for(Native950RunecraftingPouches.Pouch pouch:Native950RunecraftingPouches.Pouch.values()){
    require(pouch.capacity==capacities[pouch.ordinal()]&&pouch.level==levels[pouch.ordinal()],"Pouch row "+pouch);
    int fill=pouchOption(pouch.id,"Fill"),empty=pouchOption(pouch.id,"Empty"),check=pouchOption(pouch.id,"Check"),configure=pouchOption(pouch.id,"Configure");
    require(fill>0&&empty>0&&check>0&&configure>0,"Cache pouch menu captions "+pouch);
    require(Native950RunecraftingPouches.handles(pouch.id)&&Native950RunecraftingPouches.handles(pouch.degradedId),"Pouch not routed "+pouch);
    clearItems();Native950RunecraftingPouches.restore(p,Native950RunecraftingPouches.defaults());Native950FeatureState.put(p,194,null);
    if(pouch.level>1){
     level(Skills.RUNECRAFTING,pouch.level-1);give(pouch.id,1);give(7936,1);
     require(Native950RunecraftingPouches.menu(p,0,pouch.id,fill),"Pouch menu refused "+pouch);
     require(Native950RunecraftingPouches.stored(p,pouch)==0&&p.getInventory().getAmountOf(7936)==1,"Pouch filled below its level "+pouch);
    }
    level(Skills.RUNECRAFTING,pouch.level);
    for(int round=0;round<5&&Native950RunecraftingPouches.stored(p,pouch)<pouch.capacity;round++){
     clearPouchItems(pouch);give(7936,Math.min(27,pouch.capacity));
     require(Native950RunecraftingPouches.menu(p,0,pouch.id,fill),"Fill refused "+pouch);
    }
    require(Native950RunecraftingPouches.stored(p,pouch)==pouch.capacity&&Native950RunecraftingPouches.storedType(p,pouch)==7936,"Pouch capacity "+pouch);
    clearPouchItems(pouch);give(7936,1);int uses=Native950RunecraftingPouches.usesLeft(p,pouch);
    require(Native950RunecraftingPouches.menu(p,0,pouch.id,fill),"Full-pouch fill menu "+pouch);
    require(Native950RunecraftingPouches.stored(p,pouch)==pouch.capacity&&p.getInventory().getAmountOf(7936)==1
      &&Native950RunecraftingPouches.usesLeft(p,pouch)==uses,"Full pouch took essence or a use "+pouch);
    require(Native950RunecraftingPouches.menu(p,0,pouch.id,check),"Check refused "+pouch);
    int drained=0;
    while(Native950RunecraftingPouches.stored(p,pouch)>0){
     clearPouchItems(pouch);
     require(Native950RunecraftingPouches.menu(p,0,pouch.id,empty),"Empty refused "+pouch);
     int back=p.getInventory().getAmountOf(7936);require(back>0,"Empty returned nothing "+pouch);drained+=back;
    }
    require(drained==pouch.capacity&&Native950RunecraftingPouches.storedType(p,pouch)==0,"Empty returned the wrong total "+pouch);
    clearPouchItems(pouch);give(7936,1);
    require(Native950RunecraftingPouches.menu(p,0,pouch.id,fill)&&Native950RunecraftingPouches.storedType(p,pouch)==7936,"Mixed-type setup "+pouch);
    clearPouchItems(pouch);give(1436,1);
    require(Native950RunecraftingPouches.menu(p,0,pouch.id,fill),"Mixed-type fill menu "+pouch);
    require(Native950RunecraftingPouches.stored(p,pouch)==1&&Native950RunecraftingPouches.storedType(p,pouch)==7936
      &&p.getInventory().getAmountOf(1436)==1,"Pouch accepted a second essence type "+pouch);
    clearItems();Native950RunecraftingPouches.restore(p,Native950RunecraftingPouches.defaults());Native950FeatureState.put(p,194,null);give(pouch.id,1);
    require(Native950RunecraftingPouches.preferred(p,pouch)==7936,"Default pouch preference "+pouch);
    require(Native950RunecraftingPouches.menu(p,0,pouch.id,configure)&&Native950RunecraftingPouches.preferred(p,pouch)==1436,"Configure cycle "+pouch);
    give(7936,1);give(1436,1);
    require(Native950RunecraftingPouches.menu(p,0,pouch.id,fill)&&Native950RunecraftingPouches.storedType(p,pouch)==1436,"Configured preference ignored "+pouch);
    if(!pouch.decays())continue;
    clearItems();Native950RunecraftingPouches.restore(p,Native950RunecraftingPouches.defaults());Native950FeatureState.put(p,194,null);
    give(pouch.id,1);give(7936,pouch.capacity);
    for(int i=0;i<pouch.uses;i++){
     require(p.getInventory().getAmountOf(pouch.id)==1,"Pouch degraded after only "+i+" of "+pouch.uses+" fills "+pouch);
     require(Native950RunecraftingPouches.menu(p,0,pouch.id,fill),"Degradation fill "+i+" "+pouch);
     require(Native950RunecraftingPouches.stored(p,pouch)==pouch.capacity,"Degradation fill amount "+i+" "+pouch);
     int held=p.getInventory().getItem(0)==null?0:p.getInventory().getItem(0).getId();
     require(Native950RunecraftingPouches.menu(p,0,held,pouchOption(held,"Empty")),"Degradation empty "+i+" "+pouch);drain();
    }
    require(p.getInventory().getAmountOf(pouch.degradedId)==1&&p.getInventory().getAmountOf(pouch.id)==0,"Pouch did not degrade after "+pouch.uses+" fills "+pouch);
    require(Native950RunecraftingPouches.usesLeft(p,pouch)==0&&Native950RunecraftingPouches.stored(p,pouch)==0,"Degraded pouch state "+pouch);
    clearItems();give(pouch.degradedId,1);give(7936,pouch.capacity);
    require(Native950RunecraftingPouches.menu(p,0,pouch.degradedId,pouchOption(pouch.degradedId,"Fill")),"Degraded fill refused "+pouch);
    require(Native950RunecraftingPouches.stored(p,pouch)==pouch.degradedCapacity,"Degraded capacity "+pouch);
    require(Native950RunecraftingPouches.repair(p),"Repair refused "+pouch);
    require(p.getInventory().getAmountOf(pouch.id)==1&&p.getInventory().getAmountOf(pouch.degradedId)==0
      &&Native950RunecraftingPouches.usesLeft(p,pouch)==pouch.uses,"Repair did not restore "+pouch);drain();
   }
   clearItems();Native950RunecraftingPouches.restore(p,Native950RunecraftingPouches.defaults());Native950FeatureState.put(p,194,null);
   level(Skills.RUNECRAFTING,105);give(Native950RunecraftingPouches.Pouch.EXPANSIVE.id,1);give(Native950RunecraftingPouches.Pouch.SMALL.id,1);give(7936,1);
   require(Native950RunecraftingPouches.menu(p,0,Native950RunecraftingPouches.Pouch.EXPANSIVE.id,pouchOption(Native950RunecraftingPouches.Pouch.EXPANSIVE.id,"Fill")),"Expansive menu");
   require(Native950RunecraftingPouches.stored(p,Native950RunecraftingPouches.Pouch.EXPANSIVE)==0,"Expansive pouch shared a backpack with the small pouch");
   for(int id:new int[]{Native950RunecraftingPouches.DARK_MAGE,Native950RunecraftingPouches.WIZARD_KORVAK}){
    clear();npc=NPC.createNative950Diagnostic(id,p.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);
    com.rs.cache.loaders.NPCDefinitions d=com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id);int option=-1;
    for(int i=0;i<d.menuOptions.length;i++)if("Repair-pouches".equals(d.menuOptions[i])||"Repair-all".equals(d.menuOptions[i]))option=i+1;
    require(option>0&&Native950RunecraftingPouches.isRepairer(npc,option),"Repair option missing on "+id);
    require(!Native950RunecraftingPouches.isRepairer(npc,1),"Talk-to treated as a repair on "+id);
   }
   clear();move(new WorldTile(3217,3258,0));Native950RunecraftingPouches.restore(p,Native950RunecraftingPouches.defaults());Native950FeatureState.put(p,194,null);
   level(Skills.RUNECRAFTING,1);object=new WorldObject(2478,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   give(Native950RunecraftingPouches.Pouch.SMALL.id,1);give(7936,4);
   require(Native950RunecraftingPouches.menu(p,0,Native950RunecraftingPouches.Pouch.SMALL.id,pouchOption(5509,"Fill")),"Altar-side pouch fill");
   require(Native950RunecraftingPouches.stored(p,Native950RunecraftingPouches.Pouch.SMALL)==3&&p.getInventory().getAmountOf(7936)==1,"Altar-side pouch setup");
   double expected=scaled(Native950Runecrafting.Altar.AIR.xp()*4);double xp=p.getSkills().getXp(Skills.RUNECRAFTING);
   require(Native950Runecrafting.start(p,object),"Altar refused pouched essence");for(int i=0;i<3;i++)tick();
   require(p.getInventory().getAmountOf(7936)==0&&Native950RunecraftingPouches.stored(p,Native950RunecraftingPouches.Pouch.SMALL)==0,"Altar did not draw the pouch");
   require(p.getInventory().getAmountOf(556)==4,"Altar pouch output");
   require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-expected)<0.0001,"Altar pouch XP");
   clear();Native950RunecraftingPouches.restore(p,Native950RunecraftingPouches.defaults());Native950FeatureState.put(p,194,null);
  }
  /** The soul charger and altar: deposit cap, 4 essence per charge, 5 charges per 12 runes. */
  void checkSoul(){
   move(new WorldTile(3217,3258,0));clear();
   WorldObject charger=new WorldObject(Native950RunecraftingSoul.CHARGER,10,2,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(charger);
   WorldObject altar=new WorldObject(Native950RunecraftingSoul.ALTAR,10,0,p.getX()-1,p.getY(),p.getPlane());World.spawnObject(altar);
   try{
    require(Native950RunecraftingSoul.isCharger(charger)&&Native950RunecraftingSoul.isAltar(altar),"Soul charger/altar identity");
    require(Native950Runecrafting.handles(charger,1)&&Native950Runecrafting.handles(charger,2)&&Native950Runecrafting.handles(charger,3),"Charger options");
    require(Native950Runecrafting.handles(altar,1)&&Native950Runecrafting.handles(altar,3)&&!Native950Runecrafting.handles(altar,2),"Soul altar options");
    Native950RunecraftingSoul.restore(p,new int[]{0,0});
    level(Skills.RUNECRAFTING,Native950RunecraftingSoul.LEVEL-1);give(7936,4);
    require(!Native950Runecrafting.start(p,charger,1)&&Native950RunecraftingSoul.chargerEssence(p)==0,"Soul level gate");
    require(!Native950Runecrafting.start(p,altar,1),"Soul altar level gate");
    level(Skills.RUNECRAFTING,Native950RunecraftingSoul.LEVEL);
    require(Native950Runecrafting.start(p,charger,3),"Check storage refused");
    for(int round=0;round<5&&Native950RunecraftingSoul.chargerEssence(p)<RuneCrafting.SOUL_CHARGER_ESSENCE_CAP;round++){
     clearItems();give(7936,27);require(Native950Runecrafting.start(p,charger,1),"Deposit refused on round "+round);
    }
    require(Native950RunecraftingSoul.chargerEssence(p)==RuneCrafting.SOUL_CHARGER_ESSENCE_CAP,"Charger essence cap");
    clearItems();give(7936,1);
    require(!Native950Runecrafting.start(p,charger,1)&&p.getInventory().getAmountOf(7936)==1,"Full charger took more essence");
    clearItems();Native950RunecraftingSoul.restore(p,new int[]{40,0});
    double expected=scaled(RuneCrafting.SOUL_CHARGE_XP*10);double xp=p.getSkills().getXp(Skills.RUNECRAFTING);
    require(Native950Runecrafting.start(p,charger,2),"Charge altar refused");
    for(int i=0;i<400&&Native950RunecraftingSoul.altarCharges(p)<10;i++)tick();
    require(Native950RunecraftingSoul.altarCharges(p)==10&&Native950RunecraftingSoul.chargerEssence(p)==0,"Charging arithmetic");
    require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-expected)<0.0001,"Charge XP");
    p.getActionManager().forceStop();
    expected=scaled(RuneCrafting.SOUL_CRAFT_XP_PER_CHARGE*10*Native950Runecrafting.savvyMultiplier(p));xp=p.getSkills().getXp(Skills.RUNECRAFTING);
    require(Native950Runecrafting.start(p,altar,3),"Soul craft refused");
    require(p.getInventory().getAmountOf(Native950RunecraftingSoul.SOUL_RUNE)==24&&Native950RunecraftingSoul.altarCharges(p)==0,"Soul craft output");
    require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-expected)<0.0001,"Soul craft XP");
    clearItems();Native950RunecraftingSoul.restore(p,new int[]{0,4});xp=p.getSkills().getXp(Skills.RUNECRAFTING);
    require(!Native950Runecrafting.start(p,altar,3),"Soul craft below one full batch");
    require(Native950RunecraftingSoul.altarCharges(p)==4&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Partial batch consumed charges");
    Native950RunecraftingSoul.restore(p,new int[]{40,0});
    require(Native950Runecrafting.start(p,charger,2),"Charge cancellation setup");
    com.rs.game.player.actions.Action cancelled=p.getActionManager().getAction();p.getActionManager().forceStop();
    xp=p.getSkills().getXp(Skills.RUNECRAFTING);
    require(cancelled.processWithDelay(p)==-1&&Native950RunecraftingSoul.altarCharges(p)==0
      &&Native950RunecraftingSoul.chargerEssence(p)==40&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Cancelled charge awarded");
    require(Native950Runecrafting.start(p,charger,2),"Charge controller setup");
    Field field=ControlerManager.class.getDeclaredField("controler");field.setAccessible(true);field.set(p.getControlerManager(),new Controller(){public void start(){}});
    for(int i=0;i<15;i++)tick();
    require(Native950RunecraftingSoul.altarCharges(p)==0&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Controller changed during charging");
    field.set(p.getControlerManager(),null);p.getActionManager().forceStop();
    require(Native950Runecrafting.start(p,charger,2),"Charge stale setup");World.removeObject(charger);
    for(int i=0;i<15;i++)tick();
    require(Native950RunecraftingSoul.altarCharges(p)==0&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Removed charger still charged");
    p.getActionManager().forceStop();Native950RunecraftingSoul.restore(p,new int[]{0,10});World.removeObject(altar);
    require(!Native950Runecrafting.start(p,altar,3)&&Native950RunecraftingSoul.altarCharges(p)==10
      &&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Removed soul altar still bound its charges");
   }catch(Exception failure){throw new AssertionError(failure);}
   finally{p.getActionManager().forceStop();World.removeObject(charger);World.removeObject(altar);Native950RunecraftingSoul.restore(p,new int[]{0,0});clear();}
  }
  /** Combination runes: level gates, per-batch talisman, 50 percent failure, binding necklace. */
  void checkCombination(){
   move(new WorldTile(3217,3258,0));
   for(Native950RunecraftingCombination.Recipe recipe:Native950RunecraftingCombination.Recipe.values())
    for(int altarRune:new int[]{recipe.lowRune,recipe.highRune}){
     Native950Runecrafting.Altar altar=null;
     for(Native950Runecrafting.Altar row:Native950Runecrafting.Altar.values())if(row.rune==altarRune)altar=row;
     require(altar!=null,"No altar for elemental rune "+altarRune);
     int ingredient=recipe.ingredientAt(altarRune),talisman=Native950RunecraftingCombination.talismanFor(ingredient);
     require(ingredient!=altarRune&&talisman>0,"Combination ingredient "+recipe);
     clear();unequip();object=new WorldObject(altar.objectId,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
     require(Native950Runecrafting.isAltarItem(object,ingredient)&&Native950Runecrafting.isAltarItem(object,talisman),"Combination items not admitted "+recipe);
     level(Skills.RUNECRAFTING,recipe.level-1);give(7936,4);give(ingredient,4);give(talisman,1);
     double xp=p.getSkills().getXp(Skills.RUNECRAFTING);
     require(!Native950Runecrafting.itemOnAltar(p,object,ingredient),"Combination level gate "+recipe);
     require(p.getInventory().getAmountOf(7936)==4&&p.getInventory().getAmountOf(ingredient)==4
       &&p.getInventory().getAmountOf(talisman)==1&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Refused combination consumed inputs "+recipe);
     level(Skills.RUNECRAFTING,99);equip(Native950RunecraftingCombination.BINDING_NECKLACE);
     Native950RunecraftingCombination.restoreCharges(p,Native950RunecraftingCombination.NECKLACE_CHARGES);
     double expected=scaled(recipe.xpAt(altarRune)*4*Native950Runecrafting.savvyMultiplier(p));xp=p.getSkills().getXp(Skills.RUNECRAFTING);
     require(Native950Runecrafting.itemOnAltar(p,object,ingredient),"Combination refused "+recipe);
     require(p.getInventory().getAmountOf(recipe.product)==4,"Binding necklace did not bind all four "+recipe);
     require(p.getInventory().getAmountOf(7936)==0&&p.getInventory().getAmountOf(ingredient)==0
       &&p.getInventory().getAmountOf(talisman)==0,"Combination consumed essence, runes and one talisman "+recipe);
     require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-expected)<0.0001,"Combination XP "+recipe+" at rune "+altarRune);
     require(Native950RunecraftingCombination.charges(p)==Native950RunecraftingCombination.NECKLACE_CHARGES-1,"One necklace charge per batch "+recipe);
     unequip();clearItems();give(7936,1);give(ingredient,1);xp=p.getSkills().getXp(Skills.RUNECRAFTING);
     require(!Native950Runecrafting.itemOnAltar(p,object,ingredient),"Bound without a talisman "+recipe);
     require(p.getInventory().getAmountOf(7936)==1&&p.getSkills().getXp(Skills.RUNECRAFTING)==xp,"Talisman-less attempt consumed inputs "+recipe);
     clearItems();give(7936,10);give(ingredient,10);give(talisman,1);
     double unit=scaled(recipe.xpAt(altarRune)*Native950Runecrafting.savvyMultiplier(p));xp=p.getSkills().getXp(Skills.RUNECRAFTING);
     require(Native950Runecrafting.itemOnAltar(p,object,ingredient),"Unassisted combination refused "+recipe);
     int made=p.getInventory().getAmountOf(recipe.product);
     require(made>=0&&made<=10,"Combination never multi-crafts "+recipe+" made "+made);
     require(p.getInventory().getAmountOf(7936)==0&&p.getInventory().getAmountOf(ingredient)==0
       &&p.getInventory().getAmountOf(talisman)==0,"A failed binding still consumes its inputs "+recipe);
     require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-unit*made)<0.0001,"Failed runes paid XP "+recipe);drain();
    }
   Native950RunecraftingCombination.Recipe mist=Native950RunecraftingCombination.Recipe.MIST;
   clear();object=new WorldObject(Native950Runecrafting.Altar.AIR.objectId,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   level(Skills.RUNECRAFTING,99);equip(Native950RunecraftingCombination.BINDING_NECKLACE);
   Native950RunecraftingCombination.restoreCharges(p,Native950RunecraftingCombination.NECKLACE_CHARGES);
   for(int batch=1;batch<=Native950RunecraftingCombination.NECKLACE_CHARGES;batch++){
    clearItems();give(7936,2);give(555,2);give(1444,1);
    require(Native950Runecrafting.itemOnAltar(p,object,555),"Necklace batch "+batch+" refused");
    require(p.getInventory().getAmountOf(mist.product)==2,"Necklace lost a rune on batch "+batch);
    require(Native950RunecraftingCombination.charges(p)==Native950RunecraftingCombination.NECKLACE_CHARGES-batch,"Necklace charge accounting on batch "+batch);drain();
   }
   int failures=0;
   for(int batch=0;batch<40;batch++){
    clearItems();give(7936,1);give(555,1);give(1444,1);
    require(Native950Runecrafting.itemOnAltar(p,object,555),"Spent-necklace batch "+batch+" refused");
    if(p.getInventory().getAmountOf(mist.product)==0)failures++;drain();
   }
   require(failures>0,"A spent binding necklace still bound every rune in 40 attempts");
   unequip();Native950RunecraftingCombination.restoreCharges(p,Native950RunecraftingCombination.NECKLACE_CHARGES);clear();
  }
  /** Pure tables: multiplier boundaries, base XP, pouch rows, soul arithmetic and outfit bonuses. */
  void checkMultipliers(){
   require(RuneCrafting.getRuneOutput(1,99,1,RuneCrafting.AIR_RUNE_MULTIPLIERS)==10,"Air 10x at 99");
   require(RuneCrafting.getRuneOutput(1,110,1,RuneCrafting.AIR_RUNE_MULTIPLIERS)==11,"Air 11x at 110 (struct 51242)");
   require(RuneCrafting.getRuneOutput(1,110,72,RuneCrafting.ARMADYL_RUNE_MULTIPLIERS)==11,"Armadyl 11x at 110 (struct 51311)");
   require(RuneCrafting.getRuneOutput(1,126,1,RuneCrafting.MIND_RUNE_MULTIPLIERS)==10,"Mind 10x at 126");
   require(RuneCrafting.getRuneOutput(1,110,54,RuneCrafting.LAW_RUNE_MULTIPLIERS)==2,"Law 2x at 110 (struct 51243)");
   require(RuneCrafting.getRuneOutput(1,104,9,RuneCrafting.EARTH_RUNE_MULTIPLIERS)==5,"Earth 5x at 104 (struct 51240)");
   require(RuneCrafting.getRuneOutput(1,105,14,RuneCrafting.FIRE_RUNE_MULTIPLIERS)==4,"Fire 4x at 105 (struct 51241)");
   require(RuneCrafting.getRuneOutput(10,1,1,RuneCrafting.AIR_RUNE_MULTIPLIERS)==10,"Altar level pays exactly one rune per essence");
   require(Native950Runecrafting.Altar.TIME.output(28,110)==28&&Native950Runecrafting.Altar.TIME.xp()==15.5,"Time altar: 15.5 XP and never multiplies");
   require(Native950Runecrafting.Altar.OURANIA.randomOutput()&&Native950Runecrafting.Altar.OURANIA.output(28,110)==28,"Ourania is one rune per essence");
   require(Math.abs(Native950RunecraftingOurania.experience(new Item[]{new Item(556,2)})-15.0)<0.00001,"Ourania pays 1.5x the rune's own XP");
   for(Native950Runecrafting.Altar altar:Native950Runecrafting.Altar.values())
    if(!altar.randomOutput())require(altar.xp()==RuneCrafting.getStandardAltarExperience(altar.rune)&&altar.xp()>0,"Altar base XP "+altar);
   require(Arrays.equals(RuneCrafting.POUCH_SIZE,new int[]{3,6,9,12}),"Classic pouch capacities are 3/6/9/12");
   require(RuneCrafting.SOUL_ESSENCE_PER_CHARGE==4&&RuneCrafting.SOUL_CHARGES_PER_CRAFT==5&&RuneCrafting.SOUL_RUNES_PER_CRAFT==12
     &&RuneCrafting.SOUL_CHARGE_XP==10&&RuneCrafting.SOUL_CRAFT_XP_PER_CHARGE==220
     &&RuneCrafting.SOUL_CHARGER_ESSENCE_CAP==100&&RuneCrafting.SOUL_ALTAR_CHARGE_CAP==100,"Soul charge arithmetic");
   require(Native950RunecraftingTeleports.count()==Native950RunecraftingTravel.Gateway.values().length+5,"Dev teleport destinations");
   for(Native950RunecraftingTravel.Gateway g:Native950RunecraftingTravel.Gateway.values())
    require(Native950RunecraftingTeleports.tile(g.name().toLowerCase(Locale.ROOT)).matches(g.outside()),"Dev teleport tile "+g);
   require(Native950RunecraftingTeleports.tile("abyss")!=null&&Native950RunecraftingTeleports.tile("ourania")!=null
     &&Native950RunecraftingTeleports.tile("nowhere")==null,"Dev teleport lookup");
   unequip();require(RuneCrafting.runecrafterSuit(p)==1.0,"A bare player has a Runecrafting outfit bonus");
   equip(21485);equip(21484);equip(21486);equip(21487);
   require(RuneCrafting.runecrafterSuit(p)==1.0,"Cosmetic runecrafter robes granted an XP bonus");
   unequip();equip(RuneCrafting.MASTER_HAT);
   require(Math.abs(RuneCrafting.runecrafterSuit(p)-1.01)<0.00001,"One master piece is 1 percent");
   equip(RuneCrafting.MASTER_ROBE);equip(RuneCrafting.MASTER_SKIRT);equip(RuneCrafting.MASTER_BOOTS);
   require(Math.abs(RuneCrafting.runecrafterSuit(p)-1.05)<0.00001,"The full master set is 5 percent");
   require(RuneCrafting.hasRcingSuit(p),"Full master set not recognised");
   unequip();equip(32342);equip(32343);equip(32344);equip(32345);equip(32346);
   require(RuneCrafting.hasEtherealOutfit(p)&&Math.abs(RuneCrafting.runecrafterSuit(p)-1.05)<0.00001,"Ethereal outfit inherits the master 5 percent");
   unequip();require(RuneCrafting.getRunecraftingXpModifier(p)==1.0,"The legacy XP modifier seam must not double-count");
  }
  /** The version-5 Runecrafting save block: round trip, restore and bounded validation. */
  void checkSavedState()throws Exception{
   clear();unequip();
   int[] pouches=Native950RunecraftingPouches.defaults();int large=Native950RunecraftingPouches.Pouch.LARGE.ordinal()*Native950RunecraftingPouches.FIELDS;
   pouches[large]=7936;pouches[large+1]=9;pouches[large+2]=7;pouches[large+3]=1436;
   Native950RunecraftingPouches.restore(p,pouches);Native950RunecraftingSoul.restore(p,new int[]{97,63});
   Native950RunecraftingCombination.restoreCharges(p,4);Native950RunecraftingHood.restore(p,Native950RunecraftingHood.ALL_UNLOCKS);
   Native950SkillProgress saved=Native950SkillProgress.capture(p);
   byte[] bytes=saved.encode();
   Native950SkillProgress reloaded=Native950SkillProgress.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes)));
   require(reloaded.equals(saved),"Runecrafting save round trip");
   Native950RunecraftingPouches.restore(p,Native950RunecraftingPouches.defaults());Native950RunecraftingSoul.restore(p,new int[]{0,0});
   Native950RunecraftingCombination.restoreCharges(p,0);Native950RunecraftingHood.restore(p,Native950RunecraftingHood.DEFAULT_UNLOCKS);
   reloaded.restore(p);
   require(Arrays.equals(Native950RunecraftingPouches.snapshot(p),pouches),"Pouch state after restore");
   require(Native950RunecraftingSoul.chargerEssence(p)==97&&Native950RunecraftingSoul.altarCharges(p)==63,"Soul state after restore");
   require(Native950RunecraftingCombination.charges(p)==4,"Binding necklace charges after restore");
   require(Native950RunecraftingHood.unlocks(p)==Native950RunecraftingHood.ALL_UNLOCKS,"Wicked hood attunement after restore");
   int[] bad=Native950RunecraftingPouches.defaults();bad[1]=99;require(pouchRejected(bad),"Oversized pouch count accepted");
   bad=Native950RunecraftingPouches.defaults();bad[0]=995;bad[1]=1;require(pouchRejected(bad),"Unknown stored essence accepted");
   require(pouchRejected(new int[]{1,2,3}),"Wrong pouch state length accepted");
   require(soulRejected(new int[]{RuneCrafting.SOUL_CHARGER_ESSENCE_CAP+1,0})&&soulRejected(new int[]{0,RuneCrafting.SOUL_ALTAR_CHARGE_CAP+1})
     &&soulRejected(new int[]{-1,0})&&soulRejected(new int[]{0}),"Soul state bounds");
   boolean caught=false;try{Native950RunecraftingCombination.validateCharges(Native950RunecraftingCombination.NECKLACE_CHARGES+1);}catch(IllegalArgumentException expected){caught=true;}
   require(caught,"Binding necklace charge bound");
   caught=false;try{Native950RunecraftingHood.validate(1<<20);}catch(IllegalArgumentException expected){caught=true;}
   require(caught,"Wicked hood attunement bound");
   require(Native950RunecraftingHood.validate(0)==Native950RunecraftingHood.DEFAULT_UNLOCKS,"Air and mind are always attuned");
   Native950RunecraftingPouches.restore(p,Native950RunecraftingPouches.defaults());Native950RunecraftingSoul.restore(p,new int[]{0,0});
   Native950RunecraftingCombination.restoreCharges(p,Native950RunecraftingCombination.NECKLACE_CHARGES);
   Native950RunecraftingHood.restore(p,Native950RunecraftingHood.DEFAULT_UNLOCKS);clear();
  }
  boolean pouchRejected(int[] state){try{Native950RunecraftingPouches.validateSnapshot(state);return false;}catch(IllegalArgumentException expected){return true;}}
  boolean soulRejected(int[] state){try{Native950RunecraftingSoul.validateSnapshot(state);return false;}catch(IllegalArgumentException expected){return true;}}
  void move(WorldTile tile){p.resetWalkSteps();p.setNextWorldTile(new WorldTile(tile));p.processEntityUpdate();p.resetMasks();p.processEntityUpdate();p.resetMasks();p.loadMapRegions();p.setClientHasLoadedMapRegion();drain();}
  void level(int skill,int level){p.getSkills().setLevelWithoutRefresh(skill,level);p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,level));}
  void give(int id,int count){require(Native950Skilling.giveItem(p,id,count),"Cannot give "+id);}
  void clearItems(){p.getActionManager().forceStop();p.resetWalkSteps();for(int i=0;i<28;i++)p.getInventory().items.set(i,null);p.resetMasks();}
  void clear(){clearItems();if(object!=null){World.removeObject(object);object=null;}if(npc!=null){World.removeNative950Npc(npc);npc=null;}}
  void tick(){p.getActionManager().process();long refusals=Native950EntityMasks.refusals();com.rs.network.protocol.modern950.Native950PlayerMasks.Builder masks=Native950EntityMasks.playerMasks(p);
   if(masks!=null)require(com.rs.network.protocol.modern950.Native950PlayerMasks.encode(masks.build()).length>0,"Empty native masks");
   require(Native950EntityMasks.refusals()==refusals,"Skill animation/effect refused by native mask bridge");p.resetMasks();drain();}
  void drain(){channel.flush();channel.runPendingTasks();Object value;while((value=channel.readOutbound())!=null)ReferenceCountUtil.release(value);channel.checkException();require(transport.terminalFailure()==null&&channel.isActive(),"Native packet transport failed: "+transport.terminalFailure());}
  public void close(){clear();World.removeNative950Player(p);Native950Skilling.detach(p);channel.finishAndReleaseAll();}
 }
 private static void require(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
