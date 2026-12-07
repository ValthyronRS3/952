package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/** Per-character crops on the original ActionManager, inventory and XP boundaries. */
public final class Native950Farming {
 public static final int MAX_PLOTS=256,MAX_HARVEST=60,MAX_PICKS=127;
 /** Saved flag bits of {@link Plot#flags}; bits 23-25 store the planted Plant Power tier; bit 26 a vine frame (SKILLS15); 27-31 stay zero. */
 public static final int DISEASED=1,DEAD=2,WATERED=4,PROTECTED=8,CHECKED=16,CHOPPED=32;
 /**
  * Farming wiki pass (2026-09-26): bit 21 marks a harvest-life plot whose {@code harvestRemaining} is the number of
  * LIVES left, rolled on every harvest ([[Farming#Low/high pairs]]); plots saved before the pass keep their
  * predetermined harvest count. Bit 22 records that an ultra-growth potion was used on this tree.
  */
 public static final int LIVES=1<<21,ULTRA=1<<22;
 static final int PLANT_POWER=7<<23,FRAME=Native950FarmingSkills15.FRAME,STATE_MASK=63|LIVES|ULTRA|PLANT_POWER|FRAME,FLAG_LIMIT=0x7FFFFFF;
 public static final int RAKE=5341,DIBBER=5343,TROWEL=5325,SPADE=952,SECATEURS=5329,MAGIC_SECATEURS=7409,
   PLANT_CURE=6036,SCARECROW=6059,EMPTY_CAN=5331,MAGIC_CAN=18682,BUCKET=1925,WEEDS=6055,PLANT_POT=5350,POT_OF_SOIL=5354,
   AMULET_OF_NATURE=6040,RING_OF_WHISPERS=39431,COINS=995;
 /** Growth items: patch bomb, liquid patch bomb, the six supreme growth potions and the ultra-growth potion doses. */
 static final int PATCH_BOMB=31186,LIQUID_PATCH_BOMB=41087,SUPREME_UNIVERSAL=44022;
 static final int[] ULTRA_GROWTH={30770,30772,30774,30776},ULTRA_NEXT={30772,30774,30776,229};
 /** Patch bombs: "can harvest up to 75 'base' products per patch" (Patch bomb). */
 static final int PATCH_BOMB_CAP=75;
 static IntUnaryOperator capeRoll=bound->ThreadLocalRandom.current().nextInt(bound);
 /** Cache production category 21 pays 2697=10, i.e. 1.0 Farming XP, for the watering step. */
 static final double SEEDLING_XP=1;
 /** Seedlings and weeds grow on any growth tick, i.e. an unconditional 5-minute window ([[Farming#Growth cycles]]). */
 static final long SEEDLING_WINDOW=300000L;
 /** [[Willow branch]]: after the health check a branch grows back every 5 minutes, at most six at a time. */
 static final int WILLOW=5313,WILLOW_BRANCH=5933;
 /** Watering cans 5333..5340 hold 1..8 charges; 5331 is the empty can. */
 private static final int CAN_ONE=5333,CAN_FULL=5340;
 private static final String KEY="native950.farming.plots";
 private static final Map<Integer,Integer> PATCHES=new TreeMap<>();
 /** Patches that grow only the listed seeds (Taverley potato patch, the Wilderness limpwurt flower patch). */
 private static final Map<Integer,Set<Integer>> ONLY=new TreeMap<>();
 private static final Map<Integer,Crop> CROPS=new LinkedHashMap<>();
 private static final Map<Integer,Crop> BY_PLANTED=new LinkedHashMap<>();
 private static final Map<Integer,Crop> BY_SEEDLING=new LinkedHashMap<>(),BY_WATERED_SEEDLING=new LinkedHashMap<>();
 /** Allotment patch object -> the flower patch of the same farm ([[Farming#Flower patch]], reports/farming-patch-locations.tsv). */
 private static final Map<Integer,Integer> FLOWER_PATCH=new TreeMap<>();
 static{for(String[] r:Native950FarmingConstructionAssets.rows("farming-patches-950.tsv")){PATCHES.put(Integer.parseInt(r[0]),Integer.parseInt(r[1]));
   if(r.length>2&&!r[2].equals("-"))FLOWER_PATCH.put(Integer.parseInt(r[0]),Integer.parseInt(r[2]));
   if(r.length>3&&!r[3].equals("-")){Set<Integer> only=new HashSet<>();for(String id:r[3].split(","))only.add(Integer.parseInt(id));ONLY.put(Integer.parseInt(r[0]),only);}}
  for(String[] r:Native950FarmingConstructionAssets.rows("farming-crops-950.tsv")){Crop c=new Crop(r);CROPS.put(c.seed,c);BY_PLANTED.put(c.planted(),c);
   if(c.seedling>0)BY_SEEDLING.put(c.seedling,c);if(c.wateredSeedling>0)BY_WATERED_SEEDLING.put(c.wateredSeedling,c);}}
 private Native950Farming(){}

 /** One row of resources/native950/farming-crops-950.tsv. Every number is the RS3 wiki's published value. */
 public static final class Crop {
  public final int seed,type,level,produce,seeds,start,stages,cycles,cycleMinutes,low,high,maxPicks,yieldPerPick,
    regrowMinutes,sapling,seedling,wateredSeedling,payItem,payAmount,growthPotion;
  public final double plantXp,harvestXp,checkXp,potXp;public final long growMillis;public final int[] alternatives,patchFilter,payItems,payAmounts;
  Crop(String[] r){seed=Integer.parseInt(r[0]);type=Integer.parseInt(r[1]);level=Integer.parseInt(r[2]);produce=Integer.parseInt(r[3]);
   plantXp=Double.parseDouble(r[4]);harvestXp=Double.parseDouble(r[5]);growMillis=Long.parseLong(r[6])*60000L;seeds=Integer.parseInt(r[7]);
   start=first(r[8]);stages=Integer.parseInt(r[9]);
   cycles=stages;cycleMinutes=Integer.parseInt(r[10]);checkXp=Double.parseDouble(r[11]);low=Integer.parseInt(r[12]);high=Integer.parseInt(r[13]);
   maxPicks=Math.max(0,Math.min(MAX_PICKS,Integer.parseInt(r[14])));yieldPerPick=Math.max(1,Integer.parseInt(r[15]));
   regrowMinutes=Integer.parseInt(r[16]);sapling=Integer.parseInt(r[17]);seedling=Integer.parseInt(r[18]);wateredSeedling=Integer.parseInt(r[19]);
   String[] pay=r[20].equals("-")?new String[0]:r[20].split("\\+");payItems=new int[pay.length];payAmounts=new int[pay.length];
   for(int i=0;i<pay.length;i++){String[] p=pay[i].split(":");payItems[i]=Integer.parseInt(p[0]);payAmounts[i]=Integer.parseInt(p[1]);}
   payItem=pay.length==0?0:payItems[0];payAmount=pay.length==0?0:payAmounts[0];
   alternatives=ids(r.length>21?r[21]:"-");patchFilter=ids(r.length>22?r[22]:"-");
   growthPotion=r.length>23?Integer.parseInt(r[23]):0;potXp=r.length>24?Double.parseDouble(r[24]):1;}
  private static int first(String spec){int comma=spec.indexOf(',');int dash=spec.indexOf('-');int end=comma<0?(dash<0?spec.length():dash):(dash<0?comma:Math.min(comma,dash));return Integer.parseInt(spec.substring(0,end));}
  private static int[] ids(String spec){if(spec==null||spec.equals("-")||spec.isEmpty())return new int[0];String[] parts=spec.split(",");int[] out=new int[parts.length];for(int i=0;i<parts.length;i++)out[i]=Integer.parseInt(parts[i]);return out;}
  public String name(){return Native950Production.name(seed).replace(" seed","").replace(" Seed","");}
  /** The item actually put into the patch: a sapling for trees and fruit trees, otherwise the seed itself. */
  public int planted(){return sapling>0?sapling:seed;}
  public int plantTool(){return sapling>0?TROWEL:DIBBER;}
  public boolean usesHarvestLives(){return Native950FarmingPatches.usesLives(type)&&low>0&&high>0;}
  public boolean canWater(){return Native950FarmingPatches.canWater(type)&&stageTable().watered.length>0;}
  public boolean hasCheckHealth(){return stageTable().hasCheck();}
  public boolean regrows(){return regrowMinutes>0&&maxPicks>0;}
  public long cycleMillis(){return cycleMinutes*60000L;}
  public Native950FarmingPatches.Stages stageTable(){return Native950FarmingPatches.stages(seed);}
  public Native950FarmingPatches.Stages stageTable(int objectId){return Native950FarmingPatches.stages(seed,objectId);}
  public boolean allows(int objectId){Set<Integer> only=ONLY.get(objectId);if(only!=null&&!only.contains(seed))return false;
   if(patchFilter.length==0)return true;for(int id:patchFilter)if(id==objectId)return true;return false;}
  /** Guaranteed minimum; compost does not multiply predetermined yields. */
  public int yield(int compost){return usesHarvestLives()?3+Math.max(0,Math.min(3,compost)):Math.max(1,maxPicks)*yieldPerPick;}
  public int maximumYield(){return usesHarvestLives()?MAX_HARVEST:3;} // Also accepts first-pass flower saves.
  public double harvestExperience(){return harvestXp;}
  /** Crops with published check-health experience but no check morph pay it on the first pick (the money tree). */
  boolean checkOnFirstPick(){return checkXp>0&&!hasCheckHealth()&&maxPicks>0;}
 }

 /** Immutable save DTO. The base object id is the logical patch: one allotment contains many locs sharing one varbit. Each update replaces a plot, preventing stale actions from awarding twice. */
 public static final class Plot {
  public final int objectId,x,y,plane,seedId,compost,harvestRemaining;public final long plantedAt;public final boolean cleared;
  /** Version-5 state: bits 0-5 flags, bits 6-12 picks remaining, bits 13-20 growth stage (weeds regrown on an empty plot), 21-22 flags, 23-25 planted Plant Power tier. */
  public final int flags;public final long cycleAt;
  public Plot(int objectId,int x,int y,int plane,int seedId,long plantedAt,boolean cleared,int compost,int harvestRemaining){
   this(objectId,x,y,plane,seedId,plantedAt,cleared,compost,harvestRemaining,0,0L);}
  public Plot(int objectId,int x,int y,int plane,int seedId,long plantedAt,boolean cleared,int compost,int harvestRemaining,int flags,long cycleAt){
   this.objectId=objectId;this.x=x;this.y=y;this.plane=plane;this.seedId=seedId;this.plantedAt=plantedAt;this.cleared=cleared;
   this.compost=compost;this.harvestRemaining=harvestRemaining;this.flags=flags;this.cycleAt=cycleAt;}
  String key(){return Integer.toString(objectId);}
  public boolean diseased(){return (flags&DISEASED)!=0;}
  public boolean dead(){return (flags&DEAD)!=0;}
  public boolean watered(){return (flags&WATERED)!=0;}
  public boolean guarded(){return (flags&PROTECTED)!=0;}
  public boolean checked(){return (flags&CHECKED)!=0;}
  public boolean chopped(){return (flags&CHOPPED)!=0;}
  /** True when {@link #harvestRemaining} counts harvest lives rather than a predetermined harvest. */
  public boolean lives(){return (flags&LIVES)!=0;}
  public int plantPower(){return (flags>>>23)&7;}
  public int picks(){return (flags>>>6)&MAX_PICKS;}
  public int stage(){return (flags>>>13)&255;}
  /** Weeds regrown on a raked, empty patch (0..3); a patch with three weeds needs raking again. */
  public int weeds(){if(seedId==0&&(flags&FRAME)!=0)return 0;return seedId==0&&cleared?Math.min(3,stage()):3;} // SKILLS15: a vine frame keeps the patch weed-free (its morph has no Rake)
  Plot with(int newFlags,int picks,int stage,long when){return new Plot(objectId,x,y,plane,seedId,plantedAt,cleared,compost,harvestRemaining,
    (newFlags&STATE_MASK)|((Math.max(0,Math.min(MAX_PICKS,picks))&MAX_PICKS)<<6)|((Math.max(0,Math.min(255,stage))&255)<<13),when);}
  Plot flag(int bit,boolean on){return with(on?(flags&STATE_MASK)|bit:(flags&STATE_MASK)&~bit,picks(),stage(),cycleAt);}
  /** True once every growth cycle has passed; check-health families still need their check before harvesting. */
  public boolean grown(){Crop c=CROPS.get(seedId);return c!=null&&!dead()&&!diseased()&&stage()>=c.cycles;}
  public boolean harvestable(){Crop c=CROPS.get(seedId);if(c==null||!grown())return false;if(c.hasCheckHealth()&&!checked())return false;
   if(Native950FarmingPatches.chopped(c.type)||c.type==Native950FarmingPatches.SPIRIT)return false;return c.usesHarvestLives()?harvestRemaining>0:picks()>0;}
  /** Retained for the first-pass API: whether the crop would be fully grown by {@code now}. */
  public boolean mature(long now){Crop c=CROPS.get(seedId);return c!=null&&now>=plantedAt&&now-plantedAt>=c.growMillis;}
  /** The varbit value the client must be shown for the state stored in this plot. */
  public int value(){
   Crop c=CROPS.get(seedId);
   if(c==null){int family=family(objectId);if(Native950FarmingPatches.weedless(family))return 0;if((flags&FRAME)!=0)return Native950FarmingSkills15.FRAME_VALUE;return cleared?3-weeds():0;}
   Native950FarmingPatches.Stages s=c.stageTable(objectId);int stage=stage();
   if(dead())return s.dead.length>0?Native950FarmingPatches.Stages.at(s.dead,stage):3;
   if(diseased())return s.diseased.length>0?Native950FarmingPatches.Stages.at(s.diseased,stage):3;
   if(stage<c.cycles)return watered()&&s.watered.length>0?Native950FarmingPatches.Stages.at(s.watered,stage)
     :Native950FarmingPatches.Stages.at(s.growth,stage);
   if(Native950FarmingPatches.chopped(c.type))return chopped()&&s.stump>=0?s.stump:!checked()&&s.hasCheck()?s.check:s.ready;
   if(s.hasCheck()&&!checked())return s.check;
   if(s.hasPicks())return s.pickBase+Math.min(c.maxPicks,picks());
   return s.ready;
  }
  /** Kept for source compatibility with the first-pass API; the stored state is already current. */
  public int value(long now){return value();}
 }

