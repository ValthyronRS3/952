package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.cache.loaders.ObjectDefinitions;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.game.player.Skills;import com.rs.game.player.actions.Action;import java.util.*;import com.rs.game.hitbar.impl.MiningHitBar;
/** Fourth950 Archaeology pass: cache-driven hotspots, restorations, material caches and screening. */
public final class Native950Archaeology {
 public static final int MATERIAL_SLOTS=64;private static final String STATE="native950.archaeology.materials";
 private static final String HP="native950.archaeology.hp.",HISTORY="native950.archaeology.artefacts",UNCOVERED="native950.archaeology.uncovered";
 // Stable saved slot mapping: append only. Slots0..3 predate this pass and every save depends on them.
 static final int[] SEED_MATERIAL_IDS={49444,49445,49460,49514};
 private static final int[] MATTOCKS={49539,49542,49545,49548,49551,49554,49557,49560,49562,49564,49566,49571,49574,49581,49584,49534,49582,49583,59630,49569,49572,49575,49586}; // BIG8P2 archaeology: + augmented dragon/crystal/Imcando/Tony's
 // Wiki Mattocks table (precision/focus), paired with the950 item identities and their771 level.
 private static final int[] PRECISION={5,10,15,20,25,30,40,50,60,70,50,60,70,80,85,5,80,80,80,50,60,70,85};
 private static final int[] FOCUS={0,1,1,2,2,3,3,4,5,6,4,5,6,7,9,0,7,7,7,4,5,6,9};
 private static boolean material(int[] ids,int id){if(ids==null)return false;for(int n:ids)if(n==id)return true;return false;}
 private static final String[] MATTOCK_NAMES={"Bronze mattock","Iron mattock","Steel mattock","Mithril mattock","Adamant mattock","Rune mattock","Orikalkum mattock","Necronium mattock","Bane mattock","Elder rune mattock","Dragon mattock","Crystal mattock","Imcando mattock","Mattock of Time and Space","Guildmaster Tony's mattock","Bronze mattock","Augmented Mattock of Time and Space","Augmented Mattock of Time and Space (uncharged)","Pickaxe of the Ages","Augmented dragon mattock","Augmented crystal mattock","Augmented Imcando mattock","Augmented Guildmaster Tony's mattock"};
 // Module:Skill_calc/Archaeology/data: p.tick=4, p.successprobability=0.21, p.soilprobability=0.14;
 // Module:Archaeology Hotspot Calculator Module: s = 0.21 + focus*0.0111, damage per hit = precision.
 static final int EXCAVATION_TICKS=4,SOIL_PERCENT=14,BASE_SUCCESS=2100,FOCUS_SUCCESS=111;
 static final int ARTEFACT_HISTORY=5;
 // Screening: wiki Screening level bands and the stat_random material-yield formula.
 private static final int[] SCREEN_LEVELS={1,38,71,93,111},SCREEN_XP={1,3,5,12,20};
 private static final int SCREEN_TICKS=3,SCREEN_ARTEFACT_CHANCE=1000,SCREEN_ROLL=2550000,SCREEN_MULTIPLIER=10000;
 // Wiki Screening#Formula runs exactly ONE stat_random roll per heap of soil: nothing, one artefact
 // (1/1000) or one material. Item param 2646 is a recipe discriminator (1 restoration, 2 soil, and
 // 40 / 67 on two unrelated950 rows), NOT a roll count, so it must not multiply the yield.
 private static final int SCREEN_ROLLS=1;
 private static final int[] SUPPORT_STATIONS={115421,125133},STORAGE_CONTAINERS={116438,117403,117404,125134,129017},DONATION_BINS={115423};
 private static Object store;private static List<Native950Production.Recipe> recipes;private static Map<Integer,Integer> chronotes;

 // ---------------------------------------------------------------- materials
 static int[] materialIds(){return Cache.STORE==null?SEED_MATERIAL_IDS:Native950ArchaeologyData.materialIds();}
 public static int[] materials(Player p){Object v=p.getTemporaryAttributtes().get(STATE);if(!(v instanceof int[])){v=new int[MATERIAL_SLOTS];p.getTemporaryAttributtes().put(STATE,v);}return ((int[])v).clone();}
 public static void restoreMaterials(Player p,int[] v){if(v==null){p.getTemporaryAttributtes().put(STATE,new int[MATERIAL_SLOTS]);return;}if(v.length!=MATERIAL_SLOTS)throw new IllegalArgumentException("Archaeology material slots");for(int n:v)if(n<0)throw new IllegalArgumentException("Negative Archaeology materials");p.getTemporaryAttributtes().put(STATE,v.clone());}
 static int materialSlot(int id){int[] ids=materialIds();for(int i=0;i<ids.length&&i<MATERIAL_SLOTS;i++)if(ids[i]==id)return i;return -1;}
 static String materialName(int id){int slot=materialSlot(id);return slot<0?Native950Production.name(id):Native950ArchaeologyData.materialName(slot);}

 // -------------------------------------------------------------- legacy save
 // Versions1-4 stored one bronze-unit counter for the two third-pass hotspots. The counters are
 // still produced and consumed so old saves keep their meaning; the version-5 block below owns the
 // real per-hotspot state and overwrites these when present.
 private static final int[] LEGACY_OBJECTS={116393,117101};private static final int[] LEGACY_CAPS={10,32};
 private static final String[] LEGACY_KEYS={"native950.archaeology.progress.CENTURION","native950.archaeology.progress.VENATOR"};
 public static int[] validateExcavationProgress(int[] values){
  if(values==null||values.length!=LEGACY_OBJECTS.length)throw new IllegalArgumentException("Archaeology excavation slots");
  int[] copy=values.clone();for(int i=0;i<copy.length;i++)if(copy[i]<0||copy[i]>LEGACY_CAPS[i])throw new IllegalArgumentException("Invalid Archaeology excavation progress");return copy;
 }
 private static Native950ArchaeologyData.Hotspot legacy(int index){return Cache.STORE==null?null:Native950ArchaeologyData.hotspot(LEGACY_OBJECTS[index]);}
 public static int[] excavationProgress(Player p){
  int[] values=new int[LEGACY_OBJECTS.length];
  for(int i=0;i<values.length;i++){
   Native950ArchaeologyData.Hotspot h=legacy(i);
   if(h!=null){int done=h.hitpoints-remaining(p,h);values[i]=Math.max(0,Math.min(LEGACY_CAPS[i],(int)((long)done*LEGACY_CAPS[i]/h.hitpoints)));}
   else{Object saved=p.getTemporaryAttributtes().get(LEGACY_KEYS[i]);if(saved instanceof Integer)values[i]=(Integer)saved;}
  }
  return validateExcavationProgress(values);
 }
 public static void restoreExcavationProgress(Player p,int[] values){
  int[] copy=validateExcavationProgress(values);
  for(int i=0;i<copy.length;i++){
   p.getTemporaryAttributtes().put(LEGACY_KEYS[i],copy[i]);
   Native950ArchaeologyData.Hotspot h=legacy(i);if(h==null)continue;
   int done=(int)((long)copy[i]*h.hitpoints/LEGACY_CAPS[i]);setRemaining(p,h,h.hitpoints-done);
  }
 }

