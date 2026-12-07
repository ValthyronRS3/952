package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.*;
/** Actual Daemonheim boss chambers reached after the native floor's guardian route. */
final class Native950BDungeoneeringFloorBosses implements Native950BossModule{
 static final String KEY=Native950DgBossData.KEY;final Map<Player,Native950DgBossEncounter> runs=new IdentityHashMap<>();
 public String key(){return KEY;}public int[] objectIds(){return java.util.stream.IntStream.concat(Arrays.stream(Native950DgFloor.objectIds()),Arrays.stream(bossObjectIds())).distinct().toArray();}
 int[] bossObjectIds(){return new int[]{50350,50351,50352,53950,55764,51156,49695,49696,49697,49698,49699,49700,53747,53748,55483,55484,49286,49287,49288,49295,49297,49265,49268,49270,49271,49274,49275,49276,49277,49278,49279,51099,51601,51647,32195,32201,32231,53977,53978,53979,53980,53981,53982,54437,54438,54439,54440,54441,54442,54443,54444,54445,54446,54447,54448,54449,54450,54451,54452,54453,54454,54455,54456,54457,54458,54459,54460,54461};}
 static Native950BDungeoneeringFloorBosses module(){Native950BossModule m=Native950BossRegistry.module(KEY);return m instanceof Native950BDungeoneeringFloorBosses?(Native950BDungeoneeringFloorBosses)m:null;}
 static Native950DgBossEncounter of(Player p){Native950BDungeoneeringFloorBosses m=module();return m==null?null:m.runs.get(p);}
 static boolean owns(Player p){Native950DgBossEncounter e=of(p);return e!=null&&!e.battle.closed()&&Native950BossInstances.of(p)==e.battle.session();}
 static boolean won(Player p){Native950DgBossEncounter e=of(p);return owns(p)&&e.complete;}
 static void enter(Player p,Native950Dungeoneering.Run run){Native950BDungeoneeringFloorBosses m=module();if(m==null){p.sendMessage("The floor boss is unavailable.");return;}Native950DgBossEncounter old=of(p);if(old!=null&&old.run==run&&!old.battle.closed()){Native950BossInstances.rejoin(p,KEY);return;}if(run.generated!=null){Native950DgBossEncounter shared=m.shared(run.generated);if(shared!=null&&shared.player!=p){if(Native950BossInstances.join(p,KEY,shared.player.getUsername()))m.runs.put(p,shared);return;}}m.start(p,run,run.generated!=null?run.generated.bossRoom:Native950DgBossData.select(run.floor,Native950BossRandom.live()));}
 void start(Player p,Native950Dungeoneering.Run run,Native950DgBossData.Room room){
  if(run==null||Native950Dungeoneering.run(p)!=run||!run.bossReady()||owns(p))return;
  Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY).persistentGroup().maxPlayers(run.generated!=null?Native950DgParty.MAX:1).timerMaxPlayers(0)
   .template(Native950Instances.Template.timed(KEY,new WorldTile(room.entryX,room.entryY,0),new Native950Instances.Copy(room.cx,room.cy,2,2,0,0,0,0,0)))
   .arrival(room.arrival()).exit(run.generated!=null?Native950Dungeoneering.outside():Native950Dungeoneering.entry(run.room)).grave(Native950Dungeoneering.outside())
   .entryRefusal(who->run.generated!=null?(Native950Dungeoneering.run(who)==null||Native950Dungeoneering.run(who).generated!=run.generated?"Your floor is no longer active.":null):Native950Dungeoneering.run(who)!=run?"Your floor is no longer active.":null)
   .onBuilt(s->{Native950BossBattle b=s.open(room.area(),Native950BossRandom.live());b.setManualCredit(true);b.setRecordTime(false);b.setLootPolicy(Native950BossLoot.Policy.custom((bb,n,k)->{}));Native950DgBossEncounter e=new Native950DgBossEncounter(this,b,p,run,room);runs.put(p,e);b.setState(e);e.start();})
   .onEntered(who->who.sendMessage("You enter the chamber of "+room.name+". Defeat the boss before leaving through the ladder.")).build();
  Native950BossInstances.create(p,spec,new Native950BossInstances.Settings());
 }
 public boolean acceptsObject(Player p,WorldObject o,int op){if(!owns(p)&&Native950DgFloor.accepts(p,o,op))return true;if(!owns(p)||o==null||op!=1)return false;Native950DgBossEncounter e=of(p);WorldTile s=e.source(o);if(s==null)return false;boolean endLadder=e.exit!=null&&e.complete&&Native950DgBossEncounter.isExitLadder(o.getId())&&Native950BTheMagister.same(e.exit.object(),o);return e.mechanics.accepts(o)||endLadder||s.getX()==e.room.cx*8+7&&s.getY()==e.room.cy*8&&Arrays.asList(50350,50351,50352,53950,55764).contains(o.getId());}
 public WorldTile approach(Player p,WorldObject o,int op){if(!acceptsObject(p,o,op))return null;if(!owns(p)&&Native950DgFloor.accepts(p,o,op))return Native950DgFloor.of(p).approach(p,o);if(of(p).mechanics.accepts(o))return null;if(Native950DgBossEncounter.isExitLadder(o.getId()))return null;return of(p).tile(of(p).room.entryX,of(p).room.entryY);}
 public void useObject(Player p,WorldObject o,int op){if(!acceptsObject(p,o,op))return;if(!owns(p)&&Native950DgFloor.accepts(p,o,op)){Native950DgFloor.of(p).handleObject(p,o,op);return;}if(of(p).mechanics.accepts(o)){of(p).mechanics.use(o);return;}if(Native950DgBossEncounter.isExitLadder(o.getId())){Native950Dungeoneering.exit(p,true);return;}of(p).mechanics.leave();Native950Dungeoneering.Run run=Native950Dungeoneering.run(p);if(run!=null&&run.generated!=null)run.generated.returnFromBoss(p);else Native950BossInstances.leave(p);}
 /** big8 parties: the live boss encounter another member of this generated floor already opened. */
 Native950DgBossEncounter shared(Native950DgFloor floor){for(Native950DgBossEncounter e:runs.values())if(e.run.generated==floor&&!e.battle.closed())return e;return null;}
 static void leave(Player p){Native950DgBossEncounter e=of(p);if(e==null)return;boolean others=false;for(Map.Entry<Player,Native950DgBossEncounter> r:e.module.runs.entrySet())if(r.getKey()!=p&&r.getValue()==e)others=true;if(others){if(owns(p))Native950BossInstances.leave(p);e.module.runs.remove(p);return;}if(owns(p))Native950BossInstances.leave(p);e.cleanup();e.battle.close();Native950Instances.release(e.battle.instance());e.module.runs.remove(p);}
 public int[] itemIds(){return java.util.stream.IntStream.concat(java.util.stream.IntStream.concat(Arrays.stream(Native950DgBinds.itemIds()),Arrays.stream(Native950DgJournals.itemIds())),java.util.stream.IntStream.concat(Arrays.stream(Native950DgPuzzles.itemIds()),Arrays.stream(Native950DgHunter.items()))).distinct().toArray();}
 public boolean handlesItem(Player p,int id,String option){return Native950DgHunter.handles(id,option)||Native950DgBinds.handlesItem(p,id,option)||Native950DgJournals.handlesItem(p,id,option)||Native950DgFloor.acceptsPuzzleItem(p,id,option);}
 public void useInventory(Player p,int slot,int id,String option){if(Native950DgHunter.handles(id,option)){Native950DgHunter.item(p,slot,id,option);return;}if(Native950DgFloor.acceptsPuzzleItem(p,id,option)){Native950DgFloor.usePuzzleItem(p,slot,id,option);return;}if(Native950DgBinds.handlesItem(p,id,option))Native950DgBinds.useInventory(p,slot,id,option);else Native950DgJournals.useInventory(p,slot,id,option);}
 public int[] npcIds(){return java.util.stream.IntStream.concat(Arrays.stream(new int[]{10058,4983,15319}),java.util.stream.IntStream.concat(Arrays.stream(Native950DgPuzzles.npcIds()),Arrays.stream(Native950DgHunter.npcs()))).distinct().toArray();}
 public String examineNpc(Player p,NPC n){String hunter=Native950DgHunter.examine(p,n);return hunter!=null?hunter:Native950DgPuzzleFishingFerret.examineBait(p,n);}
 public boolean handlesNpc(Player p,NPC n,int op){if(Native950DgHunter.handles(p,n,op))return true;if(Native950DgFloor.acceptsPuzzleNpc(p,n,op))return true;Native950DgBossEncounter e=of(p);return owns(p)&&e.room.key.equals("horde")&&e.npc==n&&op==1;}
 public void interactNpc(Player p,NPC n,int op){if(Native950DgHunter.handles(p,n,op)){Native950DgHunter.use(p,n,op);return;}if(Native950DgFloor.acceptsPuzzleNpc(p,n,op)){Native950DgFloor.usePuzzleNpc(p,n,op);return;}if(handlesNpc(p,n,op))of(p).abandoned.talk();}
 /** big8p2: challenge-room item uses (item on object, item on NPC). */
 public boolean acceptsItemOnObject(Player p,WorldObject o,int itemId){return !owns(p)&&Native950DgFloor.acceptsPuzzleItemOnObject(p,o,itemId);}
 public void useItemOnObject(Player p,WorldObject o,int slot,int itemId){if(acceptsItemOnObject(p,o,itemId))Native950DgFloor.usePuzzleItemOnObject(p,o,slot,itemId);}
 public boolean acceptsItemOnNpc(Player p,NPC n,int itemId){return Native950DgHunter.knife(p,n,itemId)||Native950DgFloor.acceptsPuzzleItemOnNpc(p,n,itemId);}
 public void useItemOnNpc(Player p,NPC n,int slot,int itemId){if(Native950DgHunter.knife(p,n,itemId)){Native950DgHunter.skin(p,n,slot);return;}if(acceptsItemOnNpc(p,n,itemId))Native950DgFloor.usePuzzleItemOnNpc(p,n,slot,itemId);}
 public String safeDeath(Player p){return owns(p)||Native950DgFloor.respawnTile(p)!=null?"Your equipment has been kept in Daemonheim.":null;}
 /** big8p2: the retail party screens (91 party, 947 floors, 938 complexity, 949 invitation, 1049 floor settings). */
 public boolean handleButton(Player p,com.rs.network.protocol.modern950.Native950Actions.InterfaceAction a){return p!=null&&p.isNative950()&&Native950DgPartyUi.handle(p,a);}
 public boolean text(Player p,com.rs.network.protocol.modern950.Native950Actions.StringDialogueAction a){return Native950DgParty.text(p,a);}
 public String teleportRefusal(Player p,WorldTile destination){Native950DgFloor f=Native950DgFloor.of(p);return f!=null&&f.contains(p)&&!f.contains(destination)?"You cannot teleport out of a dungeon. Use your ring of kinship or the dungeon exit.":null;}
 public WorldTile respawnTile(Player p){Native950DgBossEncounter e=of(p);return owns(p)?e.tile(e.room.entryX,e.room.entryY):Native950DgFloor.respawnTile(p);}
 public void onLogout(Player p){Native950DgHunter.leave(p);leave(p);}public void worldTick(){Native950DgHunter.tick();runs.entrySet().removeIf(e->e.getValue().battle.closed());}public void worldCleared(){Native950DgHunter.forget();runs.clear();}
 public void afterMovement(Player p,int x,int y,int z){Native950DgBossEncounter e=of(p);if(owns(p))e.moved(x,y,z);}
 public void verifyCacheBindings(){Native950DgHunter.verify();Native950DgRewardData.verify();Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);for(Native950DgBossData.Room r:Native950DgBossData.ROOMS)if(!Native950BossAreas.floorFree(r.arrival(),1))throw new IllegalStateException("DGboss arrival"+r.key);}
 public WorldTile devTile(){return Native950Dungeoneering.outside();}
}

