package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/** The 63-wave solo Fight Cave. Interrupted waves persist; completion is after Jad's death animation. */
final class Native950BTztokJad implements Native950BossModule {
 static final String KEY="tztok-jad";
 static final WorldTile OUTSIDE=new WorldTile(4607,5130,0), ARRIVAL=new WorldTile(4462,5181,0);
 private static final Native950BossWaves.Table TABLE=Native950BossWaves.Table.load(KEY);
 private static final Native950BossWaves.Controller CONTROLLER=new Native950BossWaves.Controller(){
  public Native950BossEncounter encounter(Native950BossWaves.Run run,int id){return new Native950BTztokJadEncounter(run,id);}
  public boolean required(Native950BossWaves.Run run,NPC npc){return npc.getId()!=2746;}
  public WorldTile spawnTile(Native950BossWaves.Run run,Native950BossWaves.Spawn spawn){WorldTile[] points=TABLE.spawnPoints();WorldTile p=points[run.battle().random().between(0,points.length-1)];return Native950BTztokJadEncounter.free(run,p.getX(),p.getY(),p.getPlane(),Native950BossProfiles.row(KEY,spawn.npcId).size);}
  public void prepare(Native950BossWaves.Run run,int wave){if(wave==1)mejJal(run.player(),WAVE_ONE);if(wave==63)mejJal(run.player(),JAD);} // BOSSAUTH telos: TzHaar-Mej-Jal's chathead lines (was a plain game message for wave 63 only)
  public void resume(Player p,int wave){Native950BossModule module=Native950BossRegistry.module(KEY);if(module instanceof Native950BTztokJad)((Native950BTztokJad)module).enter(p,wave);}
 };
 private final Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY).localSolo()
  .template(Native950Instances.Template.local(KEY,new WorldTile(46,61,0),new Native950Instances.Copy(552,640,8,8,0,0,0,0,0)))
  .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).entryRefusal(Native950BTztokJad::entryRefusal).onBuilt(s->{})
  .onEntered(p->begin(p,Math.max(1,Native950BossWaves.resumeWave(p,KEY)))).build();
 Native950BTztokJad(){Native950BossWaves.register(KEY,CONTROLLER);}
 public String key(){return KEY;}
 public int[] objectIds(){return new int[]{9356,9357};}
 public int[] npcIds(){return new int[]{2617};}
 static String entryRefusal(Player p){
  if(Native950Familiars.active(p)!=null||Native950CustomizationsUi.hasActivePet(p))return "No Kimit-Zil in the cave! This is a fight for YOU, not your friends!";
  for(Item item:p.getInventory().items.getItems())if(item!=null&&Native950Familiars.profile(item.getId())!=null)return "You cannot take summoning pouches into the Fight Cave.";
  return null;
 }
 private boolean entrance(WorldObject o){return o!=null&&o.getId()==9356&&o.getX()==4605&&o.getY()==5128&&o.getPlane()==0;}
 private boolean exit(Player p,WorldObject o){Native950BossInstances.Session s=Native950BossInstances.of(p);if(s==null||!KEY.equals(s.key())||o==null||o.getId()!=9357)return false;WorldTile t=s.instance().tileOf(new WorldTile(4460,5182,0));return t!=null&&o.getX()==t.getX()&&o.getY()==t.getY()&&o.getPlane()==t.getPlane();}
 public boolean acceptsObject(Player p,WorldObject o,int option){return option==1&&(entrance(o)||exit(p,o));}
 public WorldTile approach(Player p,WorldObject o,int option){return option==1&&entrance(o)?new WorldTile(OUTSIDE):null;}
 public void useObject(Player p,WorldObject o,int option){if(!acceptsObject(p,o,option))return;if(entrance(o)){enter(p,Math.max(1,Native950BossWaves.resumeWave(p,KEY)));return;}Native950BossWaves.Run run=Native950BossWaves.of(p);if(run!=null)afterCave(p,partial(run)>0?TOKKUL:NOTHING);Native950BossWaves.stop(p,false);restore(p);}
 void enter(Player p,int wave){if(wave<1||wave>63){Native950BossWaves.saveResume(p,KEY,0);wave=1;}String refusal=entryRefusal(p);if(refusal!=null){p.sendMessage(refusal);return;}if(Native950BossWaves.resumeWave(p,KEY)==0)Native950BossState.set(p,KEY,14,null);Native950BossWaves.saveResume(p,KEY,wave);Native950BossInstances.create(p,spec,new Native950BossInstances.Settings());}
 private void begin(Player p,int wave){Native950BossInstances.Session s=Native950BossInstances.of(p);Native950BossWaves.Run run=Native950BossWaves.start(s,p,TABLE,wave,new Native950BossWaves.Listener(){
  public void cleared(Native950BossWaves.Run run,int wave){}
  public void finished(Native950BossWaves.Run run){Player p=run.player();try{if(!p.isDead()&&!p.hasFinished()){List<Item> reward=new ArrayList<Item>();reward.add(new Item(6529,16064));reward.add(new Item(6570,1));if(run.battle().random().chance(.1))reward.add(new Item(63045,1));Native950BossLoot.completion(run.battle(),p,OUTSIDE,reward);afterCave(p,WON);restore(p);}}finally{run.battle().close();Native950BossInstances.leave(p);}}
  public void died(Native950BossWaves.Run run,Player p){afterCave(p,partial(run)>0?TOKKUL:NOTHING);restore(p);}
 });for(int id:new int[]{2734,2736,2738,2739,2741,2743,2745,2746})run.battle().setAddRewards(id,Native950BossBattle.AddRewards.TASKS_ONLY);run.battle().setLootPolicy(Native950BossLoot.Policy.custom((b,n,k)->{}));}
 private static int partial(Native950BossWaves.Run run){int tokkul=128*run.wave();if(tokkul>0)Native950BossLoot.completion(run.battle(),run.player(),OUTSIDE,Collections.singletonList(new Item(6529,tokkul)));return tokkul;}
 // BOSSAUTH telos: TzHaar-Mej-Jal's Fight Cave lines, verbatim (wiki Transcript:TzHaar-Mej-Jal, Fight Cave): start of wave 1, start of wave 63, after defeating TzTok-Jad, after dying, after leaving without TokKul. They are his chathead dialogue; the post-cave lines open once the player stands outside again.
 static final int MEJ_JAL=2617,AFTER_CAVE_TICKS=2;
 static final String WAVE_ONE="You're on your own now, JalYt. Prepare to fight for your life!",JAD="Look out, here comes TzTok-Jad!",WON="You even defeated TzTok-Jad, I am most impressed! Please accept this gift as a reward.",TOKKUL="Well done in the cave, here take Tokkul as reward.",NOTHING="Well I suppose you tried... better luck next time.";
 private static final Map<Player,Object[]> AFTER=new IdentityHashMap<Player,Object[]>();
 static void mejJal(Player p,String line){if(p==null||p.hasFinished())return;p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendNPCDialogue(MEJ_JAL,9827,line);}public void run(int interfaceId,int componentId){end();}public void finish(){}});}
 static void afterCave(Player p,String line){synchronized(AFTER){AFTER.put(p,new Object[]{Native950BossClock.now()+AFTER_CAVE_TICKS,line});}}
 public void worldTick(){List<Object[]> due=new ArrayList<Object[]>();synchronized(AFTER){for(Iterator<Map.Entry<Player,Object[]>> it=AFTER.entrySet().iterator();it.hasNext();){Map.Entry<Player,Object[]> row=it.next();Player p=row.getKey();if(p==null||p.hasFinished()){it.remove();continue;}if(Native950BossClock.now()<(Long)row.getValue()[0]||p.isDead()||inside(p))continue;due.add(new Object[]{p,row.getValue()[1]});it.remove();}}for(Object[] d:due)mejJal((Player)d[0],(String)d[1]);}
 public void onLogout(Player p){synchronized(AFTER){AFTER.remove(p);}}
 public void worldCleared(){synchronized(AFTER){AFTER.clear();}}
 private static void restore(Player p){p.heal(p.getMaxHitpoints());p.getPrayer().restorePrayer(p.getSkills().getLevelForXp(com.rs.game.player.Skills.PRAYER)*10);p.restoreRunEnergy();}
 private static boolean inside(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key());}
 public String safeDeath(Player p){return inside(p)?"The Fight Cave is a safe death. You keep your items.":null;}
 public WorldTile respawnTile(Player p){return inside(p)?new WorldTile(OUTSIDE):null;}
 public WorldTile graveTile(Player p){return inside(p)?new WorldTile(OUTSIDE):null;}
 public WorldTile portalDestination(){return new WorldTile(OUTSIDE);}
 public WorldTile devTile(){return new WorldTile(OUTSIDE);}
 Native950BossInstanceSpec instanceSpec(){return spec;}
 public boolean handlesNpc(Player p,NPC n,int option){return n!=null&&n.getId()==2617&&option==3&&n.withinDistance(OUTSIDE,12);}
 public void interactNpc(Player p,NPC n,int option){if(handlesNpc(p,n,option))p.sendMessage("Enter the Fight Cave to face 63 waves. Defeat TzTok-Jad to earn a fire cape and 16,064 Tokkul.");}
 public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);for(WorldTile point:TABLE.spawnPoints())if(!Native950BossAreas.floorFree(point,5))throw new IllegalStateException("Blocked Fight Cave spawn "+point);}
}