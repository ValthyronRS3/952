package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.Equipment;
import com.rs.game.item.Item;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import java.lang.reflect.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class LegacyCombatRegressionProbe {
 static Object invoke(Object object,String name,Class<?>[] types,Object...args)throws Exception{
  Method m=object instanceof Class?((Class<?>)object).getDeclaredMethod(name,types):object.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(object instanceof Class?null:object,args);
 }
 static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
 static Object fixture(String parent)throws Exception{Constructor<?> c=Class.forName("com.rs.game.player.client."+parent+"$Fixture").getDeclaredConstructor(int.class);c.setAccessible(true);return c.newInstance(125);}
 static void level(Player p,int skill,int lv){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,lv));p.getSkills().setLevelWithoutRefresh(skill,lv);}
 static String hex(byte[] bytes){StringBuilder out=new StringBuilder();for(byte b:bytes)out.append(String.format("%02x ",b&255));return out.toString().trim();}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{
   com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
   Object f=fixture("Native950MeleeFourthPassAcceptance");
   try {Player p=(Player)field(f,"player");NPC n=(NPC)field(f,"npc");Native950MeleeCombat c=(Native950MeleeCombat)field(f,"combat");
    invoke(Native950MeleeFourthPassAcceptance.class,"maxCombatLevels",new Class<?>[]{Player.class},p);level(p,Skills.STRENGTH,50);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));c.attack(p,n);n.setHitpoints(10);invoke(f,"tick",new Class<?>[0]);
    for(Hit h:n.getNextHits())System.out.println("ACTUAL_HIT damage="+h.getDamage()+" kind="+Native950BossHitDisplay.kind(h)+" critical="+h.isCriticalHit());
    Native950Hits.Snapshot s=Native950Hits.fromRunningCache(n);
    for(int viewer:new int[]{p.getIndex(),2}){Native950NpcMasks.Update u=new Native950NpcMasks.Update().hits(s.npcHits(viewer).toArray(new Native950NpcMasks.Hit[0]),new Native950NpcMasks.Hitbar[0]);System.out.println("MASK viewer="+viewer+" "+hex(Native950NpcMasks.maskBlock(u)));}
    for(int id:new int[]{133,150})System.out.println("CACHE_HITMARK "+id+" "+hex(Cache.STORE.getIndexes()[2].getFile(46,id)));
   }finally{((AutoCloseable)f).close();}
   f=fixture("Native950RangedAcceptance");
   try {Player p=(Player)field(f,"player");NPC n=(NPC)field(f,"npc");Native950MeleeCombat c=(Native950MeleeCombat)field(f,"combat");
    level(p,Skills.RANGE,99);invoke(f,"tough",new Class<?>[0]);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(841));p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,100));
    Native950Projectiles.Shot shot=Native950Projectiles.shot(p,n,p,1);System.out.println("FLIGHT start="+shot.startTime+" end="+shot.endTime+" independentlyRoundedTicks="+((shot.endTime+29)/30));c.attack(p,n);
    for(int tick=1;tick<=10;tick++){p.resetMasks();n.resetMasks();invoke(f,"tick",new Class<?>[0]);System.out.println("TRACE tick="+tick+" swings="+c.swings+" ammo="+p.getEquipment().getAmmoId()+":"+p.getEquipment().getItem(Equipment.SLOT_ARROWS).getAmount()+" hits="+invoke(f,"damage",new Class<?>[0]));}
   }finally{((AutoCloseable)f).close();}
   Constructor<?> chin=Class.forName("com.rs.game.player.client.Native950RangedAcceptance$Fixture").getDeclaredConstructor(int.class,int.class,int.class,int.class);chin.setAccessible(true);
   f=chin.newInstance(125,9,0,2);
   try {Player p=(Player)field(f,"player");NPC n=(NPC)field(f,"npc");NPC near=(NPC)((java.util.List<?>)field(f,"extra")).get(0);Native950MeleeCombat c=(Native950MeleeCombat)field(f,"combat");
    level(p,Skills.RANGE,99);invoke(f,"tough",new Class<?>[0]);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(10033,10));c.attack(p,n);
    for(int tick=1;tick<=6;tick++){p.resetMasks();n.resetMasks();near.resetMasks();invoke(f,"tick",new Class<?>[0]);System.out.println("CHIN tick="+tick+" target="+n.getX()+","+n.getY()+" neighbour="+near.getX()+","+near.getY()+" primary="+invoke(f,"damage",new Class<?>[0])+" splash="+invoke(f,"damage",new Class<?>[]{NPC.class},near));}
   }finally{((AutoCloseable)f).close();}
   return null;
  }).get(120,TimeUnit.SECONDS);System.exit(0);
 }
}
