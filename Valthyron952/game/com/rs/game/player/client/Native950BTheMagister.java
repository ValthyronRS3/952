package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import java.util.*;
/** Solo First Gate room; touching the obelisk consumes one key per attempt. */
final class Native950BTheMagister implements Native950BossModule {
 static final String KEY="the-magister";
 static final WorldTile GATE=new WorldTile(2460,6720,1),OUTSIDE=new WorldTile(2464,6729,1),ARRIVAL=new WorldTile(2207,6858,0),HOME=new WorldTile(2207,6872,0),OBELISK=new WorldTile(2207,6885,0),CORRUPTED=new WorldTile(2207,6865,0),EXIT=new WorldTile(2203,6848,0);
 static final Native950BossAreas.Area ARENA=Native950BossAreas.rect(2192,6848,2222,6887,0);
 final Map<Native950BossInstances.Session,Native950BTheMagisterEncounter> fights=new IdentityHashMap<>();
 private final Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY).localSolo().template(Native950Instances.Template.local(KEY,new WorldTile(31,10,0),new Native950Instances.Copy(272,856,8,8,0,0,0,0,0))).arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).entryRefusal(this::entryRefusal).onBuilt(s->s.open(ARENA,Native950BossRandom.live())).build();
 public String key(){return KEY;}
 public int[] objectIds(){return new int[]{109322,109499,109157,109158,109154,109138,109139,109155,109156};}
 public int[] itemIds(){return new int[]{40310,42890};}
 static String slayerRefusal(Player p){return p.getSkills().getLevel(Skills.SLAYER)<115?"You need to maintain level 115 Slayer to fight the Magister.":null;}
 static int keyItem(Player p){return p.getInventory().containsItem(42890,1)?42890:p.getInventory().containsItem(40310,1)?40310:-1;}
 private String entryRefusal(Player p){String why=slayerRefusal(p);return why!=null?why:keyItem(p)<0?"You need a Key to the Crossing.":null;}
 private Native950BossInstances.Session room(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key())?s:null;}
 private static final int[][] NAV={{109138,3289,2710,0,2384,6793,3},{109139,2384,6791,3,3288,2713,0},{109155,2405,6857,3,2405,6862,1},{109156,2405,6862,1,2404,6856,3}};
 private int[] navigation(WorldObject o){for(int[] n:NAV)if(o.getId()==n[0]&&o.getX()==n[1]&&o.getY()==n[2]&&o.getPlane()==n[3])return n;return null;}
 public boolean acceptsObject(Player p,WorldObject o,int option){if(p==null||o==null||option<1||option>2)return false;if(option==1&&(o.getId()==109322&&same(o,GATE)||navigation(o)!=null))return true;Native950BossInstances.Session s=room(p);if(s==null)return false;if(o.getId()==109499&&same(o,s.instance().tileOf(EXIT)))return true;if(option!=1)return false;if(o.getId()==109157&&same(o,s.instance().tileOf(OBELISK)))return true;Native950BTheMagisterEncounter fight=fights.get(s);return o.getId()==109154&&fight!=null&&fight.hasVial(o);}
 public void useObject(Player p,WorldObject o,int option){if(!acceptsObject(p,o,option))return;int[] n=navigation(o);if(n!=null){p.setNextWorldTile(new WorldTile(n[4],n[5],n[6]));return;}if(o.getId()==109322){Native950BossInstances.create(p,spec,new Native950BossInstances.Settings());return;}Native950BossInstances.Session s=room(p);if(o.getId()==109499){Native950BTheMagisterEffects.clearDrain(p);Native950BossInstances.leave(p);return;}if(o.getId()==109157){start(p,s);return;}fights.get(s).kick(p,o);}
 boolean start(Player p,Native950BossInstances.Session s){if(s==null||s!=room(p))return false;Native950BTheMagisterEncounter old=fights.get(s);if(old!=null&&(!old.finished()||old.hasVials())){p.sendMessage("The current encounter has not finished.");return false;}String why=entryRefusal(p);if(why!=null){p.sendMessage(why);return false;}int key=keyItem(p);Native950BossBattle b=s.open(ARENA,Native950BossRandom.live());for(int id=24766;id<=24770;id++)b.setAddRewards(id,Native950BossBattle.AddRewards.TASKS_ONLY);b.setLootPolicy(Native950BTheMagisterLoot.POLICY);Native950BTheMagisterEncounter encounter=new Native950BTheMagisterEncounter();fights.put(s,encounter);b.spawn(24765,HOME,encounter);p.getInventory().deleteItem(key,1);return true;}
 public boolean acceptsItemOnObject(Player p,WorldObject o,int id){return (id==40310||id==42890)&&acceptsObject(p,o,1)&&(o.getId()==109322||o.getId()==109157);}
 public void useItemOnObject(Player p,WorldObject o,int slot,int id){if(acceptsItemOnObject(p,o,id)&&p.getInventory().getItem(slot)!=null&&p.getInventory().getItem(slot).getId()==id)useObject(p,o,1);}
 public String attackRefusal(Player p,NPC n){return n.getId()==24765?slayerRefusal(p):null;}
 public WorldTile approach(Player p,WorldObject o,int option){if(o.getId()==109322&&same(o,GATE))return new WorldTile(2464,6725,1);return null;}
 public void playerTick(Player p){Native950BossInstances.Session s=room(p);if(s==null){Native950BTheMagisterEffects.clearIcons(p);Native950BTheMagisterEffects.clearDrain(p);if(!dungeon(p))p.setSophanemCorruption(0);return;}Native950BTheMagisterEffects.icons(p); /* BOSSAUTH araxxor: Soul drained / Corrupted debuff entries */Native950BTheMagisterEncounter fight=fights.get(s);if(fight!=null&&!fight.finished()&&slayerRefusal(p)!=null){p.sendMessage(slayerRefusal(p));Native950BTheMagisterEffects.clearDrain(p);Native950BossInstances.leave(p);}}
 private static boolean dungeon(Player p){return (p.getPlane()==1||p.getPlane()==3)&&p.getX()>=2350&&p.getX()<=2490&&p.getY()>=6715&&p.getY()<=6920;}
 public void onLogout(Player p){Native950BTheMagisterEffects.clearIcons(p);Native950BTheMagisterEffects.clearDrain(p);}
 public void onPlayerDeath(Player p){Native950BTheMagisterEffects.clearDrain(p);}
 public void worldTick(){fights.keySet().removeIf(s->s.instance().released());}
 public void worldCleared(){fights.clear();Native950BTheMagisterEffects.clearAll();}
 public WorldTile graveTile(Player p){return room(p)==null?null:new WorldTile(OUTSIDE);}
 public WorldTile portalDestination(){return new WorldTile(OUTSIDE);}
 public WorldTile devTile(){return portalDestination();}
 public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);if(!Native950BossAreas.floorFree(HOME,1))throw new IllegalStateException("Magister floor blocked");}
 static boolean same(WorldTile a,WorldTile b){return a!=null&&b!=null&&a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
}