 public static boolean valid(Plot p){
  if(p==null||!PATCHES.containsKey(p.objectId)||p.x<0||p.x>16383||p.y<0||p.y>16383||p.plane<0||p.plane>3
    ||p.compost<0||p.compost>3||p.harvestRemaining<0||p.harvestRemaining>MAX_HARVEST||p.plantedAt<0)return false;
  if((p.flags&~FLAG_LIMIT)!=0||p.cycleAt<0||p.cycleAt>=4102444800000L)return false;
  // An empty plot carries only its regrown weeds (stage bits, 0..3) and their window anchor, and only once raked.
  if(p.seedId==0)return p.plantedAt==0&&p.harvestRemaining==0&&(p.cleared?((p.flags&~(255<<13))==0||p.flags==FRAME&&PATCHES.get(p.objectId)==Native950FarmingPatches.HOPS)&&p.stage()<=3:p.flags==0&&p.cycleAt==0);
  Crop c=CROPS.get(p.seedId);
  if(c==null||c.type!=PATCHES.get(p.objectId)||!c.allows(p.objectId)||!p.cleared)return false;
  if((p.flags&FRAME)!=0&&c.type!=Native950FarmingPatches.HOPS)return false;
  if(p.plantedAt<=0||p.plantedAt>=4102444800000L)return false;
  if(p.lives()&&!c.usesHarvestLives())return false;
  if(p.plantPower()>4||p.plantPower()>0&&(c.type!=Native950FarmingPatches.HERB||!p.lives()||c.seed==6311))return false;
  if(p.harvestRemaining<1||p.harvestRemaining>c.maximumYield())return false;
  return p.stage()<=c.cycles&&p.picks()<=Math.max(1,c.maxPicks)&&(p.flags&(DEAD|DISEASED))!=(DEAD|DISEASED);
 }
 @SuppressWarnings("unchecked") private static Map<String,Plot> state(Player p){Object old=p.getTemporaryAttributtes().get(KEY);if(old instanceof Map)return (Map<String,Plot>)old;Map<String,Plot> fresh=new LinkedHashMap<>();p.getTemporaryAttributtes().put(KEY,fresh);return fresh;}
 public static List<Plot> snapshot(Player p){return Collections.unmodifiableList(new ArrayList<>(state(p).values()));}
 public static void restore(Player p,List<Plot> rows){if(rows==null)rows=Collections.emptyList();if(rows.size()>MAX_PLOTS)throw new IllegalArgumentException("Too many saved farming patches");Map<String,Plot> next=new LinkedHashMap<>();for(Plot r:rows){if(!valid(r)||next.put(r.key(),r)!=null)throw new IllegalArgumentException("Invalid or duplicate saved farming patch");}p.getTemporaryAttributtes().put(KEY,next);p.getTemporaryAttributtes().remove(KEY+".vars");}

 // ----- growth, disease and regrowth ---------------------------------------------------------

 /**
  * Retail growth happens only inside 5-minute growth-stage windows whose period is the crop's cycle
  * length and which are aligned to midnight UTC ({@code Farming#Growth cycles}); each of the periods
  * this port uses (5/10/20/40/80/160 minutes) divides a day, so epoch alignment is midnight alignment,
  * and the 320- and 640-minute cycles repeat every 2 and 4 days (9 periods), so epoch alignment gives
  * the wiki's day-1/day-2 table up to which day counts as day 1.
  * Every window either advances one stage, or - for the families the wiki lists as susceptible -
  * diseases the crop "instead of the crop advancing a growth stage".
  *
  * <p>Since the 7 November 2022 update "the contents of the patches will no longer die. Instead, the
  * diseased patch will remain in this state until cured" (Farming, update history): a diseased crop
  * stays diseased, and a cured one grows again from the next window. Saves from before the update may
  * still hold a dead crop, which can only be cleared.
  *
  * <p>The wiki does not publish the per-cycle disease probability; the odds here are the original 910
  * FarmingManager precedent (1/(7+1) per cycle, improved to 1/15, 1/41 and 1/81 by the compost tiers)
  * and are declared as a local approximation in reports/farming.md. Watering, a paid gardener and an
  * adjacent protective flower suppress the roll entirely rather than lengthening its odds.
  *
  * <p>An empty, raked patch regrows one weed per 5-minute window ("Weeds grow every 5 minutes", Weeds)
  * until it holds three again and needs raking.
  */
 static Plot advance(Plot a,long now,IntUnaryOperator rolls){return advance(a,now,false,rolls,1);}
 static Plot advance(Plot a,long now,boolean flowered,IntUnaryOperator rolls){return advance(a,now,flowered,rolls,1);}
 /** {@code growthSpeed} 5 = Equilibrium Tier 1 farming passive (crops grow 5x faster). */
 static Plot advance(Plot a,long now,boolean flowered,IntUnaryOperator rolls,int growthSpeed){
  if(a.seedId==0)return weeds(a,now);
  Crop c=CROPS.get(a.seedId);if(c==null||a.dead())return a;
  int speed=Math.max(1,growthSpeed);
  for(int guard=0;guard<1024;guard++){
   boolean growing=a.stage()<c.cycles;
   if(!growing&&(!c.regrows()||a.picks()>=c.maxPicks||(c.hasCheckHealth()&&!a.checked())))break;
   long period=((growing?c.cycleMinutes:c.regrowMinutes)*60000L)/speed;if(period<=0)break;
   long anchor=a.cycleAt>0?a.cycleAt:a.plantedAt;if(anchor<=0)break;
   long next=(anchor/period+1)*period;if(next>now)break;
   if(!growing){a=a.with(a.flags,a.picks()+1,a.stage(),next);continue;}
   if(a.diseased()){a=a.with(a.flags,a.picks(),a.stage(),(now/period)*period);break;}
   if(!a.guarded()&&!a.watered()&&!flowered&&!immune(c,a.objectId)&&diseaseStrikes(a.compost,rolls))a=a.with((a.flags&STATE_MASK)|DISEASED,a.picks(),a.stage(),next);
   else a=a.with((a.flags&STATE_MASK)&~WATERED,a.picks(),a.stage()+1,next);
   if(a.stage()>=c.cycles&&!c.hasCheckHealth()&&c.maxPicks>0)a=a.with(a.flags,c.maxPicks,a.stage(),next);
  }
  return a;
 }
 /** SKILLS15: with the gardeners' weeding service an empty patch that has weeds is weeded again (no XP, no weeds item). */
 static Plot weeded(Player p,Plot a){
  if(a==null||a.seedId!=0||Native950FarmingPatches.weedless(family(a.objectId))||Native950FarmingExtras.occupied(p,a.objectId)||(a.cleared&&a.weeds()==0)||!Native950FarmingGardeners.weedFree(p))return a;
  return new Plot(a.objectId,a.x,a.y,a.plane,0,0,true,a.cleared?a.compost:0,0,a.flags&FRAME,Math.max(1,System.currentTimeMillis()));
 }
 static boolean immune(Crop c,int objectId){return Native950FarmingPatches.immune(c.seed)||Native950FarmingPatches.immunePatch(objectId);}
 private static Plot weeds(Plot a,long now){
  if(!a.cleared||a.weeds()>=3||Native950FarmingPatches.weedless(family(a.objectId))||(a.flags&FRAME)!=0)return a;
  if(a.cycleAt<=0)return a.with(0,0,a.weeds(),Math.max(1,now));
  long grown=Math.max(0,(now/SEEDLING_WINDOW)-(a.cycleAt/SEEDLING_WINDOW));if(grown==0)return a;
  int total=(int)Math.min(3,a.weeds()+grown);
  if(total>=3)return new Plot(a.objectId,a.x,a.y,a.plane,0,0,false,0,0);
  return a.with(0,0,total,(now/SEEDLING_WINDOW)*SEEDLING_WINDOW);
 }
 static boolean diseaseStrikes(int compost,IntUnaryOperator rolls){
  int odds=7+(compost>=3?73:compost==2?33:compost==1?7:0);
  return rolls.applyAsInt(odds+1)==0;
 }
 static Plot plot(Player p,WorldObject o){
  String key=Integer.toString(o.getId());Plot existing=state(p).get(key);
  // SKILLS15 [[Weeds]] "No weeds option": a gardener keeps the player's empty patches weeded once asked (A Fairy Tale III).
  if(existing==null)return Native950FarmingGardeners.weedFree(p)&&!Native950FarmingPatches.weedless(family(o.getId()))
    ?new Plot(o.getId(),o.getX(),o.getY(),o.getPlane(),0,0,true,0,0,0,Math.max(1,System.currentTimeMillis()))
    :new Plot(o.getId(),o.getX(),o.getY(),o.getPlane(),0,0,Native950FarmingPatches.weedless(family(o.getId())),0,0);
  boolean composted=false;
  if(existing.seedId!=0&&existing.compost<3&&Native950LeagueRelics.naturesNetwork(p)&&!Native950FarmingPatches.weedless(family(existing.objectId))){
   existing=new Plot(existing.objectId,existing.x,existing.y,existing.plane,existing.seedId,existing.plantedAt,existing.cleared,3,existing.harvestRemaining,existing.flags,existing.cycleAt);
   composted=true;
  }
  // A scarecrow stands in the empty flower patch instead of weeds.
  Plot next=existing.seedId==0&&Native950FarmingExtras.occupied(p,existing.objectId)?existing:advance(existing,System.currentTimeMillis(),flowered(p,existing),bound->ThreadLocalRandom.current().nextInt(bound),Native950LeagueRelics.farmingGrowthSpeed(p));
  next=regrowStump(p,next);next=weeded(p,next);
  if((composted||next!=existing)&&valid(next))state(p).put(key,next);
  return valid(next)?next:existing;
 }
 /**
  * [[Farming#Flower patch]]: an allotment crop cannot be diseased while fully grown flowers of the
  * matching type stand in that farm's adjacent flower patch. The adjacency is the third column of
  * farming-patches-950.tsv, taken from the real 950 world locations in reports/farming-patch-locations.tsv.
  */
 static boolean flowered(Player p,Plot a){
  if(Native950FarmingSkills15.earnedImmunity(p,a))return true; // SKILLS15: achievement-reward protections (Morytania legs 2, Underworld Grimoire 3, Desert amulet 3, Wilderness sword 3)
  if(a.seedId!=0&&CROPS.get(a.seedId)!=null&&Native950ArchaeologyRelicEffects.pharmEcology(p,CROPS.get(a.seedId).type))return true; // BIG8P2 archaeology: Pharm Ecology relic (herb/mushroom never diseased)
  Integer flowerPatch=FLOWER_PATCH.get(a.objectId);if(flowerPatch==null||a.seedId==0)return false;
  if(a.seedId==5320&&Native950FarmingExtras.occupied(p,flowerPatch))return true;
  Plot flower=state(p).get(Integer.toString(flowerPatch));
  if(flower==null||flower.seedId==0||flower.dead()||flower.diseased())return false;
  Crop grown=CROPS.get(flower.seedId);
  if(grown==null||flower.stage()<grown.cycles)return false;
  return Native950FarmingPatches.flowerProtects(flower.seedId,a.seedId);
 }
 static boolean same(Plot a,Plot b){return a.objectId==b.objectId&&a.x==b.x&&a.y==b.y&&a.plane==b.plane&&a.seedId==b.seedId&&a.plantedAt==b.plantedAt&&a.cleared==b.cleared&&a.compost==b.compost&&a.harvestRemaining==b.harvestRemaining&&a.flags==b.flags&&a.cycleAt==b.cycleAt;}
 private static void put(Player p,WorldObject o,Plot next){
  if(!valid(next))throw new IllegalArgumentException("Invalid farming transition");Map<String,Plot> rows=state(p);
  if(!rows.containsKey(next.key())&&rows.size()>=MAX_PLOTS)throw new IllegalStateException("Farming patch limit");
  Plot previous=rows.get(next.key());
  if(next.seedId==0&&next.cleared&&next.weeds()==0&&(previous==null||previous.seedId!=0||!previous.cleared||previous.weeds()>0))
   next=Native950FarmingComposting.apply(p,next);
  rows.put(next.key(),next);refresh(p,o);
 }
 /** SKILLS15: the vine frame build commits through the same guarded transition as every other patch action. */
 static void setPlot(Player p,WorldObject o,Plot next){put(p,o,next);}
 /** The empty plot a harvest, clear or dig leaves behind: raked, with weeds starting to regrow from now; a vine frame stays (SKILLS15, 6 May 2025). */
 private static Plot emptied(Plot a){return Native950FarmingSkills15.keepFrame(new Plot(a.objectId,a.x,a.y,a.plane,0,0,true,0,0,0,Math.max(1,System.currentTimeMillis())),a);}
 public static List<Crop> crops(){return Collections.unmodifiableList(new ArrayList<>(CROPS.values()));}
 public static Crop crop(int seed){return CROPS.get(seed);}
 public static Crop planted(int item){return BY_PLANTED.get(item);}
 public static Set<Integer> patchIds(){return Collections.unmodifiableSet(PATCHES.keySet());}
 public static int family(int objectId){Integer type=PATCHES.get(objectId);return type==null?-1:type;}
 static boolean pinned(String kind,int id){return Native950FarmingConstructionAssets.pin(kind,id)||Native950FarmingPatches.pin(kind,id);}

