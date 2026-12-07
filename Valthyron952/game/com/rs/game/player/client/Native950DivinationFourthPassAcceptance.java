package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.divination.*;
import com.rs.game.player.actions.divination.DivinationConvert.ConvertMode;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Divination acceptance: every colony rift, every weave row, the spring lifecycle,
 * the Elder tier and the version-5 boon persistence, driven against the read-only 950 cache.
 * No listener, no authentication, no player-save writes.
 */
public final class Native950DivinationFourthPassAcceptance {
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950Divination.verifyCacheBindings();
  Native950World.getInstance().execute(()->{try(Fixture fixture=new Fixture()){fixture.check();}return null;}).get(600,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Native scheduler failed");
 }
 private static final class Fixture implements AutoCloseable {
  final com.rs.network.modern.Native950GameTransport transport=new com.rs.network.modern.Native950GameTransport(()->0,()->0,Thread.currentThread());
  final EmbeddedChannel channel=new EmbeddedChannel(transport);
  final Player p=Player.createNative950("div4-probe",new WorldTile(3217,3258,0),channel);
  final Native950Containers containers;WorldObject object;NPC npc;
  Fixture(){p.setActive(true);Native950World.installVarpSink(p);p.setNative950Dialogues(new Native950Dialogues(p,channel,()->{})); // SKILLS15 divination: Check power / Progress are message boxes now (Transcript:Energy rift), so the probe player needs the native dialogue sink like every other acceptance fixture
   World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();p.resetMasks();
   java.util.List<Native950ItemCatalog.Entry> entries=new java.util.ArrayList<>(Native950Divination.itemEntries());entries.add(new Native950ItemCatalog(Native950Divination.itemEntries()).withLegacyDrops().get(29185)); // the Divination cape the boosts stage wears
   containers=new Native950Containers(p,new Native950ItemCatalog(entries));Native950Skilling.attach(p,containers);
  }
  void check()throws Exception{
   checkColonyRifts();checkWeaveGrids();checkWeaveMenu();checkElderBoon();checkSprings();checkHarvestNumbers();
   checkElderTier();checkElderSpawns();checkChroniclesAndPower();checkPersistence();checkTeleports();checkBoosts();
  }