 // ------------------------------------------------- version-5 saved sections
 /** {objectId, remainingHitpoints} pairs for every hotspot the player has partly excavated. */
 public static int[] captureHotspots(Player p){
  List<Integer> out=new ArrayList<>();
  if(Cache.STORE!=null)for(Native950ArchaeologyData.Hotspot h:Native950ArchaeologyData.hotspots()){
   Object v=p.getTemporaryAttributtes().get(HP+h.objects[0]);if(!(v instanceof Integer))continue;
   int remaining=(Integer)v;if(remaining<0||remaining>=h.hitpoints)continue;
   out.add(h.objects[0]);out.add(remaining);if(out.size()>=512)break;
  }
  return validateHotspots(ints(out));
 }
 /** Replaces the whole table: every hotspot not named by the snapshot goes back to full progress. */
 public static void restoreHotspots(Player p,int[] pairs){
  int[] copy=validateHotspots(pairs);if(Cache.STORE==null)return;
  for(Native950ArchaeologyData.Hotspot h:Native950ArchaeologyData.hotspots())p.getTemporaryAttributtes().remove(HP+h.objects[0]);
  for(int i=0;i+1<copy.length;i+=2){
   Native950ArchaeologyData.Hotspot h=Native950ArchaeologyData.hotspot(copy[i]);if(h==null)continue;
   setRemaining(p,h,Math.max(0,Math.min(h.hitpoints,copy[i+1])));
  }
 }
 public static int[] validateHotspots(int[] pairs){
  if(pairs==null)return new int[0];
  if((pairs.length&1)!=0||pairs.length>512)throw new IllegalArgumentException("Archaeology hotspot state");
  for(int i=0;i<pairs.length;i+=2)if(pairs[i]<1||pairs[i]>200000||pairs[i+1]<0||pairs[i+1]>1000000)throw new IllegalArgumentException("Archaeology hotspot state");
  return pairs.clone();
 }
 /** Most recent first; wiki bad-luck mitigation halves a repeat inside the last five artefacts. */
 public static int[] captureArtefactHistory(Player p){Object v=p.getTemporaryAttributtes().get(HISTORY);return validateArtefactHistory(v instanceof int[]?(int[])v:new int[0]);}
 public static void restoreArtefactHistory(Player p,int[] ids){p.getTemporaryAttributtes().put(HISTORY,validateArtefactHistory(ids));}
 public static int[] validateArtefactHistory(int[] ids){
  if(ids==null)return new int[0];if(ids.length>ARTEFACT_HISTORY)throw new IllegalArgumentException("Archaeology artefact history");
  for(int id:ids)if(id<1||id>65534)throw new IllegalArgumentException("Archaeology artefact history");return ids.clone();
 }
 /** Hotspot object ids whose one-off uncover experience has already been paid. */
 public static int[] captureUncovered(Player p){Object v=p.getTemporaryAttributtes().get(UNCOVERED);return validateUncovered(v instanceof int[]?(int[])v:new int[0]);}
 public static void restoreUncovered(Player p,int[] ids){p.getTemporaryAttributtes().put(UNCOVERED,validateUncovered(ids));}
 public static int[] validateUncovered(int[] ids){
  if(ids==null)return new int[0];if(ids.length>256)throw new IllegalArgumentException("Archaeology uncovered hotspots");
  for(int id:ids)if(id<1||id>200000)throw new IllegalArgumentException("Archaeology uncovered hotspots");return ids.clone();
 }
 private static int[] ints(List<Integer> list){int[] out=new int[list.size()];for(int i=0;i<out.length;i++)out[i]=list.get(i);return out;}

 // ------------------------------------------------------------- object kinds
 public static Native950ArchaeologyData.Hotspot hotspot(WorldObject o){
  if(o==null||Cache.STORE==null||!Native950ArchaeologyAssets.pin("object",o.getId())||!o.getDefinitions().loaded||o.getDefinitions().transforms!=null)return null;
  Native950ArchaeologyData.Hotspot h=Native950ArchaeologyData.hotspot(o.getId());
  return h!=null&&h.name.equals(o.getDefinitions().name)?h:null;
 }
 static Native950ArchaeologyData.Cache2 cache(WorldObject o){
  if(o==null||Cache.STORE==null||!Native950ArchaeologyAssets.pin("object",o.getId())||!o.getDefinitions().loaded||o.getDefinitions().transforms!=null)return null;
  Native950ArchaeologyData.Cache2 c=Native950ArchaeologyData.cache(o.getId());
  return c!=null&&c.name.equals(o.getDefinitions().name)?c:null;
 }
 public static boolean isExcavation(WorldObject o){return hotspot(o)!=null;}
 public static boolean isCache(WorldObject o){return cache(o)!=null;}
 private static boolean named(WorldObject o,int[] ids,String name){
  if(o==null||Cache.STORE==null)return false;for(int id:ids)if(o.getId()==id)
   return Native950ArchaeologyAssets.pin("object",id)&&o.getDefinitions().loaded&&o.getDefinitions().transforms==null&&name.equals(o.getDefinitions().name);
  return false;
 }
 public static boolean isStation(WorldObject o){return named(o,SUPPORT_STATIONS,"Archaeologist's workbench");}
 public static boolean isStorage(WorldObject o){
  if(o!=null&&o.getId()==115422)return true; // Campus container: the drawn form is a material storage container
  return named(o,STORAGE_CONTAINERS,"Material storage container");
 }
 public static boolean isDonationBin(WorldObject o){return named(o,DONATION_BINS,"Museum donation bin");}
 public static boolean accepts(WorldObject o,int option){
  if(Native950ArchaeologyTutorial.accepts(o,option))return true;
  if(Native950ArchaeologyResearchData.isStudy(o))return option==1; // BIG8P2: study scenery (multilocs whose varbit state shows "Study")
  if(Native950ArchaeologyMysterySteps.handlesObject(o))return option==1; // BIG8P2: puzzle-mystery scenery (fort debris/entrance, empty grave)
  if(Native950ArchaeologyRelics.isMonolith(o))return Native950ArchaeologyRelics.accepts(o,option); // BIG8: before null early-out - tutorial Interact sits in options[1]
  if(o==null||option<1||option>5||o.getDefinitions().options==null||option>o.getDefinitions().options.length)return false;
  String op=o.getDefinitions().options[option-1];
  if(o.getId()==115422&&(option==1||"Inspect".equals(op)||"Store".equals(op)||"Deposit all".equals(op)||"Configure".equals(op)))return true;
  if(op==null)return false;
  if(isExcavation(o)||isCache(o))return "Excavate".equals(op)||"Survey".equals(op);
  if(isStation(o))return "Restore".equals(op)||"Store".equals(op);
  if(isStorage(o))return "Store".equals(op)||"Deposit all".equals(op)||"Configure".equals(op)||"Inspect".equals(op);
  if(isDonationBin(o))return "Donate".equals(op)||"Donate all".equals(op);
  if(Native950ArchaeologyResearch.isNotes(o))return "Manage".equals(op); // BIG8: research
  if(Native950ArchaeologyTravel.isDigSitesMap(o))return "View".equals(op); // BIG8: dig site fast travel
  if(Native950ArchaeologyCart.isCart(o))return "Deposit materials".equals(op); // BIG8: materials cart
  return false;
 }
 static boolean reach(Player p,WorldObject o){return p!=null&&p.isNative950()&&Native950Runecrafting.stationary(p)&&p.getNextWalkDirection()==-1&&!p.hasTeleported()&&(!(o instanceof Native950ArchaeologyTutorial.StorageView)||((Native950ArchaeologyTutorial.StorageView)o).viewer==p)&&Native950Mining.current(o)&&Native950Mining.inReach(p,o);}