 public static boolean isPatch(WorldObject o){if(o==null||o.getType()<0||o.getType()>22||!PATCHES.containsKey(o.getId())||!pinned("object",o.getId()))return false;ObjectDefinitions d=o.getDefinitions();return d.loaded&&d.transforms!=null&&d.transforms.length>4&&d.configFileId>=0&&pinned("varbit",d.configFileId);}
 public static ObjectDefinitions definition(Player p,WorldObject o){if(!isPatch(o))return null;int value=value(p,plot(p,o));int[] transforms=o.getDefinitions().transforms;if(value<0||value>=transforms.length-1||transforms[value]<0||!pinned("object",transforms[value]))return null;return ObjectDefinitions.getObjectDefinitions(transforms[value]);}
 public static boolean matches(WorldObject base,int clickedId,Player p){ObjectDefinitions d=definition(p,base);return d!=null&&(base.getId()==clickedId||d.id==clickedId);}
 public static boolean handles(WorldObject o,int option){return isPatch(o)&&option>=1&&option<=5;}
 public static boolean accepts(Player p,WorldObject o,int option){ObjectDefinitions d=definition(p,o);return d!=null&&option>=1&&option<=5&&d.options!=null&&d.options[option-1]!=null;}
 public static boolean inReach(Player p,WorldObject o){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!p.closeInterfaceLocked&&p.getNextWorldTile()==null&&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null&&p.getNextWalkDirection()==-1&&!p.hasTeleported()&&isPatch(o)&&Native950Mining.current(o)&&Native950Mining.inReach(p,o);}
 public static boolean acceptsItem(WorldObject o,int item){
  if(!isPatch(o))return false;
  if(item==Native950FarmingNatureAmulet.ID||Native950FarmingAmulet.amulet(item))return true;
  if(item==RAKE||item==DIBBER||item==TROWEL||item==SPADE||item==SECATEURS||item==MAGIC_SECATEURS
    ||item==PLANT_CURE||item==SCARECROW||item==6032||item==6034||item==43966||item==MAGIC_CAN
    ||(item>=CAN_ONE&&item<=CAN_FULL)||item==PLANT_POT||item==POT_OF_SOIL)return true;
  if(item==Native950InventionSupportDevices.HERB_PROTECTOR)return true; // BIG8P2 invention: herb protector
  if(Native950FarmingSkills15.plank(item)&&family(o.getId())==Native950FarmingPatches.HOPS)return true; // SKILLS15: vine frame
  if(growthItem(item))return true;
  // The plant-pot chain works at any patch: a seed sown into a pot of soil is not planted in this patch.
  if(BY_SEEDLING.containsKey(item)||BY_WATERED_SEEDLING.containsKey(item))return true;
  int type=family(o.getId());
  for(Crop c:CROPS.values()){
   if(c.sapling>0&&item==c.seed)return true;
   if(c.type==type&&c.allows(o.getId())&&(item==c.seed||item==c.planted()||paysWith(c,item)))return true;
  }
  return false;
 }
 static boolean growthItem(int item){if(item==PATCH_BOMB||item==LIQUID_PATCH_BOMB||(item>=SUPREME_UNIVERSAL&&item<=SUPREME_UNIVERSAL+5))return true;for(int id:ULTRA_GROWTH)if(id==item)return true;return false;}
 /** A payment item or its bank note ("Noted payments are accepted", Farming#Payment to gardeners). */
 static boolean paysWith(Crop c,int item){for(int id:c.payItems)if(id==item||id==unnoted(item))return true;return false;}
 private static int unnoted(int item){try{com.rs.cache.loaders.ItemDefinitions d=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(item);return d!=null&&d.isNoted()?d.getCertId():item;}catch(RuntimeException none){return item;}}
 private static int noted(int item){try{com.rs.cache.loaders.ItemDefinitions d=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(item);if(d==null||d.isNoted()||d.getCertId()<=0)return -1;com.rs.cache.loaders.ItemDefinitions n=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(d.getCertId());return n!=null&&n.isNoted()&&n.getCertId()==item?d.getCertId():-1;}catch(RuntimeException none){return -1;}}
 /** Recombine every owned crop slice, then publish each parent once. First login/restore explicitly resets empty patches too. */
 public static void refresh(Player p){
  boolean force=!Boolean.TRUE.equals(p.getTemporaryAttributtes().get(KEY+".vars"));Map<Integer,Integer> previous=new TreeMap<>();
  final boolean weedFree=Native950FarmingGardeners.weedFree(p);
  long now=System.currentTimeMillis();promote(p,now);
  for(int id:PATCHES.keySet()){
   ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
   if(d.configFileId<0||!pinned("varbit",d.configFileId))continue;
   com.rs.cache.loaders.VarBitDefinitions bit=com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(d.configFileId);
   if(!pinned("varp",bit.baseVar))throw new IllegalStateException("Unverified Farming parent variable "+bit.baseVar);
   if(!previous.containsKey(bit.baseVar))previous.put(bit.baseVar,p.getVarsManager().getValue(bit.baseVar));
   Plot saved=state(p).get(Integer.toString(id));
   if(saved!=null&&!(saved.seedId==0&&Native950FarmingExtras.occupied(p,id))){Plot moved=weeded(p,regrowStump(p,advance(saved,now,flowered(p,saved),bound->ThreadLocalRandom.current().nextInt(bound),Native950LeagueRelics.farmingGrowthSpeed(p))));if(moved!=saved&&valid(moved)){state(p).put(Integer.toString(id),moved);saved=moved;}}
   p.getVarsManager().setVarBit(d.configFileId,saved==null?(weedFree&&!Native950FarmingPatches.weedless(PATCHES.get(id))?3:0):value(p,saved)); // SKILLS15: weeded patches show raked soil (3)
  }
  for(Map.Entry<Integer,Integer> old:previous.entrySet()){int value=p.getVarsManager().getValue(old.getKey());if(force||value!=old.getValue())p.getVarsManager().forceSendVar(old.getKey(),value);}
  p.getTemporaryAttributtes().put(KEY+".vars",Boolean.TRUE);
  if(force)Native950FarmingSpiritTrees.publish(p);
  Native950FarmingNatureAmulet.poll(p);
  Native950FarmingAmulet.poll(p);
 }
 private static int value(Player p,Plot a){int scarecrow=a.seedId==0?Native950FarmingExtras.scarecrowValue(p,a.objectId):-1;return scarecrow>=0?scarecrow:a.value();}
 private static void refresh(Player p,WorldObject o){if(isPatch(o))p.getVarsManager().sendVarBit(o.getDefinitions().configFileId,value(p,plot(p,o)));}

 // ----- option routing -----------------------------------------------------------------------

 public static boolean handle(Player p,WorldObject o,int option){
  if(!inReach(p,o)||!accepts(p,o,option))return false;
  String name=definition(p,o).options[option-1];if(name==null)return false;
  String n=name.toLowerCase(Locale.ROOT);
  if(n.equals("rake"))return rake(p,o);
  if(n.equals("configure")){Native950FarmingGarden.configure(p,o);return true;}
  if(n.equals("water"))return water(p,o);
  if(n.equals("cure")||n.equals("prune"))return cure(p,o,0);
  if(n.equals("talk to")||n.equals("teleport"))return spiritTravel(p,o,n.equals("talk to"));
  if(n.equals("plant")){p.sendMessage("Use a crystal acorn on the patch to plant it.");return true;}
  if(n.startsWith("check")){if(n.equals("check blossoms")){inspect(p,o);return true;}return check(p,o);}
  if(n.startsWith("gather"))return cutBranches(p,o); // SKILLS15: the grown willow's op5 "Gather-Branches" (950 cache)
  if(n.equals("guide"))return Native950FarmingSkills15.guide(p,o)||inspectTrue(p,o); // SKILLS15: op4 "Guide" opens the Farming skill guide
  if(n.startsWith("chop")||n.startsWith("cut"))return chop(p,o);
  if(n.equals("clear"))return clear(p,o);
  if(n.equals("harvest")||n.startsWith("pick"))return harvest(p,o);
  if(n.equals("revive")){p.sendMessage("Only a gardener can revive a dead crop. Clear the patch and plant again.");return true;}
  inspect(p,o);return true;
 }
 private static boolean inspectTrue(Player p,WorldObject o){inspect(p,o);return true;}
 public static void inspect(Player p,WorldObject o){
  Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(Native950FarmingExtras.occupied(p,o.getId())){p.sendMessage("The scarecrow protects nearby sweetcorn. Use a spade to recover it, or Clear to discard it.");return;}
  if(!a.cleared){p.sendMessage("This patch needs raking. Bring a rake and use seeds on the cleared patch.");return;}
  if(c==null){int f=family(o.getId());p.sendMessage("This "+Native950FarmingPatches.label(f)+" patch is ready"+(a.weeds()>0&&!Native950FarmingPatches.weedless(f)?", though weeds are creeping back ("+a.weeds()+"/3)":"")+". Use suitable "
    +(f==Native950FarmingPatches.TREE||f==Native950FarmingPatches.FRUIT_TREE||f==Native950FarmingPatches.SPIRIT||f==Native950FarmingPatches.ELDER||f==Native950FarmingPatches.CALQUAT?"saplings":"seeds")
    +" on it with the right tool in your backpack or tool belt."+(Native950FarmingPatches.weedless(f)?"":" Compost improves the harvest."));return;}
  if(a.dead()){p.sendMessage("Your "+c.name()+" has died. Clear the patch with a spade and plant again.");return;}
  if(a.diseased()){p.sendMessage("Your "+c.name()+" is diseased. "+(Native950FarmingPatches.prunes(c.type)?"Prune it with secateurs":"Treat it with a plant cure")+"; it will not grow until it is cured.");return;}
  if(a.stage()<c.cycles){long left=Math.max(1,(long)(c.cycles-a.stage())*c.cycleMinutes);
   p.sendMessage("Your healthy "+c.name()+" is growing ("+a.stage()+"/"+c.cycles+" cycles"+(a.watered()?", watered":"")+(a.guarded()?", protected":"")+"). About "+left+" minute(s) remain; growth continues while logged out.");return;}
  if(c.hasCheckHealth()&&!a.checked()){p.sendMessage("Your "+c.name()+" is fully grown. Check its health to finish it off.");return;}
  if(c.type==Native950FarmingPatches.SPIRIT){p.sendMessage("Your spirit tree is fully grown. Talk to it to travel the spirit tree network.");return;}
  if(Native950FarmingPatches.chopped(c.type)){p.sendMessage(a.chopped()?(c.type==Native950FarmingPatches.ELDER?"Your elder tree has been stripped of its branches; it will grow back.":"Only a stump is left. Dig it up with a spade for roots, or leave it to regrow."):"Your "+c.name()+" tree is fully grown."+(c.seed==WILLOW?" It carries "+a.picks()+" willow branch(es) you can cut with secateurs.":""));return;}
  if(c.type==Native950FarmingPatches.CRYSTAL){p.sendMessage(a.picks()>0?"Your crystal tree has a blossom ready to harvest.":"Your crystal tree will blossom again after midnight UTC.");return;}
  if(c.usesHarvestLives())p.sendMessage("Your "+c.name()+" is ready to harvest"+(a.lives()?".":" ("+a.harvestRemaining+" remaining)."));
  else p.sendMessage("Your "+c.name()+" holds "+a.picks()+" of "+c.maxPicks+(c.regrows()?" pickings; more regrow every "+c.regrowMinutes+" minutes.":" pickings."));
 }
 static boolean hasTool(Player p,int id){return p.getInventory().containsItem(id,1)||Native950Toolbelt.has(p,id);}
 static boolean hasSecateurs(Player p){return hasTool(p,SECATEURS)||hasTool(p,MAGIC_SECATEURS)||p.getEquipment().containsOneItem(MAGIC_SECATEURS);}
 /** Magic secateurs raise the low/high pair by 10% from the backpack, the tool belt or the equipment slot. */
 static boolean magicSecateurs(Player p){return hasTool(p,MAGIC_SECATEURS)||p.getEquipment().containsOneItem(MAGIC_SECATEURS);}
 /**
  * The published low/high pair modifiers ([[Magic secateurs]], [[Amulet of nature]], [[Ring of Whispers]] after the
  * 6 May 2025 Game Jam update): secateurs +10% to both, amulet +8% to the high value, ring +1% to both, additive.
  * The result is {@code {lowPercent, highPercent}}, both >= 100. See {@link Native950FarmingBoosts}.
  */
 static int[] pairModifiers(Player p){return Native950FarmingBoosts.pairModifiers(p,p!=null&&magicSecateurs(p));}
 /** The level fed to StatRandom: visible level plus invisible boosts, capped at 99 by {@link #statRandom}. */
 static int statLevel(Player p){return p.getSkills().getLevel(Skills.FARMING)+Native950FarmingBoosts.invisibleLevels(p);}

