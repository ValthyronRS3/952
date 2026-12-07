package com.rs.game.player.client;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;
/** Entire modern Falador Mole Lair copied into a two-by-two map-square instance. */
final class Native950BGiantMole implements Native950BossModule {
 static final String KEY="giant-mole";
 static final WorldTile ROOTS=new WorldTile(2984,3383,0),OUTSIDE=new WorldTile(2985,3382,0),ARRIVAL=new WorldTile(1749,5243,0),EXIT=new WorldTile(1747,5241,0),HOME=new WorldTile(1756,5227,0);
 static final WorldTile[] CHAMBERS={new WorldTile(1737,5236,0),new WorldTile(1782,5235,0),new WorldTile(1775,5195,0),new WorldTile(1738,5196,0)};
 static final Native950BossAreas.Area ARENA=Native950BossAreas.rect(1730,5184,1790,5247,0);
 private static final Native950BossEntrances.Entrance[] ENTRANCES={new Native950BossEntrances.Entrance(89158,ROOTS,new String[]{"Crawl down","Join instance","Rejoin last instance"},new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.CUSTOM,Native950BossEntrances.Kind.JOIN_PRIVATE,Native950BossEntrances.Kind.REJOIN_PRIVATE})};
 private final Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY).template(Native950Instances.Template.timed(KEY,new WorldTile(29,67,0),Native950Instances.Copy.extended(215,647,11,10,0,0,0,0,0)))
  .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).maxPlayers(16).timerMaxPlayers(1).hardMode(true,false).instanceStruct(26450,26451)
  .onBuilt(s->{Native950BossBattle b=s.open(ARENA,Native950BossRandom.live());b.setLootPolicy(Native950BGiantMoleLoot.POLICY);b.setAddRewards(18936,Native950BossBattle.AddRewards.TASKS_ONLY);b.setAddRewards(18937,Native950BossBattle.AddRewards.TASKS_ONLY);b.setAddRewards(18938,Native950BossBattle.AddRewards.TASKS_ONLY);b.spawn(18932,HOME,new Native950BGiantMoleEncounter());babies(b);}).onEntered(Native950AchievementMoleEntry::entered).build();
 public String key(){return KEY;}
 public int[] objectIds(){return new int[]{89158,89159};}
 public boolean acceptsObject(Player p,WorldObject o,int option){return exit(p,o,option)||Native950BossEntrances.accepts(this,ENTRANCES,p,o,option);}
 private boolean exit(Player p,WorldObject o,int option){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key())&&o!=null&&o.getId()==89159&&(option==1||option==2)&&same(o,s.instance().tileOf(EXIT));}
 public void useObject(Player p,WorldObject o,int option){if(exit(p,o,option)){Native950BossInstances.leave(p);return;}Native950BossEntrances.use(this,ENTRANCES,p,o,option,spec,null,(pl,via)->{if(!window(pl,o))choose(pl,o);});}
 /** DIALOGUE-UI: "Crawl down" opens the 1591 instance window (struct 26450, hard mode 26451, up to 16 players); the chat menu below is the fallback. */
 private boolean window(Player p,WorldObject source){return Native950BossInstanceWindow.open(p,spec,()->Native950AchievementMoleEntry.live(p)&&!p.hasTeleported()&&Native950Mining.current(source)&&p.withinDistance(ROOTS,5),settings->Native950BossInstanceUi.start(p,spec,null,settings));}
 private void choose(Player p,WorldObject source){final WorldTile origin=new WorldTile(p);final Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler();p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Choose your encounter","Normal (solo)","Hard mode (solo)","Normal (group of up to 16)","Hard mode (group of up to 16)","Cancel");}public void run(int face,int button){if(face!=1188)return;int choice=button==OPTION_1?0:button==OPTION_2?1:button==OPTION_3?2:button==OPTION_4?3:-1;end();if(choice>=0&&Native950AchievementMoleEntry.live(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&origin.matches(p)&&!p.isLocked()&&!p.hasTeleported()&&Native950Instances.of(p)==null&&Native950Mining.current(source)&&p.withinDistance(ROOTS,5)){Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.hardMode=choice%2==1;settings.maxPlayers=choice>=2?16:1;Native950BossInstances.create(p,spec,settings);}}public void finish(){}});}
 public WorldTile approach(Player p,WorldObject o,int option){return o!=null&&same(o,ROOTS)?new WorldTile(OUTSIDE):null;}
 public WorldTile graveTile(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key())?new WorldTile(OUTSIDE):null;}
 public WorldTile portalDestination(){return new WorldTile(OUTSIDE);}
 public WorldTile devTile(){return portalDestination();}
 public void playerTick(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);if(s==null||!KEY.equals(s.key()))Native950BossStatus.clear(p,Native950BGiantMoleEncounter.MUD);}
 public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BossEntrances.verify(ENTRANCES);if(!Native950BossAreas.floorFree(HOME,3))throw new IllegalStateException("Blocked mole home");for(WorldTile tile:CHAMBERS)if(!Native950BossAreas.floorFree(tile,3))throw new IllegalStateException("Blocked mole chamber");}
 private static void babies(Native950BossBattle b){for(WorldTile centre:new WorldTile[]{new WorldTile(1737,5228,0),new WorldTile(1775,5227,0),new WorldTile(1759,5195,0)}){int count=0;for(int dx=-2;dx<=2&&count<6;dx++)for(int dy=-2;dy<=2&&count<6;dy++){WorldTile at=new WorldTile(centre.getX()+dx,centre.getY()+dy,0);if(Native950BossAreas.floorFree(at,1)){b.spawn(18938,at,new Native950BGiantMoleEncounter.Small(true,null));count++;}}}}
 private static boolean same(WorldTile a,WorldTile b){return a!=null&&b!=null&&a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
}
