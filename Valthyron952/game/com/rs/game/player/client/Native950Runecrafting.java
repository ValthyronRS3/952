package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.RuneCrafting;
import java.util.*;
/**
 * Altar crafting with the original 910 level, XP and rune-multiplier policy.
 *
 * Fifteen ordinary altars: the thirteen third-pass rows plus the Time altar (level 100, 15.5 XP)
 * and the Ourania altar, whose random single-rune output lives in Native950RunecraftingOurania.
 * Soul runes are not crafted here - they need the charger, see Native950RunecraftingSoul.
 *
 * "They will then craft all the essence in their inventory, pouches, ethereal body, and essence
 * stored into their familiar into runes" (RS3 wiki, Runecrafting -> Crafting runes): a craft draws
 * the backpack first and then the runecrafting pouches, in one transaction.
 */
public final class Native950Runecrafting {
 private Native950Runecrafting(){}
 private static final int[] NONE={};
 public static final int CRAFT_SEQUENCE=791, CRAFT_GRAPHIC=186;
 public enum Altar {
  AIR(2478,"Air altar",556,1,false,RuneCrafting.AIR_RUNE_MULTIPLIERS), MIND(2479,"Mind altar",558,1,false,RuneCrafting.MIND_RUNE_MULTIPLIERS),
  WATER(2480,"Water altar",555,5,false,RuneCrafting.WATER_RUNE_MULTIPLIERS), EARTH(2481,"Earth altar",557,9,false,RuneCrafting.EARTH_RUNE_MULTIPLIERS),
  FIRE(2482,"Fire altar",554,14,false,RuneCrafting.FIRE_RUNE_MULTIPLIERS), BODY(2483,"Body altar",559,20,false,RuneCrafting.BODY_RUNE_MULTIPLIERS),
  COSMIC(2484,"Cosmic altar",564,27,true,RuneCrafting.COSMIC_RUNE_MULTIPLIERS), CHAOS(2487,"Chaos altar",562,35,true,RuneCrafting.CHAOS_RUNE_MULTIPLIERS),
  ASTRAL(17010,"Astral altar",9075,40,true,RuneCrafting.ASTRAL_RUNE_MULTIPLIERS), NATURE(2486,"Nature altar",561,44,true,RuneCrafting.NATURE_RUNE_MULTIPLIERS),
  LAW(2485,"Law altar",563,54,true,RuneCrafting.LAW_RUNE_MULTIPLIERS), DEATH(2488,"Death altar",560,65,true,RuneCrafting.DEATH_RUNE_MULTIPLIERS),
  BLOOD(30624,"Blood altar",565,77,true,RuneCrafting.BLOOD_RUNE_MULTIPLIERS),
  // Time runes: level 100, 15.5 XP, pure essence. The published 2x multiplier sits at level 198,
  // far above the level 110 cap, so this altar never multiplies.
  TIME(132584,"Time altar",58450,100,true,NONE),
  // Ourania: no talisman, no level requirement, one random rune per pure essence, 1.5x XP.
  OURANIA(Native950RunecraftingOurania.ALTAR,"Runecrafting altar",-1,1,true,NONE);
  public final int objectId,rune,level; public final boolean pureOnly; public final String cacheName; private final int[] multipliers;
  Altar(int id,String cacheName,int rune,int level,boolean pure,int[] multiples){objectId=id;this.cacheName=cacheName;this.rune=rune;this.level=level;pureOnly=pure;multipliers=multiples.clone();}
  /** True when the altar picks its own rune per essence instead of crafting a fixed one. */
  public boolean randomOutput(){return rune<0;}
  public double xp(){return randomOutput()?0:RuneCrafting.getStandardAltarExperience(rune);}
  public int output(int essence,int level){return randomOutput()?essence:RuneCrafting.getRuneOutput(essence,level,this.level,multipliers);}
  public int[] multipliers(){return multipliers.clone();}
 }
 /** Either fourth-pass pin file may vouch for an identity; both hash against the same cache. */
 static boolean verifiedObject(int id){
  return Native950RunecraftingDivinationAssets.verified("object",id)||Native950RunecraftingAssets.verified("object",id)||Native950RunecraftingWikiPassAssets.verified("object",id)||Native950RunecraftingSkills15Assets.verified("object",id); // SKILLS15 runecrafting pins
 }
 static boolean verifiedNpc(int id){
  return Native950RunecraftingDivinationAssets.verified("npc",id)||Native950RunecraftingAssets.verified("npc",id)||Native950RunecraftingSkills15Assets.verified("npc",id); // SKILLS15 runecrafting pins
 }
 static Native950ItemCatalog.Entry verifiedItem(int id){
  Native950ItemCatalog.Entry entry=Native950RunecraftingDivinationAssets.item(id);
  if(entry==null)entry=Native950RunecraftingAssets.item(id);
  if(entry==null)entry=Native950RunecraftingWikiPassAssets.item(id);
  return entry!=null?entry:Native950RunecraftingSkills15Assets.item(id); // SKILLS15 runecrafting pins
 }
 static boolean verifiedEffects(){
  return (Native950RunecraftingDivinationAssets.verified("sequence",CRAFT_SEQUENCE)||Native950RunecraftingAssets.verified("sequence",CRAFT_SEQUENCE))
   &&(Native950RunecraftingDivinationAssets.verified("graphic",CRAFT_GRAPHIC)||Native950RunecraftingAssets.verified("graphic",CRAFT_GRAPHIC));
 }
 public static Altar definition(WorldObject object){
  if(object==null||object.getType()<0||object.getType()>22||!verifiedObject(object.getId()))return null;
  for(Altar altar:Altar.values())if(altar.objectId==object.getId()){
   com.rs.cache.loaders.ObjectDefinitions d=object.getDefinitions();
   if(!d.loaded||d.transforms!=null||!altar.cacheName.equals(d.name)||d.options==null||d.options.length<3||!"Craft runes".equals(d.options[2]))return null;
   if(!verifiedEffects()||verifiedItem(1436)==null||verifiedItem(7936)==null)return null;
   return altar.randomOutput()||verifiedItem(altar.rune)!=null?altar:null;
  }return null;
 }
 public static boolean isAltar(WorldObject object){return definition(object)!=null;}
 public static boolean handles(WorldObject object,int option){
  return ((option==1||option==3)&&(isAltar(object)||Native950RunecraftingSoul.isAltar(object)))
   ||Native950RunecraftingTravel.handles(object,option)
   ||Native950RunecraftingAbyss.handles(object,option)
   ||Native950RunecraftingSoul.handles(object,option)
   ||Native950RunecraftingNecrotic.handles(object,option)
   ||Native950RunecraftingTime.handles(object,option)||Native950RunecraftingGuild.handles(object,option)
   ||Native950Runespan.handles(object,option)
   ||Native950RunecraftingSkills15Abyss.handles(object,option); // SKILLS15 runecrafting: Abyss outer-ring obstacles
 }
 public static Native950ItemCatalog.Entry itemEntry(int id){
  if(id>=554&&id<=566||id==1436||id==7936||id==55667||id>=55337&&id<=55340||id==ARMADYL_RUNE||id==DUST_OF_ARMADYL||id==Native950RunecraftingProgress.SYNAPSE||id==Native950RunecraftingProgress.ILME_THREAD||id==Native950RunecraftingProgress.MAGICAL_THREAD||id>=58493&&id<=58526&&Native950RunecraftingWikiPassAssets.verified("item",id)||id>=12863&&id<=12865||id>=35351&&id<=35354||id==Native950RunecraftingProgress.RING_OF_IMBUING||id==Native950RunecraftingProgress.ELEMENTAL_ANIMA||id==Native950RunecraftingProgress.CATALYTIC_ANIMA||id==Native950RunecraftingProgress.NECROTIC_ANIMA||id==9075||id==58450||id==13655||(id>=4694&&id<=4699)
   ||id==Native950RunecraftingSkills15.EXALTED_ESSENCE||id==Native950RunecraftingSkills15Attuner.ITEM||id==Native950RunecraftingSkills15Hood.TOKEN||id>=13598&&id<=13611)return verifiedItem(id); // SKILLS15 runecrafting items
  if(Native950RunecraftingPouches.pouch(id)!=null)return verifiedItem(id);
  for(Native950RunecraftingTravel.Gateway g:Native950RunecraftingTravel.Gateway.values())
   if(id==g.talisman||id==g.tiara||id==g.staff)return verifiedItem(id);
  switch(id){
   case Native950RunecraftingTravel.OMNI_TALISMAN: case Native950RunecraftingTravel.OMNI_STAFF:
   case Native950RunecraftingTravel.ELEMENTAL_TALISMAN: case Native950RunecraftingTravel.WICKED_HOOD:
   case Native950RunecraftingTravel.BLANK_STAFF: case Native950RunecraftingTiaras.BLANK_TIARA:
   case Native950RunecraftingCombination.BINDING_NECKLACE: return verifiedItem(id);
   default: return null;
  }
 }
 public static void verifyCacheBindings(){
  Native950RunecraftingDivinationAssets.verifyAll();Native950RunecraftingAssets.verifyAll();Native950RunecraftingSkills15Assets.verifyAll();
  Native950RunecraftingTravel.verifyCacheBindings();Native950RunecraftingAbyss.verifyCacheBindings();
  Native950RunecraftingPouches.verifyCacheBindings();
  Native950RunecraftingTiaras.verifyCacheBindings();Native950RunecraftingCombination.verifyCacheBindings();
  Native950RunecraftingSoul.verifyCacheBindings();Native950RunecraftingOurania.verifyCacheBindings();
  Native950RunecraftingNecrotic.verifyCacheBindings();Native950Runespan.verifyCacheBindings();
  for(Altar altar:Altar.values())if(definition(new WorldObject(altar.objectId,10,0,3217,3258,0))!=altar)throw new IllegalStateException("Unverified altar "+altar.objectId);
 }
 public static List<Native950ItemCatalog.Entry> itemEntries(){
  Map<Integer,Native950ItemCatalog.Entry> list=new LinkedHashMap<>();
  for(int id:new int[]{1436,7936,55667,554,555,556,557,558,559,560,561,562,563,564,565,566,9075,58450,ARMADYL_RUNE,DUST_OF_ARMADYL,Native950RunecraftingProgress.SYNAPSE,Native950RunecraftingProgress.ILME_THREAD,Native950RunecraftingProgress.MAGICAL_THREAD,58493,58494,58496,58498,58499,58500,58501,58502,58504,58505,58507,58509,58510,58511,58512,58513,58515,58516,58518,58520,58521,58522,58523,58524,58526,12863,12864,12865,35351,35352,35353,35354,Native950RunecraftingProgress.RING_OF_IMBUING,Native950RunecraftingProgress.ELEMENTAL_ANIMA,Native950RunecraftingProgress.CATALYTIC_ANIMA,Native950RunecraftingProgress.NECROTIC_ANIMA,
    Native950RunecraftingSkills15.EXALTED_ESSENCE,Native950RunecraftingSkills15Attuner.ITEM,Native950RunecraftingSkills15Hood.TOKEN,13598,13599,13600,13601,13602,13603,13604,13605,13606,13607,13608,13609,13610,13611}){ // SKILLS15 runecrafting items
   Native950ItemCatalog.Entry item=verifiedItem(id);if(item!=null)list.put(id,item);
  }
  for(List<Native950ItemCatalog.Entry> extra:Arrays.asList(Native950RunecraftingTravel.itemEntries(),
    Native950RunecraftingPouches.itemEntries(),Native950RunecraftingTiaras.itemEntries(),
    Native950RunecraftingCombination.itemEntries(),Native950RunecraftingSoul.itemEntries(),
    Native950RunecraftingOurania.itemEntries(),Native950RunecraftingNecrotic.itemEntries(),Native950RunecraftingExpansive.itemEntries(),Native950RunecraftingMasterwork.itemEntries()))
   for(Native950ItemCatalog.Entry entry:extra)list.put(entry.id,entry);
  return Collections.unmodifiableList(new ArrayList<>(list.values()));
 }
 /**
  * Savvy runecrafting (RS3 wiki "Savvy runecrafting", 29 Sep 2025): an XP boost built into the base level for crafting
  * runes at altars, Ourania included, and not for necromantic runes, unstable essence or tiaras. Cumulative totals:
  * 25 +75%, 35 +150%, 60 +200%, 70 +250%, 95 +275%, 105 +300%. It replaced the old Abyss/demonic-skull XP boosts.
  */
 public static double savvyMultiplier(Player p){
  int level=p.getSkills().getLevelForXp(Skills.RUNECRAFTING);
  if(Native950RunecraftingSkills15Hood.wicked(p))return 1; // SKILLS15 runecrafting: the Wicked debuff (struct 52318) blocks Savvy runecrafting
  return 1+(level>=105?3.0:level>=95?2.75:level>=70?2.5:level>=60?2.0:level>=35?1.5:level>=25?0.75:0);
 }
 public static boolean start(Player player,WorldObject object){return start(player,object,1);}
 /** SKILLS15 runecrafting: binding-rod item XP follows Savvy runecrafting (wiki Savvy runecrafting: "increases ... item experience earned on the binding rod and crystal binding rod"). */
 static double rodXp(Player p,double baseXp){return baseXp*savvyMultiplier(p);}
 public static boolean start(Player player,WorldObject object,int option){
  if(Native950RunecraftingTravel.handles(object,option))return Native950RunecraftingTravel.enter(player,object);
  if(Native950RunecraftingAbyss.handles(object,option))return Native950RunecraftingAbyss.enter(player,object);
  if(Native950RunecraftingSoul.handles(object,option))return Native950RunecraftingSoul.start(player,object,option);
  if(Native950RunecraftingNecrotic.handles(object,option))return Native950RunecraftingNecrotic.start(player,object,option);
  if(Native950RunecraftingTime.handles(object,option))return Native950RunecraftingTime.start(player,object,option);
  if(Native950RunecraftingGuild.handles(object,option))return Native950RunecraftingGuild.start(player,object,option);
  if(Native950Runespan.handles(object,option))return Native950Runespan.start(player,object,option);
  if(Native950RunecraftingSkills15Abyss.handles(object,option))return Native950RunecraftingSkills15Abyss.start(player,object); // SKILLS15 runecrafting: Abyss outer ring
  if(Native950RunecraftingSoul.isAltar(object))return Native950RunecraftingSoul.craft(player,object);
  Altar altar=definition(object);if(player==null||!player.isNative950()||altar==null)return false;
  if(altar==Altar.AIR&&armadylEligible(player)){chooseAirOrArmadyl(player,object);return true;}
  return player.getActionManager().setAction(new Craft(object,altar,false));
 }
 /** Talisman, tiara, elemental rune or blank tiara used on an altar or on mysterious ruins. */
 public static boolean itemOnAltar(Player player,WorldObject object,int itemId){
  if(Native950DgRunecrafting.ingredient(object,itemId)){Native950DgRunecrafting.open(player,object,1,itemId);return true;}
  if(Native950RunecraftingTravel.isEntryItem(itemId,object))return Native950RunecraftingTravel.enterWithItem(player,object,itemId);
  if(Native950RunecraftingTiaras.isBindingItem(object,itemId))return Native950RunecraftingTiaras.bind(player,object,itemId);
  if(Native950RunecraftingMasterwork.handlesAltarItem(player,object,itemId))return Native950RunecraftingMasterwork.useOnAltar(player,object,itemId);
  Altar altar=definition(object);
  if(altar==null)return false;
  if(altar==Altar.OURANIA&&itemId==Native950RunecraftingProgress.SYNAPSE&&verifiedItem(itemId)!=null)return Native950RunecraftingOurania.useSynapse(player);
  if(Native950RunecraftingEternal.handlesItem(altar,itemId))return Native950RunecraftingEternal.use(player,object,altar,itemId);
  if(Native950RunecraftingExpansive.handlesItem(altar,itemId))return Native950RunecraftingExpansive.use(player,object,altar,itemId);
  if(Native950RunecraftingCombination.forItem(altar,itemId)!=null)return Native950RunecraftingCombination.craft(player,object,itemId);
  return false;
 }
 /** The backpack items that mean something when used on an altar or on mysterious ruins. */
 public static boolean isAltarItem(WorldObject object,int itemId){
  if(Native950DgRunecrafting.ingredient(object,itemId))return true;
  if(Native950RunecraftingTravel.isEntryItem(itemId,object))return true;
  if(Native950RunecraftingTiaras.isBindingItem(object,itemId))return true;
  if(Native950RunecraftingMasterwork.handlesAltarItem(null,object,itemId))return true;
  Altar altar=definition(object);
  if(altar==null)return false;
  return itemId==1436||itemId==7936||altar==Altar.OURANIA&&itemId==Native950RunecraftingProgress.SYNAPSE||Native950RunecraftingEternal.handlesItem(altar,itemId)||Native950RunecraftingExpansive.handlesItem(altar,itemId)||Native950RunecraftingCombination.forItem(altar,itemId)!=null;
 }
 /**
  * Armadyl runes (RS3 wiki "Armadyl rune", "Dust of Armadyl"): crafted at the air altar from pure essence and dust of
  * Armadyl, level 72, 10 XP per essence, the air-rune multiple table (7 at 72 .. 11 at 110), after Ritual of the Mahjarrat
  * (enforced once that quest is implemented). With dust carried the altar offers air or Armadyl runes, as the 910 port did.
  */
 public static final int ARMADYL_RUNE=21773,DUST_OF_ARMADYL=21774,RITUAL_OF_THE_MAHJARRAT=176;
 static boolean armadylEligible(Player p){
  return p.getInventory().containsItem(DUST_OF_ARMADYL,1)&&verifiedItem(DUST_OF_ARMADYL)!=null&&verifiedItem(ARMADYL_RUNE)!=null
   &&(!Native950QuestRegistry.implemented(RITUAL_OF_THE_MAHJARRAT)||Native950QuestRegistry.status(p,RITUAL_OF_THE_MAHJARRAT)==2);
 }
 private static void chooseAirOrArmadyl(Player p,WorldObject object){
  p.getDialogueManager().startDialogue(new com.rs.game.player.dialogue.Dialogue(){
   public void start(){sendOptionsDialogue("What would you like to craft?","Air runes","Armadyl runes","Cancel");}
   public void run(int face,int button){if(face!=1188)return;end();
    if(button==OPTION_1)p.getActionManager().setAction(new Craft(object,Altar.AIR,false));
    else if(button==OPTION_2)startArmadyl(p,object);}
   public void finish(){}});
 }
 static boolean startArmadyl(Player p,WorldObject object){
  if(definition(object)!=Altar.AIR||!armadylEligible(p))return false;
  if(p.getSkills().getLevel(Skills.RUNECRAFTING)<72){p.sendMessage("You need a Runecrafting level of 72 to craft Armadyl runes.");return false;}
  return p.getActionManager().setAction(new Craft(object,Altar.AIR,true));
 }
 static boolean stationary(Player p){return p.isActive()&&!p.isDead()&&!p.hasFinished()&&!p.isLocked()&&!p.hasWalkSteps()
  &&p.getNextWorldTile()==null&&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null;}
 private static final class Craft extends Action {
  final WorldObject altar;final Altar data;final boolean armadyl;WorldTile origin;Object controller;boolean completed,stopped;
  Craft(WorldObject altar,Altar data,boolean armadyl){this.altar=altar;this.data=data;this.armadyl=armadyl;}
  private boolean environment(Player p){return !stopped&&controller==p.getControlerManager().getControler()&&!Native950Thieving.underCombat(p)&&stationary(p)&&origin!=null&&p.matches(origin)&&Native950Mining.current(altar)&&Native950Mining.inReach(p,altar)&&definition(altar)==data;}
  private int bagPure(Player p){return p.getInventory().getAmountOf(7936);}
  private int bagNormal(Player p){return data.pureOnly||armadyl?0:p.getInventory().getAmountOf(1436);}
  private int pure(Player p){return bagPure(p)+Native950RunecraftingPouches.available(p,7936)+Native950RunecraftingSkills15Ethereal.available(p,7936);} // SKILLS15 runecrafting: + ethereal body
  private int normal(Player p){return data.pureOnly||armadyl?0:bagNormal(p)+Native950RunecraftingPouches.available(p,1436)+Native950RunecraftingSkills15Ethereal.available(p,1436);}
  private int dust(Player p){return armadyl?p.getInventory().getAmountOf(DUST_OF_ARMADYL):Integer.MAX_VALUE;}
  private int level(){return armadyl?72:data.level;}
  // SKILLS15 runecrafting: exalted essence (65 Runecrafting, one essence per 3 ticks) follows the ordinary essence in the same action.
  private int exalted(Player p){return armadyl||!Native950RunecraftingSkills15.exaltedAltar(data)?0:Native950RunecraftingSkills15.exalted(p);}
  private boolean exaltedReady(Player p){return exalted(p)>0&&p.getSkills().getLevel(Skills.RUNECRAFTING)>=Native950RunecraftingSkills15.EXALTED_LEVEL;}
  // SKILLS15 runecrafting: the runic attuner absorbs at most one energy per altar click (APPROX, see Native950RunecraftingSkills15Attuner).
  private boolean attunerUsed;
  private Native950RunecraftingSkills15Attuner.Plan attuner(Player p){
   if(attunerUsed||data.randomOutput())return Native950RunecraftingSkills15Attuner.NONE;
   return Native950RunecraftingSkills15Attuner.plan(p,Native950RunecraftingSkills15Attuner.keyForRune(armadyl?ARMADYL_RUNE:data.rune),Native950BossRandom.live());
  }
  private static Item[] scaled(Item[] produced,int rune,Native950RunecraftingSkills15Attuner.Plan plan,Native950BossRandom random){
   if(!plan.active||plan.runeFactor==1.0)return produced;
   Item[] out=new Item[produced.length];
   for(int i=0;i<produced.length;i++)out[i]=produced[i].getId()==rune?new Item(rune,plan.runes(produced[i].getAmount(),random)):produced[i];
   return out;
  }
  @Override public boolean start(Player p){
   origin=new WorldTile(p);controller=p.getControlerManager().getControler();
   if(p.getNextWalkDirection()!=-1||p.hasTeleported()||!environment(p))return false;
   if(p.getSkills().getLevel(Skills.RUNECRAFTING)<level()){p.sendMessage("You need a Runecrafting level of "+level()+" to craft these runes.");return false;}
   if(armadyl&&(dust(p)<=0||pure(p)<=0)){p.sendMessage("You need pure essence and dust of Armadyl to craft Armadyl runes.");return false;}
   if(pure(p)+normal(p)<=0){
    if(exalted(p)<=0){p.sendMessage("You need "+(data.pureOnly?"pure":"rune or pure")+" essence in your backpack or pouches.");return false;}
    // APPROX (wiki silent on the refusal text): Exalted essence "requires level 65 Runecrafting" (cache param 23 = 65 on 63938).
    if(!exaltedReady(p)){p.sendMessage("You need a Runecrafting level of "+Native950RunecraftingSkills15.EXALTED_LEVEL+" to use exalted essence.");return false;}
   }
   p.setNextFaceWorldTile(altar);setActionDelay(p,1);return true;
  }
  @Override public boolean process(Player p){return environment(p)&&(completed||p.getSkills().getLevel(Skills.RUNECRAFTING)>=level()&&(pure(p)+normal(p)>0||exaltedReady(p))&&dust(p)>0);}
  @Override public int processWithDelay(Player p){
   if(completed||!process(p))return -1;
   if(pure(p)+normal(p)<=0)return exaltedCraft(p);
   int bagPure=bagPure(p),bagNormal=bagNormal(p),pure=pure(p),normal=normal(p),used=pure+normal;
   if(armadyl){pure=Math.min(pure,dust(p));bagPure=Math.min(bagPure,pure);used=pure;}
   List<Item> ingredients=new ArrayList<>();
   if(bagPure>0)ingredients.add(new Item(7936,bagPure));if(bagNormal>0)ingredients.add(new Item(1436,bagNormal));if(armadyl)ingredients.add(new Item(DUST_OF_ARMADYL,used));
   Native950BossRandom random=Native950BossRandom.live();Native950RunecraftingSkills15Attuner.Plan attuned=attuner(p);
   Item[] produced;double xp;
   if(armadyl){
    produced=new Item[]{new Item(ARMADYL_RUNE,Native950RunecraftingProgress.ringOfImbuing(p,RuneCrafting.getRuneOutput(used,p.getSkills().getLevel(Skills.RUNECRAFTING),72,RuneCrafting.ARMADYL_RUNE_MULTIPLIERS),Native950BossRandom.live()))};xp=10*used;
   } else if(data.randomOutput()){
    produced=Native950RunecraftingOurania.roll(used);xp=Native950RunecraftingOurania.experience(produced);
    produced=Native950RunecraftingSkills15.ardougneCloak(p,produced,used,random); // SKILLS15 runecrafting: Ardougne cloak 2+ owned, no XP
   } else {
    int level=p.getSkills().getLevel(Skills.RUNECRAFTING);
    int base=Native950LeagueRelics.crystalGrace(p)?Native950LeagueRelics.maxRuneOutput(p,used,level,data.level,data.multipliers()):data.output(used,level);
    int runes=Native950Powerbursts.sorceryPreview(p,Native950LeagueRelics.runeMultiplier(p,base));
    runes+=Native950RunecraftingSkills15.diaryRunes(p,data.rune,used,random); // SKILLS15 runecrafting: explorer's ring 2+ / Morytania legs 2+
    runes=Native950RunecraftingSkills15.heroesWelcome(p,Native950RunecraftingProgress.ringOfImbuing(p,runes,Native950BossRandom.live()),random);
    produced=new Item[]{new Item(data.rune,runes)};xp=data.xp()*used;
    xp+=data.xp()*Native950RunecraftingProgress.gloveEssencePreview(p,data.rune,used); // Runecrafting gloves double this rune's XP
   }
   Native950InventionSkillDevices.RunecraftPlan rod=null;
   if(!armadyl&&!data.randomOutput()){rod=Native950InventionSkillDevices.planRunecraft(p,produced,rodXp(p,data.xp()*used));produced=rod.produced;}
   Native950RunecraftingProgress.Anima anima=null;
   if(!data.randomOutput()){
    anima=Native950RunecraftingProgress.animaPlan(p,armadyl?ARMADYL_RUNE:data.rune,used,Native950BossRandom.live());
    anima.ingredients(ingredients);produced=anima.outputs(produced);
   }
   produced=scaled(produced,armadyl?ARMADYL_RUNE:data.rune,attuned,random); // SKILLS15 runecrafting: attuner +50% runes every 5 energy (anima included)
   xp*=savvyMultiplier(p)+attuned.xpBonus; // SKILLS15 runecrafting: attuner +50% / +2,200% stacks additively with Savvy runecrafting
   Item achievementTiara=p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_HAT);
   com.rs.game.npc.NPC achievementTitan=data==Altar.OURANIA?Native950AchievementRunecrafting.ouraniaTitan(p):null;
   Native950RunecraftingPouchTxn tx=new Native950RunecraftingPouchTxn(p);
   // SKILLS15 runecrafting: backpack, then pouches, then the rune ethereal body (wiki Runecrafting -> Imbuing weapons order).
   int pouchPure=Math.min(Native950RunecraftingPouches.available(p,7936),pure-bagPure),bodyPure=pure-bagPure-pouchPure;
   int pouchNormal=data.pureOnly?0:Math.min(Native950RunecraftingPouches.available(p,1436),normal-bagNormal),bodyNormal=data.pureOnly?0:normal-bagNormal-pouchNormal;
   boolean exchanged=tx.costs(ingredients.toArray(new Item[0]))&&tx.outputs(produced)&&tx.take(7936,pouchPure)&&tx.take(1436,pouchNormal)
       &&(achievementTitan==null||Native950AchievementRunecrafting.reserve(p,tx,504))
       &&tx.commit(()->(achievementTitan==null||Native950AchievementRunecrafting.ouraniaTitan(p)==achievementTitan)
         &&Native950RunecraftingSkills15Ethereal.available(p,7936)>=bodyPure&&Native950RunecraftingSkills15Ethereal.available(p,1436)>=bodyNormal);
   if(!exchanged){p.sendMessage("Your backpack cannot hold the crafted runes.");return -1;}
   Native950RunecraftingSkills15Ethereal.take(p,7936,bodyPure);Native950RunecraftingSkills15Ethereal.take(p,1436,bodyNormal);
   if(achievementTitan!=null)Native950AchievementEvents.publish(p);
   if(data==Altar.DEATH&&pure>=20&&achievementTiara!=null&&achievementTiara.getId()==Native950RunecraftingTravel.Gateway.DEATH.tiara&&p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_HAT)==achievementTiara)Native950AchievementEvents.mark(p,618,0);
   if(!data.randomOutput())Native950AchievementEvents.runes(p,produced);
   else Native950AchievementEvents.mark(p,473,0);
   if(!armadyl&&!data.randomOutput())Native950AchievementEvents.runeBatch(p,data.rune,data.output(used,p.getSkills().getLevel(Skills.RUNECRAFTING)),pure==bagPure&&normal==bagNormal);
   if(!armadyl&&!data.randomOutput()){
    Native950Powerbursts.sorceryCrafted(p);Native950RunecraftingProgress.gloveEssence(p,data.rune,used);
   }
   if(rod!=null)rod.completed(p);
   if(anima!=null)anima.completed(p);
   int made=0;for(Item item:produced)made+=item.getAmount();
   p.getSkills().addXp(Skills.RUNECRAFTING,xp);Native950SkillingPets.experience(p,Skills.RUNECRAFTING,xp);p.addRunesMade(made);
   Native950Urns.fill(p,Skills.RUNECRAFTING,level(),xp);
   Native950RunecraftingProgress.crafted(p,used,used,Native950BossRandom.live()); // Crafting wiki pass: urns take base XP
   if(attuned.active){attunerUsed=true;Native950RunecraftingSkills15Attuner.completed(p,attuned,random);}
   p.setNextAnimation(new Animation(CRAFT_SEQUENCE));p.setNextGraphics(new Graphics(CRAFT_GRAPHIC,0,110));
   Native950RunecraftingSkills15.playCraftSound(p,data.randomOutput()?Native950RunecraftingSkills15.OURANIA_SOUND:Native950RunecraftingSkills15.craftSound(armadyl?ARMADYL_RUNE:data.rune)); // SKILLS15 runecrafting: wiki crafting sound
   p.sendMessage(data.randomOutput()
     ?"You bind the temple's power into "+made+" assorted runes."
     :"You bind the temple's power into "+made+" "+Native950Skilling.itemType(p,armadyl?ARMADYL_RUNE:data.rune).name.toLowerCase(Locale.ROOT)+"s.");
   if(exaltedReady(p))return Native950Skilling.cadence(Native950RunecraftingSkills15.EXALTED_TICKS);
   completed=true;return Native950Mining.animationDelay(CRAFT_SEQUENCE);
  }
  /**
   * SKILLS15 runecrafting: one exalted essence (RS3 wiki "Exalted essence": "quadrupling the runes crafted and providing three
   * times as much experience for every exalted essence used ... one at a time (3 tick per essence) ... used with both
   * catalytic and elemental anima stones. It will not work with powerburst of sorcery"). Backpack first, then pouches.
   */
  private int exaltedCraft(Player p){
   if(!exaltedReady(p)){completed=true;return -1;}
   Native950BossRandom random=Native950BossRandom.live();int level=p.getSkills().getLevel(Skills.RUNECRAFTING);
   boolean bag=p.getInventory().getAmountOf(Native950RunecraftingSkills15.EXALTED_ESSENCE)>0,pouch=!bag&&Native950RunecraftingPouches.available(p,Native950RunecraftingSkills15.EXALTED_ESSENCE)>0;
   Native950RunecraftingProgress.Anima anima=Native950RunecraftingProgress.animaPlan(p,data.rune,1,random);
   Native950RunecraftingSkills15Attuner.Plan attuned=attuner(p);
   int base=Native950LeagueRelics.crystalGrace(p)?Native950LeagueRelics.maxRuneOutput(p,1,level,data.level,data.multipliers()):data.output(1,level);
   int runes=(Native950LeagueRelics.runeMultiplier(p,base)+Native950RunecraftingSkills15.diaryRunes(p,data.rune,1,random)+anima.extra)*Native950RunecraftingSkills15.EXALTED_RUNES;
   runes=attuned.runes(Native950RunecraftingSkills15.heroesWelcome(p,Native950RunecraftingProgress.ringOfImbuing(p,runes,random),random),random);
   Item[] produced={new Item(data.rune,runes)};
   int doubled=Native950RunecraftingProgress.gloveEssencePreview(p,data.rune,1);
   double xp=data.xp()*(1+doubled)*Native950RunecraftingSkills15.EXALTED_XP*(savvyMultiplier(p)+attuned.xpBonus);
   List<Item> ingredients=new ArrayList<>();if(bag)ingredients.add(new Item(Native950RunecraftingSkills15.EXALTED_ESSENCE,1));anima.ingredients(ingredients);
   Native950RunecraftingPouchTxn tx=new Native950RunecraftingPouchTxn(p);
   if(!(tx.costs(ingredients.toArray(new Item[0]))&&tx.outputs(produced)&&tx.take(Native950RunecraftingSkills15.EXALTED_ESSENCE,pouch?1:0)
     &&tx.commit(()->bag||pouch||Native950RunecraftingSkills15Ethereal.available(p,Native950RunecraftingSkills15.EXALTED_ESSENCE)>0))){p.sendMessage("Your backpack cannot hold the crafted runes.");return -1;}
   if(!bag&&!pouch)Native950RunecraftingSkills15Ethereal.take(p,Native950RunecraftingSkills15.EXALTED_ESSENCE,1); // SKILLS15 runecrafting: exalted essence in the ethereal body
   if(attuned.active){attunerUsed=true;Native950RunecraftingSkills15Attuner.completed(p,attuned,random);}
   Native950AchievementEvents.runes(p,produced);Native950RunecraftingProgress.gloveEssence(p,data.rune,1);anima.completed(p);
   p.getSkills().addXp(Skills.RUNECRAFTING,xp);Native950SkillingPets.experience(p,Skills.RUNECRAFTING,xp);p.addRunesMade(runes);
   Native950Urns.fill(p,Skills.RUNECRAFTING,level(),xp);Native950RunecraftingProgress.crafted(p,1,1,random);
   p.setNextAnimation(new Animation(CRAFT_SEQUENCE));p.setNextGraphics(new Graphics(CRAFT_GRAPHIC,0,110));
   Native950RunecraftingSkills15.playCraftSound(p,Native950RunecraftingSkills15.craftSound(data.rune));
   p.sendMessage("You bind the temple's power into "+runes+" "+Native950Skilling.itemType(p,data.rune).name.toLowerCase(Locale.ROOT)+"s.");
   if(!exaltedReady(p))completed=true;
   return Native950Skilling.cadence(Native950RunecraftingSkills15.EXALTED_TICKS);
  }
  @Override public void stop(Player p){stopped=true;p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
 }
}