 public static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o){
  List<Native950ProductionMenu.Choice> out=new ArrayList<>();if(!inReach(p,o))return out;
  Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);int type=family(o.getId());
  if(Native950FarmingExtras.occupied(p,o.getId())){out.add(new Native950ProductionMenu.Choice("Recover scarecrow with spade",()->removeScarecrow(p,o,true)));if(Native950FarmingExtras.scarecrowValue(p,o.getId())<36)out.add(new Native950ProductionMenu.Choice("Rake around scarecrow",()->rake(p,o)));out.add(new Native950ProductionMenu.Choice("Inspect patch",()->inspect(p,o)));return out;}
  if(!a.cleared||c==null&&a.weeds()>0&&!Native950FarmingPatches.weedless(type))out.add(new Native950ProductionMenu.Choice("Rake patch",()->rake(p,o)));
  if(a.cleared&&c==null){
   for(Crop k:CROPS.values())if(k.type==type&&k.allows(o.getId())&&p.getInventory().containsItem(k.planted(),1))
    out.add(new Native950ProductionMenu.Choice("Plant "+k.name()+" (level "+k.level+")",()->plant(p,o,k.planted())));
   if(type==Native950FarmingPatches.FLOWER&&p.getInventory().containsItem(SCARECROW,1))out.add(new Native950ProductionMenu.Choice("Place scarecrow",()->scarecrow(p,o)));
  }
  if(p.getInventory().containsItem(PLANT_POT,1))out.add(new Native950ProductionMenu.Choice("Fill plant pot with soil",()->fillPot(p,o)));
  if(p.getInventory().containsItem(POT_OF_SOIL,1))
   for(Crop k:CROPS.values())if(k.sapling>0&&p.getInventory().containsItem(k.seed,1))
    out.add(new Native950ProductionMenu.Choice("Sow "+k.name()+" seedling (level "+k.level+")",()->sow(p,o,k)));
  for(Crop k:CROPS.values())if(k.seedling>0&&p.getInventory().containsItem(k.seedling,1))
   out.add(new Native950ProductionMenu.Choice("Water "+k.name()+" seedling",()->waterSeedling(p,o,k)));
  if(a.cleared&&c!=null){
   if(a.dead())out.add(new Native950ProductionMenu.Choice("Clear dead crop",()->clear(p,o)));
   else if(a.diseased())out.add(new Native950ProductionMenu.Choice(Native950FarmingPatches.prunes(c.type)?"Prune diseased crop":"Apply plant cure",()->cure(p,o,0)));
   else{
    if(a.stage()<c.cycles&&c.canWater())out.add(new Native950ProductionMenu.Choice("Water patch",()->water(p,o)));
    if(a.stage()>=c.cycles&&c.hasCheckHealth()&&!a.checked())out.add(new Native950ProductionMenu.Choice("Check health",()->check(p,o)));
    if(a.harvestable())out.add(new Native950ProductionMenu.Choice(c.usesHarvestLives()?"Harvest crop":"Pick from crop",()->harvest(p,o)));
    if(Native950FarmingPatches.chopped(c.type)&&a.checked()&&!a.chopped())out.add(new Native950ProductionMenu.Choice("Chop down tree",()->chop(p,o)));
    if(c.seed==WILLOW&&a.checked()&&!a.chopped()&&a.picks()>0)out.add(new Native950ProductionMenu.Choice("Cut willow branches",()->cutBranches(p,o)));
    if(c.type==Native950FarmingPatches.SPIRIT&&a.checked())out.add(new Native950ProductionMenu.Choice("Travel from spirit tree",()->spiritTravel(p,o,false)));
    if(c.payItem!=0&&!a.guarded()&&Native950FarmingPatches.gardenerProtects(c.type))
     out.add(new Native950ProductionMenu.Choice("Pay gardener ("+paymentText(p,c)+")",()->protect(p,o)));
   }
   out.add(new Native950ProductionMenu.Choice("Clear crop",()->clear(p,o)));
  }
  out.add(new Native950ProductionMenu.Choice("Inspect patch",()->inspect(p,o)));
  return out;
 }
 public static boolean use(Player p,WorldObject o,int item){
  if(!inReach(p,o)||!acceptsItem(o,item))return false;
  if(item==RAKE)return rake(p,o);
  if(item==Native950InventionSupportDevices.HERB_PROTECTOR){Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);String why=Native950InventionSupportDevices.herbProtectorRefusal(c==null?-1:c.type,a.guarded(),a.dead()||a.grown(),a.diseased());if(why!=null){p.sendMessage(why);return true;}if(!Native950Skilling.exchange(p,new Item[]{new Item(item,1)},new Item[0]))return false;put(p,o,a.flag(PROTECTED,true));p.sendMessage("You apply the herb protector to the "+c.name().toLowerCase(Locale.ROOT)+".");return true;} // BIG8P2 invention: herb protector
  if(item==Native950FarmingNatureAmulet.ID)return Native950FarmingNatureAmulet.bind(p,o);
  if(Native950FarmingAmulet.amulet(item))return Native950FarmingAmulet.bind(p,o,item);
  if(item==SPADE)return Native950FarmingExtras.occupied(p,o.getId())?removeScarecrow(p,o,true):clear(p,o);
  if(item==6032||item==6034||item==43966)return compost(p,o,item);
  if(growthItem(item))return growth(p,o,item);
  if(item==SECATEURS||item==MAGIC_SECATEURS){Plot a=plot(p,o);if(a.seedId==WILLOW&&!a.diseased())return cutBranches(p,o);return cure(p,o,item);}
  if(item==PLANT_CURE)return cure(p,o,item);
  if(item==PLANT_POT||item==TROWEL&&p.getInventory().containsItem(PLANT_POT,1))return fillPot(p,o);
  if(BY_SEEDLING.containsKey(item))return waterSeedling(p,o,BY_SEEDLING.get(item));
  if(BY_WATERED_SEEDLING.containsKey(item)){p.sendMessage("That seedling is watered already; it becomes a sapling at the next growth cycle.");return true;}
  if(item==MAGIC_CAN||(item>=CAN_ONE&&item<=CAN_FULL)||item==EMPTY_CAN){
   for(Crop k:CROPS.values())if(k.seedling>0&&p.getInventory().containsItem(k.seedling,1))return waterSeedling(p,o,k);
   return water(p,o);}
  if(item==SCARECROW)return scarecrow(p,o);
  if(Native950FarmingSkills15.plank(item))return Native950FarmingSkills15.buildFrame(p,o,item); // SKILLS15: [[Vine frame]]
  Crop c=BY_PLANTED.get(item);if(c==null)c=CROPS.get(item);
  Plot a=plot(p,o);Crop growingCrop=CROPS.get(a.seedId);
  if(growingCrop!=null&&paysWith(growingCrop,item))return protect(p,o);
  // A tree, fruit-tree or calquat SEED is sown into a pot of soil, never straight into the patch.
  if(c!=null&&c.sapling>0&&item==c.seed)return sow(p,o,c);
  if(item==POT_OF_SOIL){p.sendMessage("Use a tree, fruit tree or calquat seed on the patch while carrying this pot of soil.");return true;}
  if(c!=null)return plant(p,o,c.planted());
  inspect(p,o);return true;
 }
 private static boolean room(Player p,WorldObject o){if(state(p).size()<MAX_PLOTS||state(p).containsKey(plot(p,o).key()))return true;p.sendMessage("You have too many saved farming patches.");return false;}

 // ----- experience ---------------------------------------------------------------------------

 static final int XP_PLANT=0,XP_GATHER=1,XP_OTHER=2;
 /**
  * Every Farming award goes through here: the farmer's outfit and Falador shield percentages, the skilling
  * pet roll, and - for check-health and harvesting only - the farming urn fill from the base amount.
  */
 static double award(Player p,int objectId,double base,int kind,int cropLevel){
  Plot pl=state(p).get(Integer.toString(objectId));
  return award(p,objectId,base,kind,cropLevel,pl==null?null:CROPS.get(pl.seedId),pl==null?0:pl.compost);
 }
 /** A successful final harvest has already emptied the plot; retain the earned crop context. */
 static double award(Player p,int objectId,double base,int kind,int cropLevel,Crop harvested,int compost){
  if(base<=0)return 0;
  boolean effigy=Native950DndEffigy.filling(p,Skills.FARMING);
  double xp=base*(100+Native950FarmingBoosts.experiencePercent(p,objectId))/100.0;
  p.getSkills().addXp(Skills.FARMING,xp);Native950SkillingPets.experience(p,Skills.FARMING,base);
  if(kind==XP_GATHER&&!effigy)Native950FarmingBoosts.fillUrn(p,cropLevel,base);
  Native950PofGuild.farming(p,family(objectId),kind,base,harvested,compost); // Earned harvest context survives clearing the patch.
  return xp;
 }

 // ----- actions ------------------------------------------------------------------------------

 /** Three weeds at 4 Farming XP each ([[Weeds]]); the patch is only cleared once the last weed is pulled. */
 public static boolean rake(Player p,WorldObject o){
  if(!inReach(p,o)||!room(p,o))return false;Plot a=plot(p,o);
  if(Native950FarmingExtras.occupied(p,o.getId()))return rakeScarecrow(p,o,a);
  if(a.cleared&&(a.seedId!=0||a.weeds()==0)){inspect(p,o);return true;}
  final int total=a.cleared?a.weeds():3;
  return p.getActionManager().setAction(new Action(){WorldTile origin;Object controller;int pulled;
   @Override public boolean start(Player p){origin=new WorldTile(p);controller=p.getControlerManager().getControler();
    if(!inReach(p,o)||!hasTool(p,RAKE)){p.sendMessage("You need a rake in your backpack or tool belt.");return false;}
    p.setNextFaceWorldTile(o);setActionDelay(p,1);return true;}
   @Override public boolean process(Player p){return pulled<total&&inReach(p,o)&&p.matches(origin)&&controller==p.getControlerManager().getControler()&&!Native950Thieving.underCombat(p)&&same(a,plot(p,o))&&hasTool(p,RAKE);}
   @Override public int processWithDelay(Player p){if(!process(p))return -1;
    p.setNextAnimation(new Animation(2273));
    // SKILLS15 [[Weeds]] "Raking patch chance": low 180 / high 255 per attempt, "up to 3 successes and any number of fails";
    // a success gives "1 weed (to your inventory or the floor)".
    if(!Native950FarmingSkills15.rakeSucceeds(p))return Native950Skilling.cadence(2);
    Native950FarmingSkills15.giveWeed(p);award(p,o.getId(),4,XP_OTHER,1);Native950LeaguesGlobal.raked(p);
    if(++pulled>=total){put(p,o,emptied(a));p.sendMessage("You rake the patch clear.");return -1;}
    // reports/farming.md: "one 2-tick iteration per weed". Merge round 2 applies the measured
    // convention so the observed cadence is the 2 ticks the report claims, not 3.
    return Native950Skilling.cadence(2);}
   @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}});
 }

 /**
  * Harvest lives. Base 3 lives, +1/+2/+3 per compost tier; the chance to keep a life on each harvest
  * is {@code (statRandom + 1) / 256} with the crop's published low/high pair ({@code Farming#Harvest lives}).
  */
 static int statRandom(int low,int high,int level){int l=Math.max(1,Math.min(99,level));return (int)(((long)low*(99-l))/98)+(int)(((long)high*(l-1))/98);}
 static int harvestAmount(Crop crop,int level,int compost,IntUnaryOperator rolls){return harvestAmount(crop,level,compost,NONE,rolls);}
 static int harvestAmount(Crop crop,int level,int compost,boolean magic,IntUnaryOperator rolls){return harvestAmount(crop,level,compost,magic?SECATEUR_PAIR:NONE,rolls);}
 static int harvestAmount(Crop crop,int level,int compost,int[] pair,IntUnaryOperator rolls){
  return crop.usesHarvestLives()?harvestLives(crop,level,3+Math.max(0,Math.min(3,compost)),pair,rolls):crop.yield(compost);
 }
 static final int[] NONE={100,100},SECATEUR_PAIR={110,110};
 static int harvestLives(Crop crop,int level,int lives,IntUnaryOperator rolls){return harvestLives(crop,level,lives,NONE,rolls);}
 static int harvestLives(Crop crop,int level,int lives,boolean magic,IntUnaryOperator rolls){return harvestLives(crop,level,lives,magic?SECATEUR_PAIR:NONE,rolls);}
 static int harvestLives(Crop crop,int level,int lives,int[] pair,IntUnaryOperator rolls){return harvestLives(crop,level,lives,pair,0,MAX_HARVEST,rolls);}
 /** Simulates the remaining harvest of a lives crop (the farming cape perk and patch bombs): harvests until no life is left or {@code cap}. */
 static int harvestLives(Crop crop,int level,int lives,int[] pair,int savePercent,int cap,IntUnaryOperator rolls){
  int harvests=0;
  while(lives>0&&harvests<cap){harvests++;if(losesLife(crop,level,lives,pair,savePercent,rolls))lives--;}
  return harvests;
 }
 /**
  * One harvest roll ([[Farming#Low/high pairs]], [[Farming#Full formulation]]): a d256 above StatRandom loses a
  * life, unless the crop/master farmer outfit's second chance saves it - never on the last life.
  */
 static boolean losesLife(Crop crop,int level,int livesLeft,int[] pair,int savePercent,IntUnaryOperator rolls){
  int low=crop.low*pair[0]/100,high=crop.high*pair[1]/100;
  if(rolls.applyAsInt(256)<=statRandom(low,high,level))return false;
  return !(savePercent>0&&livesLeft>1&&rolls.applyAsInt(100)<savePercent);
 }
 static double compostExperience(int id){return id==6032?18:id==6034?26:id==43966?34:0;}

 /** Earned permissions and current boosted Farming level determine simultaneous spirit trees. */
 static int spiritTreeLimit(Player p){return Native950FarmingSpiritTrees.limit(p);}
 static int spiritTrees(Player p,int exceptPatch){int n=0;for(Plot r:state(p).values())if(r.objectId!=exceptPatch&&r.seedId!=0&&CROPS.containsKey(r.seedId)&&CROPS.get(r.seedId).type==Native950FarmingPatches.SPIRIT)n++;return n;}

 public static boolean plant(Player p,WorldObject o,int item){return plantTier(p,o,item,-1);}
 static boolean plantTier(Player p,WorldObject o,int item,int chosenPower){
  if(!inReach(p,o)||!room(p,o))return false;
  Crop c=BY_PLANTED.get(item);if(c==null)c=CROPS.get(item);if(c==null)return false;
  final Crop crop=c;final Plot a=plot(p,o);
  if(Native950FarmingExtras.occupied(p,o.getId())){p.sendMessage("Recover or clear the scarecrow before planting flowers.");return true;}
  if(crop.type!=family(o.getId())||!crop.allows(o.getId())){p.sendMessage("That belongs in a different type of farming patch.");return true;}
  if(!a.cleared||a.seedId!=0){p.sendMessage(!a.cleared?"Rake the weeds before planting.":"There is already a crop growing here.");return true;}
  if(a.weeds()>0&&!Native950FarmingPatches.weedless(crop.type)){p.sendMessage("Weeds have grown back; rake the patch before planting.");return true;}
  String frame=Native950FarmingSkills15.frameRefusal(a,crop.seed);if(frame!=null){p.sendMessage(frame);return true;} // SKILLS15: [[Vine frame]]
  if(p.getSkills().getLevel(Skills.FARMING)<crop.level){p.sendMessage("You need Farming level "+crop.level+" to plant that.");return true;}
  String locked=Native950FarmingSkills15.patchRefusal(p,o.getId());if(locked!=null){p.sendMessage(locked);return true;} // SKILLS15: Havenhythe patches
  if(crop.type==Native950FarmingPatches.SPIRIT&&!Native950FarmingSpiritTrees.allowed(p,o.getId())){p.sendMessage("You have not unlocked the ability to grow another spirit tree at your Farming level.");return true;}
  Native950FarmingGarden.State garden=Native950FarmingGarden.state(p);
  if(chosenPower<0&&crop.type==Native950FarmingPatches.HERB&&garden!=null&&garden.joined&&garden.ask&&Native950FarmingGarden.index(Native950FarmingGarden.SEEDS,crop.seed)>=0)return Native950FarmingPlantPowerUi.plant(p,o,crop);
  if(chosenPower>=0&&(crop.type!=Native950FarmingPatches.HERB||garden==null||!garden.joined||chosenPower>garden.power))return false;
  final int power=chosenPower>=0?chosenPower:Native950FarmingGarden.tier(p,crop),planted=crop.planted(),count=planted==crop.seed?(power>0?Native950FarmingGarden.SEED_COUNTS[power]:crop.seeds):1;
  if(!p.getInventory().containsItem(planted,count)){p.sendMessage("You need "+count+" of those to plant this patch.");return true;}
  final WorldObject plantingObject=new WorldObject(o);
  // SKILLS15: seeds go in with the seed dibber (2291 holds 5343); saplings with the gardening trowel (2272 holds 5325).
  return p.getActionManager().setAction(new PatchAction(o,a,crop.plantTool(),crop.sapling>0?Native950FarmingSkills15.TROWEL_ANIMATION:2291,1){@Override boolean complete(Player p){
   if(p.getSkills().getLevel(Skills.FARMING)<crop.level)return false;
   final boolean nature=Native950LeagueRelics.naturesNetwork(p);
   final int tier=nature&&crop.type==Native950FarmingPatches.HERB?4:power;
   final int spend=nature&&crop.type==Native950FarmingPatches.HERB?crop.seeds:count;
   if(crop.type==Native950FarmingPatches.SPIRIT&&(!Native950FarmingSpiritTrees.sameObject(o,plantingObject)||!Native950FarmingSpiritTrees.allowed(p,o.getId())))return false;
   boolean saved=planted==crop.seed&&(Native950FarmingBoosts.savesSeed(p,bound->ThreadLocalRandom.current().nextInt(bound))||nature&&ThreadLocalRandom.current().nextInt(100)<25);
   Item[] back=planted==crop.seed||Native950DropSocialSettings.discard(p,41567,PLANT_POT)?new Item[0]:new Item[]{new Item(PLANT_POT,1)};
   if(crop.type==Native950FarmingPatches.SPIRIT){
    final Native950Containers custody=Native950Skilling.containers(p);
    Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->p.getActionManager().getAction()==this&&custody==Native950Skilling.containers(p)&&custody!=null&&custody.ownsInventory(p)&&inReach(p,o)&&Native950FarmingSpiritTrees.sameObject(o,plantingObject)&&origin.matches(p)&&controller==p.getControlerManager().getControler()&&same(a,plot(p,o))&&hasTool(p,crop.plantTool())&&p.getSkills().getLevel(Skills.FARMING)>=crop.level&&Native950FarmingSpiritTrees.allowed(p,o.getId()));
    int at=p.getInventory().items.lookupSlot(planted);if(at<0||!tx.remove(at,spend))return false;for(Item item:back)if(!tx.add(item.getId(),item.getAmount()))return false;
    if(!tx.commit(0,null,false))return false;
   }else if(!saved&&!Native950Skilling.exchange(p,new Item[]{new Item(planted,spend)},back))return false;
   long now=System.currentTimeMillis();int compost=a.compost;
   // Farming master cape: "automatically treats Farming patches with supercompost" (Template:Skill cape perks).
   if(nature&&!Native950FarmingPatches.weedless(crop.type))compost=3;
   else if(compost<2&&Native950SkillcapePerks.farmingMaster(p)&&!Native950FarmingPatches.weedless(crop.type))compost=2;
   int lives=Native950FarmingGarden.LIVES[tier]+Math.max(0,Math.min(3,compost)),flags=(crop.usesHarvestLives()?LIVES:0)|(tier<<23)|(a.flags&FRAME);
   // Crop / master farmer outfit: planted hop, flower and allotment patches are auto-watered.
   if(Native950FarmingBoosts.cropEffects(p)&&(crop.type==Native950FarmingPatches.ALLOTMENT||crop.type==Native950FarmingPatches.HOPS||crop.type==Native950FarmingPatches.FLOWER)&&crop.canWater())flags|=WATERED;
   Plot next=new Plot(a.objectId,a.x,a.y,a.plane,crop.seed,now,true,compost,crop.usesHarvestLives()?lives:1,flags,now);
   // An instantly grown crop (the crystal tree) reaches its regrow schedule straight away.
   if(crop.cycles==0)next=next.with(next.flags,0,0,now);
   else if(nature)next=next.with(next.flags,next.picks(),crop.cycles,now);
   else if(crop.type==Native950FarmingPatches.HERB&&Native950FarmingGarden.unlocked(p,Native950FarmingGarden.SPEEDY))next=next.with(next.flags,0,1,now);
   put(p,o,next);
   Native950AchievementFarm.planted(p,o,crop.seed);Native950LeaguesGlobal.planted(p);
   if(crop.seed==48718)Native950LeaguesGlobal.avocado(p);
   award(p,o.getId(),crop.plantXp*(power>0?count:1),XP_PLANT,crop.level);
   Native950DivinationBuffs.shard(p,Native950DivinationMemorial.Engram.GUARDIANS_OF_GUTHIX); // SKILLS11P2 divination: Guardian of Life
   if(saved)p.sendMessage(nature?"Nature's Network saves the seeds.":"Your modified farmer's hat saves you the seeds.");
   if(nature)p.sendMessage("Nature's Network grows the crop straight away.");
   if(compost!=a.compost)p.sendMessage("Your Farming master cape treats the patch with supercompost.");
   p.sendMessage("You plant the "+crop.name().toLowerCase(Locale.ROOT)+". Growth continues while you are logged out.");return true;}});
 }

 public static boolean compost(Player p,WorldObject o,int id){
  if(!inReach(p,o)||compostExperience(id)==0)return false;Plot a=plot(p,o);int rank=id==43966?3:id==6034?2:1;
  if(Native950FarmingPatches.weedless(family(o.getId()))){p.sendMessage("This patch cannot be fertilised with any kind of compost.");return true;}
  if(!a.cleared){p.sendMessage("Rake the weeds before applying compost.");return true;}
  if(rank<=a.compost){p.sendMessage("This patch already has compost of that quality or better.");return true;}
  if(a.seedId!=0&&a.grown()){p.sendMessage("That crop is already fully grown. Compost the patch before planting or while it is growing.");return true;}
  // SKILLS15: compost is poured from the bucket (2283 holds 1925 in the 950 cache), not dug in with the spade (830).
  return p.getActionManager().setAction(new PatchAction(o,a,0,Native950FarmingSkills15.COMPOST_ANIMATION,1){@Override boolean complete(Player p){
   if(!Native950Skilling.exchange(p,new Item[]{new Item(id,1)},Native950DropSocialSettings.discard(p,41568,BUCKET)?new Item[0]:new Item[]{new Item(BUCKET,1)})){p.sendMessage("You need the compost and room for the empty bucket.");return false;}
   Crop crop=CROPS.get(a.seedId);int remaining=a.harvestRemaining;
   if(crop!=null&&crop.usesHarvestLives())remaining=a.lives()?Math.min(MAX_HARVEST,remaining+rank-a.compost)
     :Math.min(MAX_HARVEST,remaining+harvestLives(crop,statLevel(p),rank-a.compost,pairModifiers(p),bound->ThreadLocalRandom.current().nextInt(bound)));
   // Compost may go on before planting ([[Compost]]): an empty plot keeps the rank for the next crop.
   put(p,o,new Plot(a.objectId,a.x,a.y,a.plane,a.seedId,a.plantedAt,true,rank,remaining,a.flags,a.cycleAt));
   award(p,o.getId(),compostExperience(id),XP_OTHER,1);p.sendMessage("You enrich the soil with "+Native950Production.name(id).toLowerCase(Locale.ROOT)+".");return true;
  }});
 }

 // SKILLS11P2 magic: the Lunar patch spells' Farming change (Native950LunarPatchSpells) - Fertile Soil = supercompost (rank 2)
 // with no item, exactly as compost() applies it; Cure Plant = the plant cure's DISEASED clear. Null when applied, else the refusal.
 public static String magicPatch(Player p,WorldObject o,boolean cure){
  if(!isPatch(o))return cure?"There is nothing here to cure.":"Um, I don't want to fertilise that.";Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(cure){if(c==null||!a.diseased())return "Nothing here is diseased.";put(p,o,a.flag(DISEASED,false));return null;}
  if(Native950FarmingPatches.weedless(family(o.getId())))return "Um, I don't want to fertilise that.";
  if(!a.cleared)return "Rake the weeds before applying compost.";if(2<=a.compost)return "This patch already has compost of that quality or better.";
  if(a.seedId!=0&&a.grown())return "Composting it isn't going to make it get any bigger.";
  int remaining=a.harvestRemaining;
  if(c!=null&&c.usesHarvestLives())remaining=a.lives()?Math.min(MAX_HARVEST,remaining+2-a.compost)
    :Math.min(MAX_HARVEST,remaining+harvestLives(c,statLevel(p),2-a.compost,pairModifiers(p),bound->ThreadLocalRandom.current().nextInt(bound)));
  put(p,o,new Plot(a.objectId,a.x,a.y,a.plane,a.seedId,a.plantedAt,true,2,remaining,a.flags,a.cycleAt));return null;
 }
 /** SKILLS11P2 magic: compost rank on a patch (0 none, 1 compost, 2 supercompost, 3 ultracompost). */
 public static int compostRank(Player p,WorldObject o){return isPatch(o)?plot(p,o).compost:-1;}

 /** Watering suppresses disease for one growth cycle on allotment, hops, flower and vine flower patches. */
 public static boolean water(Player p,WorldObject o){
  if(!inReach(p,o))return false;Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(c==null){p.sendMessage("There is nothing planted here to water.");return true;}
  if(!c.canWater()){p.sendMessage("A "+Native950FarmingPatches.label(c.type)+" crop cannot be watered.");return true;}
  if(a.dead()||a.diseased()){p.sendMessage("Watering will not help this crop now.");return true;}
  if(a.stage()>=c.cycles){p.sendMessage("That crop is already fully grown.");return true;}
  if(a.watered()){p.sendMessage("This patch has already been watered.");return true;}
  final int can=wateringCan(p);
  if(can==0){p.sendMessage("You need a watering can holding water.");return true;}
  return p.getActionManager().setAction(new PatchAction(o,a,0,2293,1){@Override boolean complete(Player p){
   if(can!=MAGIC_CAN){int next=can==CAN_ONE?EMPTY_CAN:can-1;
    if(!Native950Skilling.exchange(p,new Item[]{new Item(can,1)},new Item[]{new Item(next,1)}))return false;}
   put(p,o,a.flag(WATERED,true));p.sendMessage("You water the "+CROPS.get(a.seedId).name().toLowerCase(Locale.ROOT)+".");return true;}});
 }
 /** The fullest can the player holds, or the magic watering can (unlimited); 0 when none has water. */
 static int wateringCan(Player p){
  if(hasTool(p,MAGIC_CAN))return MAGIC_CAN;
  for(int id=CAN_FULL;id>=CAN_ONE;id--)if(p.getInventory().containsItem(id,1))return id;
  return 0;
 }

 /** Plant cure for herb/flower/allotment/hops/nightshade/cactus/mushroom/vine patches; secateurs pruning for trees and bushes. */
 public static boolean cure(Player p,WorldObject o,int item){
  if(!inReach(p,o))return false;Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(c==null||!a.diseased()){p.sendMessage("Nothing here is diseased.");return true;}
  final boolean prune=Native950FarmingPatches.prunes(c.type);
  if(item!=0&&prune!=(item==SECATEURS||item==MAGIC_SECATEURS)){p.sendMessage(prune?"Diseased trees and bushes must be pruned with secateurs.":"This crop is treated with a plant cure.");return true;}
  if(prune&&!hasSecateurs(p)){p.sendMessage("You need secateurs to prune this.");return true;}
  if(!prune&&!p.getInventory().containsItem(PLANT_CURE,1)){p.sendMessage("You need a plant cure to treat this.");return true;}
  return p.getActionManager().setAction(new PatchAction(o,a,0,prune?2275:2288,2){@Override boolean complete(Player p){
   if(!prune&&!Native950Skilling.exchange(p,new Item[]{new Item(PLANT_CURE,1)},Native950DropSocialSettings.discard(p,41568,BUCKET)?new Item[0]:new Item[]{new Item(BUCKET,1)})){p.sendMessage("You need room for the empty bucket.");return false;}
   put(p,o,a.flag(DISEASED,false));
   p.sendMessage(prune?"You prune the diseased growth away.":"You treat the patch with the plant cure.");return true;}});
 }

 static String paymentText(Player p,Crop c){StringBuilder s=new StringBuilder();for(int i=0;i<c.payItems.length;i++){if(i>0)s.append(", ");s.append(Native950FarmingBoosts.payment(p,c.payAmounts[i])).append(" x ").append(Native950Production.name(c.payItems[i]));}return s.toString();}
 /**
  * Paying the gardener makes the crop immune to disease for the rest of its life ([[Farming#Payment to gardeners]]):
  * every listed item (the spirit tree wants three), noted or not; the tree/master farmer outfits cut each amount.
  */
 public static boolean protect(Player p,WorldObject o){
  if(!inReach(p,o))return false;Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(c==null){p.sendMessage("There is nothing planted here to protect.");return true;}
  if(!Native950FarmingPatches.gardenerProtects(c.type)||c.payItem==0){p.sendMessage("No gardener will watch over a "+Native950FarmingPatches.label(c.type)+" patch.");return true;}
  if(a.guarded()){p.sendMessage("The gardener is already watching this patch.");return true;}
  if(a.dead()||a.grown()){p.sendMessage("It is too late to protect this crop.");return true;}
  final Item[] cost=paymentFrom(p,c);
  if(cost==null){p.sendMessage("The gardener wants "+paymentText(p,c)+" to watch over this patch.");return true;}
  return p.getActionManager().setAction(new PatchAction(o,a,0,-1,1){@Override boolean complete(Player p){
   if(!Native950Skilling.exchange(p,cost,new Item[0]))return false;
   put(p,o,a.flag(PROTECTED,true));p.sendMessage("You pay the gardener to watch over your "+c.name().toLowerCase(Locale.ROOT)+".");return true;}});
 }
 /** {@link Native950FarmingGardeners}: the protection a nearby gardener offers for this patch, or null. */
 static String gardenerOffer(Player p,WorldObject o){Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(c==null||c.payItem==0||a.guarded()||a.dead()||a.grown()||!Native950FarmingPatches.gardenerProtects(c.type))return null;
  return "Protect my "+c.name().toLowerCase(Locale.ROOT)+" ("+paymentText(p,c)+")";}
 /** Paying the gardener by his "Pay" option: the same payment as using it on the patch, from where the gardener stands. */
 static boolean payGardener(Player p,WorldObject o){
  if(gardenerOffer(p,o)==null)return false;Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);Item[] cost=paymentFrom(p,c);
  if(cost==null){p.sendMessage("The gardener wants "+paymentText(p,c)+" to watch over this patch.");return false;}
  if(!Native950Skilling.exchange(p,cost,new Item[0]))return false;
  put(p,o,a.flag(PROTECTED,true));p.sendMessage("The gardener is now looking after the patch for you.");return true;} // SKILLS15: [[Transcript:Elstan]] Pay
 /** The bound amulet pays the same gardener remotely, retaining exact patch and item guards. */
 static boolean payRemoteGardener(Player p,WorldObject o,java.util.function.BooleanSupplier context){
  if(!context.getAsBoolean()||gardenerOffer(p,o)==null)return false;Plot before=plot(p,o);Crop c=CROPS.get(before.seedId);Item[] cost=paymentFrom(p,c);if(cost==null){p.sendMessage("The gardener wants "+paymentText(p,c)+" to watch over this patch.");return false;}
  Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->context.getAsBoolean()&&same(before,plot(p,o)));for(Item price:cost){int left=price.getAmount();for(int slot=0;slot<28&&left>0;slot++){Item i=tx.next[slot];if(i==null||i.getId()!=price.getId())continue;int n=Math.min(left,i.getAmount());if(!tx.remove(slot,n))return false;left-=n;}if(left>0)return false;}if(!tx.commit(null,false))return false;put(p,o,before.flag(PROTECTED,true));p.sendMessage("You pay the gardener to watch over your "+c.name().toLowerCase(Locale.ROOT)+".");return true;
 }
 /** [[Farming#Trees]]: "Gardeners can also instantly remove a tree if they are paid 200 coins." */
 static String treeClearOffer(Player p,WorldObject o){Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  // SKILLS15 [[Transcript:Heskel]]: only a fully grown tree whose health was checked ("I think you should claim the XP from that patch before having it chopped down").
  if(c==null||c.type!=Native950FarmingPatches.TREE||!a.grown()||!a.checked())return null;
  return "Remove my "+c.name().toLowerCase(Locale.ROOT)+" tree (200 coins)";}
 static boolean gardenerClearTree(Player p,WorldObject o,int coins){
  if(treeClearOffer(p,o)==null)return false;Plot a=plot(p,o);
  if(p.getInventory().getNumberOf(COINS)>=coins){if(!Native950Skilling.exchange(p,new Item[]{new Item(COINS,coins)},new Item[0]))return false;}
  else if(Native950MoneyPouch.total(p)>=coins)p.setMoneyPouchValue(Native950MoneyPouch.total(p)-coins);
  else{p.sendMessage("The gardener wants "+coins+" coins to remove the tree.");return false;}
  stumps(p).remove(o.getId());put(p,o,emptied(a));p.sendMessage("The gardener obligingly removes your tree.");return true;} // SKILLS15: [[Transcript:Heskel]]
 /** The items to take for a payment, preferring unnoted stacks, or null when the player cannot pay. */
 static Item[] paymentFrom(Player p,Crop c){
  List<Item> cost=new ArrayList<>();
  for(int i=0;i<c.payItems.length;i++){
   int need=Native950FarmingBoosts.payment(p,c.payAmounts[i]),id=c.payItems[i],note=noted(id);
   int plain=p.getInventory().getNumberOf(id),notes=note>0?p.getInventory().getNumberOf(note):0;
   if(plain+notes<need)return null;
   int fromPlain=Math.min(plain,need);if(fromPlain>0)cost.add(new Item(id,fromPlain));if(need>fromPlain)cost.add(new Item(note,need-fromPlain));
  }
  return cost.toArray(new Item[0]);
 }

 /** Scarecrows keep birds off sweetcorn; they occupy the flower patch instead of a flower. */
 public static boolean scarecrow(Player p,WorldObject o){
  if(!inReach(p,o)||!room(p,o))return false;Plot a=plot(p,o);
  if(family(o.getId())!=Native950FarmingPatches.FLOWER){p.sendMessage("A scarecrow belongs in a flower patch.");return true;}
  if(!a.cleared){p.sendMessage("Rake the weeds before placing a scarecrow.");return true;}
  if(a.seedId!=0){p.sendMessage("There is already something growing here.");return true;}
  if(p.getSkills().getLevel(Skills.FARMING)<23){p.sendMessage("You need Farming level 23 to place a scarecrow.");return true;}
  if(Native950FarmingExtras.occupied(p,o.getId())){inspect(p,o);return true;}
  Native950FarmingExtras.verifyCacheBindings();
  return p.getActionManager().setAction(new PatchAction(o,a,0,832,2){@Override boolean complete(Player p){if(p.getSkills().getLevel(Skills.FARMING)<23||!Native950FarmingExtras.scarecrow(p,o,true,false))return false;refresh(p,o);p.sendMessage("You place the scarecrow to protect nearby sweetcorn.");return true;}});
 }

 private static boolean removeScarecrow(Player p,WorldObject o,boolean recover){
  if(!inReach(p,o)||!Native950FarmingExtras.occupied(p,o.getId()))return false;Plot a=plot(p,o);
  return p.getActionManager().setAction(new PatchAction(o,a,SPADE,830,2){@Override boolean complete(Player p){
   if(!Native950FarmingExtras.scarecrow(p,o,false,recover))return false;refresh(p,o);p.sendMessage(recover?"You recover the scarecrow.":"You clear away the scarecrow.");return true;}});
 }
 private static boolean rakeScarecrow(Player p,WorldObject o,Plot a){
  return p.getActionManager().setAction(new Action(){WorldTile origin;Object controller;
   @Override public boolean start(Player p){origin=new WorldTile(p);controller=p.getControlerManager().getControler();if(!hasTool(p,RAKE)){p.sendMessage("Bring a rake to clear the weeds.");return false;}setActionDelay(p,1);return true;}
   @Override public boolean process(Player p){int v=Native950FarmingExtras.scarecrowValue(p,o.getId());return v>=33&&v<36&&inReach(p,o)&&origin.matches(p)&&controller==p.getControlerManager().getControler()&&hasTool(p,RAKE)&&same(a,plot(p,o));}
   @Override public int processWithDelay(Player p){if(!process(p)||!Native950FarmingExtras.rakeScarecrow(p,o))return -1;p.setNextAnimation(new Animation(2273));refresh(p,o);return Native950Skilling.cadence(2);}
   @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
  });
 }
 // ----- plant pot -> seedling -> watered seedling -> sapling ([[Plant pot]], [[Sapling]]) ------

 /** A gardening trowel fills an empty plant pot 5350 with soil from any farming patch; retail grants no XP. */
 public static boolean fillPot(Player p,WorldObject o){
  if(!inReach(p,o))return false;
  if(!p.getInventory().containsItem(PLANT_POT,1)){p.sendMessage("You need an empty plant pot to fill with soil.");return true;}
  // SKILLS15 [[Plant pot]]: "use the empty plant pot on any patch that does not need weeding"; the recipe takes 6 ticks.
  if(Native950FarmingSkills15.needsWeeding(plot(p,o))){p.sendMessage("This patch needs weeding before you can take soil from it.");return true;}
  return p.getActionManager().setAction(new PatchAction(o,plot(p,o),TROWEL,Native950FarmingSkills15.TROWEL_ANIMATION,Native950Skilling.cadence(Native950FarmingSkills15.FILL_POT_TICKS)){@Override boolean complete(Player p){
   if(!Native950Skilling.exchange(p,new Item[]{new Item(PLANT_POT,1)},new Item[]{new Item(POT_OF_SOIL,1)}))return false;
   p.sendMessage("You fill the plant pot with soil.");return true;}});
 }

 /** Seed + pot of soil with a gardening trowel at the crop's own level: the seed's Infobox Seed potXP (1.2 for most trees, 1 for the 120 fruit trees). */
 public static boolean sow(Player p,WorldObject o,Crop c){
  if(!inReach(p,o)||c==null||c.sapling<=0||c.seedling<=0)return false;
  if(p.getSkills().getLevel(Skills.FARMING)<c.level){p.sendMessage("You need Farming level "+c.level+" to sow that seed.");return true;}
  if(!p.getInventory().containsItem(POT_OF_SOIL,1)){p.sendMessage("You need a plant pot filled with soil. Use an empty plant pot on a patch with a trowel in hand.");return true;}
  return p.getActionManager().setAction(new PatchAction(o,plot(p,o),TROWEL,2291,2){@Override boolean complete(Player p){
   if(p.getSkills().getLevel(Skills.FARMING)<c.level)return false;
   if(!Native950Skilling.exchange(p,new Item[]{new Item(c.seed,1),new Item(POT_OF_SOIL,1)},new Item[]{new Item(c.seedling,1)}))return false;
   award(p,o.getId(),c.potXp,XP_OTHER,c.level);
   p.sendMessage("You sow the "+c.name().toLowerCase(Locale.ROOT)+" seed into the pot of soil. Water it, then wait for a sapling.");return true;}});
 }

 /** Seedling + watering can -> watered seedling: the watered seedling's Infobox Recipe, 1.0 XP (cache 2697=10). */
 public static boolean waterSeedling(Player p,WorldObject o,Crop c){
  if(!inReach(p,o)||c==null||c.seedling<=0||c.wateredSeedling<=0)return false;
  if(!p.getInventory().containsItem(c.seedling,1)){p.sendMessage("You have no "+Native950Production.name(c.seedling).toLowerCase(Locale.ROOT)+" to water.");return true;}
  final int can=wateringCan(p);
  if(can==0){p.sendMessage("You need a watering can holding water.");return true;}
  return p.getActionManager().setAction(new PatchAction(o,plot(p,o),0,2293,2){@Override boolean complete(Player p){
   Item[] used=can==MAGIC_CAN?new Item[]{new Item(c.seedling,1)}:new Item[]{new Item(c.seedling,1),new Item(can,1)};
   Item[] back=can==MAGIC_CAN?new Item[]{new Item(c.wateredSeedling,1)}
     :new Item[]{new Item(c.wateredSeedling,1),new Item(can==CAN_ONE?EMPTY_CAN:can-1,1)};
   if(!Native950Skilling.exchange(p,used,back))return false;
   award(p,o.getId(),SEEDLING_XP,XP_OTHER,c.level);promote(p,System.currentTimeMillis());
   p.sendMessage("You water the seedling. It becomes a sapling at the next growth cycle.");return true;}});
 }

 /**
  * Watered seedlings become saplings on the next unconditional 5-minute growth window. The pending
  * window lives in one bounded temporary attribute rather than in the save file; a login with a
  * watered seedling in the backpack simply arms the next window, so nothing is ever stranded.
  */
 static void promote(Player p,long now){
  Object pending=p.getTemporaryAttributtes().get(KEY+".seedlings");
  boolean holds=false;for(int id:BY_WATERED_SEEDLING.keySet())if(p.getInventory().containsItem(id,1)){holds=true;break;}
  if(!(pending instanceof Long)){if(holds)p.getTemporaryAttributtes().put(KEY+".seedlings",(now/SEEDLING_WINDOW+1)*SEEDLING_WINDOW);return;}
  if(now<(Long)pending)return;
  p.getTemporaryAttributtes().remove(KEY+".seedlings");
  for(Map.Entry<Integer,Crop> e:BY_WATERED_SEEDLING.entrySet()){
   Crop c=e.getValue();if(c.sapling<=0)continue;
   while(p.getInventory().containsItem(e.getKey(),1)
     &&Native950Skilling.exchange(p,new Item[]{new Item(e.getKey(),1)},new Item[]{new Item(c.sapling,1)}))
    p.sendMessage("One of your seedlings has grown into a "+Native950Production.name(c.sapling).toLowerCase(Locale.ROOT)+".");
  }
 }

 /** Trees, fruit trees, bushes, cacti, calquats, spirit and elder trees award their (large) check-health XP exactly once. */
 public static boolean check(Player p,WorldObject o){
  if(!inReach(p,o))return false;Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(c==null||!c.hasCheckHealth()){inspect(p,o);return true;}
  if(a.dead()||a.diseased()||a.stage()<c.cycles){inspect(p,o);return true;}
  if(a.checked()){inspect(p,o);return true;}
  return p.getActionManager().setAction(new PatchAction(o,a,0,832,Native950FarmingSkills15.checkDelay(c)){@Override boolean complete(Player p){
   long now=System.currentTimeMillis();
   // A checked willow starts with no branches: "a branch can be cut every 5 minutes" (Willow branch).
   int picks=c.seed==WILLOW?0:c.maxPicks;
   put(p,o,a.with((a.flags&STATE_MASK)|CHECKED,picks,a.stage(),now));
   Native950Prifddinas.checkedElder(p,o,c.seed);
   // Farming "Temporary boosts": "a player can check the health of a tree and receive experience even without the required level".
   award(p,o.getId(),c.checkXp,XP_GATHER,c.level);
   Native950LeaguesLumbridge.checkedTree(p,c.seed,o.getX(),o.getY(),o.getPlane());
   Native950LeaguesKaramja.checkedTree(p,c.seed,o.getX(),o.getY(),o.getPlane());
   if(c.type==Native950FarmingPatches.FRUIT_TREE)Native950LeaguesGlobal.checkedFruit(p);
   p.sendMessage("You examine your "+c.name().toLowerCase(Locale.ROOT)+" for signs of disease and find that it is in perfect health.");return true;}});
 }

 // ----- trees: logs, stumps, roots, willow branches ([[Farming#Trees]]) -------------------------

 private static final String STUMP_KEY=KEY+".stumps";
 /** Farmed tree -> Woodcutting family ([[Farming#Trees]]: "the fully grown tree will act similarly to the trees that are used in the Woodcutting skill"). */
 static Native950WoodcuttingTables.Family woodcutting(Crop c){
  switch(c.seed){case 5312:return Native950WoodcuttingTables.family("oak");case 5313:return Native950WoodcuttingTables.family("willow");
   case 5314:return Native950WoodcuttingTables.family("maple");case 5315:return Native950WoodcuttingTables.family("yew");
   case 5316:return Native950WoodcuttingTables.family("magic");case 31437:return Native950WoodcuttingTables.family("elder");default:return null;}
 }
 /** Roots dug from each farmed tree's stump ([[Oak roots]] etc.; tree_root_json of the seed bucket). */
 static int roots(Crop c){switch(c.seed){case 5312:return 6043;case 5313:return 6045;case 5314:return 6047;case 5315:return 6049;case 5316:return 6051;default:return 0;}}
 @SuppressWarnings("unchecked") private static Map<Integer,Long> stumps(Player p){Object o=p.getTemporaryAttributtes().get(STUMP_KEY);if(o instanceof Map)return (Map<Integer,Long>)o;Map<Integer,Long> m=new HashMap<>();p.getTemporaryAttributtes().put(STUMP_KEY,m);return m;}
 /**
  * A felled farmed tree regrows on its Woodcutting respawn time, but "if a player cuts down a farmed tree and logs out
  * before the tree regrows, it will remain a stump" ([[Farming#Trees]]): the regrow timer is session-only. A farmed
  * elder follows the natural elder trees: branchless for ten minutes after its five-minute harvest window.
  */
 private static Plot regrowStump(Player p,Plot a){
  if(!a.chopped()||a.seedId==0)return a;Long at=stumps(p).get(a.objectId);
  Crop c=CROPS.get(a.seedId);
  // The elder regrow "is tracked through in-game time" (Native950ElderTrees): after a logout it simply starts again.
  if(at==null&&c!=null&&c.type==Native950FarmingPatches.ELDER){stumps(p).put(a.objectId,System.currentTimeMillis()+Native950ElderTrees.REGROW_MILLIS);return a;}
  if(at==null||System.currentTimeMillis()<at)return a;
  stumps(p).remove(a.objectId);return a.flag(CHOPPED,false);
 }
 /** SKILLS11P2 summoning: [[Hydra scroll (Regrowth)]] "used on a farming tree stump on a tree patch, it will instantly regrow ... does not work on the elder tree". Null = it can. */
 public static String regrowthRefusal(Player p,WorldObject o){if(!inReach(p,o))return "You need to be next to the patch.";Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);if(c==null||!Native950FarmingPatches.chopped(c.type)||!a.chopped())return "Regrowth only works on the stump of a tree you have grown.";return c.type==Native950FarmingPatches.ELDER?"Regrowth does not work on elder trees.":null;}
 /** SKILLS11P2 summoning: the stump regrows at once (the same transition as its timed regrow). */
 public static void regrowNow(Player p,WorldObject o){Plot a=plot(p,o);if(!a.chopped())return;stumps(p).remove(o.getId());put(p,o,a.flag(CHOPPED,false));}
 /** A checked tree is chopped for logs with a hatchet; a crystal tree's "Chop down" simply clears the patch. */
 public static boolean chop(Player p,WorldObject o){
  if(!inReach(p,o))return false;Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(c!=null&&c.type==Native950FarmingPatches.CRYSTAL)return clearNow(p,o,a,"You chop down the crystal tree, clearing the patch.");
  if(c==null||!Native950FarmingPatches.chopped(c.type)||!a.checked()||a.chopped()){inspect(p,o);return true;}
  final Native950WoodcuttingTables.Family family=woodcutting(c);
  if(family==null){inspect(p,o);return true;}
  return p.getActionManager().setAction(new Action(){Plot expected=a;WorldTile origin;Object controller;Native950WoodcuttingTables.Hatchet hatchet;long elderUntil;
   @Override public boolean start(Player p){origin=new WorldTile(p);controller=p.getControlerManager().getControler();
    hatchet=Native950Woodcutting.bestHatchet(p);
    if(hatchet==null){p.sendMessage("You need a hatchet to chop down this tree.");return false;}
    if(p.getSkills().getLevel(Skills.WOODCUTTING)<family.level){p.sendMessage("You need a Woodcutting level of "+family.level+" to chop down this tree.");return false;}
    elderUntil=System.currentTimeMillis()+Native950ElderTrees.ACTIVE_MILLIS;
    p.setNextFaceWorldTile(o);p.setNextAnimation(new Animation(Native950Woodcutting.animation(hatchet)));setActionDelay(p,Native950WoodcuttingRates.ATTEMPT_TICKS);return true;}
   @Override public boolean process(Player p){return inReach(p,o)&&p.matches(origin)&&controller==p.getControlerManager().getControler()&&!Native950Thieving.underCombat(p)&&same(expected,plot(p,o))&&!expected.chopped();}
   @Override public int processWithDelay(Player p){
    if(!process(p))return -1;
    p.setNextAnimation(new Animation(Native950Woodcutting.animation(hatchet)));
    int power=hatchet.power(p.getSkills().getLevel(Skills.WOODCUTTING));
    boolean felled=false;
    if(Native950WoodcuttingRates.succeeds(ThreadLocalRandom.current().nextInt(Native950WoodcuttingRates.DENOMINATOR),family.chance10000,family.ratio10000,power,p.getSkills().getLevel(Skills.WOODCUTTING))){
     if(!Native950Skilling.giveItems(p,new Item[]{new Item(family.logId,1)})){p.sendMessage("Your backpack is too full to hold any more logs.");return -1;}
     Native950AchievementFarm.treeLog(p,o,c.seed,family.logId);
     p.getSkills().addXp(Skills.WOODCUTTING,family.xp());Native950WoodcuttingItems.rollNest(p,family);
     felled=family.is("elder")?System.currentTimeMillis()>=elderUntil:ThreadLocalRandom.current().nextInt(256)<family.fell256;
    }else if(family.is("elder")&&System.currentTimeMillis()>=elderUntil)felled=true;
    if(felled){
     long regrow=family.is("elder")?Native950ElderTrees.REGROW_MILLIS:Math.max(1,family.respawnMin)*600L;
     stumps(p).put(o.getId(),System.currentTimeMillis()+regrow);
     Plot next=expected.flag(CHOPPED,true);next=next.with(next.flags,0,next.stage(),next.cycleAt);expected=next;put(p,o,next);
     p.sendMessage(family.is("elder")?"The elder tree has no branches left to chop.":"You chop the tree down. Dig up the stump with a spade for roots, or leave it to regrow.");return -1;}
    return Native950WoodcuttingRates.ATTEMPT_TICKS;}
   @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
  });
 }
 /**
  * Digging up a stump ([[Oak roots]]): a skilling roll on Farming level with the page's low 64 / high 255, retried
  * until it succeeds; one set of roots, plus a second 5%/10% of the time with the tree/master farmer outfit.
  */
 static boolean digStump(Player p,WorldObject o,Plot a,Crop c){
  final int root=roots(c);
  return p.getActionManager().setAction(new Action(){WorldTile origin;Object controller;
   @Override public boolean start(Player p){origin=new WorldTile(p);controller=p.getControlerManager().getControler();
    if(!hasTool(p,SPADE)){p.sendMessage("You need a spade to dig up the stump.");return false;}
    p.setNextFaceWorldTile(o);p.setNextAnimation(new Animation(830));setActionDelay(p,2);return true;}
   @Override public boolean process(Player p){return inReach(p,o)&&p.matches(origin)&&controller==p.getControlerManager().getControler()&&same(a,plot(p,o))&&hasTool(p,SPADE);}
   @Override public int processWithDelay(Player p){
    if(!process(p))return -1;p.setNextAnimation(new Animation(830));
    if(ThreadLocalRandom.current().nextInt(256)>statRandom(64,255,p.getSkills().getLevel(Skills.FARMING)))return 2;
    int count=root<=0?0:1+(ThreadLocalRandom.current().nextInt(100)<Native950FarmingBoosts.rootBonusPercent(p)?1:0);
    if(count>0&&!Native950Skilling.giveItems(p,new Item[]{new Item(root,count)})){p.sendMessage("You need room in your backpack for the roots.");return -1;}
    stumps(p).remove(o.getId());put(p,o,emptied(a));
    p.sendMessage(count>0?"You dig up the tree stump and find "+(count>1?"two sets of roots.":"some roots."):"You dig up the tree stump.");return -1;}
   @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
  });
 }
 /** Secateurs on a checked farmed willow cut every branch that has grown back, without experience ([[Willow branch]]). */
 public static boolean cutBranches(Player p,WorldObject o){
  if(!inReach(p,o))return false;Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(c==null||c.seed!=WILLOW||!a.checked()||a.chopped()){p.sendMessage("Only a checked, standing willow tree grows branches you can cut.");return true;}
  if(a.picks()==0){p.sendMessage("There are no branches ready to cut yet; one grows back every five minutes.");return true;}
  if(!hasSecateurs(p)){p.sendMessage("You need secateurs to cut willow branches.");return true;}
  final int count=a.picks();
  return p.getActionManager().setAction(new PatchAction(o,a,0,2275,2){@Override boolean complete(Player p){
   if(!Native950Skilling.giveItems(p,new Item[]{new Item(WILLOW_BRANCH,count)})){p.sendMessage("You need room in your backpack for the branches.");return false;}
   put(p,o,a.with(a.flags,0,a.stage(),System.currentTimeMillis()));p.sendMessage("You cut "+count+" willow branch"+(count>1?"es":"")+" from the tree.");return true;}});
 }

 /** Farming patch spirit tree: its "Talk to" and "Teleport" open the spirit tree network for its owner. */
 static boolean spiritTravel(Player p,WorldObject o,boolean talk){
  Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(c==null||c.type!=Native950FarmingPatches.SPIRIT||!a.grown()||!a.checked()){inspect(p,o);return true;}
  String refused=Native950SpiritTrees.usePlanted(p,o,talk);
  if(refused!=null)p.sendMessage(refused);
  return true;
 }
 /** Used by {@link Native950SpiritTrees}: whether this patch shows the player a fully grown, checked spirit tree. */
 static boolean grownSpiritTree(Player p,WorldObject o){if(!isPatch(o))return false;Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);return c!=null&&c.type==Native950FarmingPatches.SPIRIT&&a.grown()&&a.checked();}

 public static boolean clear(Player p,WorldObject o){
  if(!inReach(p,o))return false;Plot a=plot(p,o);
  if(Native950FarmingExtras.occupied(p,o.getId()))return removeScarecrow(p,o,false);
  if(a.seedId==0&&Native950FarmingSkills15.framed(a))return p.getActionManager().setAction(new PatchAction(o,a,SPADE,830,2){@Override boolean complete(Player p){ // SKILLS15: "Clear" on the vine frame removes it
   put(p,o,new Plot(a.objectId,a.x,a.y,a.plane,0,0,true,0,0,0,Math.max(1,System.currentTimeMillis())));p.sendMessage("You clear the vine frame away.");return true;}});
  if(a.seedId==0){inspect(p,o);return true;}
  Crop c=CROPS.get(a.seedId);
  if(c!=null&&c.type==Native950FarmingPatches.TREE&&a.chopped())return digStump(p,o,a,c);
  return p.getActionManager().setAction(new PatchAction(o,a,SPADE,830,2){@Override boolean complete(Player p){
   stumps(p).remove(o.getId());put(p,o,emptied(a));p.sendMessage("You clear the patch.");return true;}});
 }
 private static boolean clearNow(Player p,WorldObject o,Plot a,String message){
  return p.getActionManager().setAction(new PatchAction(o,a,0,832,2){@Override boolean complete(Player p){put(p,o,emptied(a));p.sendMessage(message);return true;}});
 }

 // ----- growth items ([[Supreme growth potions]], [[Ultra-growth potion]], [[Patch bomb]]) -----------

 static boolean growth(Player p,WorldObject o,int item){
  Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(item==PATCH_BOMB||item==LIQUID_PATCH_BOMB)return patchBomb(p,o,a,c,item);
  if(c==null){p.sendMessage("There is nothing growing here.");return true;}
  if(a.dead()||a.diseased()){p.sendMessage("The crop must be healthy for that to work.");return true;}
  if(c.type==Native950FarmingPatches.MONEY){p.sendMessage("You cannot accelerate the growth of the money tree. Time is money, friend.");return true;}
  if(a.stage()>=c.cycles){p.sendMessage("That crop is already fully grown.");return true;}
  if(item>=SUPREME_UNIVERSAL&&item<=SUPREME_UNIVERSAL+5){
   // Supreme growth potions: the universal potion works on anything, the others on the crops their seed infobox names.
   if(item!=SUPREME_UNIVERSAL&&item!=c.growthPotion){p.sendMessage("That growth potion does not work on this kind of crop.");return true;}
   return p.getActionManager().setAction(new PatchAction(o,a,0,2293,2){@Override boolean complete(Player p){
    if(!Native950Skilling.exchange(p,new Item[]{new Item(item,1)},new Item[0]))return false;
    Plot next=a.with((a.flags&STATE_MASK)&~WATERED,a.picks(),c.cycles,System.currentTimeMillis());
    if(!c.hasCheckHealth()&&c.maxPicks>0)next=next.with(next.flags,c.maxPicks,next.stage(),next.cycleAt);
    put(p,o,next);p.sendMessage("Your "+c.name().toLowerCase(Locale.ROOT)+" grows to full size.");return true;}});
  }
  int dose=-1;for(int i=0;i<ULTRA_GROWTH.length;i++)if(ULTRA_GROWTH[i]==item)dose=i;
  if(c.type==Native950FarmingPatches.SPIRIT||c.type==Native950FarmingPatches.ELDER){p.sendMessage("The potion isn't entirely safe. You don't want to risk it reacting with the magic of the "+(c.type==Native950FarmingPatches.SPIRIT?"spirit":"elder")+" tree.");return true;}
  if(c.type!=Native950FarmingPatches.TREE&&c.type!=Native950FarmingPatches.FRUIT_TREE&&c.type!=Native950FarmingPatches.CALQUAT){p.sendMessage("The ultra-growth potion only works on trees, fruit trees and calquats.");return true;}
  if((a.flags&ULTRA)!=0){p.sendMessage("It isn't safe to use two doses on the same tree.");return true;}
  final int from=item,to=ULTRA_NEXT[dose];
  return p.getActionManager().setAction(new PatchAction(o,a,0,2293,2){@Override boolean complete(Player p){
   if(!Native950Skilling.exchange(p,new Item[]{new Item(from,1)},new Item[]{new Item(to,1)}))return false;
   int stage=Math.min(c.cycles,a.stage()+2);Plot next=a.with((a.flags&STATE_MASK)|ULTRA,a.picks(),stage,a.cycleAt);
   if(stage>=c.cycles&&!c.hasCheckHealth()&&c.maxPicks>0)next=next.with(next.flags,c.maxPicks,stage,next.cycleAt);
   put(p,o,next);p.sendMessage("The potion speeds your "+c.name().toLowerCase(Locale.ROOT)+" ahead two growth stages.");return true;}});
 }
 /**
  * Patch bombs instantly harvest a fully grown patch and bank-note the produce, with every bonus the harvest would
  * normally get, up to 75 base products ([[Patch bomb]]). Trees, spirit trees and the crystal tree are refused here:
  * this port's tree harvest is the Woodcutting chop.
  */
 static boolean patchBomb(Player p,WorldObject o,Plot a,Crop c,int bomb){
  if(c==null||!a.harvestable()){p.sendMessage("The patch bomb has no effect on produce in this state.");return true;}
  if(o.getId()==66572){p.sendMessage("Patch bombs do not work on the Taverley potato patch.");return true;}
  if(c.type==Native950FarmingPatches.CRYSTAL||c.type==Native950FarmingPatches.MONEY){p.sendMessage("The patch bomb has no effect on this tree.");return true;}
  return p.getActionManager().setAction(new PatchAction(o,a,0,832,2){@Override boolean complete(Player p){
   if(!p.getInventory().containsItem(bomb,1))return false;
   int base=remaining(p,c,a,PATCH_BOMB_CAP,bound->ThreadLocalRandom.current().nextInt(bound));
   if(!deliverAll(p,o,c,a,base,bomb))return false;
   return true;}});
 }
 /** The base products still in a patch: a simulated harvest-lives run, or the picks left times the yield. */
 static int remaining(Player p,Crop c,Plot a,int cap,IntUnaryOperator rolls){
  if(!c.usesHarvestLives())return Math.min(cap,a.picks()*c.yieldPerPick*Native950FarmingPatches.flowerHarvesterRank(c.seed,p.getSkills().getLevel(Skills.FARMING)));
  if(!a.lives())return Math.min(cap,a.harvestRemaining);
  return harvestLives(c,statLevel(p),a.harvestRemaining,pairModifiers(p),Native950FarmingBoosts.lifeSavePercent(p),cap,rolls);
 }
 /**
  * Instant, noted delivery of {@code base} products plus the per-product bonuses, the per-product experience, and the
  * emptied (or regrowing) patch. {@code consumed} is an item to take in the same exchange (the patch bomb), or 0.
  */
 static boolean deliverAll(Player p,WorldObject o,Crop c,Plot a,int base,int consumed){
  IntUnaryOperator rolls=bound->ThreadLocalRandom.current().nextInt(bound);
  Map<Integer,Integer> loot=new LinkedHashMap<>();int herbXpCount=0,fruitYield=0,marrentill=0,tarromin=0;
  for(int i=0;i<base;i++){
   int produce=Native950PotionBuffs.harvestProduce(p,produceOf(c,rolls));if(produce==0)continue;
   int count=(c.type==Native950FarmingPatches.BUSH&&Native950FarmingBoosts.wolpertinger(p)?2:1)*Native950FarmingSkills15.yieldMultiplier(p,c,o.getId());
   count+=Native950FarmingBoosts.jujuExtraHerb(p,c.type,rolls)?1:0;
   if(!c.usesHarvestLives()&&i%Math.max(1,c.yieldPerPick)==0)count+=Native950FarmingBoosts.bonusProduce(p,c.type,rolls);
   if(c.usesHarvestLives()||i%Math.max(1,c.yieldPerPick)==0)count+=Native950FarmingGarden.extra(p,c,rolls);
   int grimy=produce;int clean=cleanHerb(p,c,produce);if(clean!=produce){herbXpCount+=count;Native950LeaguesGlobal.cleaned(p,grimy,count);produce=clean;}
   if(grimy==201)marrentill+=count;if(grimy==203)tarromin+=count;
   loot.merge(produce,count,Integer::sum);if(c.type==Native950FarmingPatches.FRUIT_TREE)fruitYield+=count;
   if(Native950FarmingBoosts.harmonyMoss(p,c.type,rolls))loot.merge(Native950FarmingBoosts.HARMONY_MOSS,1,Integer::sum);
  }
  if(c.type==Native950FarmingPatches.MUSHROOM){int zygomites=Native950PofDrops.zygomites(base);if(zygomites>0)loot.merge(Native950PofDrops.GLOOMSHROOM_UNCHECKED,zygomites,Integer::sum);} // BIG8 pof: amount harvested/50
  List<Item> give=new ArrayList<>();
  for(Map.Entry<Integer,Integer> e:loot.entrySet()){int note=noted(e.getKey());give.add(new Item(note>0?note:e.getKey(),e.getValue()));}
  Item[] take=consumed>0?new Item[]{new Item(consumed,1)}:new Item[0];
  // Native950Skilling.exchange needs something consumed; the cape perk consumes nothing, so it only gives.
  boolean delivered;
  if(Native950LeagueRelics.endlessBanking(p)){
   if(consumed>0&&!p.getInventory().containsItem(consumed,1))delivered=false;
   else{if(consumed>0)p.getInventory().deleteItem(consumed,1);Native950LeagueRelics.bankAll(p,give);delivered=true;}
  }else delivered=take.length>0?Native950Skilling.exchange(p,take,give.toArray(new Item[0])):Native950Skilling.giveItems(p,give.toArray(new Item[0]));
  if(!delivered){p.sendMessage("You need more room in your backpack for the noted produce.");return false;}
  if(marrentill>0)Native950LeaguesGlobal.harvested(p,201,marrentill);if(tarromin>0)Native950LeaguesGlobal.harvested(p,203,tarromin);
  Plot next=c.regrows()?a.with(a.flags,0,a.stage(),System.currentTimeMillis()):emptied(a);
  put(p,o,next);if(next.seedId==0)Native950FarmingGarden.harvested(p,a);
  for(int item:loot.keySet()){Native950AchievementEvents.harvested(p,item);Native950AchievementFarm.harvested(p,o,item);}
  if(c.type==Native950FarmingPatches.FRUIT_TREE)Native950AchievementFarm.fruit(p,fruitYield);
  if(base>0)Native950PofPerks.lastHarvest(p);
  if(p.getSkills().getLevel(Skills.FARMING)>=c.level){
   double perPick=c.harvestExperience()*(Native950FarmingBoosts.wolpertinger(p)&&c.type==Native950FarmingPatches.BUSH?2:1);
   int picks=c.usesHarvestLives()?base:(base+c.yieldPerPick-1)/Math.max(1,c.yieldPerPick);
   if(c.checkOnFirstPick()&&!a.checked())award(p,o.getId(),c.checkXp,XP_GATHER,c.level);
   award(p,o.getId(),perPick*picks,XP_GATHER,c.level);
  }
  if(herbXpCount>0)herbloreXp(p,c,herbXpCount);
  p.sendMessage("You harvest the whole patch at once; the produce is noted.");
  return true;
 }

 // ----- harvesting -----------------------------------------------------------------------------

 /** Harvest animations: 2282 herb, 2292 flower, 2280 fruit, 2281 bush, 830 spade. */
 static int harvestAnimation(Crop c){
  switch(c.type){
   case Native950FarmingPatches.HERB: case Native950FarmingPatches.VINE_HERB: return 2282;
   case Native950FarmingPatches.FLOWER: case Native950FarmingPatches.VINE_FLOWER: return 2292;
   case Native950FarmingPatches.FRUIT_TREE: case Native950FarmingPatches.CRYSTAL: case Native950FarmingPatches.MONEY: return 2280;
   case Native950FarmingPatches.BUSH: case Native950FarmingPatches.VINE_BUSH: return 2281;
   default: return 830;
  }
 }
 static int produceOf(Crop c,IntUnaryOperator rolls){
  if(c.alternatives.length==0)return c.produce;
  int pick=rolls.applyAsInt(c.alternatives.length+1);
  return pick==0?c.produce:c.alternatives[pick-1];
 }
 /** Crop / master farmer outfit: grimy herbs come out clean when the player has the Herblore level to clean them. */
 static int cleanHerb(Player p,Crop c,int produce){
  if((c.type!=Native950FarmingPatches.HERB&&c.type!=Native950FarmingPatches.VINE_HERB)||!Native950FarmingBoosts.cropEffects(p))return produce;
  Native950Production.Recipe r=Native950Production.cleaning(produce);
  if(r==null||p.getSkills().getLevel(Skills.HERBLORE)<r.level||r.produced().length==0)return produce;
  return r.produced()[0].getId();
 }
 private static void herbloreXp(Player p,Crop c,int count){Native950Production.Recipe r=Native950Production.cleaning(c.produce);if(r!=null)p.getSkills().addXp(Skills.HERBLORE,r.xp*count);}

 public static boolean harvest(Player p,WorldObject o){
  if(!inReach(p,o))return false;Plot a=plot(p,o);Crop c=CROPS.get(a.seedId);
  if(c==null||!a.harvestable()){inspect(p,o);return true;}
  final boolean lives=c.usesHarvestLives();
  return p.getActionManager().setAction(new Action(){Plot expected=a;WorldTile origin;Object controller;
   @Override public boolean start(Player p){origin=new WorldTile(p);controller=p.getControlerManager().getControler();
    if(!inReach(p,o)||(lives&&!hasTool(p,SPADE))){p.sendMessage("Bring a spade to harvest this patch.");return false;}
    p.setNextFaceWorldTile(o);setActionDelay(p,1);return true;}
   @Override public boolean process(Player p){return inReach(p,o)&&p.matches(origin)&&controller==p.getControlerManager().getControler()&&!Native950Thieving.underCombat(p)&&same(expected,plot(p,o))&&expected.harvestable()&&(!lives||hasTool(p,SPADE));}
   @Override public int processWithDelay(Player p){
    if(!process(p))return -1;
    // SKILLS15 [[Nightshade patch]]: "Players must pick nightshade with gloves equipped, or they will be hit for 20 poison damage instead of harvesting".
    if(Native950FarmingSkills15.poisons(c)&&!Native950FarmingSkills15.safeGloves(p)){Native950FarmingSkills15.nightshadePoison(p);return -1;}
    IntUnaryOperator rolls=bound->ThreadLocalRandom.current().nextInt(bound);
    // Farming cape family: "a 5% chance per action to instantly harvest all remaining resources from a crop ... and
    // notes the harvested crops automatically" (Template:Skill cape perks).
    if(o.getId()!=66572&&Native950SkillcapePerks.farming(p)&&capeRoll.applyAsInt(100)<5&&c.type!=Native950FarmingPatches.CRYSTAL&&c.type!=Native950FarmingPatches.MONEY){
     int base=remaining(p,c,expected,Integer.MAX_VALUE/4,rolls);
     p.setNextAnimation(new Animation(harvestAnimation(c)));
     if(deliverAll(p,o,c,expected,base,0))p.sendMessage("Your Farming cape lets you harvest everything at once.");
     return -1;
    }
    if(o.getId()!=66572&&Native950LeagueRelics.naturesNetwork(p)&&c.type!=Native950FarmingPatches.CRYSTAL&&c.type!=Native950FarmingPatches.MONEY){
     int base=remaining(p,c,expected,Integer.MAX_VALUE/4,rolls);
     p.setNextAnimation(new Animation(harvestAnimation(c)));
     if(deliverAll(p,o,c,expected,base,0))p.sendMessage("Nature's Network harvests the patch at once.");
     return -1;
    }
    int produce=Native950PotionBuffs.harvestProduce(p,produceOf(c,rolls));
    int count=lives?1:c.yieldPerPick*Native950FarmingPatches.flowerHarvesterRank(c.seed,p.getSkills().getLevel(Skills.FARMING));
    count*=Native950FarmingSkills15.yieldMultiplier(p,c,o.getId()); // SKILLS15: elite Morytania mushrooms, hard Desert cacti
    if(c.type==Native950FarmingPatches.CRYSTAL)count=Native950FarmingBoosts.crystalBlossoms(p);
    boolean wolp=c.type==Native950FarmingPatches.BUSH&&Native950FarmingBoosts.wolpertinger(p);
    if(wolp)count*=2;
    int extra=(Native950FarmingBoosts.jujuExtraHerb(p,c.type,rolls)?1:0)+(lives?0:Native950FarmingBoosts.bonusProduce(p,c.type,rolls))+Native950FarmingGarden.extra(p,c,rolls);
    int grimy=produce;int clean=cleanHerb(p,c,produce);boolean cleaned=clean!=produce;produce=clean;
    List<Item> give=new ArrayList<>();
    if(produce!=0)give.add(new Item(produce,count+extra));
    if(Native950FarmingBoosts.harmonyMoss(p,c.type,rolls))give.add(new Item(Native950FarmingBoosts.HARMONY_MOSS,1));
    if(c.type==Native950FarmingPatches.MUSHROOM&&Native950PofDrops.zygomites(count+extra)>0)give.add(new Item(Native950PofDrops.GLOOMSHROOM_UNCHECKED,1)); // BIG8 pof: 1/50 Gloomshroom zygomite per mushroom
    if(!give.isEmpty()&&!Native950HerbloreBag.receiveHarvest(p,produce,count,give.toArray(new Item[0]))){p.sendMessage("Your backpack is full. Your remaining harvest stays in the patch.");return -1;}
    if(cleaned)Native950LeaguesGlobal.cleaned(p,grimy,count+extra);
    Native950LeaguesGlobal.harvested(p,grimy,count+extra);
    if(o.getId()==7847&&c.seed==58976)Native950LeaguesGlobal.starbloom(p);
    if(o.getId()==18816&&c.type==Native950FarmingPatches.HERB)Native950LeaguesGlobal.trollHerb(p);
    Plot next;
    if(lives){
     int left=expected.lives()?(losesLife(c,statLevel(p),expected.harvestRemaining,pairModifiers(p),Native950FarmingBoosts.lifeSavePercent(p),rolls)?expected.harvestRemaining-1:expected.harvestRemaining)
       :expected.harvestRemaining-1;
     next=left==0?emptied(a)
       :new Plot(a.objectId,a.x,a.y,a.plane,a.seedId,a.plantedAt,true,a.compost,left,expected.flags,expected.cycleAt);
    }else{int left=expected.picks()-1;
     long anchor=c.regrows()&&expected.picks()>=c.maxPicks?System.currentTimeMillis():expected.cycleAt;
     int flags=c.checkOnFirstPick()?expected.flags|CHECKED:expected.flags;
     next=left==0&&!c.regrows()?emptied(a)
       :expected.with(flags,left,expected.stage(),anchor);
    }
    boolean firstPick=c.checkOnFirstPick()&&!expected.checked();
    expected=next;put(p,o,next);if(next.seedId==0)Native950FarmingGarden.harvested(p,a);
    if(produce!=0){Native950AchievementEvents.harvested(p,produce);Native950AchievementFarm.harvested(p,o,produce);if(c.type==Native950FarmingPatches.FRUIT_TREE)Native950AchievementFarm.fruit(p,count+extra);}
    if(!next.harvestable())Native950PofPerks.lastHarvest(p);
    // Farming "Temporary boosts": "If players do not have the required Farming level when they harvest a crop, they will not receive experience."
    if(p.getSkills().getLevel(Skills.FARMING)>=c.level){
     if(firstPick)award(p,o.getId(),c.checkXp,XP_GATHER,c.level,c,a.compost);
     award(p,o.getId(),c.harvestExperience()*(wolp?2:1),XP_GATHER,c.level,c,a.compost);
    }
    if(cleaned)herbloreXp(p,c,count+extra);
    p.setNextAnimation(new Animation(harvestAnimation(c)));
    if(c.type==Native950FarmingPatches.MONEY&&next.seedId==0)p.sendMessage("The money tree disappears!");
    else if(next.seedId==0)p.sendMessage("The patch is empty and ready for more seeds.");
    return next.seedId==0||!next.harvestable()?-1:2;}
   @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
  });
 }

 private abstract static class PatchAction extends Action {final WorldObject object;final Plot before;final int tool,animation,delay;WorldTile origin;Object controller;boolean finished;PatchAction(WorldObject o,Plot a,int tool,int animation,int delay){object=o;before=a;this.tool=tool;this.animation=animation;this.delay=delay;}
  @Override public boolean start(Player p){origin=new WorldTile(p);controller=p.getControlerManager().getControler();if(!inReach(p,object)||tool>0&&!hasTool(p,tool)){if(tool>0)p.sendMessage("You need "+Native950Production.name(tool)+" in your backpack or tool belt.");return false;}p.setNextFaceWorldTile(object);if(animation>0)p.setNextAnimation(new Animation(animation));setActionDelay(p,delay);return true;}
  @Override public boolean process(Player p){return !finished&&inReach(p,object)&&p.matches(origin)&&controller==p.getControlerManager().getControler()&&!Native950Thieving.underCombat(p)&&same(before,plot(p,object))&&(tool==0||hasTool(p,tool));}
  @Override public int processWithDelay(Player p){if(!process(p))return -1;finished=true;complete(p);return p.getActionManager().getAction()==this?-1:0;}abstract boolean complete(Player p);
  @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
 }

 public static Native950ItemCatalog.Entry itemEntry(int id){Native950ItemCatalog.Entry e=Native950FarmingConstructionAssets.entry(id);return e!=null?e:Native950FarmingPatches.entry(id);}
 public static List<Native950ItemCatalog.Entry> itemEntries(){List<Native950ItemCatalog.Entry> all=new ArrayList<>(Native950FarmingConstructionAssets.entries());Set<Integer> seen=new HashSet<>();for(Native950ItemCatalog.Entry e:all)seen.add(e.id);for(Native950ItemCatalog.Entry e:Native950FarmingPatches.entries())if(seen.add(e.id))all.add(e);return Collections.unmodifiableList(all);}

 /**
  * Verifies both pin stores and then every varbit value any saved plot can publish: each crop's
  * growth, watered, diseased, dead, check-health, pick and stump morphs must resolve to a loaded,
  * pinned object on every patch of that crop's family.
  */
 public static void verifyCacheBindings(){
  Native950FarmingConstructionAssets.verify();Native950FarmingPatches.verify();Native950FarmingSkills15.verify();
  for(Map.Entry<Integer,Integer> patch:PATCHES.entrySet()){
   int id=patch.getKey();WorldObject probe=new WorldObject(id,10,0,3217,3257,0);
   if(!isPatch(probe))throw new IllegalStateException("Invalid farming patch "+id);
   int[] transforms=ObjectDefinitions.getObjectDefinitions(id).transforms;
   for(Crop c:CROPS.values()){
    if(c.type!=patch.getValue()||!c.allows(id))continue;
    Native950FarmingPatches.Stages s=c.stageTable(id);
    for(int value:reachable(c,s))check(id,transforms,value,c.seed);
   }
  }
 }
 private static List<Integer> reachable(Crop c,Native950FarmingPatches.Stages s){
  List<Integer> values=new ArrayList<>();
  for(int stage=0;stage<=c.cycles;stage++){
   values.add(Native950FarmingPatches.Stages.at(s.growth,Math.max(0,Math.min(stage,c.cycles-1))));
   if(s.watered.length>0)values.add(Native950FarmingPatches.Stages.at(s.watered,Math.max(0,Math.min(stage,c.cycles-1))));
   if(s.diseased.length>0)values.add(Native950FarmingPatches.Stages.at(s.diseased,stage));
   if(s.dead.length>0)values.add(Native950FarmingPatches.Stages.at(s.dead,stage));
  }
  if(s.hasCheck())values.add(s.check);
  if(s.stump>=0)values.add(s.stump);
  if(s.ready>=0)values.add(s.ready);
  if(s.hasPicks())for(int picks=0;picks<=c.maxPicks;picks++)values.add(s.pickBase+picks);
  if(Native950FarmingSkills15.needsFrame(c.seed))values.add(Native950FarmingSkills15.FRAME_VALUE); // SKILLS15: the empty vine frame
  return values;
 }
 private static void check(int patch,int[] transforms,int value,int seed){
  if(value<0)return;
  if(value>=transforms.length-1||transforms[value]<0||!pinned("object",transforms[value]))
   throw new IllegalStateException("Farming patch "+patch+" cannot show seed "+seed+" morph value "+value);
 }
}
