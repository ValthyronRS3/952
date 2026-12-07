package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.player.Player;
import java.util.*;
/**
 * Every ordinary altar gateway; exact 950 ruins/portal placements replace obsolete 910 guesses.
 *
 * Thirteen rows: the six free elemental/mind/body temples plus cosmic, chaos, nature, law, death,
 * blood and soul. Ids, types, rotations and tiles are the placements decoded in
 * reports/runecrafting-audit.md 1.4; every arrival tile is floor-free with a non-negative map-area
 * type in reports/runecrafting-guide-probe.log.
 *
 * Entry keys follow RS3 wiki Talisman / Tiara / Omni-talisman / Omni-tiara / Elemental talisman /
 * Talisman staff / Wicked hood: the matching talisman in the backpack, the matching tiara or the
 * omni-tiara worn, the matching or omni talisman staff wielded, the omni-talisman in the backpack,
 * or a wicked hood that has consumed the matching talisman. The elemental talisman opens only the
 * four elemental temples and, per its wiki page, only when used on the ruins rather than through
 * the ruins' own Enter option.
 */
public final class Native950RunecraftingTravel {
 private Native950RunecraftingTravel(){}
 /** Blood ruins 2464 is a varbit-16261 transform pair; 30530 is the "Enter" form. */
 public static final int BLOOD_STONES_ENTER=30530, BLOOD_STONES_SEARCH=30529, BLOOD_STONES_VARBIT=16261;
 public static final int ELEMENTAL_TALISMAN=5516, OMNI_TALISMAN=13649, OMNI_TIARA=13655,
   OMNI_STAFF=13642, WICKED_HOOD=22332, BLANK_STAFF=13629;
 public enum Gateway {
  AIR (1438,5527,13630,true ,2452,2452,11,3,3126,3404,0, 3128,3403,0, 2841,4829,0, new int[]{2465,10,0,2841,4828,0}),
  MIND(1448,5529,13631,false,2453,2453,11,2,2981,3513,0, 2983,3512,0, 2792,4827,0, new int[]{2466,10,0,2793,4827,0}),
  WATER(1444,5531,13632,true,2454,2454,11,0,3182,3157,0, 3181,3158,0, 3482,4838,0, new int[]{2467,10,0,3495,4832,0}),
  EARTH(1440,5535,13633,true,2455,2455,10,3,3305,3473,0, 3307,3476,0, 2655,4830,0, new int[]{2468,10,2,2655,4829,0}),
  FIRE(1442,5537,13634,true ,2456,2456,11,1,3312,3254,0, 3311,3256,0, 2574,4848,0, new int[]{2469,10,3,2576,4846,0}),
  BODY(1446,5533,13635,false,2457,2457,11,1,3052,3444,0, 3051,3445,0, 2522,4833,0, new int[]{2470,10,0,2521,4833,0}),
  COSMIC(1454,5539,13636,false,2458,2458,11,1,2407,4376,0, 2406,4376,0, 2122,4833,0,
    new int[]{2471,10,0,2121,4833,0, 2471,10,0,2142,4812,0, 2471,10,0,2142,4854,0, 2471,10,0,2163,4833,0}),
  CHAOS(1452,5543,13637,false,2461,2461,10,3,3059,3590,0, 3058,3590,0, 2281,4837,0, new int[]{2474,10,1,2282,4837,0}),
  NATURE(1462,5541,13638,false,2460,2460,11,0,2868,3018,0, 2867,3018,0, 2400,4835,0, new int[]{2473,10,0,2400,4834,0}),
  LAW(1458,5545,13639,false,2459,2459,11,2,2857,3380,0, 2856,3380,0, 2464,4818,0, new int[]{2472,10,1,2464,4817,0}),
  DEATH(1456,5547,13640,false,2462,2462,10,1,1860,4638,0, 1859,4638,0, 2208,4830,0, new int[]{2475,10,0,2208,4829,0}),
  BLOOD(1450,5549,13641,false,2464,BLOOD_STONES_ENTER,10,1,3560,9780,0, 3560,9779,0, 2467,4888,1,
    new int[]{2477,10,0,2468,4888,1}),
  SOUL(1460,5551,40354,false,109425,109425,11,3,2018,6877,0, 2017,6877,0, 1952,6670,0, new int[]{2476,10,1,1952,6669,0});
  public final int talisman,tiara,staff,enterId;
  /** The four elemental temples the elemental talisman 5516 opens. */
  public final boolean elemental;
  private final WorldObject ruins;private final WorldObject[] portals;private final WorldTile inside,outside;
  Gateway(int talisman,int tiara,int staff,boolean elemental,int ruinsId,int enterId,int rt,int rr,int rx,int ry,int rplane,
    int ox,int oy,int oplane,int ix,int iy,int iplane,int[] portalRows){
   this.talisman=talisman;this.tiara=tiara;this.staff=staff;this.elemental=elemental;this.enterId=enterId;
   ruins=new WorldObject(ruinsId,rt,rr,rx,ry,rplane);
   outside=new WorldTile(ox,oy,oplane);inside=new WorldTile(ix,iy,iplane);
   if(portalRows.length==0||portalRows.length%6!=0)throw new IllegalStateException("Malformed portal row "+name());
   portals=new WorldObject[portalRows.length/6];
   for(int i=0;i<portals.length;i++){int b=i*6;portals[i]=new WorldObject(portalRows[b],portalRows[b+1],portalRows[b+2],portalRows[b+3],portalRows[b+4],portalRows[b+5]);}
  }
  public WorldObject ruins(){return new WorldObject(ruins);}
  public WorldObject portal(){return new WorldObject(portals[0]);}
  public int portalCount(){return portals.length;}
  public WorldObject portal(int index){return new WorldObject(portals[index]);}
  public WorldTile inside(){return new WorldTile(inside);}public WorldTile outside(){return new WorldTile(outside);}
  /** The ruins carry the "Enter" option on this definition; blood transforms 2464 -> 30530. */
  public boolean transformed(){return enterId!=ruins.getId();}
 }
 private static boolean same(WorldObject a,WorldObject b){return a!=null&&a.getId()==b.getId()&&a.getType()==b.getType()&&a.getRotation()==b.getRotation()&&a.matches(b);}
 /** The definition that actually carries the Enter option, resolving the blood-stone transform. */
 private static com.rs.cache.loaders.ObjectDefinitions entryDefinition(Gateway g,WorldObject object){
  com.rs.cache.loaders.ObjectDefinitions base=object.getDefinitions();
  if(base==null||!base.loaded)return null;
  if(!g.transformed()||!same(object,g.ruins))return base.transforms==null?base:null;
  // Blood: 2464 has no options of its own; varbit 16261 selects 30529 (Search) or 30530 (Enter).
  if(base.transforms==null||base.transforms.length<3||base.transforms[0]!=BLOOD_STONES_SEARCH
    ||base.transforms[1]!=BLOOD_STONES_ENTER||base.configFileId!=BLOOD_STONES_VARBIT)return null;
  if(!Native950Runecrafting.verifiedObject(BLOOD_STONES_SEARCH)||!Native950Runecrafting.verifiedObject(BLOOD_STONES_ENTER))return null;
  com.rs.cache.loaders.ObjectDefinitions entry=com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(g.enterId);
  return entry!=null&&entry.loaded&&entry.transforms==null?entry:null;
 }
 static Gateway gateway(WorldObject object){
  if(object==null||!Native950Runecrafting.verifiedObject(object.getId()))return null;
  for(Gateway g:Gateway.values()){
   boolean inward=same(object,g.ruins);boolean outward=false;
   if(!inward)for(int i=0;i<g.portals.length&&!outward;i++)outward=same(object,g.portals[i]);
   if(!inward&&!outward)continue;
   com.rs.cache.loaders.ObjectDefinitions d=inward?entryDefinition(g,object):object.getDefinitions();
   if(d==null||!d.loaded||(!inward&&d.transforms!=null)||d.options==null||d.options.length<1||!"Enter".equals(d.options[0]))return null;
   return g;
  }
  return null;
 }
 public static boolean isRuins(WorldObject object){Gateway g=gateway(object);return g!=null&&same(object,g.ruins);}
 public static boolean handles(WorldObject object,int option){return option==1&&gateway(object)!=null;}
 /**
  * Keys accepted by the ruins' own Enter option. The elemental talisman is deliberately absent:
  * "Unlike regular talismans, it cannot be used to enter the rune temples with the left-click
  * 'Enter' function on the ruins; the elemental talisman must be used on the ruins to gain entry."
  */
 public static boolean hasKey(Player p,Gateway g){
  if(p==null)return false;
  if(p.getInventory().containsItem(g.talisman,1)&&Native950Runecrafting.verifiedItem(g.talisman)!=null)return true;
  if(p.getInventory().containsItem(OMNI_TALISMAN,1)&&Native950Runecrafting.verifiedItem(OMNI_TALISMAN)!=null)return true;
  int hat=p.getEquipment().getHatId();
  if((hat==g.tiara||hat==OMNI_TIARA)&&Native950Runecrafting.verifiedItem(hat)!=null)return true;
  if(hat==WICKED_HOOD&&Native950Runecrafting.verifiedItem(WICKED_HOOD)!=null&&Native950RunecraftingHood.unlocked(p,g))return true;
  int weapon=p.getEquipment().getWeaponId();
  return (weapon==g.staff||weapon==OMNI_STAFF)&&Native950Runecrafting.verifiedItem(weapon)!=null;
 }
 /** The elemental talisman opens air, water, earth and fire only, and only when used on the ruins. */
 public static boolean isEntryItem(int itemId,WorldObject object){
  Gateway g=gateway(object);
  if(g==null||!same(object,g.ruins))return false;
  if(itemId==ELEMENTAL_TALISMAN)return g.elemental;
  return itemId==g.talisman||itemId==OMNI_TALISMAN||itemId==g.tiara||itemId==OMNI_TIARA;
 }
 public static boolean enterWithItem(Player p,WorldObject object,int itemId){
  Gateway g=gateway(object);
  if(g==null||!same(object,g.ruins)||!isEntryItem(itemId,object))return false;
  if(!p.getInventory().containsItem(itemId,1)||Native950Runecrafting.verifiedItem(itemId)==null)return false;
  return travel(p,object,g,true,Native950AchievementEarthAltar.key(p,object,-1,itemId));
 }
 public static boolean enter(Player p,WorldObject object){
  Gateway g=gateway(object);if(g==null)return false;
  boolean inward=same(object,g.ruins);
  if(inward&&!hasKey(p,g)){
   if(p!=null)p.sendMessage("You need a matching talisman, tiara, talisman staff or an attuned wicked hood to enter these ruins.");
   return false;
  }
  return travel(p,object,g,inward,inward?Native950AchievementEarthAltar.key(p,object,-1,-1):null);
 }
 static boolean enterCaptured(Player p,WorldObject object,Native950AchievementEarthAltar.Claim claim){Gateway g=gateway(object);return g!=null&&same(object,g.ruins)&&claim!=null&&claim.object==object&&travel(p,object,g,true,claim);}
 private static final Object TRAVEL_BUSY=new Object();
 private static boolean travel(Player p,WorldObject object,Gateway g,boolean inward,Native950AchievementEarthAltar.Claim claim){
  if(p==null||!p.isNative950()||!Native950Runecrafting.stationary(p)||p.getNextWalkDirection()!=-1||p.hasTeleported()
    ||!Native950Mining.current(object)||!Native950Mining.inReach(p,object)||inward&&(claim==null||!claim.current())||p.getTemporaryAttributtes().containsKey(TRAVEL_BUSY))return false;
  Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler(),instance=Native950Instances.of(p);WorldTile from=new WorldTile(p);
  Native950FeatureState before=Native950FeatureState.stored(p);WorldTile arrival=inward?g.inside():g.outside();World.getRegion(arrival.getRegionId(),true);
  boolean earned=inward&&claim.qualifies();if(earned){Native950AchievementEarthAltar.verify();if(Native950AchievementEarthAltar.marked(p)==null)return false;}
  p.getTemporaryAttributtes().put(TRAVEL_BUSY,Boolean.TRUE);
  try {
   if(Native950MapAreas.resolvedAreaType(arrival.getX(),arrival.getY())<0||!World.isFloorFree(arrival.getPlane(),arrival.getX(),arrival.getY())||!p.getControlerManager().processObjectTeleport(new WorldTile(arrival)))return false;
   if(!travelCurrent(p,object,from,channel,controller,instance,before,claim,inward))return false;
   p.getActionManager().forceStop();if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);
   if(!travelCurrent(p,object,from,channel,controller,instance,before,claim,inward)||earned&&Native950AchievementEarthAltar.marked(p)==null)return false;
   p.resetWalkSteps();p.setRouteEvent(null);p.setNextWorldTile(arrival);if(inward)Native950RunecraftingProgress.enteredViaAbyss(p,false);
   if(earned)Native950AchievementEarthAltar.departed(p,claim,arrival);
   p.sendMessage("A mysterious force carries you "+(inward?"into":"out of")+" the altar.");return true;
  }finally{p.getTemporaryAttributtes().remove(TRAVEL_BUSY);}
 }
 private static boolean travelCurrent(Player p,WorldObject object,WorldTile from,Object channel,Object controller,Object instance,Native950FeatureState before,Native950AchievementEarthAltar.Claim claim,boolean inward){return p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&Native950Instances.of(p)==instance&&Native950FeatureState.stored(p)==before&&from.matches(p)&&Native950Runecrafting.stationary(p)&&p.getNextWorldTile()==null&&!p.hasTeleported()&&Native950Mining.current(object)&&Native950Mining.inReach(p,object)&&(!inward||claim.current());}
 public static List<Native950ItemCatalog.Entry> itemEntries(){
  List<Native950ItemCatalog.Entry> entries=new ArrayList<>();Set<Integer> seen=new LinkedHashSet<>();
  for(Gateway g:Gateway.values()){seen.add(g.talisman);seen.add(g.tiara);seen.add(g.staff);}
  for(int id:new int[]{OMNI_TIARA,OMNI_TALISMAN,OMNI_STAFF,ELEMENTAL_TALISMAN,WICKED_HOOD,BLANK_STAFF,5525})seen.add(id);
  for(int id:seen){Native950ItemCatalog.Entry item=Native950Runecrafting.verifiedItem(id);if(item!=null)entries.add(item);}
  return entries;
 }
 public static void verifyCacheBindings(){
  for(Gateway g:Gateway.values()){
   if(!handles(g.ruins,1))throw new IllegalStateException("Unverified 950 altar ruins "+g);
   for(int i=0;i<g.portals.length;i++)if(!handles(g.portals[i],1))throw new IllegalStateException("Unverified 950 altar portal "+g+"["+i+"]");
   for(int id:new int[]{g.talisman,g.tiara,g.staff})if(Native950Runecrafting.verifiedItem(id)==null)throw new IllegalStateException("Unverified 950 altar key "+id+" for "+g);
  }
  for(int id:new int[]{OMNI_TIARA,OMNI_TALISMAN,OMNI_STAFF,ELEMENTAL_TALISMAN,WICKED_HOOD,BLANK_STAFF,5525})
   if(Native950Runecrafting.verifiedItem(id)==null)throw new IllegalStateException("Unverified 950 altar key "+id);
 }
}
