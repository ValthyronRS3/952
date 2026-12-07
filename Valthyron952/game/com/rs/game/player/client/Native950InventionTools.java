package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;
/** Current augmented gathering tools, their own pinned animations, and exact wielded-item charge/XP ownership. */
public final class Native950InventionTools {
 private static Object store;
 private static final Map<Integer,Native950Mining.PickaxeDef> PICKS=new HashMap<>();
 private static final Map<Integer,Native950WoodcuttingTables.Hatchet> AXES=new HashMap<>();
 private Native950InventionTools(){}
 static Native950Mining.PickaxeDef pickaxe(Player p){
  Item held=p.getEquipment().getItem(3);if(!Native950ChargePack.isAugmented(held))return null;verify();
  Native950Mining.PickaxeDef row=PICKS.get(held.getId());
  return valid(held)&&row!=null&&p.getSkills().getLevelForXp(Skills.MINING)>=row.level?row:null;
 }
 static Native950WoodcuttingTables.Hatchet hatchet(Player p){
  Item held=p.getEquipment().getItem(3);if(!Native950ChargePack.isAugmented(held))return null;verify();
  Native950WoodcuttingTables.Hatchet row=AXES.get(held.getId());
  return valid(held)&&row!=null&&p.getSkills().getLevelForXp(Skills.WOODCUTTING)>=row.level?row:null;
 }
 private static boolean valid(Item item){return Native950ChargePack.universal(item)&&Native950InventionItems.kind(item.getId())==3;}
 public static Item selected(Player p,int selectedId){
  Item held=p.getEquipment().getItem(3);return held!=null&&held.getId()==selectedId&&valid(held)?held:null;
 }
 public static boolean use(Player p,int selectedId,Item selected){
  if(Native950InventionItems.kind(selectedId)!=3)return true;
  if(selected==null||p.getEquipment().getItem(3)!=selected||!valid(selected))return false;
  if(!Native950ChargePack.powered(p,selected)){p.sendMessage("Your augmented tool needs divine charges. Recharge your charge pack before gathering.");return false;}
  return Native950ChargePack.spend(p,Collections.singletonList(selected));
 }
 public static void award(Player p,Item selected,int skill,double baseXp){
  if(selected==null||p.getEquipment().getItem(3)!=selected||!valid(selected))return;
  verify();if(skill==Skills.MINING&&!PICKS.containsKey(selected.getId())||skill==Skills.WOODCUTTING&&!AXES.containsKey(selected.getId()))return;
  Native950InventionExperience.skilling(p,selected,skill,baseXp);
  if(Native950ChargePack.powered(p,selected))Native950InventionToolPerks.prosper(p,selected,skill);
 }
 static int animation(int id,int skill){
  if(Native950InventionItems.kind(id)!=3)return -1;verify();
  if(skill==Skills.MINING){Native950Mining.PickaxeDef row=PICKS.get(id);return row==null?-1:row.animationId;}
  Native950WoodcuttingTables.Hatchet row=AXES.get(id);return skill==Skills.WOODCUTTING&&row!=null?row.chopSequence:-1;
 }
 public static synchronized void verify(){
  if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Augmented tools require the paired cache");if(store==Cache.STORE)return;
  Properties pins=new Properties();try(InputStream in=Native950InventionTools.class.getResourceAsStream("/native950/invention-tools-950.properties")){
   if(in==null)throw new IllegalStateException("Missing augmented tool pins");pins.load(in);
   for(String key:pins.stringPropertyNames()){
    int at=key.indexOf('.'),id=Integer.parseInt(key.substring(at+1));boolean item="item".equals(key.substring(0,at));int index=item?19:20,shift=item?8:7;
    byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));if(raw==null)throw new IllegalStateException("Missing "+key);
    StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
    if(!hash.toString().equals(pins.getProperty(key)))throw new IllegalStateException("Changed "+key);
   }
  }catch(Exception invalid){throw new IllegalStateException("Augmented gathering tool cache contract",invalid);}
  Map<Integer,Native950Mining.PickaxeDef> picks=new HashMap<>();Map<Integer,Native950WoodcuttingTables.Hatchet> axes=new HashMap<>();
  for(int[] link:new int[][]{{15259,32590},{32646,32616},{29522,32596},{44834,32620}}){
   Native950Mining.PickaxeDef base=null;for(Native950Mining.PickaxeDef row:Native950Mining.PICKAXES)if(row.itemId==link[0])base=row;
   int id=Native950InventionItems.augmentedId(link[0]);ItemDefinitions d=Native950CacheItems.definition(id);
   AnimationDefinitions seq=AnimationDefinitions.getAnimationDefinitions(link[1]);
   if(base==null||d==null||!pins.containsKey("item."+id)||!pins.containsKey("item."+base.itemId)||!pins.containsKey("sequence."+link[1])
    ||seq.getEmoteTime()!=1200||seq.leftHandItem!=id&&seq.rightHandItem!=id)throw new IllegalStateException("Augmented pickaxe role changed");
   picks.put(id,new Native950Mining.PickaxeDef(id,base.level,base.tier,link[1],base.minDamage,base.maxDamage,base.penetration,base.familyBase,false,d.name));
  }
  for(Native950WoodcuttingTables.Hatchet base:Native950WoodcuttingTables.hatchets()){
   int id=Native950InventionItems.augmentedId(base.itemId);if(id<0)continue;ItemDefinitions d=Native950CacheItems.definition(id);int seq=d.getCSOpcode(8827,-1);
   if(!pins.containsKey("item."+id)||!pins.containsKey("item."+base.itemId)||!pins.containsKey("sequence."+seq)
    ||d.getCSOpcode(5524,0)!=3||d.getCSOpcode(771,0)!=base.level||d.getCSOpcode(485,0)!=base.power
    ||AnimationDefinitions.getAnimationDefinitions(seq).getEmoteTime()<=0)throw new IllegalStateException("Augmented hatchet role changed");
   axes.put(id,new Native950WoodcuttingTables.Hatchet(new String[]{String.valueOf(id),d.name,String.valueOf(base.level),String.valueOf(base.power),String.valueOf(seq),
    String.valueOf(d.getCSOpcode(8835,-1)),"0",String.valueOf(base.proficiencyLevel),String.valueOf(base.proficiencyPower)}));
  }
  PICKS.clear();PICKS.putAll(picks);AXES.clear();AXES.putAll(axes);store=Cache.STORE;
 }
}