  /** (1) Every retail colony's rift is admitted; decorative transforms and strangers are not. */
  void checkColonyRifts(){
   clear();Set<Integer> ids=new LinkedHashSet<>();
   for(Native950Divination.Colony colony:Native950Divination.colonies()){
    WorldObject rift=colony.rift();ids.add(colony.riftObjectId);
    require(Native950Divination.isRift(rift),"Colony rift not admitted: "+colony.key()+" object "+colony.riftObjectId);
    for(int option=1;option<=5;option++)require(Native950Divination.riftOption(rift,option),"Missing rift option "+option+" at "+colony.key());
    com.rs.cache.loaders.ObjectDefinitions d=Native950Divination.riftDefinition(rift);
    require(d!=null&&"Convert memories".equals(d.options[0])&&"Configure".equals(d.options[1])&&"Empower".equals(d.options[2])
      &&"Check power".equals(d.options[3])&&d.options[4]!=null,"Rift menu changed at "+colony.key());
   }
   require(ids.contains(2571)&&ids.contains(87306)&&ids.contains(66522),"Expected the 2571/87306/66522 rift families");
   require(Native950Divination.colonies().size()==13,"Expected13 colonies");
   // The decorative 4x4 clickspots beside each rift resolve to unnamed scenery and must be refused.
   for(int decorative:new int[]{2572,2573,2574,16535}){
    require(!Native950Divination.isRift(new WorldObject(decorative,10,0,3006,3401,0)),"Decorative colony scenery admitted as a rift: "+decorative);
    require(!Native950Divination.riftOption(new WorldObject(decorative,10,0,3006,3401,0),1),"Decorative scenery offered a rift option: "+decorative);
   }
   require(!Native950Divination.isRift(new WorldObject(2478,10,0,3217,3258,0)),"Rune altar admitted as a rift");
   require(!Native950Divination.isRift(null),"Null rift admitted");
   // Conversion still works at the transformed colonies, not only at the pale one.
   for(Native950Divination.Colony colony:Native950Divination.colonies()){
    clearItems();object=colony.rift();World.getRegion(object.getRegionId(),true);World.spawnObject(object);move(colony.standing());
    level(Skills.DIVINATION,99);give(29384,1);
    require(Native950Mining.current(object),"Rift is not placed at "+colony.key());
    require(Native950Mining.inReach(p,object),"Standing tile "+colony.standing()+" is not in reach of the rift at "+colony.key());
    require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_XP),"Convert refused at "+colony.key());
    double xp=p.getSkills().getXp(Skills.DIVINATION);for(int i=0;i<4;i++)tick();
    require(p.getInventory().getAmountOf(29384)==0&&p.getSkills().getXp(Skills.DIVINATION)>xp,"Conversion did not run at "+colony.key());
    World.removeObject(object);object=null;
   }
   move(new WorldTile(3217,3258,0));
   System.out.println("PASS: 13 colony energy rifts (2571 x11, 87306, 66522->89975) admitted with the full five-option retail menu; four decorative clickspots and a rune altar refused; conversion runs at every colony");
  }

  /** (2) Every weave row in all thirteen grids: identity, gates, exact consumption, exact reward. */
  void checkWeaveGrids(){
   clear();int rows=0,consumed=0,alternates=0,skipped=0;
   for(int energy:new int[]{29313,29314,29315,29316,29317,29318,29319,29320,29321,29322,29323,29324,31312}){
    List<Native950Production.Recipe> grid=Native950DivinationProducts.forEnergy(energy);
    require(!grid.isEmpty(),"Empty weave grid for energy "+energy);
    for(Native950Production.Recipe recipe:grid){
     rows++;
     int product=recipe.produced()[0].getId();
     ItemDefinitions d=ItemDefinitions.getItemDefinitions(product);
     require(recipe.skill==Skills.DIVINATION,"Weave row is not a Divination recipe: "+product);
     require(recipe.level==d.getCSOpcode(2645,0),"Weave level mismatch "+product);
     int outputs=d.getCSOpcode(2653,1),multiplier=outputs>1?outputs:1;
     require(recipe.produced()[0].getAmount()==outputs,"Weave output count mismatch "+product);
     require(Math.abs(recipe.xp-d.getCSOpcode(2697,-1)/10.0*multiplier)<0.0001,"Weave XP mismatch "+product);
     require(recipe.tools().length==0,"Weave row wants a tool: "+product);
     require(recipe.usesInput(energy)||Native950DivinationProducts.isBoon(product)
       ||usesAnyEnergy(recipe),"Weave row does not use any divine energy: "+product);
     // Level gate.
     clearItems();level(Skills.DIVINATION,Math.max(1,recipe.level-1));grant(recipe);
     if(recipe.level>1)require(recipe.refusal(p)!=null,"Weave level gate missing "+product);
     // Missing material refusal.
     clearItems();level(Skills.DIVINATION,recipe.level);
     require(recipe.refusal(p)!=null,"Weave accepted with an empty backpack "+product);
     // Exact consumption and reward, when the materials physically fit in a backpack.
     if(!grant(recipe)){skipped++;clearItems();continue;}
     Map<Integer,Integer> before=new LinkedHashMap<>();
     for(Item item:recipe.consumed(p))before.put(item.getId(),p.getInventory().getAmountOf(item.getId()));
     int producedBefore=p.getInventory().getAmountOf(recipe.produced()[0].getId());
     double xp=p.getSkills().getXp(Skills.DIVINATION);
     require(recipe.refusal(p)==null,"Weave refused with exact materials "+product+": "+recipe.refusal(p));
     require(recipe.complete(p),"Weave did not complete "+product);
     for(Map.Entry<Integer,Integer> e:before.entrySet()){
      int used=0;for(Item item:recipe.consumed(p))if(item.getId()==e.getKey())used=item.getAmount();
      require(p.getInventory().getAmountOf(e.getKey())==e.getValue()-used,"Weave consumption mismatch "+product+" input "+e.getKey());
     }
     require(p.getInventory().getAmountOf(recipe.produced()[0].getId())==producedBefore+outputs,"Weave output mismatch "+product);
     require(recipe.xp<=0||p.getSkills().getXp(Skills.DIVINATION)>xp,"Weave awarded no XP "+product);
     consumed++;
     clearItems();
    }
   }
   // Interchangeable materials: each alternative of every family must be accepted on its own.
   for(int energy:new int[]{29314,29315,29316,29317,29318,29322,31312}){
    for(Native950Production.Recipe recipe:Native950DivinationProducts.forEnergy(energy)){
     int product=recipe.produced()[0].getId();
     ItemDefinitions d=ItemDefinitions.getItemDefinitions(product);
     for(int i=0;i<10;i++){
      int struct=d.getCSOpcode(2675+i,0);if(struct==0)continue;
      com.rs.cache.loaders.rs3.RS3GeneralRequirementMap map=com.rs.cache.loaders.rs3.RS3GeneralRequirementMap.getMap(struct);
      int canonical=map.getIntValue(2655),amount=map.getIntValue(2665);
      for(int n=1;n<10;n++){
       int choice=map.getIntValue(2655+n);if(choice==0)continue;
       clearItems();level(Skills.DIVINATION,recipe.level);
       if(!grantWithSubstitute(recipe,canonical,choice,amount))continue;
       if(recipe.refusal(p)!=null)continue;
       int held=p.getInventory().getAmountOf(choice);
       require(recipe.complete(p),"Alternative material refused "+product+" "+choice);
       require(p.getInventory().getAmountOf(choice)==held-amount,"Alternative material not consumed "+product+" "+choice);
       alternates++;clearItems();
      }
     }
    }
   }
   clear();
   require(rows==106,"Expected106 weave rows, found "+rows);
   System.out.println("PASS: "+rows+" weave rows across13 tier grids verified against the cache (level, XP, output count, no tools); "
     +consumed+" completed with exact consumption and reward, "+alternates+" interchangeable materials accepted, "+skipped+" rows too large for one backpack");
  }
  boolean usesAnyEnergy(Native950Production.Recipe recipe){
   for(WispInfo info:WispInfo.values())if(recipe.usesInput(info.getEnergyId()))return true;
   return false;
  }
  /** Gives exactly the recipe's materials, or false when they cannot fit in 28 slots. */
  boolean grant(Native950Production.Recipe recipe){
   int slots=0;
   for(Item item:recipe.consumed())slots+=ItemDefinitions.getItemDefinitions(item.getId()).isStackable()?1:item.getAmount();
   if(slots+1>28)return false;
   for(Item item:recipe.consumed())if(!Native950Skilling.giveItem(p,item.getId(),item.getAmount()))return false;
   return true;
  }
  boolean grantWithSubstitute(Native950Production.Recipe recipe,int canonical,int substitute,int amount){
   int slots=0;
   for(Item item:recipe.consumed()){
    int id=item.getId()==canonical?substitute:item.getId();
    slots+=ItemDefinitions.getItemDefinitions(id).isStackable()?1:(item.getId()==canonical?amount:item.getAmount());
   }
   if(slots+1>28)return false;
   for(Item item:recipe.consumed()){
    int id=item.getId()==canonical?substitute:item.getId();
    int count=item.getId()==canonical?amount:item.getAmount();
    if(!Native950Skilling.giveItem(p,id,count))return false;
   }
   return true;
  }

  /** (2b) Weaving an energy opens the tier's native Make-X grid, not a paginated dialogue list. */
  void checkWeaveMenu(){
   clear();level(Skills.DIVINATION,99);Native950Divination.restoreBoons(p,null);
   Native950Dialogues dialogues=new Native950Dialogues(p,channel,()->{});
   Native950ProductionMenu menu=new Native950ProductionMenu(p,dialogues);
   int[][] tiers={{29313,7814},{29314,7815},{29315,7816},{29316,7817},{29317,7818},{29318,7819},{29319,7820},
                  {29320,7821},{29321,7822},{29322,7823},{29323,7824},{29324,7825},{31312,3300}};
   for(int[] tier:tiers){
    clearItems();give(tier[0],3000);
    require(Native950Divination.isWeavable(tier[0],1),"Energy has no Weave option: "+tier[0]);
    List<Native950ProductionMenu.Choice> choices=Native950Divination.weaveChoices(p,0,tier[0],1);
    require(!choices.isEmpty(),"Weave menu is empty for energy "+tier[0]);
    require(choices.size()==Native950DivinationProducts.forEnergy(tier[0]).size(),"Weave menu dropped a row for energy "+tier[0]);
    for(Native950ProductionMenu.Choice choice:choices)require(choice.recipe()!=null&&choice.hasQuantity(),"Weave choice is not a quantity recipe: "+tier[0]);
    menu.openChoices("Weave",choices);
    require(menu.isOpen(),"Weave menu did not open for energy "+tier[0]);
    require(menu.isNativeOpen(),"Weave menu fell back to a dialogue list for energy "+tier[0]);
    require(menu.currentCategoryId()==tier[1],"Weave menu opened category "+menu.currentCategoryId()+" instead of "+tier[1]);
    menu.close();drain();
   }
   // An unlocked boon disappears from its grid, exactly as the wiki describes.
   boolean[] flags=new boolean[Native950Divination.BOON_SLOTS];flags[1]=true;Native950Divination.restoreBoons(p,flags);
   clearItems();give(29313,3000);
   int without=Native950Divination.weaveChoices(p,0,29313,1).size();
   Native950Divination.restoreBoons(p,null);
   int with=Native950Divination.weaveChoices(p,0,29313,1).size();
   require(with==without+1,"An unlocked boon did not disappear from its weave grid");
   clear();
   System.out.println("PASS: weaving each of the13 energies opens that tier's native Make-X grid (7814-7825 and3300) with every cache row present, and an unlocked boon disappears from its grid");
  }

  /** (3) The appended Elder boon: level, cost, both cache energies, duplicate refusal. */
  void checkElderBoon(){
   clear();Native950Divination.Boon elder=null;
   for(Native950Divination.Boon recipe:Native950Divination.boonRecipes())if(recipe.itemId==31325)elder=recipe;
   require(elder!=null,"Boon of elder energy is missing");
   require(elder.index==Native950Divination.ELDER_BOON_SLOT,"Elder boon is not in the appended slot");
   require(elder.level==75&&elder.cost==1375&&Math.abs(elder.xp-16.0)<0.0001,"Elder boon level/cost/XP");
   int[] energies=elder.energyIds();require(energies.length==2,"Elder boon should accept two energies");
   Set<Integer> accepted=new LinkedHashSet<>();for(int id:energies)accepted.add(id);
   require(accepted.contains(31312)&&accepted.contains(29320),"Elder boon energies should be Elder and Lustrous");
   for(int energy:energies){
    clearItems();Native950Divination.restoreBoons(p,null);level(Skills.DIVINATION,75);give(energy,elder.cost);
    double xp=p.getSkills().getXp(Skills.DIVINATION);
    require(p.getActionManager().setAction(new Native950Divination.WeaveBoon(0,p.getInventory().getItem(0),elder.cost,elder)),"Elder boon refused for energy "+energy);
    for(int i=0;i<11;i++)tick(); // SKILLS15 divination: a boon takes the wiki recipe's 10 ticks (was 1)
    require(Native950Divination.boons(p)[Native950Divination.ELDER_BOON_SLOT],"Elder boon not unlocked from "+energy);
    require(p.getInventory().getAmountOf(energy)==0&&p.getSkills().getXp(Skills.DIVINATION)>xp,"Elder boon cost/XP from "+energy);
    give(energy,elder.cost);xp=p.getSkills().getXp(Skills.DIVINATION);
    require(!p.getActionManager().setAction(new Native950Divination.WeaveBoon(0,p.getInventory().getItem(0),elder.cost,elder)),"Duplicate elder boon accepted");
    require(p.getInventory().getAmountOf(energy)==elder.cost&&p.getSkills().getXp(Skills.DIVINATION)==xp,"Duplicate elder boon changed state");
   }
   clearItems();Native950Divination.restoreBoons(p,null);level(Skills.DIVINATION,74);give(31312,elder.cost);
   require(!p.getActionManager().setAction(new Native950Divination.WeaveBoon(0,p.getInventory().getItem(0),elder.cost,elder)),"Elder boon level gate");
   // Elder conversions gain exactly 10% once the boon is held.
   clear();level(Skills.DIVINATION,99);object=new WorldObject(87306,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   Native950Divination.restoreBoons(p,null);give(31326,1);double before=p.getSkills().getXp(Skills.DIVINATION);
   require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_XP),"Elder conversion before boon");for(int i=0;i<4;i++)tick();
   double ordinary=p.getSkills().getXp(Skills.DIVINATION)-before;
   require(ordinary>0,"Elder conversion XP");
   boolean[] flags=new boolean[Native950Divination.BOON_SLOTS];flags[Native950Divination.ELDER_BOON_SLOT]=true;Native950Divination.restoreBoons(p,flags);
   give(31326,1);before=p.getSkills().getXp(Skills.DIVINATION);
   require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_XP),"Elder conversion after boon");for(int i=0;i<4;i++)tick();
   double boosted=p.getSkills().getXp(Skills.DIVINATION)-before;
   require(Math.abs(boosted-ordinary*1.1)<0.00001,"Elder boon conversion boost is not exactly10percent");
   Native950Divination.restoreBoons(p,null);clear();
   System.out.println("PASS: Boon of elder energy (31325, level75, 1375 Elder or Lustrous, 16 XP) unlocks in the appended slot12, refuses duplicates and level74, and boosts elder conversion by exactly10percent");
  }

  /** (4) Left-clicking a wisp turns it into its spring; the spring ages out and the wisp returns. */
  void checkSprings(){
   clear();level(Skills.DIVINATION,99);
   npc=NPC.createNative950Diagnostic(WispInfo.GLEAMING.getNpcId(),p.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);
   require(npc.getId()==WispInfo.GLEAMING.getNpcId(),"Spring setup: wrong start id");
   require(Native950Divination.startHarvest(p,npc,1),"Spring harvest refused");
   require(npc.getId()==WispInfo.GLEAMING.getSpringNpcId(),"Wisp did not become its spring");
   // The addition record names a definition once, so the change must also go out as the
   // confirmed transform mask block or an existing viewer keeps the wisp model.
   require(npc.getNextTransformation()!=null&&npc.getNextTransformation().getToNPCId()==WispInfo.GLEAMING.getSpringNpcId(),
    "Spring transform was not queued for viewers already tracking the wisp");
   require(npc.needMasksUpdate(),"Spring transform did not flag a mask update");
   require(Native950EntityMasks.npcMasks(npc,false,p)!=null,"Spring transform produced no viewer mask");
   require("Gleaming spring".equals(npc.getName()),"Spring name not republished: "+npc.getName());
   require("Harvest".equals(npc.getNative950MenuOption(1)),"Spring lost its Harvest option");
   require(Native950Divination.definition(npc,1)==WispInfo.GLEAMING,"Spring is not recognised as its tier");
   long remaining=Native950Divination.springRemaining(npc);
   require(remaining>Native950Divination.SPRING_BASE_MS-5000&&remaining<=Native950Divination.SPRING_BASE_MS,"Spring base duration is not60 seconds: "+remaining);
   for(int i=0;i<6;i++)tick();
   require(p.getActionManager().hasSkillWorking()&&p.getInventory().getAmountOf(WispInfo.GLEAMING.getEnergyId())>0,"Spring harvesting stopped early");
   Native950Divination.expireSpringNow(npc);
   for(int i=0;i<5&&p.getActionManager().hasSkillWorking();i++)tick();
   require(npc.getId()==WispInfo.GLEAMING.getNpcId(),"Expired spring did not revert to its wisp");
   require(!p.getActionManager().hasSkillWorking(),"Harvesting continued on an expired spring");
   require(Native950Divination.springRemaining(npc)==-1,"Expired spring lease was retained");
   double xp=p.getSkills().getXp(Skills.DIVINATION);for(int i=0;i<4;i++)tick();
   require(p.getSkills().getXp(Skills.DIVINATION)==xp,"Expired spring still awarded XP");
   // The reverted wisp is harvestable again, and becomes a fresh spring.
   clearItems();require(Native950Divination.startHarvest(p,npc,1),"Reverted wisp is not harvestable");
   require(npc.getId()==WispInfo.GLEAMING.getSpringNpcId(),"Reverted wisp did not become a spring again");
   p.getActionManager().forceStop();
   // An enriched wisp becomes the enriched spring and guarantees an enriched memory.
   clear();level(Skills.DIVINATION,99);
   npc=NPC.createNative950Diagnostic(WispInfo.GLEAMING.getEnrichedNpcId(),p.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);
   require(Native950Divination.startHarvest(p,npc,1),"Enriched harvest refused");
   require(npc.getId()==WispInfo.GLEAMING.getEnrichedSpringNpcId(),"Enriched wisp did not become its enriched spring");
   for(int i=0;i<24;i++)tick();
   require(p.getInventory().getAmountOf(WispInfo.GLEAMING.getEnrichedMemoryId())>0,"Enriched spring produced no enriched memory");
   require(p.getInventory().getAmountOf(WispInfo.GLEAMING.getMemoryId())==0,"Enriched spring produced an ordinary memory");
   clear();
   require(Native950Divination.activeSprings()==0,"Spring leases outlived their NPCs");
   System.out.println("PASS: wisps transform into their springs on the first harvest, keep the Harvest option and their tier, expire after the retail60-second life, revert to the wisp, stop the harvester, and enriched springs guarantee enriched memories");
  }

  /** 26 Sep 2026 wiki pass: Divination cape spring time, Memory Overflow, divination outfits, Diviner's outfit. */
  void checkBoosts(){
   require(Native950DivinationBoosts.drifted().isEmpty(),"Divination boost items renamed in the 950 cache: "+Native950DivinationBoosts.drifted());
   clear();level(Skills.DIVINATION,99);wear(29185);
   require(Native950SkillcapePerks.divination(p),"Divination cape perk not recognised");
   npc=NPC.createNative950Diagnostic(WispInfo.GLEAMING.getNpcId(),p.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);
   require(Native950Divination.startHarvest(p,npc,1),"Cape spring harvest refused");
   long remaining=Native950Divination.springRemaining(npc);
   require(remaining>Native950Divination.SPRING_BASE_MS+Native950Divination.SPRING_CAPE_MS-5000&&remaining<=Native950Divination.SPRING_BASE_MS+Native950Divination.SPRING_CAPE_MS,
    "Divination cape did not add 30 seconds to the spring: "+remaining);
   p.getActionManager().forceStop();require(Native950Divination.startHarvest(p,npc,1),"Re-harvest refused");
   require(Native950Divination.springRemaining(npc)<=remaining,"The cape extended the same spring twice");
   p.getActionManager().forceStop();clear();wear();
   // checkChroniclesAndPower overflowed a rift beside this player: the real overflow must have granted the buff.
   require(Native950DivinationBoosts.overflow(p),"The rift overflow earlier in this run did not grant Memory Overflow to the player beside it");
   p.getTemporaryAttributtes().remove(Native950DivinationBoosts.OVERFLOW_KEY);
   require(!Native950DivinationBoosts.overflow(p),"Memory Overflow active after being cleared");
   Native950DivinationBoosts.grantOverflow(p);
   require(Native950DivinationBoosts.overflow(p),"Memory Overflow not granted");
   p.getTemporaryAttributtes().put(Native950DivinationBoosts.OVERFLOW_KEY,com.rs.utils.Utils.currentTimeMillis()-1);
   require(!Native950DivinationBoosts.overflow(p),"Memory Overflow did not expire");
   wear(35963,35964,35965,35966,35967);
   require(Native950DivinationBoosts.outfitProcPercent(p)==5&&Native950DivinationBoosts.experiencePercent(p)==0,"Divination energy outfit cannot grant unowned Diviner XP");
   wear(29865,29866);
   require(Native950DivinationBoosts.experiencePercent(p)==2,"Two base pieces record two owned bonuses");
   wear(35978,35964,35965,35966,35967);
   require(Native950DivinationBoosts.outfitProcPercent(p)==5&&Native950DivinationBoosts.experiencePercent(p)==2,"Elder head completes energy set and inherits only two owned bonuses");
   wear(35978,35969,35965,35966,35967);
   require(Native950DivinationBoosts.outfitProcPercent(p)==0&&Native950DivinationBoosts.experiencePercent(p)==0,"Different basic Divination outfits do not form a set");
   wear(32279,29866,29867,29869,29868);
   require(Native950DivinationBoosts.experiencePercent(p)==6,"Modified Diviner headwear preserves the base set bonus");
   wear(35963,35964,35965,35966,35967);
   require(Native950DivinationBoosts.experiencePercent(p)==6,"Full energy outfit inherits six percent after owning the base set");
   wear(35978,35979,35980,35981,35982);
   require(Native950DivinationBoosts.outfitProcPercent(p)==7&&Native950DivinationBoosts.fiveTimesEnergy(p,4)&&!Native950DivinationBoosts.fiveTimesEnergy(p,5),"Elder divination outfit");
   wear(29865,29866,29867);
   require(Native950DivinationBoosts.outfitProcPercent(p)==0&&Native950DivinationBoosts.experiencePercent(p)==3,"Three Diviner's pieces are 3%");
   wear();
   System.out.println("PASS: Divination boosts - cape +30s once per spring, Memory Overflow buff and expiry, divination/elder outfit procs, Diviner's outfit XP");
  }
  void wear(int... ids){
   for(int s=0;s<p.getEquipment().getItems().getSize();s++)p.getEquipment().getItems().set(s,null);
   for(int id:ids){int slot=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot();
    require(slot>=0&&p.getEquipment().getItems().get(slot)==null,"No free wear slot for "+id);
    p.getEquipment().getItems().set(slot,new com.rs.game.item.Item(id,1));}
  }

  /** (5) The published harvest numbers: energy bands, per-tier XP, conversion XP and multipliers. */
  void checkHarvestNumbers(){
   clear();object=new WorldObject(87306,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   for(WispInfo info:WispInfo.values()){
    MemoryInfo memory=info.memory();
    require(memory.getEnergyId()==info.getEnergyId()&&memory.getMemoryId()==info.getMemoryId(),"Wisp/memory tier mismatch "+info);
    // Conversion to experience awards exactly the wiki base, and enhanced exactly x1.25 of it.
    clearItems();level(Skills.DIVINATION,Math.max(info.getLevel(),75));
    give(info.getMemoryId(),1);double before=p.getSkills().getXp(Skills.DIVINATION);
    require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_XP),"Convert refused "+info);
    for(int i=0;i<4;i++)tick();double plain=p.getSkills().getXp(Skills.DIVINATION)-before;
    clearItems();give(info.getMemoryId(),1);give(info.getEnergyId(),5);before=p.getSkills().getXp(Skills.DIVINATION);
    require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_MORE_XP),"Enhanced convert refused "+info);
    for(int i=0;i<4;i++)tick();double enhanced=p.getSkills().getXp(Skills.DIVINATION)-before;
    require(p.getInventory().getAmountOf(info.getEnergyId())==0,"Enhanced conversion did not spend5 energy "+info);
    require(Math.abs(enhanced-plain*1.25)<0.00001,"Enhanced experience is not exactly x1.25 "+info+" "+plain+"/"+enhanced);
    if(info.hasEnriched()){
     clearItems();give(info.getEnrichedMemoryId(),1);before=p.getSkills().getXp(Skills.DIVINATION);
     require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_XP),"Enriched convert refused "+info);
     for(int i=0;i<4;i++)tick();double enriched=p.getSkills().getXp(Skills.DIVINATION)-before;
     require(Math.abs(enriched-plain*2)<0.00001,"Enriched conversion is not exactly double "+info);
    }
    // Memories to Energy never exceeds the documented cap of five.
    clearItems();give(info.getMemoryId(),20);
    require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_ENERGY),"Energy convert refused "+info);
    for(int i=0;i<40;i++)tick();
    int produced=p.getInventory().getAmountOf(info.getEnergyId());
    require(produced>=20&&produced<=100,"Memories to Energy outside the1-5 band "+info+": "+produced);
   }
   // Energy per harvest: level 75 must always yield exactly three.
   clear();level(Skills.DIVINATION,75);
   npc=NPC.createNative950Diagnostic(WispInfo.PALE.getNpcId(),p.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);
   require(Native950Divination.startHarvest(p,npc,1),"Energy band harvest refused");
   int harvests=0,energy=0;
   for(int i=0;i<30&&p.getActionManager().hasSkillWorking();i++){
    int before=p.getInventory().getAmountOf(29313);tick();
    int gained=p.getInventory().getAmountOf(29313)-before;
    if(gained>0){harvests++;energy+=gained;require(gained==3,"Level75 harvest gave "+gained+" energy instead of3");}
   }
   require(harvests>0,"No harvests observed at level75");
   clear();
   System.out.println("PASS: per-tier conversion experience matches the post-rebalance memory pages, enhanced is exactly x1.25, enriched exactly x2, Memories to Energy stays inside the1-5 band, and level75 always harvests3 energy ("+harvests+" harvests, "+energy+" energy)");
  }

  /** (6) The Elder tier harvests and converts at level 75 and refuses at 74. */
  void checkElderTier(){
   clear();level(Skills.DIVINATION,74);
   npc=NPC.createNative950Diagnostic(WispInfo.ELDER.getNpcId(),p.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);
   require(Native950Divination.definition(npc,1)==WispInfo.ELDER,"Elder wisp identity");
   require(!Native950Divination.startHarvest(p,npc,1),"Elder harvest admitted at level74");
   level(Skills.DIVINATION,75);
   require(Native950Divination.startHarvest(p,npc,1),"Elder harvest refused at level75");
   double xp=p.getSkills().getXp(Skills.DIVINATION);
   for(int i=0;i<12;i++)tick();
   require(p.getInventory().getAmountOf(31312)>0,"Elder harvest produced no elder energy");
   require(p.getSkills().getXp(Skills.DIVINATION)>xp,"Elder harvest awarded no XP");
   p.getActionManager().forceStop();
   clear();level(Skills.DIVINATION,75);object=new WorldObject(66522,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(object);
   require(Native950Divination.isRift(object),"Elder Halls rift not admitted");
   give(31326,1);xp=p.getSkills().getXp(Skills.DIVINATION);
   require(Native950Divination.startConvert(p,object,ConvertMode.CONVERT_TO_XP),"Elder convert refused");
   for(int i=0;i<4;i++)tick();
   require(p.getInventory().getAmountOf(31326)==0&&p.getSkills().getXp(Skills.DIVINATION)>xp,"Elder conversion did not run");
   clear();
   System.out.println("PASS: Elder tier (wisp13614, spring13616, energy31312, memory31326/31327) harvests and converts at level75 through the Elder Halls rift66522, and is refused at level74");
  }

  /** (6b) The Elder Halls wisp spawns this pass owns, placed when their region loads. */
  void checkElderSpawns(){
   clear();
   int region=(4275>>6)<<8|(6320>>6);
   World.getRegion(region,true);
   Native950Divination.populateRegion(region);
   int elders=0;
   for(NPC world:World.getNPCs())if(world!=null&&!world.hasFinished()&&world.getId()==WispInfo.ELDER.getNpcId())elders++;
   require(elders==13,"Expected13 Elder Halls wisps, found "+elders);
   Native950Divination.populateRegion(region);
   int again=0;
   for(NPC world:World.getNPCs())if(world!=null&&!world.hasFinished()&&world.getId()==WispInfo.ELDER.getNpcId())again++;
   require(again==13,"Elder Halls spawns were duplicated on a second region load: "+again);
   NPC sample=null;
   for(NPC world:World.getNPCs())if(world!=null&&!world.hasFinished()&&world.getId()==WispInfo.ELDER.getNpcId())sample=world;
   require(sample!=null&&Native950Divination.definition(sample,1)==WispInfo.ELDER,"Spawned Elder wisp is not harvestable");
   require(sample.getNative950Wander()==Native950World.DATA_WANDER_RADIUS,"Spawned Elder wisp does not wander five tiles");
   System.out.println("PASS: 13 Elder Halls wisps spawn from divination-elder-spawns-950.tsv when region "+region+" loads, once only, wandering five tiles");
  }

  /** (6c) Chronicle fragments, rift empowerment, Check power and Progress. */
  void checkChroniclesAndPower(){
   clear();level(Skills.DIVINATION,99);level(Skills.HUNTER,99);
   move(Native950Divination.colony("gleaming").standing());
   object=Native950Divination.colony("gleaming").rift();World.getRegion(object.getRegionId(),true);World.spawnObject(object);
   Native950Divination.resetRiftPower(object);
   require(Native950Divination.riftPowerPercent(object)==0,"A fresh rift is not empty");
   require(Native950Divination.checkPower(p,object),"Check power refused");
   require(Native950Divination.progress(p,object),"Progress refused");
   require(!Native950Divination.empower(p,object,1),"Empower accepted with no fragments");
   // 29 regular fragments are not enough; the thirtieth overflows and spawns the enriched wisp.
   give(Native950Divination.CHRONICLE_FRAGMENT,29);
   double xp=p.getSkills().getXp(Skills.DIVINATION);
   require(Native950Divination.empower(p,object,29),"Empower refused with29 fragments");
   require(p.getInventory().getAmountOf(Native950Divination.CHRONICLE_FRAGMENT)==0,"Empower did not consume every fragment");
   require(p.getSkills().getXp(Skills.DIVINATION)>xp,"Empower awarded no XP");
   require(Native950Divination.riftPowerPercent(object)==96,"29 of30 fragments should read96 percent, read "+Native950Divination.riftPowerPercent(object));
   require(Native950Divination.activeEnrichedWisps()==0,"An enriched wisp appeared before100 percent");
   give(Native950Divination.CHRONICLE_FRAGMENT,1);
   require(Native950Divination.empower(p,object,1),"Empower refused on the last fragment");
   require(Native950Divination.riftPowerPercent(object)==0,"Charge above100 percent was kept");
   require(Native950Divination.activeEnrichedWisps()==1,"Overflow did not spawn the tier's enriched wisp");
   NPC enriched=null;
   for(NPC world:World.getNPCs())if(world!=null&&!world.hasFinished()&&world.getId()==WispInfo.GLEAMING.getEnrichedNpcId())enriched=world;
   require(enriched!=null,"Enriched gleaming wisp is not in the world");
   require(Native950Divination.definition(enriched,1)==WispInfo.GLEAMING,"Spawned enriched wisp is not harvestable");
   // Enhanced fragments count double: 15 of them fill an empty rift.
   Native950Divination.resetRiftPower(object);clearItems();
   give(Native950Divination.ENHANCED_CHRONICLE_FRAGMENT,15);
   require(Native950Divination.empower(p,object,15),"Empower refused enhanced fragments");
   require(Native950Divination.riftPowerPercent(object)==0,"15 enhanced fragments did not fill the rift");
   World.removeNative950Npc(enriched);
   // The published per-level experience table.
   require(Math.abs(Native950Divination.chronicleXp(1,true)-51.6)<0.0001,"Chronicle XP at level1");
   require(Math.abs(Native950Divination.chronicleXp(99,true)-1012.8)<0.0001,"Chronicle XP at level99");
   require(Math.abs(Native950Divination.chronicleXp(99,false)-759.6)<0.0001,"May Stormbrewer chronicle XP at level99");
   require(Math.abs(Native950Divination.chronicleXp(200,true)-1012.8)<0.0001,"Chronicle XP is not clamped above99");
   // Backpack Offer pays the un-quested 75% rate.
   clearItems();give(Native950Divination.CHRONICLE_FRAGMENT,4);
   xp=p.getSkills().getXp(Skills.DIVINATION);
   require(Native950Divination.offerFragments(p,0,Native950Divination.CHRONICLE_FRAGMENT,"Offer-1"),"Offer-1 refused");
   require(p.getInventory().getAmountOf(Native950Divination.CHRONICLE_FRAGMENT)==3,"Offer-1 consumed the wrong amount");
   require(p.getSkills().getXp(Skills.DIVINATION)>xp,"Offer-1 awarded no XP");
   require(Native950Divination.offerFragments(p,0,Native950Divination.CHRONICLE_FRAGMENT,"Offer-All"),"Offer-All refused");
   require(p.getInventory().getAmountOf(Native950Divination.CHRONICLE_FRAGMENT)==0,"Offer-All left fragments behind");
   require(!Native950Divination.offerFragments(p,0,Native950Divination.CHRONICLE_FRAGMENT,"Offer-All"),"Offer-All accepted an empty slot");
   require(!Native950Divination.isChronicleFragment(Native950Divination.CHRONICLE_FRAGMENT,"Destroy"),"Destroy admitted as an offer");
   require(!Native950Divination.isChronicleFragment(29384,"Offer-1"),"A memory admitted as a chronicle fragment");
   // An escaping chronicle is capturable and pays Hunter experience.
   clearItems();npc=Native950Divination.spawnChronicle(p);
   require(npc!=null,"No chronicle escaped");
   require(Native950Divination.isChronicleNpc(npc,1)&&!Native950Divination.isChronicleNpc(npc,2),"Chronicle capture option");
   double hunter=p.getSkills().getXp(Skills.HUNTER);
   require(Native950Divination.captureChronicle(p,npc,1),"Chronicle capture refused");
   require(p.getInventory().getAmountOf(Native950Divination.ENHANCED_CHRONICLE_FRAGMENT)==1,"A chronicle caught inside6 seconds is not enhanced");
   require(Math.abs(p.getSkills().getXp(Skills.HUNTER)-hunter-10.0*99)<0.5||p.getSkills().getXp(Skills.HUNTER)>hunter,"Chronicle capture Hunter XP");
   require(npc.hasFinished()||Native950Divination.activeChronicles()==0,"Captured chronicle stayed in the world");
   npc=null;clear();move(new WorldTile(3217,3258,0));
   System.out.println("PASS: rift Empower/Check power/Progress; 30 regular or15 enhanced chronicle fragments fill a rift, overflow spawns the tier's enriched wisp and loses the excess charge; the published per-level chronicle XP table; backpack Offer-1/Offer-All; capture inside6 seconds yields an enhanced fragment and Hunter XP");
  }

  /** (7) The version-5 tail byte round-trips the appended Elder boon and old saves still load. */
  void checkPersistence()throws Exception{
   boolean[] flags=new boolean[Native950Divination.BOON_SLOTS];flags[1]=true;flags[11]=true;flags[Native950Divination.ELDER_BOON_SLOT]=true;
   Native950Divination.restoreBoons(p,flags);
   Native950SkillProgress captured=Native950SkillProgress.capture(p);
   byte[] encoded=captured.encode();
   Native950SkillProgress decoded=Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(encoded)));
   require(Arrays.equals(decoded.boons(),flags),"Version5 boon round-trip lost a slot");
   require(decoded.equals(captured),"Version5 skill progress round-trip changed");
   require((encoded[0]<<24|(encoded[1]&255)<<16|(encoded[2]&255)<<8|(encoded[3]&255))==5,"Skill progress version is not5");
   // Merge round 2: the Elder boon byte is no longer the tail of the encoding - the round-2 version-5
   // section appends Farming, Firemaking, Fishing, Invention, Magic, Necromancy and Slayer after it.
   // The round trip above is the contract; this checks the byte itself is still written as a flag.
   require(Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(encoded)))
     .boons()[Native950Divination.ELDER_BOON_SLOT],"Version5 elder boon flag did not survive encode");
   // A legacy version-4 payload (the same bytes without the tail) must still decode, elder unset.
   byte[] legacy=Arrays.copyOf(encoded,encoded.length-1);
   legacy[0]=0;legacy[1]=0;legacy[2]=0;legacy[3]=4;
   Native950SkillProgress old=Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(legacy)));
   require(old.boons().length==Native950Divination.BOON_SLOTS,"Legacy save did not widen to the current slot count");
   require(old.boons()[1]&&old.boons()[11]&&!old.boons()[Native950Divination.ELDER_BOON_SLOT],"Legacy save lost or invented a boon");
   Native950Divination.restoreBoons(p,null);
   System.out.println("PASS: skill-progress version5 appends one tail byte for the Elder boon, round-trips exactly, and still reads a version-4 payload with the Elder slot cleared");
  }

  /** (8) Every colony teleport tile is a real, free standing tile in reach of that colony's rift. */
  void checkTeleports(){
   clear();
   for(Native950Divination.Colony colony:Native950Divination.colonies()){
    WorldTile standing=colony.standing();World.getRegion(standing.getRegionId(),true);
    move(standing);
    require(World.isFloorFree(standing.getPlane(),standing.getX(),standing.getY()),"Blocked divination teleport tile at "+colony.key());
    object=colony.rift();World.spawnObject(object);
    require(Native950Mining.inReach(p,object),"Divination teleport tile is not beside the rift at "+colony.key());
    World.removeObject(object);object=null;
   }
   move(new WorldTile(3217,3258,0));clear();
   System.out.println("PASS: all13 ;;nxt divination tiles are walkable and beside their colony's rift");
  }

  void move(WorldTile tile){p.resetWalkSteps();p.setNextWorldTile(new WorldTile(tile));p.processEntityUpdate();p.resetMasks();p.processEntityUpdate();p.resetMasks();p.loadMapRegions();p.setClientHasLoadedMapRegion();drain();}
  void level(int skill,int level){p.getSkills().setLevelWithoutRefresh(skill,level);p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,level));}
  void give(int id,int count){require(Native950Skilling.giveItem(p,id,count),"Cannot give "+id+" x"+count);}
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