 // ------------------------------------------------------------------ mattock
 static int precision(int id){for(int i=0;i<MATTOCKS.length;i++)if(MATTOCKS[i]==id)return PRECISION[i];return 0;}
 static int focus(int id){for(int i=0;i<MATTOCKS.length;i++)if(MATTOCKS[i]==id)return FOCUS[i];return 0;}
 static boolean usableMattock(Player p,int id){
  int index=-1;for(int i=0;i<MATTOCKS.length;i++)if(MATTOCKS[i]==id)index=i;
  if(index<0||!Native950ArchaeologyAssets.item(id))return false;ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
  return MATTOCK_NAMES[index].equals(d.name)&&d.getCSOpcode(770,-1)==Skills.ARCHAEOLOGY&&d.getCSOpcode(771,0)>0
          &&p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY)>=d.getCSOpcode(771,0);
 }
 /** Equipped tool has priority, otherwise choose the strongest usable carried tool. */
 static int mattock(Player p){
  int equipped=p.getEquipment().getWeaponId();if(usableMattock(p,equipped))return equipped;
  int best=-1;for(int id:MATTOCKS)if(p.getInventory().containsItem(id,1)&&usableMattock(p,id)&&!Native950ArchaeologyInvention.augmented(id)&&precision(id)>precision(best))best=id; // BIG8P2 archaeology: augmented mattocks work wielded only
  if(best>=0)return best;
  for(int id:Native950Toolbelt.tools(p))if(usableMattock(p,id)&&precision(id)>precision(best))best=id;
  return best;
 }

 // --------------------------------------------------------------- excavation
 static int remaining(Player p,Native950ArchaeologyData.Hotspot h){
  Object v=p.getTemporaryAttributtes().get(HP+h.objects[0]);
  return v instanceof Integer?Math.max(0,Math.min(h.hitpoints,(Integer)v)):h.hitpoints;
 }
 static void setRemaining(Player p,Native950ArchaeologyData.Hotspot h,int remaining){p.getTemporaryAttributtes().put(HP+h.objects[0],Math.max(0,Math.min(h.hitpoints,remaining)));}
 static boolean uncovered(Player p,Native950ArchaeologyData.Hotspot h){for(int id:captureUncovered(p))if(id==h.objects[0])return true;return false;}
 static void markUncovered(Player p,Native950ArchaeologyData.Hotspot h){
  int[] old=captureUncovered(p);if(old.length>=256)return;
  int[] next=Arrays.copyOf(old,old.length+1);next[old.length]=h.objects[0];restoreUncovered(p,next);
 }
 /** BIG8: one hit's progress damage - boosted precision, fraction kept in expectation, x focus multiplier on a 100% sprite hit. */
 static int damage(Player p,int tool,boolean sprite40,int focusMultiplier){
  double precision=Native950ArchaeologyBoosts.precision(p,precision(tool),sprite40)*Math.max(1,focusMultiplier);
  int whole=(int)Math.floor(precision);double fraction=precision-whole;
  return whole+(fraction>0&&com.rs.utils.Utils.random(10000)<(int)Math.round(fraction*10000)?1:0);
 }
 /** BIG8: every Archaeology XP award goes through here - outfit, and at hotspots tea and sprite focus. */
 static void addXp(Player p,double xp,boolean hotspot,int spriteFocus){
  double total=xp*Native950ArchaeologyBoosts.xpMultiplier(p,hotspot,spriteFocus); // Inspire Effort applies in Skills (native XP path)
  if(total<=0)return;p.getSkills().addXp(Skills.ARCHAEOLOGY,total);Native950SkillingPets.experience(p,Skills.ARCHAEOLOGY,total);
 }
 static void addXp(Player p,double xp,boolean hotspot){addXp(p,xp,hotspot,0);}
 static Item[] compact(Item[] items){
  List<Item> out=new ArrayList<>();
  for(Item it:items)if(it!=null&&it.getAmount()>0)out.add(it);
  return out.toArray(new Item[0]);
 }
 /** Success chance in ten-thousandths: 0.21 + focus x 0.0111 (calculator module). */
 static int successChance(int mattockId){return Math.min(10000,BASE_SUCCESS+FOCUS_SUCCESS*focus(mattockId));}
 static int roll(int[] ids,int[] weights,int total,int pick){
  if(ids.length==0)return -1;int seen=0;
  for(int i=0;i<ids.length;i++){seen+=weights[i];if(pick<seen)return ids[i];}
  return ids[ids.length-1];
 }
 /** Wiki bad-luck mitigation: halve the weight once per occurrence in the last five artefacts. */
 static int[] artefactWeights(Player p,Native950ArchaeologyData.Hotspot h){
  int[] history=captureArtefactHistory(p),out=new int[h.artefacts.length];
  for(int i=0;i<out.length;i++){int repeats=0;for(int id:history)if(id==h.artefacts[i])repeats++;out[i]=Math.max(1,h.artefactWeights[i]>>Math.min(20,repeats));}
  return out;
 }
 static void recordArtefact(Player p,int id){
  int[] old=captureArtefactHistory(p);int[] next=new int[Math.min(ARTEFACT_HISTORY,old.length+1)];next[0]=id;
  for(int i=1;i<next.length;i++)next[i]=old[i-1];restoreArtefactHistory(p,next);
 }
 static void progressBar(Player p,Native950ArchaeologyData.Hotspot h,int remaining,boolean remove){
  p.getNextHitBars().removeIf(bar->bar instanceof MiningHitBar&&bar.getType()==MiningHitBar.PROGRESS);
  p.getNextHitBars().add(remove?MiningHitBar.removeProgress():MiningHitBar.progress((h.hitpoints-Math.max(0,Math.min(h.hitpoints,remaining)))*100/h.hitpoints));
 }
 public static boolean start(Player p,WorldObject o){
  if(o!=null&&o.getId()==116393)return Native950ArchaeologyTutorial.excavate(p,o);
  Native950ArchaeologyData.Hotspot h=hotspot(o);
  if(h!=null)return p!=null&&p.getActionManager().setAction(new Excavation(o,h));
  Native950ArchaeologyData.Cache2 c=cache(o);
  return c!=null&&p!=null&&p.getActionManager().setAction(new CacheExcavation(o,c));
 }
 /** Survey reports the hotspot's requirement and loot; retail opens an unbound client popup. */
 public static boolean survey(Player p,WorldObject o){
  Native950ArchaeologyData.Hotspot h=hotspot(o);Native950ArchaeologyData.Cache2 c=cache(o);
  if(p==null||(h==null&&c==null))return false;
  if(h!=null){
   p.sendMessage(h.name+" - Archaeology level "+h.level+", "+h.hitpoints+" excavation progress, "+h.digsite+".");
   StringBuilder materials=new StringBuilder();for(int id:h.materials){if(materials.length()>0)materials.append(", ");materials.append(Native950Production.name(id));}
   StringBuilder artefacts=new StringBuilder();for(int id:h.artefacts){if(artefacts.length()>0)artefacts.append(", ");artefacts.append(Native950Production.name(id));}
   p.sendMessage("Materials: "+materials+".");p.sendMessage("Artefacts: "+artefacts+".");
   if(h.soil!=0)p.sendMessage("Soil: "+Native950Production.name(h.soil)+".");
   p.sendMessage("Remaining progress to the next artefact: "+remaining(p,h)+".");
  }else{
   p.sendMessage(c.name+" - yields "+Native950Production.name(c.material)+"; material caches never contain artefacts.");
  }
  return true;
 }
 /** Survivalist: half of discovered artefacts are restored on the spot and pay the restoration experience. */
 private static Item survivalRestore(Player p,int damaged){
  if(!Native950LeagueRelics.survivalist(p)||com.rs.utils.Utils.random(2)!=0)return null;
  for(Native950Production.Recipe r:recipes()){
   boolean match=false;
   for(Item in:r.consumed())if(materialSlot(in.getId())<0&&in.getId()==damaged)match=true;
   if(!match||r.produced().length==0)continue;
   addXp(p,r.xp,false);
   return new Item(r.produced()[0].getId(),r.produced()[0].getAmount());
  }
  return null;
 }
 private static final class Excavation extends Action {
  final WorldObject object;final Native950ArchaeologyData.Hotspot site;WorldTile origin;Object controller;
  Excavation(WorldObject o,Native950ArchaeologyData.Hotspot site){object=o;this.site=site;}
  String refusal(Player p){
   if(!reach(p,object)||hotspot(object)!=site)return "Move beside the excavation spot first.";
   if(p.getSkills().getLevel(Skills.ARCHAEOLOGY)<site.level)return "You need Archaeology level "+site.level+" to excavate these remains."; // BIG8P2: boostable (Archaeology potion, cup of soil tea)
   if(mattock(p)<0)return "You need a mattock you can use in your backpack, weapon slot, or tool belt.";return null;
  }
  public boolean start(Player p){String why=refusal(p);if(why!=null){p.sendMessage(why);return false;}origin=new WorldTile(p);controller=p.getControlerManager().getControler();p.setNextFaceWorldTile(object);progressBar(p,site,remaining(p,site),false);p.sendMessage("You excavate with your "+Native950Production.name(mattock(p)).toLowerCase(Locale.ROOT)+".");setActionDelay(p,1);return true;}
  public boolean process(Player p){return origin!=null&&p.matches(origin)&&controller==p.getControlerManager().getControler()&&!Native950Thieving.underCombat(p)&&refusal(p)==null;}
  public int processWithDelay(Player p){
   if(!process(p))return -1;
   // BIG8: time sprite focus, shop precision upgrade, outfit/consumable/relic boosts (Native950ArchaeologyBoosts).
   int tool=mattock(p);Item aug=Native950ArchaeologyInvention.tool(p,tool); // BIG8P2 archaeology: augmented mattock charge, perks, item XP
   if(!Native950ArchaeologyInvention.charge(p,tool))return -1;
   int focusHit=Native950ArchaeologyTimeSprites.attempt(p,object),spriteFocus=Native950ArchaeologyTimeSprites.focus(p);
   boolean hasty=focusHit<=1&&Native950ArchaeologyInvention.hasty(p,aug);
   int left=Math.max(0,remaining(p,site)-damage(p,tool,spriteFocus>=40,focusHit)*(hasty?3:1));
   boolean success=focusHit>1||com.rs.utils.Utils.random(10000)<Native950ArchaeologyInvention.honed(p,aug,Native950ArchaeologyBoosts.successChance(p,focus(tool)));
   boolean artefact=left<=0;
   List<Item> rewards=new ArrayList<>();double xp=success?site.successXp:site.failXp;
   if(success&&!hasty){int id=roll(site.materials,site.materialWeights,site.materialTotal,com.rs.utils.Utils.random(site.materialTotal));if(id>0)rewards.add(new Item(id,1));}
   if(success&&!hasty&&Native950ArchaeologyBoosts.sashExtraMaterial(p)){int id=roll(site.materials,site.materialWeights,site.materialTotal,com.rs.utils.Utils.random(site.materialTotal));if(id>0)rewards.add(new Item(id,1));} // BIG8: Balarak's sash brush
   if(site.soil!=0&&com.rs.utils.Utils.random(10000)<Native950ArchaeologyBoosts.soilChance(p))rewards.add(new Item(site.soil,1));
   int artefactId=-1;boolean leagueRestored=false;
   if(artefact){int[] weights=artefactWeights(p,site);int total=0;for(int w:weights)total+=w;
    artefactId=Native950ArchaeologyFixate.preferred(p,site);
    if(artefactId<0)artefactId=roll(site.artefacts,weights,total,com.rs.utils.Utils.random(Math.max(1,total)));
    if(artefactId>0){int kept=Native950ArchaeologyInvention.preservationist(p,aug,artefactId);int found=kept>0?kept:artefactId;Item restored=survivalRestore(p,found);if(restored!=null)leagueRestored=true;rewards.add(restored!=null?restored:new Item(found,1));xp+=site.artefactXp;}else artefact=false;}
   if(!uncovered(p,site))xp+=site.uncoverXp;
   int page=Native950ArchaeologyMysteries.roll(p,site,success);if(page>0)rewards.add(new Item(page,1)); // BIG8P2: lore pages / memory objects
   if(page>0)xp=Native950LeagueRelics.loreXpBonus(p,xp);
   Native950ArchaeologyDevices.autoScreen(p,site,rewards); // BIG8P2 archaeology: auto-screener v1.080
   boolean leagueBank=Native950LeagueRelics.endlessBanking(p);
   if(!leagueBank&&!rewards.isEmpty()&&!Native950Skilling.canGiveItems(p,rewards.toArray(new Item[0]))){p.sendMessage("Your backpack is full. Store materials at an Archaeology workbench, then return to excavate.");return -1;}
   xp*=Native950ArchaeologyInvention.afterExcavation(p,aug,rewards); // BIG8P2 archaeology: Furnace / Imp Souled / Fortune / Charitable
   if(Native950LeagueRelics.rollExcavationGeode(p))rewards.add(new Item(Native950LeagueRelics.DIVINE_GEODE,1));
   Item[] give=rewards.toArray(new Item[0]);
   if(Native950LeagueRelics.survivalist(p))for(int i=0;i<give.length;i++)if(give[i]!=null&&material(site.materials,give[i].getId()))give[i]=new Item(give[i].getId(),give[i].getAmount()*2);
   for(Item it:give)if(it!=null)Native950LeagueRelics.autoStoreExcavationMaterial(p,it);
   give=compact(give);
   if(leagueBank){for(Item it:give)if(it!=null)p.getBank().addItem(it,false);}
   else if(give.length>0&&!Native950Skilling.giveItems(p,give))return -1;
   Native950AchievementEvents.excavatedResources(p,give);
   if(page>0)Native950ArchaeologyMysteries.found(p,page); // BIG8P2: logged in the journal, mystery uncovered
   if(!uncovered(p,site)){markUncovered(p,site);p.sendMessage("You uncover "+site.name+".");}
   addXp(p,xp,true,spriteFocus);Native950ArchaeologyInvention.award(p,aug,xp);p.setNextAnimation(new Animation(830)); // BIG8P2 archaeology: mattock item XP + Prosper
   if(artefact)Native950ArchaeologyState.countExcavated(p); // BIG8: The Discoverer counter
   if(artefact){Native950ArchaeologyFixate.discovered(p,artefactId);recordArtefact(p,artefactId);left=site.hitpoints-Native950ArchaeologyBoosts.masterCapeHeadStart(p,site.hitpoints);p.sendMessage(leagueRestored?"Survivalist restores the artefact as you uncover it.":"You uncover "+Native950Production.name(artefactId)+". Restore it at an Archaeology workbench.");} // BIG8: master cape 5-15% head start
   if(Native950LeagueRelics.survivalist(p)&&(artefact||page>0))Native950ArchaeologyTimeSprites.setFocus(p,100);
   if(artefact||page>0)Native950LeagueRelics.spriteFocusOnDiscovery(p);
   setRemaining(p,site,left);progressBar(p,site,left,false);return Native950Skilling.cadence(EXCAVATION_TICKS);
  }
  public void stop(Player p){progressBar(p,site,site.hitpoints,true);p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
 }
 /** Material caches yield one material and (at dig sites) soil; wiki: never an artefact, no XP. */
 private static final class CacheExcavation extends Action {
  final WorldObject object;final Native950ArchaeologyData.Cache2 site;WorldTile origin;Object controller;int taken;
  CacheExcavation(WorldObject o,Native950ArchaeologyData.Cache2 site){object=o;this.site=site;}
  String refusal(Player p){
   if(!reach(p,object)||cache(object)!=site)return "Move beside the material cache first.";
   int slot=materialSlot(site.material);
   if(slot>=0&&p.getSkills().getLevel(Skills.ARCHAEOLOGY)<Native950ArchaeologyData.materialLevel(slot)) // BIG8P2: boostable
    return "You need Archaeology level "+Native950ArchaeologyData.materialLevel(slot)+" to gather "+Native950Production.name(site.material)+".";
   if(mattock(p)<0)return "You need a mattock you can use in your backpack, weapon slot, or tool belt.";return null;
  }
  public boolean start(Player p){String why=refusal(p);if(why!=null){p.sendMessage(why);return false;}origin=new WorldTile(p);controller=p.getControlerManager().getControler();p.setNextFaceWorldTile(object);setActionDelay(p,1);return true;}
  public boolean process(Player p){return origin!=null&&p.matches(origin)&&controller==p.getControlerManager().getControler()&&!Native950Thieving.underCombat(p)&&refusal(p)==null;}
  public int processWithDelay(Player p){
   if(!process(p))return -1;
   int tool=mattock(p);Item aug=Native950ArchaeologyInvention.tool(p,tool); // BIG8P2 archaeology: augmented mattock charge, perks, item XP
   if(!Native950ArchaeologyInvention.charge(p,tool))return -1;
   boolean success=com.rs.utils.Utils.random(10000)<Native950ArchaeologyInvention.honed(p,aug,Native950ArchaeologyBoosts.successChance(p,focus(tool)));
   boolean hasty=success&&Native950ArchaeologyInvention.hasty(p,aug); // wiki Hasty: at a material cache the material is lost
   List<Item> rewards=new ArrayList<>();double xp=0;
   if(success&&!hasty)rewards.add(new Item(site.material,1));
   if(site.source!=null){
    xp=success?site.source.successXp:site.source.failXp;
    if(site.source.soil!=0&&com.rs.utils.Utils.random(10000)<Native950ArchaeologyBoosts.soilChance(p))rewards.add(new Item(site.source.soil,1));
   }
   Native950ArchaeologyDevices.autoScreenCache(p,site.material,rewards); // BIG8P2: the auto-screener screens cache soil into the cache's material
   boolean leagueBank=Native950LeagueRelics.endlessBanking(p);
   if(!leagueBank&&!rewards.isEmpty()&&!Native950Skilling.canGiveItems(p,rewards.toArray(new Item[0]))){p.sendMessage("Your backpack is full.");return -1;}
   xp*=Native950ArchaeologyInvention.afterExcavation(p,aug,rewards); // BIG8P2 archaeology
   if(Native950LeagueRelics.rollExcavationGeode(p))rewards.add(new Item(Native950LeagueRelics.DIVINE_GEODE,1));
   Item[] give=rewards.toArray(new Item[0]);
   if(Native950LeagueRelics.survivalist(p))for(int i=0;i<give.length;i++)if(give[i]!=null&&give[i].getId()==site.material)give[i]=new Item(site.material,give[i].getAmount()*2);
   for(Item it:give)if(it!=null)Native950LeagueRelics.autoStoreExcavationMaterial(p,it);
   give=compact(give);
   if(leagueBank){for(Item it:give)if(it!=null)p.getBank().addItem(it,false);}
   else if(give.length>0&&!Native950Skilling.giveItems(p,give))return -1;
   Native950AchievementEvents.excavatedResources(p,give);
   if(success)taken++;
   if(xp>0){addXp(p,xp,false);Native950ArchaeologyInvention.award(p,aug,xp);} // BIG8P2 archaeology: mattock item XP + Prosper
   p.setNextAnimation(new Animation(830));
   // Wiki Material caches: a cache cannot deplete on its first two gathers and then depletes like a tree.
   if(taken>2&&com.rs.utils.Utils.random(8)==0&&!Native950ArchaeologyInvention.refined(p,aug)){ // BIG8P2 archaeology: Refined
    int spent=depleted(object);
    if(spent>0&&spent!=object.getId()&&Native950ArchaeologyAssets.pin("object",spent)){
     Native950ArchaeologyInvention.scraps(p,aug,site.material); // BIG8P2 archaeology: Scraps
     World.spawnTemporaryObjectWithReplacement(new WorldObject(spent,object.getType(),object.getRotation(),object.getX(),object.getY(),object.getPlane()),object,60+com.rs.utils.Utils.random(60));
     p.sendMessage("The material cache is depleted.");return -1;
    }
   }
   return EXCAVATION_TICKS;
  }
  public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
 }
 /** The950 cache carries several "Material cache (depleted)" shells; use the closest lower id. */
 static int depleted(WorldObject o){
  int[] spent=Native950ArchaeologyData.depletedCaches();int best=-1;
  for(int id:spent)if(id<o.getId()&&id>best)best=id;
  return best>0?best:(spent.length>0?spent[0]:o.getId());
 }

 // -------------------------------------------------------------- restoration
 public static synchronized List<Native950Production.Recipe> recipes(){
  if(Cache.STORE==null)return Collections.emptyList();
  if(store==Cache.STORE&&recipes!=null)return recipes;
  store=Cache.STORE;List<Native950Production.Recipe> out=new ArrayList<>();
  for(int id=1;id<=65534;id++){
   if(!Native950ArchaeologyAssets.item(id))continue;ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   if(d.getCSOpcode(2640,0)!=28||d.getCSOpcode(2641,0)!=64||d.getCSOpcode(2646,0)!=1||d.getCSOpcode(2696,0)!=28||d.getCSOpcode(2698,0)!=0)continue;
   List<Item> in=new ArrayList<>();boolean ok=true;
   for(int i=0;i<10;i++){
    int item=d.getCSOpcode(2655+i,0),amount=d.getCSOpcode(2665+i,0);if(item==0)continue;
    if(!Native950ArchaeologyAssets.item(item)||amount<1||amount>100000){ok=false;break;}
    in.add(new Item(item,amount));
   }
   int level=d.getCSOpcode(2645,0),xp=d.getCSOpcode(2697,-1);
   if(ok&&in.size()>1&&level>0&&level<=120&&xp>=0)out.add(new Native950Production.Recipe("Restore "+d.name,Skills.ARCHAEOLOGY,level,xp/10.0,-1,3,in.toArray(new Item[0]),new Item[]{new Item(id,1)}));
  }
  Collections.sort(out,new Comparator<Native950Production.Recipe>(){public int compare(Native950Production.Recipe a,Native950Production.Recipe b){
   return a.level!=b.level?a.level-b.level:a.produced()[0].getId()-b.produced()[0].getId();}});
  recipes=Collections.unmodifiableList(out);return recipes;
 }
 /** Restoration rows the player can see at their level, newest band first, bounded for the menu. */
 static List<Native950Production.Recipe> visibleRecipes(Player p){
  int level=p.getSkills().getLevel(Skills.ARCHAEOLOGY);List<Native950Production.Recipe> out=new ArrayList<>(); // BIG8P2: boostable
  for(Native950Production.Recipe r:recipes())if(r.level<=level&&carries(p,r))out.add(r);
  return out;
 }
 private static boolean carries(Player p,Native950Production.Recipe r){
  for(Item in:r.consumed())if(materialSlot(in.getId())<0&&p.getInventory().getAmountOf(in.getId())<1&&Native950ArchaeologyWorkbench.stored(p,in.getId())<1)return false;return true; // BIG8: or stored in the workbench
 }
 public static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o){
  List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
  if(!(isStation(o)||isStorage(o))||!reach(p,o))return choices;
  choices.add(new Native950ProductionMenu.Choice("Store backpack materials",()->storeMaterials(p,o)));
  choices.add(new Native950ProductionMenu.Choice("View stored materials",()->showMaterials(p)));
  int[] stock=materials(p),ids=materialIds();
  for(int i=0;i<ids.length&&i<MATERIAL_SLOTS;i++)if(stock[i]>0){final int id=ids[i];choices.add(new Native950ProductionMenu.Choice("Withdraw "+Native950Production.name(id)+" ("+stock[i]+" stored)",n->withdrawMaterials(p,o,id,n)));}
  // Screening station115418 carries no menu option in the950 cache, so the soil rows live here.
  for(Native950ArchaeologyData.Soil s:Native950ArchaeologyData.soils())
   if(Native950ArchaeologyItems.soilAvailable(p,s.item)>0)choices.add(new Native950ProductionMenu.Choice("Screen "+s.name+" (level "+s.level+")",n->startScreening(p,o,s,n))); // BIG8: soil box too
  for(Native950Production.Recipe r:visibleRecipes(p))choices.add(new Native950ProductionMenu.Choice(Native950Production.name(r.produced()[0].getId())+" (level "+r.level+")",n->startRestore(p,o,r,n)));
  choices.addAll(Native950ArchaeologyWorkbench.choices(p,o)); // BIG8: workbench damaged-artefact storage
  choices.add(new Native950ProductionMenu.Choice("Open material storage",()->Native950MaterialTransfer.open(p,o)));
  return choices;
 }
 public static boolean storeMaterials(Player p,WorldObject o){
  return Native950MaterialTransfer.transfer(p,o,true,-1,-1,Integer.MAX_VALUE);
 }
 public static void showMaterials(Player p){
  if(p!=null&&p.isNative950()){Native950ArchaeologyStorageUi.show(p);return;}
  int[] stock=materials(p),ids=materialIds();int shown=0;
  for(int i=0;i<ids.length&&i<MATERIAL_SLOTS;i++)if(stock[i]>0){p.sendMessage(Native950Production.name(ids[i])+": "+stock[i]);shown++;}
  if(shown==0)p.sendMessage("Your material storage is empty.");}
 public static boolean startRestore(Player p,WorldObject o,Native950Production.Recipe r,int amount){return p!=null&&(isStation(o)||isStorage(o))&&recipes().contains(r)&&amount>0&&amount<=10000&&p.getActionManager().setAction(new Restore(o,r,amount));}
 static Item[] backpackInputs(Native950Production.Recipe r){List<Item> result=new ArrayList<>();for(Item in:r.consumed())if(materialSlot(in.getId())<0)result.add(in);return result.toArray(new Item[0]);}
 /** A single restoration plan divides ingredients across the backpack and saved material store. */
 static final class RestorationPlan {
  final int[] before,after;final Item[] inputs;final String refusal;
  RestorationPlan(int[] before,int[] after,List<Item> inputs,String refusal){this.before=before;this.after=after;this.inputs=inputs.toArray(new Item[0]);this.refusal=refusal;}
 }
 static RestorationPlan restorationPlan(Player p,Native950Production.Recipe r){
  int[] before=materials(p),after=before.clone();List<Item> inputs=new ArrayList<>();
  for(Item in:r.consumed()){
   int slot=materialSlot(in.getId());if(slot<0){inputs.add(in);continue;}
   int carried=p.getInventory().getAmountOf(in.getId()),used=Math.min(carried,in.getAmount()),fromStore=in.getAmount()-used;
   if(Native950LeagueRelics.halfRestoreMaterials(p))fromStore=(fromStore+1)/2;
   if(after[slot]<fromStore)return new RestorationPlan(before,after,inputs,"You need "+in.getAmount()+" "+Native950Production.name(in.getId())+" (backpack: "+carried+", stored: "+before[slot]+").");
   // Using carried materials first also makes room for the restored artefact in a full backpack.
   if(used>0)inputs.add(new Item(in.getId(),used));after[slot]-=fromStore;
  }
  return new RestorationPlan(before,after,inputs,null);
 }
 public static boolean withdrawMaterials(Player p,WorldObject o,int id,int requested){
  return Native950MaterialTransfer.transfer(p,o,false,id,-1,requested);
 }
 private static final class Restore extends Action {
  final WorldObject o;final Native950Production.Recipe r;int remaining;WorldTile origin;Object controller;boolean stopped;
  Restore(WorldObject o,Native950Production.Recipe r,int n){this.o=o;this.r=r;remaining=n;}
  String refusal(Player p){
   if(stopped||!reach(p,o)||!(isStation(o)||isStorage(o)))return "Move beside an Archaeology workbench first.";
   if(p.getSkills().getLevel(Skills.ARCHAEOLOGY)<r.level)return "You need Archaeology level "+r.level+" to restore this artefact."; // BIG8P2: boostable
   Native950ArchaeologyWorkbench.stage(p,r); // BIG8: restore straight from workbench storage
   RestorationPlan plan=restorationPlan(p,r);if(plan.refusal!=null)return plan.refusal;
   if(!Native950Skilling.canExchange(p,plan.inputs,r.produced()))return "You need the damaged artefact and ordinary materials in your backpack, with room for the restored artefact.";return null;
  }
  public boolean start(Player p){String why=refusal(p);if(why!=null){p.sendMessage(why);return false;}origin=new WorldTile(p);controller=p.getControlerManager().getControler();p.setNextFaceWorldTile(o);setActionDelay(p,1);return true;}
  public boolean process(Player p){if(remaining<=0||origin==null||!p.matches(origin)||controller!=p.getControlerManager().getControler()||Native950Thieving.underCombat(p))return false;String why=refusal(p);if(why!=null)p.sendMessage(why);return why==null;}
  public int processWithDelay(Player p){if(!process(p))return -1;RestorationPlan plan=restorationPlan(p,r);
   Native950AchievementArchaeologyExperts.Restoration receipt=Native950AchievementArchaeologyExperts.prepare(p,r);
   if(plan.refusal!=null||receipt==null||!Native950MaterialTransfer.restore(p,o,plan,r.produced(),()->!stopped&&p.getActionManager().getAction()==this&&receipt.current()))return -1;
   receipt.commit();addXp(p,r.xp,false);p.sendMessage("You restore "+Native950Production.name(r.produced()[0].getId())+".");remaining--;return Native950Skilling.cadence(Native950ArchaeologyBoosts.restoreTicks(p)); // BIG8: 6 s per artefact, 4.8 s in the master outfit
  }
  public void stop(Player p){stopped=true;p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
 }

 // ---------------------------------------------------------------- screening
 /** Wiki Screening: 1/3/5/12/20 XP at Archaeology 1/38/71/93/111. Not stored in the cache. */
 static double screeningXp(int level){double xp=SCREEN_XP[0];for(int i=0;i<SCREEN_LEVELS.length;i++)if(level>=SCREEN_LEVELS[i])xp=SCREEN_XP[i];return xp;}
 /** Wiki Screening#Formula: stat_random = 10000 x floor(31 + (level-1)(high-31)/98) against 2,550,000. */
 static int screeningHigh(int level){return level<=37?75:level<=70?88:level<=92?105:level<=110?140:194;}
 static int screeningStat(int level){return SCREEN_MULTIPLIER*(31+(level-1)*(screeningHigh(level)-31)/98);}
 static boolean screeningYields(int level,int roll){return screeningStat(level)>=roll;}
 public static boolean startScreening(Player p,WorldObject o,Native950ArchaeologyData.Soil soil,int amount){
  return p!=null&&soil!=null&&(isStation(o)||isStorage(o))&&amount>0&&amount<=10000&&p.getActionManager().setAction(new Screen(o,soil,amount));
 }
 private static final class Screen extends Action {
  final WorldObject o;final Native950ArchaeologyData.Soil soil;int remaining;WorldTile origin;Object controller;boolean stopped;
  Screen(WorldObject o,Native950ArchaeologyData.Soil soil,int n){this.o=o;this.soil=soil;remaining=n;}
  String refusal(Player p){
   if(stopped||!reach(p,o)||!(isStation(o)||isStorage(o)))return "Move beside an Archaeology workbench first.";
   if(p.getSkills().getLevel(Skills.ARCHAEOLOGY)<soil.level)return "You need Archaeology level "+soil.level+" to screen "+soil.name+"."; // BIG8P2: boostable
   if(Native950ArchaeologyItems.soilAvailable(p,soil.item)<1)return "You have no "+soil.name+" to screen.";return null;
  }
  public boolean start(Player p){String why=refusal(p);if(why!=null){p.sendMessage(why);return false;}origin=new WorldTile(p);controller=p.getControlerManager().getControler();p.setNextFaceWorldTile(o);setActionDelay(p,1);return true;}
  public boolean process(Player p){if(remaining<=0||origin==null||!p.matches(origin)||controller!=p.getControlerManager().getControler()||Native950Thieving.underCombat(p))return false;String why=refusal(p);if(why!=null)p.sendMessage(why);return why==null;}
  public int processWithDelay(Player p){
   if(!process(p))return -1;
   int level=p.getSkills().getLevel(Skills.ARCHAEOLOGY);List<Item> rewards=new ArrayList<>(); // BIG8P2: boostable
   for(int i=0;i<SCREEN_ROLLS;i++){ // wiki Screening#Formula: one stat_random roll per heap of soil
    if(!screeningYields(level,(int)(com.rs.utils.Utils.random(SCREEN_ROLL)/Native950ArchaeologyBoosts.screenMultiplier(p))))continue;
    Native950ArchaeologyData.Hotspot source=null;List<Native950ArchaeologyData.Hotspot> eligible=new ArrayList<>();
    for(Native950ArchaeologyData.Hotspot h:soil.sources)if(h.level<=level)eligible.add(h);
    if(eligible.isEmpty())continue;source=eligible.get(com.rs.utils.Utils.random(eligible.size()));
    if(com.rs.utils.Utils.random(SCREEN_ARTEFACT_CHANCE)==0){
     int[] weights=artefactWeights(p,source);int total=0;for(int w:weights)total+=w;
     int id=roll(source.artefacts,weights,total,com.rs.utils.Utils.random(Math.max(1,total)));
     if(id>0){rewards.add(new Item(id,1));recordArtefact(p,id);continue;}
    }
    int id=roll(source.materials,source.materialWeights,source.materialTotal,com.rs.utils.Utils.random(source.materialTotal));
    if(id>0)rewards.add(new Item(id,1));
   }
   Item[] give=rewards.toArray(new Item[0]);
   if(p.getInventory().getAmountOf(soil.item)>0){
    if(!Native950Skilling.canExchange(p,new Item[]{new Item(soil.item,1)},give)){p.sendMessage("Your backpack is full.");return -1;}
    if(!Native950Skilling.exchange(p,new Item[]{new Item(soil.item,1)},give))return -1;
   }else{ // BIG8: wiki Archaeological soil box - soil is screened straight from the box
    if(give.length>0&&!Native950Skilling.canGiveItems(p,give)){p.sendMessage("Your backpack is full.");return -1;}
    if(!Native950ArchaeologyItems.takeSoil(p,soil.item)||give.length>0&&!Native950Skilling.giveItems(p,give))return -1;
   }
   addXp(p,screeningXp(level),false);
   if(give.length==0)p.sendMessage("You find nothing of interest in the "+soil.name.toLowerCase(Locale.ROOT)+".");
   remaining--;return Native950Skilling.cadence(Native950ArchaeologyBoosts.screenTicks(p)); // BIG8: 1.8 s, 1.2 s in the master outfit
  }
  public void stop(Player p){stopped=true;p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
 }

 // ----------------------------------------------------------- chronote value
 static synchronized Map<Integer,Integer> chronotes(){
  if(chronotes!=null)return chronotes;
  Map<Integer,Integer> out=new LinkedHashMap<>();
  try(java.io.BufferedReader in=new java.io.BufferedReader(Native950ArchaeologyAssets.reader("archaeology-artefacts-950.tsv"))){
   for(String line=in.readLine();line!=null;line=in.readLine()){
    if(line.isEmpty()||line.charAt(0)=='#')continue;String[] c=line.split("\t",-1);if(c.length<3)continue;
    int id=Integer.parseInt(c[0].trim()),value=Integer.parseInt(c[1].trim());
    if(id<1||id>65534||value<1||value>1000000)continue;out.put(id,value);
   }
  }catch(java.io.IOException e){throw new IllegalStateException(e);}
  chronotes=Collections.unmodifiableMap(out);return chronotes;
 }
 static int chronoteValue(int itemId){Integer v=chronotes().get(itemId);return v==null?0:v;}
 /** Wiki Museum donation bin: 40% of the artefact's base collector chronote value. */
 public static boolean donate(Player p,WorldObject o,boolean all){
  if(p==null||!isDonationBin(o)||!reach(p,o)||Native950Thieving.underCombat(p))return false;
  if(!Native950ArchaeologyAssets.item(49430)){p.sendMessage("The donation bin is not accepting artefacts.");return false;}
  List<Item> given=new ArrayList<>();long paid=0;
  for(int slot=0;slot<p.getInventory().getItems().getSize();slot++){
   Item item=p.getInventory().getItems().get(slot);if(item==null)continue;
   int value=chronoteValue(item.getId());if(value<1)continue;
   int amount=all?item.getAmount():1;given.add(new Item(item.getId(),amount));paid+=(long)value*amount*40/100;
   if(!all)break;
  }
  if(given.isEmpty()||paid<1){p.sendMessage("You have no restored artefacts to donate.");return false;}
  if(paid>Integer.MAX_VALUE)paid=Integer.MAX_VALUE;
  Item[] pay={new Item(49430,(int)paid)};
  if(!Native950Skilling.canExchange(p,given.toArray(new Item[0]),pay)){p.sendMessage("You need a free backpack slot for the chronotes.");return false;}
  if(!Native950Skilling.exchange(p,given.toArray(new Item[0]),pay))return false;
  long donated=0;for(Item item:given)donated+=item.getAmount();
  Native950AchievementEvents.add(p,2299,0,(int)Math.min(Integer.MAX_VALUE,donated));
  p.sendMessage("You donate "+given.size()+" artefact"+(given.size()==1?"":"s")+" and receive "+paid+" chronotes.");return true;
 }

 // ------------------------------------------------------------------ catalog
 public static List<Native950ItemCatalog.Entry> itemEntries(){
  Set<Integer> ids=new LinkedHashSet<>();
  for(int id:MATTOCKS)ids.add(id);for(int id:materialIds())ids.add(id);ids.add(49430);
  if(Cache.STORE!=null){
   for(Native950ArchaeologyData.Hotspot h:Native950ArchaeologyData.hotspots()){for(int id:h.materials)ids.add(id);for(int id:h.artefacts)ids.add(id);if(h.soil!=0)ids.add(h.soil);}
   for(Native950ArchaeologyData.Cache2 c:Native950ArchaeologyData.caches())ids.add(c.material);
   for(Native950ArchaeologyData.Soil s:Native950ArchaeologyData.soils())ids.add(s.item);
  }
  for(Native950Production.Recipe r:recipes()){for(Item i:r.consumed())ids.add(i.getId());for(Item i:r.produced())ids.add(i.getId());}
  List<Native950ItemCatalog.Entry> out=new ArrayList<>();
  for(int id:ids){Native950ItemCatalog.Entry e=Native950ArchaeologyAssets.itemEntry(id);if(e!=null)out.add(e);}
  if(Cache.STORE!=null)out.add(Native950ArchaeologyFixate.tokenEntry());
  return out;
 }

 // ---------------------------------------------------------------- placement
 /** The950 map places no excavation hotspots, so each one is spawned beside a real material cache. */
 public static void populateRegion(int region){
  if(Cache.STORE==null)return;
  Native950ArchaeologyTutorial.populateRegion(region);
  for(Native950ArchaeologyData.Placement p:Native950ArchaeologyData.placements(region))place(region,p.object,p.x,p.y,p.plane);
  // BIG8: time sprites move between the spots of one hotspot, so each dig-site hotspot is a group of SPOTS spots
  // (the Campus teaching plots in 13365 stay single, as the public-station checks expect).
  if(region!=13365)for(Native950ArchaeologyData.Placement p:Native950ArchaeologyData.placements(region))placeGroup(region,p.object,p.x,p.y,p.plane);
  // BIG8: dig-site mysterious monolith is multilocation 115416 (varbit 49357) already in the 950 map.
  Native950ArchaeologyMysteries.populateRegion(region); // BIG8P2: dig site managers the 950 map does not place
 }
 static final int SPOTS=3,SPOT_SPACING=3;
 /** Adds spots of the same hotspot around the one {@link #place} put down, up to SPOTS in the placement window. */
 static void placeGroup(int region,int id,int anchorX,int anchorY,int plane){
  Region r=World.getRegion(region);List<WorldObject> existing=r.getAllObjects();if(existing==null)return;existing.addAll(r.getSpawnedObjects());
  List<WorldObject> group=new ArrayList<>();
  for(WorldObject old:existing)if(old.getId()==id&&old.getPlane()==plane&&Math.abs(old.getX()-anchorX)<=PLACEMENT_RADIUS&&Math.abs(old.getY()-anchorY)<=PLACEMENT_RADIUS)group.add(old);
  if(group.isEmpty())return;WorldObject first=group.get(0);
  for(int radius=SPOT_SPACING;radius<=PLACEMENT_RADIUS&&group.size()<SPOTS;radius++)for(int dx=-radius;dx<=radius&&group.size()<SPOTS;dx++)for(int dy=-radius;dy<=radius&&group.size()<SPOTS;dy++){
   if(Math.max(Math.abs(dx),Math.abs(dy))!=radius)continue;int x=first.getX()+dx,y=first.getY()+dy;
   if(Math.abs(x-anchorX)>PLACEMENT_RADIUS||Math.abs(y-anchorY)>PLACEMENT_RADIUS)continue;
   boolean spaced=true;for(WorldObject g:group)if(Math.abs(g.getX()-x)<SPOT_SPACING+first.getDefinitions().sizeX&&Math.abs(g.getY()-y)<SPOT_SPACING+first.getDefinitions().sizeY)spaced=false;
   if(!spaced)continue;WorldObject o=new WorldObject(id,10,0,x,y,plane);
   int sx=o.getDefinitions().sizeX,sy=o.getDefinitions().sizeY;if(sx<1||sy<1||sx>8||sy>8)return;boolean clear=true;
   for(int xx=x-1;xx<=x+sx&&clear;xx++)for(int yy=y-1;yy<=y+sy;yy++){if(((xx>>6)<<8|(yy>>6))!=region||!World.isFloorFree(plane,xx,yy,1)){clear=false;break;}if(xx>=x&&xx<x+sx&&yy>=y&&yy<y+sy){for(int slot=0;slot<4;slot++)if(r.getObjectWithSlot(plane,xx&63,yy&63,slot)!=null){clear=false;break;}}}
   if(clear){World.spawnObject(o);group.add(o);}
  }
 }
 // Search radius and idempotence window are the SAME constant on purpose: a spawn can only land
 // inside the window the repeat check scans, so re-loading a region never duplicates a hotspot.
 // 10 was too small for the crowded dig-site anchors (Warforge, Senntisten, Stormguard).
 static final int PLACEMENT_RADIUS=24;
 static void place(int region,int id,int anchorX,int anchorY){place(region,id,anchorX,anchorY,0);}
 static void place(int region,int id,int anchorX,int anchorY,int plane){
  Region r=World.getRegion(region);List<WorldObject> existing=r.getAllObjects();if(existing==null)return;existing.addAll(r.getSpawnedObjects());
  for(WorldObject old:existing)if(old.getId()==id&&Math.abs(old.getX()-anchorX)<=PLACEMENT_RADIUS&&Math.abs(old.getY()-anchorY)<=PLACEMENT_RADIUS)return;
  for(int radius=0;radius<=PLACEMENT_RADIUS;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
   if(Math.max(Math.abs(dx),Math.abs(dy))!=radius)continue;int x=anchorX+dx,y=anchorY+dy;WorldObject o=new WorldObject(id,10,0,x,y,plane);
   int sx=o.getDefinitions().sizeX,sy=o.getDefinitions().sizeY;if(sx<1||sy<1||sx>8||sy>8)return;boolean clear=true;
   for(int xx=x-1;xx<=x+sx&&clear;xx++)for(int yy=y-1;yy<=y+sy;yy++){if(((xx>>6)<<8|(yy>>6))!=region||!World.isFloorFree(plane,xx,yy,1)){clear=false;break;}if(xx>=x&&xx<x+sx&&yy>=y&&yy<y+sy){for(int slot=0;slot<4;slot++)if(r.getObjectWithSlot(plane,xx&63,yy&63,slot)!=null){clear=false;break;}}}
   if(clear){World.spawnObject(o);return;}
  }
 }

 // ------------------------------------------------------------ verification
 public static void verifyCacheBindings(){
  if(!Native950ArchaeologyAssets.pin("sequence",830))throw new IllegalStateException("Excavation animation changed");
  Native950ArchaeologyData.load();
  List<Native950ArchaeologyData.Hotspot> rows=Native950ArchaeologyData.hotspots();
  if(rows.size()<80)throw new IllegalStateException("Archaeology hotspot table changed: "+rows.size());
  int min=120,max=1;for(Native950ArchaeologyData.Hotspot h:rows){min=Math.min(min,h.level);max=Math.max(max,h.level);
   if(hotspot(new WorldObject(h.objects[0],10,0,3217,3258,0))!=h)throw new IllegalStateException("Excavation site changed: "+h.name);}
  if(min!=1||max!=120)throw new IllegalStateException("Archaeology hotspot levels no longer span1-120");
  Native950ArchaeologyData.Hotspot centurion=Native950ArchaeologyData.hotspot(116393),venator=Native950ArchaeologyData.hotspot(117101);
  if(centurion==null||centurion.level!=1||centurion.hitpoints!=25||centurion.successXp!=8.0||centurion.artefactXp!=80.0)throw new IllegalStateException("Centurion remains changed");
  if(venator==null||venator.level!=5||venator.hitpoints!=1235||venator.successXp!=6.3||venator.artefactXp!=70.0)throw new IllegalStateException("Venator remains changed");
  if(Native950ArchaeologyData.materialIds().length<40)throw new IllegalStateException("Archaeology material table shrank");
  for(int id:SUPPORT_STATIONS)if(!isStation(new WorldObject(id,10,0,3217,3258,0)))throw new IllegalStateException("Archaeology station changed");
  for(int id:STORAGE_CONTAINERS)if(!isStorage(new WorldObject(id,10,0,3217,3258,0)))throw new IllegalStateException("Archaeology material storage changed");
  for(int id:DONATION_BINS)if(!isDonationBin(new WorldObject(id,10,0,3217,3258,0)))throw new IllegalStateException("Museum donation bin changed");
  if(Native950ArchaeologyData.caches().size()<50)throw new IllegalStateException("Archaeology material caches changed");
  if(Native950ArchaeologyData.soils().size()!=8)throw new IllegalStateException("Archaeology screening rows changed: "+Native950ArchaeologyData.soils().size());
  List<Native950Production.Recipe> rs=recipes();
  if(rs.size()<230)throw new IllegalStateException("Archaeology restoration recipes changed: "+rs.size());
  if(rs.get(0).level!=1||rs.get(rs.size()-1).level!=120)throw new IllegalStateException("Archaeology restoration levels no longer span1-120");
  boolean venatorDagger=false;for(Native950Production.Recipe r:rs)if(r.produced()[0].getId()==49922)venatorDagger=r.level==5&&r.xp==305.1;
  if(!venatorDagger)throw new IllegalStateException("Archaeology restoration recipes changed");
  if(chronoteValue(49922)<1)throw new IllegalStateException("Archaeology chronote table changed");
  for(int id:MATTOCKS)if(precision(id)<5||focus(id)<0)throw new IllegalStateException("Archaeology mattock table changed");
 }
}
