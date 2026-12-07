package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.divination.*;
import com.rs.game.player.actions.divination.DivinationConvert.ConvertMode;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
/** Original ordinary harvesting/conversion actions, with current950 identity and atomic inventory. */
public final class Native950Divination {
 private Native950Divination(){}
 /** Weak keys cannot keep a removed NPC alive. Values intentionally contain no NPC/player reference. */
 private static final Map<NPC,HarvestPause> HARVEST_PAUSES=new WeakHashMap<>();
 static final class HarvestPause {final int previousRadius;int users;HarvestPause(int radius){previousRadius=radius;}}
 static synchronized HarvestPause pauseHarvestWander(NPC npc){
  HARVEST_PAUSES.entrySet().removeIf(e->e.getKey()==null||e.getKey().hasFinished());
  if(npc.hasFinished())throw new IllegalStateException("Cannot harvest a finished wisp");
  HarvestPause pause=HARVEST_PAUSES.get(npc);
  if(pause==null){pause=new HarvestPause(npc.getNative950Wander());HARVEST_PAUSES.put(npc,pause);if(pause.previousRadius!=0)npc.setNative950Wander(0);npc.resetWalkSteps();}
  pause.users++;return pause;
 }
 static synchronized void releaseHarvestWander(NPC npc,HarvestPause pause){
  if(pause==null||pause.users<=0)return;
  pause.users--;
  if(HARVEST_PAUSES.get(npc)!=pause)return;
  if(npc.hasFinished()){HARVEST_PAUSES.remove(npc);return;}
  if(pause.users==0){
   HARVEST_PAUSES.remove(npc);
   // Do not override a later wandering decision made by another NPC system.
   if(npc.getNative950Wander()==0){npc.resetWalkSteps();if(pause.previousRadius!=0)npc.setNative950Wander(pause.previousRadius);}
  }
 }
 static synchronized int activeHarvestPauses(){HARVEST_PAUSES.entrySet().removeIf(e->e.getKey()==null||e.getKey().hasFinished());return HARVEST_PAUSES.size();}

 /**
  * Spring lifetime (RS3 wiki, Divination#Spring duration): "The base duration of normal and enriched
  * springs is 60 seconds. Each additional player who interacts with the spring will increase its
  * duration by 15 seconds, up to a maximum of 75 extra seconds." The Divination cape / Ethereal
  * Connection +30s is NOT modelled (no verified cape identity in this port) and is recorded as a gap.
  */
 public static final long SPRING_BASE_MS=60000L,SPRING_EXTRA_MS=15000L,SPRING_EXTRA_CAP_MS=75000L;
 static final class Spring {final int wispId;long expiresAt;boolean capeExtended,dowserExtended;String extendedBy;final Set<String> harvesters=new LinkedHashSet<>();Spring(int wispId,long expiresAt){this.wispId=wispId;this.expiresAt=expiresAt;}}
 private static final Map<NPC,Spring> SPRINGS=new WeakHashMap<>();
 private static long now(){return com.rs.utils.Utils.currentTimeMillis();}
 /** Reverts every expired spring before anything reads a wisp identity. */
 static synchronized void sweepSprings(){
  for(Iterator<Map.Entry<NPC,Spring>> it=SPRINGS.entrySet().iterator();it.hasNext();){
   Map.Entry<NPC,Spring> e=it.next();NPC npc=e.getKey();
   if(npc==null||npc.hasFinished()){it.remove();continue;}
   if(now()<e.getValue().expiresAt)continue;
   try{npc.setNative950Definition(e.getValue().wispId);}catch(RuntimeException ignored){}
   it.remove();
  }
 }
 /**
  * First harvester turns the wisp into its spring; later harvesters extend the spring's life.
  * Returns false when the target cannot be activated at all.
  */
 static synchronized boolean activateSpring(NPC npc,WispInfo info,Player p){
  sweepSprings();
  if(npc==null||npc.hasFinished()||info==null||p==null)return false;
  Spring lease=SPRINGS.get(npc);
  if(lease==null){
   int id=npc.getId();
   int spring=id==info.getNpcId()?info.getSpringNpcId():id==info.getEnrichedNpcId()?info.getEnrichedSpringNpcId():-1;
   if(spring<0)return id==info.getSpringNpcId()||id==info.getEnrichedSpringNpcId(); // already a spring this port did not create
   try{npc.setNative950Definition(spring);}catch(RuntimeException refused){return false;}
   lease=new Spring(id,now()+SPRING_BASE_MS);lease.harvesters.add(p.getUsername());SPRINGS.put(npc,lease);
   capeExtension(lease,p);dowserExtension(lease,p);
   return true;
  }
  if(lease.harvesters.size()<6&&lease.harvesters.add(p.getUsername())&&lease.harvesters.size()>1)
   lease.expiresAt=Math.min(lease.expiresAt+SPRING_EXTRA_MS,now()+SPRING_BASE_MS+SPRING_EXTRA_CAP_MS+(lease.capeExtended?SPRING_CAPE_MS:0)+(lease.dowserExtended?SPRING_DOWSER_MS:0));
  capeExtension(lease,p);dowserExtension(lease,p);
  return true;
 }
 /** SKILLS15 divination: memory dowser within 2 squares of a rift "+15 seconds duration to energy springs. This stacks with the
  *  perk of Divination cape. However, the Ethereal Connection buff ... takes priority and overrides the dowser's effect." Once per spring. */
 public static final long SPRING_DOWSER_MS=15000L;
 static void dowserExtension(Spring lease,Player p){
  if(lease.dowserExtended||Native950DivinationSkills15.riftNear(p)==null)return;
  if(!Native950SkillcapePerks.divination(p)&&Native950DivinationMemorial.active(p,Native950DivinationMemorial.Engram.WORLD_GATE))return;
  lease.dowserExtended=true;lease.expiresAt+=SPRING_DOWSER_MS;
 }
 /** Milliseconds of spring life left, or -1 when this NPC is not a spring this port created. */
 /** Divination cape perk: "boosts a spring's minimum duration by 30 seconds, one time per spring" (max 2:45 total). */
 public static final long SPRING_CAPE_MS=30000L;
 static void capeExtension(Spring lease,Player p){
  if(lease.capeExtended)return;
  // SKILLS11P2: Ethereal Connection (World Gate engram) gives the same +30 s; it "does not stack with the Divination cape's
  // perk. The cape's perk takes precedence" (Template:Engram benefits and charging) - one extension per spring, from either.
  boolean cape=Native950SkillcapePerks.divination(p);
  if(!cape&&!Native950DivinationMemorial.active(p,Native950DivinationMemorial.Engram.WORLD_GATE))return;
  lease.capeExtended=true;lease.extendedBy=cape?"cape":"ethereal";lease.expiresAt+=SPRING_CAPE_MS;
 }
 /** SKILLS11P2: which perk extended this spring ("cape", "ethereal") or null. */
 public static synchronized String springExtendedBy(NPC npc){Spring lease=SPRINGS.get(npc);return lease==null?null:lease.extendedBy;}
 public static synchronized long springRemaining(NPC npc){Spring lease=SPRINGS.get(npc);return lease==null?-1:Math.max(0,lease.expiresAt-now());}
 /** Diagnostic seam used by the acceptance program to age a spring out without waiting a minute. */
 public static synchronized void expireSpringNow(NPC npc){Spring lease=SPRINGS.get(npc);if(lease!=null)lease.expiresAt=now()-1;}
 public static synchronized int activeSprings(){sweepSprings();return SPRINGS.size();}

 static boolean npcPinned(int id){return Native950RunecraftingDivinationAssets.verified("npc",id)||Native950DivinationAssets.pin("npc",id);}
 public static WispInfo definition(NPC npc,int option){
  sweepSprings();
  if(npc==null||!npc.isNative950()||option!=1||!"Harvest".equalsIgnoreCase(npc.getNative950MenuOption(option))||!npcPinned(npc.getId()))return null;
  for(WispInfo info:WispInfo.values())if(npc.getId()==info.getNpcId()||npc.getId()==info.getEnrichedNpcId()||npc.getId()==info.getSpringNpcId()||npc.getId()==info.getEnrichedSpringNpcId())
   return supports(info)?info:null;
  return null;
 }

