package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
/** Instance-only access shared by the four Heart generals. KC is a creation cost, never a rejoin cost. */
abstract class Native950BHeartGeneral implements Native950BossModule {
 final Native950HeartRoom room;final Native950BossInstanceSpec spec;
 Native950BHeartGeneral(int faction){room=Native950HeartRoom.ALL[faction];
  spec=Native950BossInstanceSpec.builder(room.key).template(Native950Instances.Template.timed(room.key,new WorldTile(room.lobby.getX()-room.baseX,room.lobby.getY()-room.baseY,1),new Native950Instances.Copy(room.baseX>>3,room.baseY>>3,8,8,1,0,0,1,0)))
   .arrival(room.lobby).exit(room.lobby).grave(room.grave).maxPlayers(50).timerMaxPlayers(timerMaxPlayers(room.key)).hardMode(true,true).practice(true).spawnSpeeds(true).instanceStruct(room.normalStruct,room.hardStruct)
   .entryRefusal(p->Native950BSysHeartOfGielinor.skillRefusal(p,room.faction)).onBuilt(s->spawn(s.open(room.arena,Native950BossRandom.live()))).build();
  Native950BHeartVisuals.registerPreview(room.key); // BOSSAV av-gwd2: ;;nxt boss <key>fx live checks
 }
 /** BOSSAUTH heart: the boss timer's player max is each boss's identity.properties timerMaxPlayers (wiki Instance 37158127 'Boss Timer player max' = 1: V&G, Helwyr, the Furies); Gregorovic keeps his own file's value (owner telos). */
 static int timerMaxPlayers(String key){Native950BossKey k=Native950BossKey.of(key);return k!=null&&k.timerMaxPlayers>=0?k.timerMaxPlayers:2;}
 abstract void spawn(Native950BossBattle battle);
 public String key(){return room.key;}
 public int[] objectIds(){return new int[]{room.threshold,room.barrier};}
 private WorldTile source(Player p,WorldTile t){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&key().equals(s.key())?Native950BossAreas.sourceOf(s.instance(),t):t;}
 public boolean acceptsObject(Player p,WorldObject o,int option){if(o==null)return false;WorldTile t=source(p,o);return t!=null&&(o.getId()==room.threshold&&t.matches(room.thresholdTile)&&option==1||o.getId()==room.barrier&&t.matches(room.barrierTile)&&option>=1&&option<=4);}
 public void useObject(Player p,WorldObject o,int option){
  if(!acceptsObject(p,o,option))return;Native950BossInstances.Session s=Native950BossInstances.of(p);
  if(o.getId()==room.threshold){if(s!=null){Native950BossInstances.leave(p);return;}String refusal=Native950BSysHeartOfGielinor.entryRefusal(p,room.faction,true);if(refusal!=null){p.sendMessage(refusal);return;}move(p,room.lobby);return;}
  if(s!=null&&key().equals(s.key())){WorldTile t=source(p,p);move(p,s.instance().tileOf(room.arena.contains(t)?room.lobby:room.entry));return;}
  if(option==3){Native950BossInstanceUi.joinPrompt(p,key());return;}if(option==4){Native950BossInstances.rejoin(p,key());return;}
  String refusal=Native950BSysHeartOfGielinor.entryRefusal(p,room.faction,false);if(refusal!=null){p.sendMessage(refusal);return;}
  if(option==2)create(p,new Native950BossInstances.Settings());else if(!Native950BossInstanceWindow.open(p,spec,()->p.withinDistance(room.barrierTile,6),settings->create(p,settings)))p.getDialogueManager().startDialogue(new Native950HeartInstanceDialogue(this));
 }
 Native950BossInstances.Session create(Player p,Native950BossInstances.Settings settings){String refusal=Native950BSysHeartOfGielinor.entryRefusal(p,room.faction,false);if(refusal!=null){p.sendMessage(refusal);return null;}
  // Cache950 Heart hard-mode structs33240..33243 set max players (p3387) to one.
  if(settings.hardMode)settings.maxPlayers=1;
  int cost=Native950BSysHeartOfGielinor.cost(p,room.faction);Native950BossInstances.Session session=Native950BossInstances.create(p,spec,settings);if(session!=null)Native950BSysHeartOfGielinor.setCount(p,room.faction,Native950BSysHeartOfGielinor.count(p,room.faction)-cost);return session;}
 static void move(Player p,WorldTile t){if(t==null||!Native950BossAreas.floorFree(t,1)){p.sendMessage("That landing tile is obstructed.");return;}if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);p.setNextWorldTile(t);}
 public WorldTile graveTile(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&key().equals(s.key())?room.grave:null;}
 public WorldTile portalDestination(){return room.lobby;}public WorldTile devTile(){return room.lobby;}
 public String describe(Player p){return room.name+": "+Native950BSysHeartOfGielinor.count(p,room.faction)+" faction kills; instance-only encounter.";}
 public void verifyCacheBindings(){if(java.util.Arrays.asList("vindicta-gorvek","helwyr","twin-furies").contains(key()))Native950BHeartGeneralData.verify(key());if(Native950HeartMusic.trackId(key())>=0)Native950HeartMusic.verify(); /* BOSSAUTH heart: cited attacks.tsv rows (V&G, Helwyr, Furies only - Gregorovic, owner telos, has none) + boss tracks fail at startup; coordinator: data check decoupled from the music guard when Gregorovic got his track */Native950BossProfiles.verify(key());Native950BossPresentation.verify(key());Native950BHeartVisuals.verify(key());Native950BossDropTables.verify(key());if(!Native950BossAreas.floorFree(room.lobby,1)||!Native950BossAreas.floorFree(room.entry,1)||!Native950BossAreas.floorFree(room.home,Native950BossProfiles.profile(key(),room.id).size))throw new IllegalStateException("Heart landing or home obstructed: "+key());}
}