 /** Original MemoryInfo ordinals remain stable; slot zero is preserved for old snapshots. Slot12 is the appended Elder boon (fourth pass). */
 public static final int BOON_SLOTS=13;
 public static final int LEGACY_BOON_SLOTS=12;
 public static final int ELDER_BOON_SLOT=12;
 /** Accepts both the legacy12-slot array (older snapshots and older save versions) and the current13. */
 public static boolean[] validateBoons(boolean[] flags){
  if(flags==null||flags.length!=BOON_SLOTS&&flags.length!=LEGACY_BOON_SLOTS)throw new IllegalArgumentException("Divination boon slots");
  boolean[] result=new boolean[BOON_SLOTS];System.arraycopy(flags,0,result,0,flags.length);return result;
 }
 public static boolean[] boons(Player p){return p.getBoons()==null?new boolean[BOON_SLOTS]:validateBoons(p.getBoons());}
 public static void restoreBoons(Player p,boolean[] flags){p.setBoons(flags==null?new boolean[BOON_SLOTS]:validateBoons(flags));}
 public static final class Boon {
  public final int itemId,index,level,cost;public final double xp;public final String name;private final int[] energies;
  private Boon(int id,int index,com.rs.cache.loaders.ItemDefinitions d,int[] energies){itemId=id;this.index=index;level=d.getCSOpcode(2645,0);cost=d.getCSOpcode(2665,0);xp=d.getCSOpcode(2697,0)/10.0;name=d.name;this.energies=energies.clone();}
  public int[] energyIds(){return energies.clone();}
  boolean accepts(int id){for(int energy:energies)if(energy==id)return true;return false;}
 }
 /** Recipe requirements, costs, alternatives and XP come from exact paired950 items/structs. */
 public static List<Boon> boonRecipes(){
  List<Boon> recipes=new ArrayList<>();
  for(int index=1;index<BOON_SLOTS;index++){
   // Ordinary tiers are the contiguous29373..29383 block; the appended Elder slot is item31325.
   int id=index==ELDER_BOON_SLOT?31325:29372+index;
   if(!(index==ELDER_BOON_SLOT?Native950DivinationAssets.item(id):Native950RunecraftingDivinationAssets.verified("item",id)))throw new IllegalStateException("Unverified Divination boon "+id);
   com.rs.cache.loaders.ItemDefinitions d=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);
   MemoryInfo tier=MemoryInfo.values()[index];String expected="Boon of "+tier.name().toLowerCase(Locale.ROOT)+" energy";
   int struct=d.getCSOpcode(2675,0);
   if(!expected.equals(d.name)||d.getCSOpcode(2640,-1)!=Skills.DIVINATION+1||d.getCSOpcode(2696,-1)!=Skills.DIVINATION+1
      ||d.getCSOpcode(2645,0)!=tier.getLevel()||d.getCSOpcode(2665,0)<1||d.getCSOpcode(2665,0)>10000||d.getCSOpcode(2697,0)<1
      ||!(Native950RunecraftingDivinationAssets.verified("struct",struct)||Native950DivinationAssets.pin("struct",struct)))throw new IllegalStateException("Invalid Divination boon recipe "+id);
   com.rs.cache.loaders.rs3.RS3GeneralRequirementMap alternatives=com.rs.cache.loaders.rs3.RS3GeneralRequirementMap.getMap(struct);
   List<Integer> energies=new ArrayList<>();for(int key=2655;key<=2664;key++){int energy=alternatives.getIntValue(key);if(energy==0)continue;
    if(!isWeavable(energy,1))throw new IllegalStateException("Unverified boon energy "+energy);energies.add(energy);}
   if(energies.size()<2||energies.size()>3||!energies.contains(tier.getEnergyId()))throw new IllegalStateException("Invalid boon alternatives "+id);
   recipes.add(new Boon(id,index,d,energies.stream().mapToInt(Integer::intValue).toArray()));
  }return Collections.unmodifiableList(recipes);
 }
 public static boolean isWeavable(int id,int option){Native950ItemCatalog.Entry e=(id>=29313&&id<=29324||id==31312)?Native950RunecraftingDivinationAssets.item(id):null;return option==1&&e!=null&&"Weave".equals(e.option(option));}
 static boolean weaveReady(Player p){return p!=null&&p.isNative950()&&Native950Runecrafting.stationary(p)&&!Native950Thieving.underCombat(p);}
 /**
  * The whole tier grid: transmutations, portents, signs, mementos, locators and the tier's boon,
  * in the order the native Make-X category lists them. A boon already unlocked disappears from the
  * menu, exactly as retail describes ("The option to craft the boon will disappear if it has
  * already been unlocked", RS3 wiki Divination#Boons).
  */
 public static List<Native950ProductionMenu.Choice> weaveChoices(Player p,int slot,int id,int option){
  if(!weaveReady(p)||slot<0||slot>=28||!isWeavable(id,option))return Collections.emptyList();
  Item selected=p.getInventory().getItem(slot);if(selected==null||selected.getId()!=id)return Collections.emptyList();
  int count=selected.getAmount();WorldTile origin=new WorldTile(p);Object controller=p.getControlerManager().getControler();
  Map<Integer,Boon> boonsByItem=new LinkedHashMap<>();for(Boon recipe:boonRecipes())boonsByItem.put(recipe.itemId,recipe);
  List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
  for(Native950Production.Recipe recipe:Native950DivinationProducts.forEnergy(id)){
   int product=recipe.produced()[0].getId();final Boon unlock=boonsByItem.get(product);
   if(unlock!=null){
    if(boon(p,unlock.index)||!unlock.accepts(id))continue;
    choices.add(new Native950ProductionMenu.Choice(unlock.name+" (level "+unlock.level+", "+unlock.cost+" energy)",recipe,(java.util.function.IntConsumer)batches->{
     if(!weaveReady(p)||!p.matches(origin)||controller!=p.getControlerManager().getControler()||p.getInventory().getItem(slot)!=selected||selected.getAmount()!=count){p.sendMessage("Your items or position changed. Choose Weave again.");return;}
     p.getActionManager().setAction(new WeaveBoon(slot,selected,count,unlock));}));
    continue;
   }
   final Native950Production.Recipe row=recipe;
   choices.add(new Native950ProductionMenu.Choice(Native950Production.name(product)+" (level "+recipe.level+")",recipe,
    (java.util.function.IntConsumer)batches->p.getActionManager().setAction(new Native950DivinationWeaving(row,batches))));
  }
  if(choices.isEmpty())p.sendMessage("You cannot weave anything with this energy yet.");
  return choices;
 }
 static final class WeaveBoon extends com.rs.game.player.actions.Action {
  final int slot,count;final Item selected;final Boon recipe;WorldTile origin;Object controller;boolean ended;
  WeaveBoon(int slot,Item selected,int count,Boon recipe){this.slot=slot;this.selected=selected;this.count=count;this.recipe=recipe;}
  String refusal(Player p){
   if(ended||!weaveReady(p)||origin==null||!p.matches(origin)||controller!=p.getControlerManager().getControler())return "You cannot weave a boon while moving or in combat.";
   if(p.getInventory().getItem(slot)!=selected||selected.getAmount()!=count||!recipe.accepts(selected.getId()))return "That energy stack has changed. Choose Weave again.";
   if(boon(p,recipe.index))return "You have already unlocked this boon.";
   if(p.getSkills().getLevel(Skills.DIVINATION)<recipe.level)return "You need Divination level "+recipe.level+" to weave this boon.";
   int cost=Native950LeagueRelics.weaveEnergyCost(p,recipe.cost);
   if(count<cost)return "You need "+cost+" "+Native950Production.name(selected.getId())+" to weave this boon.";
   if(!Native950Skilling.canExchangeSlot(p,slot,selected.getId(),cost,new Item[0]))return "That energy cannot be used to weave a boon.";return null;
  }
  public boolean start(Player p){origin=new WorldTile(p);controller=p.getControlerManager().getControler();String why=refusal(p);if(why!=null){p.sendMessage(why);return false;}setActionDelay(p,Native950DivinationProducts.weaveTicks(recipe.itemId));return true;} // SKILLS15 divination: wiki recipe ticks (10 per boon)
  public boolean process(Player p){String why=refusal(p);if(why!=null&&!ended)p.sendMessage(why);return why==null;}
  public int processWithDelay(Player p){if(!process(p))return -1;
   Native950Production.Recipe weave=new Native950Production.Recipe(recipe.name,Skills.DIVINATION,recipe.level,recipe.xp,-1,0,
     new Item[]{new Item(selected.getId(),Native950LeagueRelics.weaveEnergyCost(p,recipe.cost))},new Item[0]).withGate(player->refusal(player));
   if(!Native950DivinationWeaving.complete(p,weave))return -1;
   p.setNextAnimation(new Animation(Native950DivinationProducts.WEAVE_ANIMATION));p.setNextGraphics(new Graphics(Native950DivinationProducts.WEAVE_SPOT)); // SKILLS15 divination (INFERRED)
   boolean[] flags=boons(p);flags[recipe.index]=true;restoreBoons(p,flags);ended=true;p.sendMessage("You weave the "+recipe.name.toLowerCase(Locale.ROOT)+". Converting this tier's memories now gives 10% more experience and energy.");return -1;}
  public void stop(Player p){ended=true;setActionDelay(p,1);}
 }

 static boolean boon(Player p,int index){boolean[] boons=p.getBoons();return boons!=null&&index>=0&&index<boons.length&&boons[index];}
 public static boolean supports(WispInfo info){return info!=null&&itemEntry(info.getMemoryId())!=null
  &&itemEntry(info.getEnergyId())!=null&&itemEntry(info.getEnrichedMemoryId())!=null
  &&npcPinned(info.getNpcId())&&npcPinned(info.getEnrichedNpcId())&&npcPinned(info.getSpringNpcId())&&npcPinned(info.getEnrichedSpringNpcId())
  &&Native950RunecraftingDivinationAssets.effects(21231,4235)&&Native950RunecraftingDivinationAssets.verified("graphic",4236);}
 public static boolean isHarvestable(NPC npc,int option){return definition(npc,option)!=null;}
 public static boolean startHarvest(Player p,NPC npc,int option){WispInfo info=definition(npc,option);return p!=null&&p.isNative950()&&info!=null&&p.getActionManager().setAction(new DivinationHarvest(npc,info));}
 /** Every retail colony places a varbit-switched clickspot (2571, or 66522 in the Elder Halls); only the pale colony places 87306 directly. */
 public static com.rs.cache.loaders.ObjectDefinitions riftDefinition(WorldObject rift){
  if(rift==null||rift.getType()<0||rift.getType()>22)return null;
  if(!Native950RunecraftingDivinationAssets.effects(21232,4239)||!Native950RunecraftingDivinationAssets.effects(21234,4240))return null;
  com.rs.cache.loaders.ObjectDefinitions base=rift.getDefinitions();
  if(base==null||!base.loaded)return null;
  com.rs.cache.loaders.ObjectDefinitions d;
  if(base.transforms==null){
   if(!Native950RunecraftingDivinationAssets.verified("object",rift.getId())&&!Native950DivinationAssets.pin("object",rift.getId()))return null;
   d=base;
  }else{
   if(!Native950DivinationAssets.pin("object",rift.getId()))return null;
   // BossHooks owns the player-driven Cache form; this generic conversion lookup uses the ordinary rift.
   d=Native950DivinationAssets.resolved(base,RIFT_VARBIT_VALUE);
  }
  if(d==null||!d.loaded||d.name==null||!"energy rift".equalsIgnoreCase(d.name))return null;
  return d.options!=null&&d.options.length>0&&"Convert memories".equals(d.options[0])?d:null;
 }
 static final int RIFT_VARBIT_VALUE=0;
 public static boolean isRift(WorldObject rift){return riftDefinition(rift)!=null;}
 /** Retail rift menu: 1 Convert memories, 2 Configure, 3 Empower, 4 Check power, 5 Progress. */
 public static boolean riftOption(WorldObject rift,int option){
  com.rs.cache.loaders.ObjectDefinitions d=riftDefinition(rift);
  return d!=null&&option>=1&&option<=5&&d.options.length>=option&&d.options[option-1]!=null;
 }
 /* ------------------------------------------------------------------ chronicle fragments and rift power */
 public static final int CHRONICLE_FRAGMENT=29293,ENHANCED_CHRONICLE_FRAGMENT=51489;
 /** 30 regular fragments, or 15 enhanced ones, fill a rift (RS3 wiki: Divination#Chronicle fragments). */
 public static final int FRAGMENTS_TO_EMPOWER=30;
 /**
  * An enhanced fragment counts as TWO regular ones towards the 100% charge but is worth only ONE
  * AND A HALF times the experience: the wiki's own calculator computes the reward as
  * {@code num + 1.5 * num_enh} fragments (Module:Chronicle fragment), while Chronicle
  * fragment#Offering chronicle fragments states the doubled charge progress separately.
  */
 public static final double ENHANCED_FRAGMENT_XP_MULT=1.5;
 public static final int ENHANCED_FRAGMENT_CHARGE=2;
 public static boolean isChronicleFragment(int id,String option){
  if(!Native950DivinationChronicles.fragment(id))return false;
  return option!=null&&("Offer-1".equalsIgnoreCase(option)||"Offer-All".equalsIgnoreCase(option)||"Offer-X".equalsIgnoreCase(option));
 }
 /** Per-rift charge in thirtieths of a fill, keyed by the rift's tile; bounded by the colony table. */
 private static final Map<String,Integer> RIFT_POWER=new LinkedHashMap<>();
 private static String riftKey(WorldObject rift){return rift.getX()+":"+rift.getY()+":"+rift.getPlane();}
 public static synchronized int riftPowerPercent(WorldObject rift){
  Integer units=rift==null?null:RIFT_POWER.get(riftKey(rift));
  return units==null?0:Math.min(100,units*100/FRAGMENTS_TO_EMPOWER);
 }
 public static synchronized void resetRiftPower(WorldObject rift){if(rift!=null)RIFT_POWER.remove(riftKey(rift));}
 /** Experience for one offered fragment, from the wiki's published per-level table. */
 public static double chronicleXp(int level,boolean toRift){
  return Native950DivinationProducts.chronicleXp(Math.max(1,Math.min(99,level)),toRift);
 }
 /**
  * Rift option 3. Offers fragments from the backpack: enhanced ones first (they are prioritised on
  * retail and count double), each granting the published experience and advancing the charge. At
  * 100% the rift overflows and spawns the colony's enriched wisp.
  */
 public static synchronized boolean empower(Player p,WorldObject rift,int requested){
  if(Native950DivinationChronicles.elderRift(rift))return Native950DivinationChronicles.empower(p,rift,requested);
  return empowerChosen(p,rift,requested,Skills.DIVINATION,false);
 }
 private static final Object EMPOWER_BUSY=new Object();
 static synchronized boolean empowerChosen(Player p,WorldObject rift,int requested,int skill,boolean elder){
  if(requested<1||skill<0||skill>=29||!Native950DivinationChronicles.ready(p)||p.getTemporaryAttributtes().containsKey(EMPOWER_BUSY)||!isRift(rift)||World.getObjectWithType(rift,rift.getType())!=rift||!Native950Mining.inReach(p,rift)||elder!=Native950DivinationChronicles.elderRift(rift))return false;
  int[] ids=elder?new int[]{51488,31056}:new int[]{ENHANCED_CHRONICLE_FRAGMENT,CHRONICLE_FRAGMENT};
  String key=riftKey(rift);int old=RIFT_POWER.containsKey(key)?RIFT_POWER.get(key):0,units=old,offered=0;
  List<Integer> slots=new ArrayList<>(),inputs=new ArrayList<>(),amounts=new ArrayList<>();double xp=0;
  int multiplier=Native950DivinationMemorial.active(p,Native950DivinationMemorial.Engram.BALANCE_ELEMENTAL)?2:1;
  for(int id:ids){int slot=p.getInventory().items.lookupSlot(id);if(slot<0||units>=FRAGMENTS_TO_EMPOWER||offered>=requested)continue;Item held=p.getInventory().getItem(slot);if(!Native950ItemState.capture(held).isEmpty())return false;
   int charge=(Native950DivinationChronicles.enhanced(id)?2:1)*multiplier;
   int count=Math.min(held.getAmount(),Math.min(requested-offered,(FRAGMENTS_TO_EMPOWER-units+charge-1)/charge));
   if(count<1)continue;slots.add(slot);inputs.add(id);amounts.add(count);offered+=count;units+=count*charge;xp+=chronicleXp(p.getSkills().getLevelForXp(skill),true)*count*(Native950DivinationChronicles.enhanced(id)?1.5:1)*(Native950LeagueRelics.divineDruid(p)?2:1);
  }
  if(offered==0){if(elder)p.sendMessage("You have no elder chronicles to offer here.");else Native950DivinationSkills15.noChronicles(p);return false;} // SKILLS15 divination: Transcript:Energy rift "Empower"
  Native950Containers.EquipmentChange plan=Native950Skilling.containers(p).prepareItemExchange(slots.stream().mapToInt(Integer::intValue).toArray(),inputs.stream().mapToInt(Integer::intValue).toArray(),amounts.stream().mapToInt(Integer::intValue).toArray(),new Item[0]);
  WorldTile tile=new WorldTile(p);Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();
  p.getTemporaryAttributtes().put(EMPOWER_BUSY,Boolean.TRUE);try{
  for(int i=0;i<inputs.size();i++)if(!p.getControlerManager().canDeleteInventoryItem(inputs.get(i),amounts.get(i)))return false;
  if(!Native950DivinationChronicles.ready(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!tile.matches(p)||World.getObjectWithType(rift,rift.getType())!=rift||(RIFT_POWER.containsKey(key)?RIFT_POWER.get(key):0)!=old||plan.commit().moved==0)return false;
  boolean overflow=units>=FRAGMENTS_TO_EMPOWER;RIFT_POWER.put(key,overflow?0:units);p.getSkills().addXp(skill,xp);
  p.sendMessage("You offer "+offered+" chronicle"+(offered==1?"":"s")+" to the rift. It is now "+(overflow?100:units*100/FRAGMENTS_TO_EMPOWER)+"% charged.");if(overflow)overflowRift(p,rift);return true;
  }finally{p.getTemporaryAttributtes().remove(EMPOWER_BUSY);}
 }
 /* ------------------------------------------------------------------ escaping chronicles */
 public static final int CHRONICLE_NPC=18204,CHRONICLE_NPC_ALT=18205;
 /** Six seconds (RS3 wiki: Divination#Chronicle fragments) to capture one before it settles. */
 public static final long CHRONICLE_ENHANCED_WINDOW_MS=6000L;
 /** SKILLS15 divination: RS3 wiki "Divination training" (intro): "Players have a 1/25 chance of spawning a chronicle fragment"
  *  (was the 910 port's 1/825). Juna's Hall perk keeps scaling this base (Native950DivinationHall.chronicleOdds). */
 public static final int CHRONICLE_SPAWN_ODDS=25;
 /** SKILLS15 divination: pinned by acceptances; production rolls ThreadLocalRandom. */
 static java.util.function.IntUnaryOperator chronicleRoll=n->ThreadLocalRandom.current().nextInt(n);
 /** SKILLS15 divination: the memory and enriched-memory rolls (0..1), pinned by acceptances. */
 static java.util.function.DoubleSupplier harvestRoll=()->ThreadLocalRandom.current().nextDouble();
 public static boolean isChronicleNpc(NPC npc,int option){return Native950DivinationChronicles.recognized(npc,option);}
 static NPC spawnChronicle(Player p){return Native950DivinationChronicles.spawn(p,false);}
 static NPC spawnChronicle(Player p,boolean elder){return Native950DivinationChronicles.spawn(p,elder);}
 public static boolean captureChronicle(Player p,NPC npc,int option){return Native950DivinationChronicles.capture(p,npc,option);}
 public static int activeChronicles(){return Native950DivinationChronicles.active();}

 /** Rift option 4. */
 public static boolean checkPower(Player p,WorldObject rift){
  if(p==null||!isRift(rift))return false;
  Native950DivinationSkills15.checkPower(p,riftPowerPercent(rift)); // SKILLS15 divination: Transcript:Energy rift "Check power" box
  return true;
 }
 /** Rift option 5: the cumulative memory counter the Guthixian Cache entry uses on retail. */
 public static final int CACHE_MEMORY_TARGET=800;
 public static boolean progress(Player p,WorldObject rift){
  if(p==null||!isRift(rift))return false;
  // SKILLS15 divination: Transcript:Energy rift "Progress" - the pale colony answers "Nothing interesting happens."; every
  // other rift's Progress belongs to the Guthixian Cache module (Native950DndGuthixianCache.riftOption).
  if(rift.getId()==87306){p.sendMessage("Nothing interesting happens.");return true;}
  Native950DivinationSkills15.progress(p,Native950DndGuthixianCache.counter(p),CACHE_MEMORY_TARGET,35);
  return true;
 }
 /** Spawns the colony's enriched wisp beside the rift, with the retail two-minute idle life. */
 public static final long ENRICHED_WISP_LIFE_MS=120000L;
 private static final Map<NPC,Long> ENRICHED_WISPS=new WeakHashMap<>();
 static synchronized void sweepEnrichedWisps(){
  for(Iterator<Map.Entry<NPC,Long>> it=ENRICHED_WISPS.entrySet().iterator();it.hasNext();){
   Map.Entry<NPC,Long> e=it.next();NPC npc=e.getKey();
   if(npc==null||npc.hasFinished()){it.remove();continue;}
   if(now()<e.getValue())continue;
   // A wisp that somebody activated has become a spring and lives on its own spring timer.
   if(SPRINGS.containsKey(npc)){it.remove();continue;}
   World.removeNative950Npc(npc);it.remove();
  }
 }
 public static synchronized int activeEnrichedWisps(){sweepEnrichedWisps();return ENRICHED_WISPS.size();}
 static synchronized NPC overflowRift(Player p,WorldObject rift){
  sweepEnrichedWisps();
  // Memory Overflow: a 10-minute buff "to all players near the rift"; overloading again resets the timer.
  for(Player near:World.getPlayers())
   if(near!=null&&near.isNative950()&&!near.hasFinished()&&near.getPlane()==rift.getPlane()
     &&Math.abs(near.getX()-rift.getX())<=Native950DivinationBoosts.OVERFLOW_RADIUS&&Math.abs(near.getY()-rift.getY())<=Native950DivinationBoosts.OVERFLOW_RADIUS){
    Native950DivinationBoosts.grantOverflow(near);near.sendMessage("You feel the rift's Memory Overflow.");
   }
  Colony colony=null;
  for(Colony candidate:COLONIES)if(candidate.riftX==rift.getX()&&candidate.riftY==rift.getY())colony=candidate;
  if(colony==null||!colony.tier.hasEnriched()){p.sendMessage("The rift overflows with energy.");return null;}
  for(NPC existing:ENRICHED_WISPS.keySet())
   if(existing!=null&&!existing.hasFinished()&&existing.getId()==colony.tier.getEnrichedNpcId()){
    // Re-empowering while one is alive spawns nothing (RS3 wiki: Chronicle fragment).
    p.sendMessage("The rift overflows with energy, refreshing the enriched wisp already nearby.");
    ENRICHED_WISPS.put(existing,now()+ENRICHED_WISP_LIFE_MS);return existing;
   }
  int id=colony.tier.getEnrichedNpcId();
  if(!npcPinned(id))return null;
  com.rs.cache.loaders.NPCDefinitions d=com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id);
  if(d==null||d.size<1||d.size>255)return null;
  NPC wisp=NPC.createNative950(id,new WorldTile(colony.standX,colony.standY,0),d.size);
  World.addNative950Npc(wisp);
  try{World.updateEntityRegion(wisp);if((d.movementCapabilities&NPC.NORMAL_WALK)!=0)wisp.setNative950Wander(Native950World.DATA_WANDER_RADIUS);}
  catch(RuntimeException failure){World.removeNative950Npc(wisp);throw failure;}
  ENRICHED_WISPS.put(wisp,now()+ENRICHED_WISP_LIFE_MS);
  p.sendMessage("The rift overflows with energy and an enriched "+colony.key()+" wisp appears!");
  return wisp;
 }
 /**
  * SKILLS11P2: Wisp Herder (Sheep engram) - "Converting memories has a small chance to spawn an additional wisp"
  * (Template:Engram benefits and charging). APPROX (wiki silent on the chance and the wisp's life): 1 in 50 per converted
  * memory, the colony's ordinary wisp beside the rift, retired after the enriched wisp's two idle minutes unless harvested.
  */
 public static final int WISP_HERDER_ODDS=50;
 static java.util.function.IntUnaryOperator herderRoll=n->ThreadLocalRandom.current().nextInt(n);
 static synchronized NPC herdWisp(Player p,WorldObject rift){
  if(p==null||rift==null||!Native950DivinationMemorial.active(p,Native950DivinationMemorial.Engram.SHEEP)||herderRoll.applyAsInt(WISP_HERDER_ODDS)!=0)return null;
  Colony colony=null;
  for(Colony candidate:COLONIES)if(candidate.riftX==rift.getX()&&candidate.riftY==rift.getY())colony=candidate;
  if(colony==null||!npcPinned(colony.tier.getNpcId()))return null;
  com.rs.cache.loaders.NPCDefinitions d=com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(colony.tier.getNpcId());
  if(d==null||d.size<1||d.size>255)return null;
  NPC wisp=NPC.createNative950(colony.tier.getNpcId(),new WorldTile(colony.standX,colony.standY,0),d.size);
  World.addNative950Npc(wisp);
  try{World.updateEntityRegion(wisp);if((d.movementCapabilities&NPC.NORMAL_WALK)!=0)wisp.setNative950Wander(Native950World.DATA_WANDER_RADIUS);}
  catch(RuntimeException failure){World.removeNative950Npc(wisp);throw failure;}
  ENRICHED_WISPS.put(wisp,now()+ENRICHED_WISP_LIFE_MS);
  p.sendMessage("Your Wisp Herder effect draws an additional wisp to the colony.");
  return wisp;
 }
 public static boolean startConvert(Player p,WorldObject rift,int option){return p!=null&&option==1&&startConvert(p,rift,Native950DivinationConversionUi.mode(p));}
 public static boolean startConvert(Player p,WorldObject rift,ConvertMode mode){return p!=null&&p.isNative950()&&mode!=null&&isRift(rift)&&p.getActionManager().setAction(new DivinationConvert(rift,mode));}
 public static Native950ItemCatalog.Entry itemEntry(int id){
  if(Native950DivinationChronicles.elder(id)){Native950DivinationChronicles.verify();com.rs.cache.loaders.ItemDefinitions d=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);return new Native950ItemCatalog.Entry(id,d.name,d.isStackable(),d.inventoryOptions.clone());}
  if(id>=29313&&id<=29324||id==31312||id>=29384&&id<=29406)return Native950RunecraftingDivinationAssets.item(id);
  return Native950DivinationAssets.entry(id,id==CHRONICLE_FRAGMENT||id==ENHANCED_CHRONICLE_FRAGMENT);
 }
 /**
  * Backpack Offer-1 / Offer-All / Offer-X on a chronicle fragment. Retail pays the full rift rate
  * only once The World Wakes is complete; the paired quest197/definition361 stage250
  * controls that entitlement. Otherwise this pays May Stormbrewer's 75% rate.
  */
 public static boolean offerFragments(Player p,int slot,int id,String option){return Native950DivinationChronicles.offer(p,slot,id,option);}
 /** Every retail colony and its rift, verified by probe against the 950 map (reports/divination-fourthpass-probe.log section B). */
 public static final class Colony {
  public final WispInfo tier;public final int riftObjectId,riftX,riftY,standX,standY;
  Colony(WispInfo tier,int riftObjectId,int riftX,int riftY,int standX,int standY){this.tier=tier;this.riftObjectId=riftObjectId;this.riftX=riftX;this.riftY=riftY;this.standX=standX;this.standY=standY;}
  public WorldObject rift(){return new WorldObject(riftObjectId,10,0,riftX,riftY,0);}
  public WorldTile standing(){return new WorldTile(standX,standY,0);}
  public String key(){return tier.name().toLowerCase(Locale.ROOT);}
 }
 private static final List<Colony> COLONIES=Collections.unmodifiableList(Arrays.asList(
  // Standing tiles are free floor inside the engine's own one-tile reach ring around each rift
  // footprint (tools/DivinationColonyTileProbe.java), not the approximate tiles the audit listed.
  new Colony(WispInfo.PALE,87306,3120,3215,3122,3215),
  new Colony(WispInfo.FLICKERING,2571,3006,3401,3005,3402),
  new Colony(WispInfo.BRIGHT,2571,3302,3395,3304,3395),
  new Colony(WispInfo.GLOWING,2571,2734,3412,2736,3412),
  new Colony(WispInfo.SPARKLING,2571,2768,3598,2770,3598),
  new Colony(WispInfo.GLEAMING,2571,2889,3046,2891,3046),
  new Colony(WispInfo.VIBRANT,2571,2421,2863,2423,2863),
  new Colony(WispInfo.LUSTROUS,2571,3467,3538,3469,3538),
  new Colony(WispInfo.ELDER,66522,4273,6318,4279,6319),
  new Colony(WispInfo.BRILLIANT,2571,3404,3293,3406,3293),
  new Colony(WispInfo.RADIANT,2571,3804,3551,3806,3551),
  new Colony(WispInfo.LUMINOUS,2571,3314,2657,3316,2657),
  new Colony(WispInfo.INCANDESCENT,2571,2281,3047,2283,3047)));
 public static List<Colony> colonies(){return COLONIES;}
 public static Colony colony(String key){for(Colony c:COLONIES)if(c.key().equals(key))return c;return null;}

 /**
  * Elder Halls wisps. {@code data/npcs/spawns.json} is shared with every other skill and predates
  * the Elder tier, so this pass carries its own spawn table instead of editing it. Retail gates the
  * Elder Halls behind Fate of the Gods and the World Gate, neither of which this port models; the
  * wisps are placed unconditionally and that deviation is recorded in reports/divination.md.
  */
 private static final Set<Integer> POPULATED=new HashSet<>();
 public static synchronized void populateRegion(int region){
  if(region<0||region>65535||!POPULATED.add(region))return;
  Native950DivinationHall.populate(region); // SKILLS11 divination: Hall of Memories NPCs and clock
  Native950DivinationMemorial.populate(region); // SKILLS11P2 divination: Orla and the echo plinths at the Memorial to Guthix
  for(String[] row:Native950DivinationProducts.spawnRows()){
   int id,x,y,plane;
   try{id=Integer.parseInt(row[0].trim());x=Integer.parseInt(row[1].trim());y=Integer.parseInt(row[2].trim());plane=Integer.parseInt(row[3].trim());}
   catch(RuntimeException malformed){throw new IllegalStateException("Malformed Divination spawn row");}
   if(((x>>6)<<8|(y>>6))!=region)continue;
   if(!npcPinned(id))throw new IllegalStateException("Unverified Divination spawn npc "+id);
   com.rs.cache.loaders.NPCDefinitions d=com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id);
   if(d==null||d.size<1||d.size>255)continue;
   boolean already=false;
   for(NPC existing:World.getNPCs())if(existing!=null&&existing.getId()==id&&existing.getX()==x&&existing.getY()==y&&existing.getPlane()==plane){already=true;break;}
   if(already)continue;
   NPC npc=NPC.createNative950(id,new WorldTile(x,y,plane),d.size);
   World.addNative950Npc(npc);
   try{World.updateEntityRegion(npc);if((d.movementCapabilities&NPC.NORMAL_WALK)!=0)npc.setNative950Wander(Native950World.DATA_WANDER_RADIUS);}
   catch(RuntimeException failure){World.removeNative950Npc(npc);throw failure;}
  }
 }
 public static void verifyCacheBindings(){
  Native950RunecraftingDivinationAssets.verifyAll();Native950DivinationAssets.verifyAll();boonRecipes();
  for(WispInfo info:WispInfo.values())if(!supports(info))throw new IllegalStateException("Unverified Divination tier "+info);
  for(Colony colony:COLONIES)if(!isRift(colony.rift()))throw new IllegalStateException("Unverified energy rift at "+colony.key());
  for(int energy:Native950DivinationProducts.weaveEnergies())if(Native950DivinationProducts.forEnergy(energy).isEmpty())throw new IllegalStateException("Empty Divination weave grid "+energy);
 }
 public static List<Native950ProductionMenu.Choice> conversionChoices(final Player p,final WorldObject rift){
  if(p==null||!isRift(rift)||!Native950Mining.current(rift)||!Native950Mining.inReach(p,rift))return Collections.emptyList();
  List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
  // Retail rift Configure names (RS3 wiki: Divination#Converting).
  choices.add(new Native950ProductionMenu.Choice("Memories to Experience",(Runnable)()->startConvert(p,rift,ConvertMode.CONVERT_TO_XP)));
  choices.add(new Native950ProductionMenu.Choice("Memories and Energy to Experience",(Runnable)()->startConvert(p,rift,ConvertMode.CONVERT_TO_MORE_XP)));
  choices.add(new Native950ProductionMenu.Choice("Memories to Energy",(Runnable)()->startConvert(p,rift,ConvertMode.CONVERT_TO_ENERGY)));
  return choices;
 }
 public static List<Native950ItemCatalog.Entry> itemEntries(){
  Map<Integer,Native950ItemCatalog.Entry> items=new LinkedHashMap<>();for(WispInfo info:WispInfo.values())for(int id:new int[]{info.getEnergyId(),info.getMemoryId(),info.getEnrichedMemoryId()}){
   Native950ItemCatalog.Entry item=itemEntry(id);if(item!=null)items.put(id,item);
  }
  // Every weave product, every weave ingredient and every alternative, so the grid's outputs are holdable.
  for(int id:Native950DivinationProducts.allItems()){Native950ItemCatalog.Entry item=itemEntry(id);if(item!=null)items.putIfAbsent(id,item);}
  for(Native950Production.Recipe recipe:weaveRecipes()){
   for(Item consumed:recipe.consumed()){Native950ItemCatalog.Entry item=itemEntry(consumed.getId());if(item!=null)items.putIfAbsent(consumed.getId(),item);}
   for(Item produced:recipe.produced()){Native950ItemCatalog.Entry item=itemEntry(produced.getId());if(item!=null)items.putIfAbsent(produced.getId(),item);}
  }
  for(int id:new int[]{31312,31325,31326,31327,29293,51489,31056,51488}){Native950ItemCatalog.Entry item=itemEntry(id);if(item!=null)items.putIfAbsent(id,item);}
  return Collections.unmodifiableList(new ArrayList<>(items.values()));
 }
 /** Every weave row across the thirteen tier grids, in grid order. */
 public static List<Native950Production.Recipe> weaveRecipes(){
  List<Native950Production.Recipe> all=new ArrayList<>();
  for(int energy:Native950DivinationProducts.weaveEnergies())all.addAll(Native950DivinationProducts.forEnergy(energy));
  return Collections.unmodifiableList(all);
 }
 static boolean npcReach(Player p,NPC npc){
  if(npc.getIndex()<1||World.getNPCs().get(npc.getIndex())!=npc||npc.hasFinished()||npc.isDead()||npc.isCantInteract()||npc.getPlane()!=p.getPlane())return false;
  int size=npc.getSize(),x=p.getX(),y=p.getY();
  if(x<npc.getX()-1||x>npc.getX()+size||y<npc.getY()-1||y>npc.getY()+size||x>=npc.getX()&&x<npc.getX()+size&&y>=npc.getY()&&y<npc.getY()+size)return false;
  int route=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,x,y,p.getPlane(),p.getSize(),new EntityStrategy(npc),false);
  return route==0&&!RouteFinder.lastIsAlternative();
 }
 public static final class HarvestJourney {
  final NPC npc;final WispInfo info;final WorldTile npcTile;int npcId;WorldTile origin;Object controller;boolean stopped;int animationDelay;HarvestPause pause;
  public HarvestJourney(NPC npc,WispInfo info){this.npc=npc;this.info=info;this.npcTile=npc==null?null:new WorldTile(npc);npcId=npc==null?-1:npc.getId();}
  public boolean start(Player p){
   origin=new WorldTile(p);controller=p.getControlerManager().getControler();
   if(p.getNextWalkDirection()!=-1||p.hasTeleported()||!environment(p)){
    p.sendMessage("You cannot harvest that wisp from here. Move beside it and try again.");return false;
   }
   if(!valid(p))return false;
   // Left-clicking the wisp turns it into the matching spring, which is what is actually harvested.
   if(!activateSpring(npc,info,p)){p.sendMessage("That wisp has faded away.");return false;}
   Native950DivinationSkills15.springBar(npc); // SKILLS15 divination: the spring's blue time bar
   npcId=npc.getId();
   if(!valid(p))return false;
   pause=pauseHarvestWander(npc);
   try{animate(p);return true;}catch(RuntimeException failure){releasePause();throw failure;}
  }
  private void releasePause(){HarvestPause owned=pause;pause=null;releaseHarvestWander(npc,owned);}
  public boolean process(Player p){if(!valid(p))return false;if(--animationDelay<=0)animate(p);return true;}
  private boolean environment(Player p){
   return !stopped&&controller==p.getControlerManager().getControler()&&!Native950Thieving.underCombat(p)&&Native950Runecrafting.stationary(p)&&origin!=null&&p.matches(origin)&&npc!=null&&npc.getId()==npcId&&npc.matches(npcTile)&&definition(npc,1)==info&&(npcReach(p,npc)||Native950DivinationSkills15.dowserReach(p,npc,1)); // SKILLS15 divination: memory dowser reach
  }
  private boolean valid(Player p){
   if(!environment(p))return false;
   if(p.getSkills().getLevel(Skills.DIVINATION)<info.getLevel()){p.sendMessage("You need a Divination level of "+info.getLevel()+" to harvest here.");return false;}
   // Worst case for backpack space: the most energy this level can roll plus two enriched memories.
   int level=p.getSkills().getLevel(Skills.DIVINATION);
   if(!Native950Skilling.canGiveItems(p,new Item[]{new Item(info.getEnergyId(),DivinationHarvest.maximumEnergyAmount(level)),new Item(info.getMemoryId(),1)})){
    p.sendMessage("Your backpack has no room for more memories and energy. Bank some items or convert your memories, then try again.");return false;}
   return true;
  }
  /** Enriched wisps and springs add a flat +100% critical chance (RS3 wiki Divination#Critical chance). */
  private boolean enrichedTarget(){return info.hasEnriched()&&(npcId==info.getEnrichedNpcId()||npcId==info.getEnrichedSpringNpcId());}
  public int harvest(Player p){
   if(!valid(p))return -1;int level=p.getSkills().getLevel(Skills.DIVINATION);
   // SKILLS15 divination: skillchompas, fading memory, Divination scrimshaws and the memory dowser (Native950DivinationSkills15).
   Native950DivinationSkills15.Harvest kit=Native950DivinationSkills15.begin(p);
   // SKILLS15: the success chance is a double (APPROX base + the published 2026 rebalance deltas, DivinationHarvest).
   boolean memory=harvestRoll.getAsDouble()*100<DivinationHarvest.ordinaryMemoryChance(level,info);
   boolean enrichedTarget=enrichedTarget();
   // Memory Overflow "+10% critical chance"; divination outfits' 5% (elder 7%) chance of +100% (Native950DivinationBoosts);
   // SKILLS15: skillchompa +3/6/10/15/22.5% and fading memory +20% (Divination#Critical chance and enriched memories).
   double crit=info.hasEnriched()?DivinationHarvest.ordinaryEnrichedChance(level,info)+(enrichedTarget?100:0)
     +(Native950DivinationBoosts.overflow(p)?10:0)
     +(ThreadLocalRandom.current().nextInt(100)<Native950DivinationBoosts.outfitProcPercent(p)?100:0)+kit.critBonus():0;
   int enriched=memory?DivinationHarvest.enrichedMemories(crit,harvestRoll.getAsDouble()):0;
   if(memory&&info.hasEnriched()&&Native950LeagueRelics.divineDruid(p))enriched=Math.max(1,enriched);
   int memories=memory?Math.max(1,enriched):0;
   // SKILLS15: memory dowser within 2 squares of a rift: "+15% chance to receive double memories" (Memory dowser#Effect).
   if(memory&&kit.dowserRift&&Native950DivinationSkills15.rolls.applyAsInt(100)<15)memories*=2;
   int energy=DivinationHarvest.ordinaryEnergyAmount(level,ThreadLocalRandom.current().nextDouble());
   // Elder divination outfit: "5% chance of gathering five times the energy while harvesting wisps".
   if(Native950DivinationBoosts.fiveTimesEnergy(p,ThreadLocalRandom.current().nextInt(100))&&Native950Skilling.canGiveItems(p,new Item[]{new Item(info.getEnergyId(),energy*5)}))energy*=5;
   // SKILLS15: energy-gathering scrimshaw "15% (20%) chance to double the divine energy ... even if a memory is not obtained".
   if(kit.energyPercent>0&&Native950DivinationSkills15.rolls.applyAsInt(100)<kit.energyPercent&&Native950Skilling.canGiveItems(p,new Item[]{new Item(info.getEnergyId(),energy*2)}))energy*=2;
   // SKILLS15: memory-crushing scrimshaw "15% (20%) chance to instantly convert memories"; with the dowser converting at the
   // rift it "will provide no additional experience" (Superior memory-crushing scrimshaw).
   // Summoning-owned familiar hooks (Native950DivinationSkills15 entry points; inert until that pass wires them).
   int familiarEnergy=Native950DivinationSkills15.familiarEnergyMultiplier.applyAsInt(p);if(familiarEnergy>1&&Native950Skilling.canGiveItems(p,new Item[]{new Item(info.getEnergyId(),energy*familiarEnergy)}))energy*=familiarEnergy;
   if(Native950DivinationSkills15.familiarDuplicates.test(p)){energy*=2;if(memory)memories*=2;}
   boolean crushed=memory&&!kit.dowserRift&&kit.crushPercent>0&&Native950DivinationSkills15.rolls.applyAsInt(100)<kit.crushPercent;
   boolean familiarConverted=memory&&!crushed&&!kit.dowserRift&&Native950DivinationSkills15.familiarConverts.test(p);
   boolean converted=memory&&(crushed||kit.dowserRift||familiarConverted);
   List<Item> outputs=new ArrayList<>();if(!Native950DivinationSkills15.vacuumTakesEnergy.test(p,new Item(info.getEnergyId(),energy)))outputs.add(new Item(info.getEnergyId(),energy)); // Invention-owned vacuum hook (inert)
   if(memory&&!converted)outputs.add(new Item(enriched>0?info.getEnrichedMemoryId():info.getMemoryId(),memories));
   if(!Native950Skilling.canGiveItems(p,outputs.toArray(new Item[0]))&&memories>1&&!converted){
    // A crit above 200% (or a doubled memory) cannot be paid for in one go if the backpack is nearly full: pay one.
    memories=1;outputs.set(outputs.size()-1,new Item(enriched>0?info.getEnrichedMemoryId():info.getMemoryId(),1));
   }
   if(!Native950Skilling.giveItems(p,outputs.toArray(new Item[0])))return -1;
   if(info==WispInfo.RADIANT)Native950LeaguesGlobal.radiant(p,energy);
   if(info==WispInfo.INCANDESCENT)Native950LeaguesGlobal.incandescent(p,energy);
   if(info==WispInfo.SPARKLING)Native950LeaguesGlobal.sparkling(p,energy);
   if(memory){Native950AchievementEvents.mark(p,2519,0);if(enriched>0)Native950AchievementEvents.mark(p,2522,0);}
   if(memory&&info==WispInfo.PALE)Native950Leagues.harvestedPaleMemory(p,memories);
   if(memory)Native950LeaguesGlobal.memory(p);
   if(memory)Native950LeagueRelics.druidGather(p);
   double harvestXp=info.getHarvestXp()*(memory&&enriched>0?2:1);
   // SKILLS15: skillchompa "+10% on every successful experience-yielding action, and ... 5% of a successful action each
   // time an action is attempted unsuccessfully" (a harvest that yields no memory), one consumed per experience grant.
   if(kit.chompa!=null)harvestXp*=memory?1.1:1.05;
   p.getSkills().addXp(Skills.DIVINATION,Native950DivinationBoosts.experience(p,harvestXp));Native950Urns.fill(p,Skills.DIVINATION,info.getLevel(),harvestXp);
   // SKILLS15: Skilling pets "T is the amount of game ticks taken per action" - a harvest every 3 ticks (Divination#Harvesting).
   Native950SkillingPets.timed(p,Skills.DIVINATION,3);
   p.setNextGraphics(new Graphics(memory&&enriched>0?4236:4235));if(memory)for(int i=0;i<memories;i++)p.addMemoriesCollected();
   if(kit.chompa!=null&&Native950DivinationSkills15.consume(p,kit.chompa)){
    // INFERRED (legacy 910 binding, see Native950DivinationSkills15.CHOMPA_SEQ): the chompa harvest sequence and its spring burst.
    p.setNextAnimation(new Animation(Native950DivinationSkills15.CHOMPA_SEQ));animationDelay=1;npc.setNextGraphics(new Graphics(Native950DivinationSkills15.CHOMPA_SPOT));
   }
   // Fading memory: "A charge is used up for each memory gathered."
   if(memory&&kit.fading!=null)Native950DivinationSkills15.useFading(p,kit.fading,memories);
   if(crushed){
    MemoryInfo regular=MemoryInfo.values()[info.ordinal()];
    double crush=DivinationConvert.ordinaryXp(regular,false,ConvertMode.CONVERT_TO_XP,false,boon(p,regular.ordinal()))*memories;
    p.sendMessage("<col=04fbfa>Your scrimshaw allows you to crush the memory.</col>");
    Native950Urns.fill(p,Skills.DIVINATION,regular.getLevel(),crush);p.getSkills().addXp(Skills.DIVINATION,Native950DivinationBoosts.experience(p,crush));
   }else if(converted)Native950DivinationSkills15.autoConvert(p,info,enriched>0,memories);
   Native950DivinationSkills15.springBar(npc);
   if(chronicleRoll.applyAsInt(Native950DivinationHall.chronicleOdds(p,CHRONICLE_SPAWN_ODDS))==0&&(info==WispInfo.ELDER||!Native950DivinationMemorial.harmonyReplacesChronicle(p)))spawnChronicle(p,info==WispInfo.ELDER); // SKILLS11: Juna bot perk; SKILLS11P2: Harmony of Naragun
   return 3;
  }
  void animate(Player p){p.setNextAnimation(new Animation(21231));p.setNextFaceEntity(npc);animationDelay=Native950Mining.animationDelay(21231);}
  public void stop(Player p){stopped=true;releasePause();p.setNextAnimation(new Animation(-1));p.setNextFaceEntity(null);}
 }
 public static final class ConvertJourney {
  final WorldObject rift;final ConvertMode mode;WorldObject actualRift;WorldTile origin;Object controller;MemoryInfo info;boolean enriched,stopped,busy;
  public ConvertJourney(WorldObject rift,ConvertMode mode){this.rift=rift;this.mode=mode;}
  public boolean start(Player p){actualRift=World.getObjectWithType(rift,rift.getType());origin=new WorldTile(p);controller=p.getControlerManager().getControler();if(!Native950DivinationSkills15.hasMemories(p)){Native950DivinationSkills15.noMemories(p);return false;}if(p.getNextWalkDirection()!=-1||p.hasTeleported()||!process(p))return false; /* SKILLS15 divination: Transcript:Energy rift "Without memories" */p.setNextFaceWorldTile(rift);return true;}
  public boolean process(Player p){
   if(stopped||controller!=p.getControlerManager().getControler()||Native950Thieving.underCombat(p)||!Native950Runecrafting.stationary(p)||origin==null||!p.matches(origin)||!isRift(rift)||!Native950Mining.current(rift)||actualRift==null||World.getObjectWithType(rift,rift.getType())!=actualRift||!Native950Mining.inReach(p,rift))return false;
   // Enhanced experience takes enriched memories first; every other mode takes normal memories in
   // backpack order regardless of tier, then enriched (RS3 wiki: Energy rift, Divination#Converting).
   if(mode==ConvertMode.CONVERT_TO_MORE_XP){
    for(MemoryInfo candidate:MemoryInfo.values())if(candidate.hasEnriched()&&select(p,candidate,true))return true;
    return selectByBackpackOrder(p,false);
   }
   if(selectByBackpackOrder(p,false))return true;
   return selectByBackpackOrder(p,true);
  }
  /** Walks the backpack slots in order and takes the first memory of the requested kind. */
  boolean selectByBackpackOrder(Player p,boolean enrichedOnly){
   for(int slot=0;slot<28;slot++){
    Item item=p.getInventory().getItem(slot);if(item==null)continue;
    for(MemoryInfo candidate:MemoryInfo.values()){
     if(enrichedOnly&&!candidate.hasEnriched())continue;
     int id=enrichedOnly?candidate.getEnrichedMemoryId():candidate.getMemoryId();
     if(item.getId()!=id)continue;
     if(select(p,candidate,enrichedOnly))return true;
    }
   }
   return false;
  }
  boolean select(Player p,MemoryInfo candidate,boolean enriched){
   int id=enriched?candidate.getEnrichedMemoryId():candidate.getMemoryId();
   // Rifts have no level requirement: memories gathered with a boost remain convertible after it expires.
   if(itemEntry(id)==null||!p.getInventory().containsItem(id,1))return false;
   info=candidate;this.enriched=enriched;return true;
  }
  public int convert(Player p){
   if(busy)return 0;
   final Object action=p.getActionManager().getAction();
   if(!process(p))return action==p.getActionManager().getAction()?-1:0;
   Native950DivinationCacheBoost.Offer boost=Native950DivinationCacheBoost.prepare(p,1,true);
   boolean all=boost.saved(1)||Native950ArchaeologyRelicEffects.divineConversion(p);
   busy=true;int enrichedCount=0,normalCount=0;boolean anyPaid=false;try{
    for(int converted=0;converted<28;converted++){
     if(p.getActionManager().getAction()!=action||!process(p))return p.getActionManager().getAction()==action?-1:0;
     final MemoryInfo selected=info;final boolean selectedEnriched=enriched;
     final int selectedLevel=p.getSkills().getLevel(Skills.DIVINATION);final boolean selectedBoon=boon(p,selected.ordinal()),selectedOverflow=Native950DivinationBoosts.overflow(p),selectedCres=Native950DivinationHall.cresPerk(p);
     boolean more=mode==ConvertMode.CONVERT_TO_MORE_XP;int cost=enriched?10:5;if(Native950LeagueRelics.divineDruid(p))cost=Math.max(1,cost/2);
     boolean paid=more&&p.getInventory().containsItem(info.getEnergyId(),cost);
     List<Item> inputs=new ArrayList<>();inputs.add(new Item(enriched?info.getEnrichedMemoryId():info.getMemoryId(),1));if(paid)inputs.add(new Item(info.getEnergyId(),cost));
     Item[] outputs=new Item[0];
     if(mode==ConvertMode.CONVERT_TO_ENERGY){double rate=DivinationConvert.ordinaryEnergyRate(info,p.getSkills().getLevel(Skills.DIVINATION),enriched,boon(p,info.ordinal()));int amount=(int)rate+(ThreadLocalRandom.current().nextDouble()<rate-(int)rate?1:0)+(Native950DivinationBoosts.overflow(p)?1:0)+(Native950DivinationHall.cresPerk(p)?1:0);outputs=new Item[]{new Item(info.getEnergyId(),Math.max(1,amount))};}
     if(!Native950QuestExchange.exchange(p,inputs.toArray(new Item[0]),outputs,()->0,
        ()->p.getActionManager().getAction()==action&&boost.current(p,1)&&process(p)&&info==selected&&enriched==selectedEnriched
          &&p.getSkills().getLevel(Skills.DIVINATION)==selectedLevel&&boon(p,selected.ordinal())==selectedBoon
          &&Native950DivinationBoosts.overflow(p)==selectedOverflow&&Native950DivinationHall.cresPerk(p)==selectedCres,()->{})){
      if(p.getActionManager().getAction()==action)p.sendMessage("Your memories, rift or backpack have changed.");
      return p.getActionManager().getAction()==action?-1:0;
     }
     double convertXp=DivinationConvert.ordinaryXp(selected,selectedEnriched,mode,paid,boon(p,selected.ordinal()));
     Native950AchievementEvents.mark(p,mode==ConvertMode.CONVERT_TO_ENERGY?2524:paid?2525:2523,0);
     Native950LeaguesDraynor.converted(p,selected,mode);
     Native950LeaguesVarrock.converted(p,selected);
     Native950LeaguesKaramja.converted(p,selected,mode);
     Native950Urns.fill(p,Skills.DIVINATION,selected.getLevel(),convertXp);
     if(mode!=ConvertMode.CONVERT_TO_ENERGY&&Native950DivinationBoosts.overflow(p))convertXp*=1.05;
     convertXp=Native950DivinationSkills15.fadingConversion(p,selectedEnriched,1,mode,convertXp,Native950DivinationChronicles.elderRift(rift)); // SKILLS15 divination: fading memory +25%
     if(selectedEnriched)enrichedCount++;else normalCount++;anyPaid|=paid;
     // SKILLS15 divination: Transcript:Energy rift "With memories" - one line per memory (the Cache boost reports counts below).
     if(!all)p.sendMessage(mode==ConvertMode.CONVERT_TO_ENERGY?"You convert the memory into energy.":paid?"You convert the memory and energy into an enhanced amount of experience.":"You convert the memory into experience.");
     p.getSkills().addXp(Skills.DIVINATION,Native950DivinationBoosts.experience(p,convertXp));Native950SkillingPets.timed(p,Skills.DIVINATION,2);
     Native950LeagueRelics.druidConvert(p);
     herdWisp(p,rift);Native950DndHooks.memoryConverted(p,rift);
     if(!all||!process(p))break;
    }
    if(p.getActionManager().getAction()!=action)return 0;
    if(all&&enrichedCount+normalCount>0){ // SKILLS15 divination: "If Guthix cache boosts are active and apply to the remainder of the inventory"
     if(mode==ConvertMode.CONVERT_TO_MORE_XP&&anyPaid)p.sendMessage("You convert "+(enrichedCount+normalCount)+" memories and some energy into an enhanced amount of experience.");
     else{String into=mode==ConvertMode.CONVERT_TO_ENERGY?"energy.":"experience.";p.sendMessage("You convert "+enrichedCount+" memories into "+into);p.sendMessage("You convert "+normalCount+" memories into "+into);}
    }
    // The Wiki describes a distinct Cache proc animation; its current cache binding is unproven.
    boolean energy=mode==ConvertMode.CONVERT_TO_ENERGY;p.setNextAnimation(new Animation(energy?21232:21234));p.setNextGraphics(new Graphics(energy?4239:4240));return 1;
   }finally{busy=false;}
  }
  public void stop(Player p){stopped=true;p.setNextAnimation(new Animation(-1));}
 }
}
