package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;
/** Chamber-driven normal/hard Mole. Unpublished scheduler constants are recorded as APX in the resource ledger. */
final class Native950BGiantMoleEncounter implements Native950BossEncounter {
 static final String KEY=Native950BGiantMole.KEY,MUD="giant-mole:mud";
 static final Native950BossAttacks ATTACKS=Native950BossAttacks.load(KEY);
 private final List<Integer> order=new ArrayList<Integer>();
 private int stage,chamber=-1,farTicks,generation;private long nextSpecial,berserkUntil;private boolean underground,miniBuff,berserk,waiting;private WorldTile initialHome;
 public void attached(Native950BossFight f){initialHome=f.home();initialise(f);f.setRespawn(Native950BossFight.Respawn.ENGINE);}
 private void initialise(Native950BossFight f){Native950BossHud.track(f.battle(),f.npc(),39638);Native950BossHud.mode(f.battle(),f.battle().hardMode()?2:1);stage=0;chamber=-1;farTicks=0;underground=false;waiting=true;miniBuff=false;berserk=false;berserkUntil=0;generation++;nextSpecial=f.now()+10;order.clear();List<Integer> left=new ArrayList<>(Arrays.asList(0,1,2,3));while(!left.isEmpty())order.add(left.remove(f.random().between(0,left.size()-1)));f.setDefences(Native950BossProfiles.defences(KEY,f.npc().getId()));}
 public boolean wantsIdleTicks(Native950BossFight f){return true;}
 public String attackRefusal(Native950BossFight f,Player p){return underground?"The Giant Mole is underground.":null;}
 public boolean move(Native950BossFight f){return underground;}
 public void statusApplied(Native950BossFight f,Player p,Native950BossFight.StatusKind kind,int ticks){if(berserk&&kind==Native950BossFight.StatusKind.STUN&&ticks>0)Native950AchievementCombat.trace(f.battle()).moleStunned=true;}
 public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){if(underground&&hit.kind()!=Native950BossFight.Kind.ABILITY){hit.setLifePoints(0);return;}if(miniBuff)hit.setLifePoints(hit.lifePoints()*.5);}
 public boolean tick(Native950BossFight f){
  if(f.npc().isDead())return false;boolean hard=f.battle().hardMode();if(underground)return false;
  int[] thresholds=hard?new int[]{70000,58250,46500,34750,23000}:new int[]{70000,56250,42500,28750,15000};
  if(stage<5&&f.lifePoints()<=thresholds[stage]){dig(f,++stage);return false;}
  boolean minions=false;for(NPC n:f.battle().npcs())if((n.getId()==18936||n.getId()==18937)&&!n.isDead())minions=true;
  if(miniBuff!=minions){miniBuff=minions;refresh(f);}if(berserk&&(f.now()>=berserkUntil||f.npc().isStunned())){berserk=false;refresh(f);message(f,"The mole seems to regain her balance.");}
  // She is unaggressive after a dig: timers restart when someone re-engages, not while the players are still searching.
  Player p=f.target();if(p==null){waiting=true;return false;}
  if(waiting){waiting=false;farTicks=0;if(stage>0)nextSpecial=Math.max(nextSpecial,f.now()+6);}
  if(f.npc().isStunned())return false;
  if(!f.inMelee(p)){if(++farTicks>=20){farTicks=0;rubble(f,p,false);}}else farTicks=0;
  if(stage>0&&f.now()>=nextSpecial){nextSpecial=f.now()+(hard?(stage==5?8:12):20);int mechanic=stage==5?f.random().between(0,3):chamber;special(f,p,mechanic);if(stage==5&&f.random().chance(.5))special(f,p,(mechanic+f.random().between(1,3))%4);}
  if(f.now()>=f.nextAttackTick()&&f.inMelee(p)){
   f.face(p);f.animate(22627);Native950BossAttack attack;
   if(Native950BossStatus.stacks(p,MUD)>0){attack=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Mud break").range(3000,3000).prayer(0).accuracy(Native950BossAttack.Accuracy.ALWAYS).interactions(Native950PlayerDefensives.Interaction.DEVOTION,Native950PlayerDefensives.Interaction.REFLECT,Native950PlayerDefensives.Interaction.DEBILITATE).onLand(l->Native950BossStatus.clear(l.target(),MUD)).build();}
   else{int max=(int)Math.round(720*(berserk?(hard?2:1.5):1)*(hard&&miniBuff?1.2:1));attack=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Swipe").range(0,max).prayer(.5).build();}
   f.hitLater(p,attack,1);f.setNextAttack(berserk?(hard?2:3):(hard?3:4));
  }return false;
 }
 private void dig(Native950BossFight f,int destination){
  underground=true;berserk=false;miniBuff=false;waiting=true;farTicks=0;generation++;removeMinis(f);refresh(f);f.clearPlayerBleeds();f.disengage();f.animate(22614);f.graphic(4565);
  WorldTile source=destination==5?Native950BGiantMole.HOME:Native950BGiantMole.CHAMBERS[order.get(destination-1)];chamber=destination==5?-1:order.get(destination-1);
  f.battle().after(2,"Mole travels underground",b->{if(f.npc().isDead())return;WorldTile tile=b.tile(source);f.teleport(tile);f.setHome(tile);});
  f.battle().after(4,"Mole resurfaces",b->{if(!f.npc().isDead()){f.animate(22609);f.graphic(4564);}});
  f.battle().after(5,"Mole completes dig",b->{if(!f.npc().isDead()){underground=false;nextSpecial=f.now()+6;f.setNextAttack(1);}});
 }
 private void special(Native950BossFight f,Player p,int mechanic){switch(mechanic){case 0:summon(f,p);break;case 1:berserk=true;berserkUntil=f.now()+25;refresh(f);message(f,"The mole can now be stunned.");break;case 2:if(f.inMelee(p)){rockfall(f,p);if(f.battle().hardMode()&&stage==5)for(Player other:f.eligible())if(other!=p&&f.inMelee(other))rockfall(f,other);}break;default:rubble(f,p,true);}}
 private void refresh(Native950BossFight f){Native950BossProfiles.Row row=Native950BossProfiles.row(KEY,f.npc().getId());f.setProfile(Native950BossProfiles.derive(KEY,f.npc().getId(),new Native950BossProfiles.Scale().armour(miniBuff?(int)(row.armour*1.5):row.armour).accuracy(0,berserk?(int)(row.accuracy[0]*1.5):row.accuracy[0])),true);f.setDefences(Native950BossDefences.builder().stunImmune(!berserk).bindImmune(true).deflectImmune(true).build());}
 private void summon(Native950BossFight f,Player target){
  int alive=0;for(NPC n:f.battle().npcs())if((n.getId()==18936||n.getId()==18937)&&!n.isDead())alive++;int max=stage==5&&order.get(3)==0?6:3;if(alive>=max)return;message(f,"The Giant mole calls for aid.");
  for(int dx=-2;dx<=2&&alive<max;dx++)for(int dy=-2;dy<=2&&alive<max;dy++){WorldTile at=new WorldTile(target.getX()+dx,target.getY()+dy,target.getPlane());if(!f.battle().arena().contains(at)||!Native950BossAreas.floorFree(at,1))continue;WorldTile source=Native950BossAreas.sourceOf(f.battle().instance(),at);f.battle().spawn(18936,source,new Small(false,target));alive++;}
 }
 private void rockfall(Native950BossFight f,Player p){
  p.sendMessage("You hear a crumbling noise above.");if(f.battle().hardMode())f.effect(p,MUD,1,10,new Native950BossStatus.Spec().lockWalk(true).lockAttack(true).freedomClears(false).refusal("You are trapped in mud."));else{f.stun(p,6);f.bind(p,6);}
  final int[] startedGeneration={-1};
  for(int delay:new int[]{2,4,6,8,10})f.battle().after(delay,"Mole falling rocks",b->{if(f.npc().isDead()||p.isDead()||!b.arena().contains(p))return;if(startedGeneration[0]>=0&&startedGeneration[0]!=generation)return;startedGeneration[0]=generation;WorldTile aimed=new WorldTile(p);f.tileHit(Collections.singletonList(aimed),ATTACKS.attack("Rockfall"),1);});
 }
 /** special=false is the anti-safespot use, which still punishes tight spaces; the chamber special stands still there instead. */
 private void rubble(Native950BossFight f,Player p,boolean special){
  if(special&&diveSpots(f,f.battle(),new WorldTile(p)).size()<3){f.setNextAttack(3);return;}
  int count=f.battle().hardMode()?(stage==5?4:2):1;
  for(int i=0;i<count;i++)f.battle().after(i*3,"Mole targets rubble area",b->{if(f.npc().isDead()||p.isDead()||!b.arena().contains(p))return;WorldTile centre=new WorldTile(p);for(int delay:new int[]{2,4,6,8,10})f.areaHit(centre,2,ATTACKS.attack(b.hardMode()?"Hard rubble":"Rubble"),delay);});
  int dives=f.battle().hardMode()?2:1;
  for(int i=0;i<dives;i++){int delay=2+i*3;f.battle().after(delay,"Mole rubble dive",b->{if(f.npc().isDead()||underground)return;List<WorldTile> candidates=diveSpots(f,b,new WorldTile(p));if(candidates.size()<3){f.setNextAttack(3);return;}f.animate(22615);f.graphic(4565);f.teleport(f.random().pick(candidates));b.after(1,"Mole ends rubble dive",bb->{if(!f.npc().isDead()){f.animate(22609);f.graphic(4564);}});});}
 }
 /** Size-3 anchors near the player that do not cover them, filtered by the same footprint test the boss teleport enforces. */
 private static List<WorldTile> diveSpots(Native950BossFight f,Native950BossBattle b,WorldTile target){
  List<WorldTile> out=new ArrayList<>();int size=Math.max(1,f.npc().getSize());
  for(int dx=-3;dx<=3;dx++)for(int dy=-3;dy<=3;dy++){WorldTile at=new WorldTile(target.getX()+dx,target.getY()+dy,target.getPlane());if(b.arena().contains(at)&&Native950MeleeReach.clearFootprint(at,size)&&!(dx<=0&&dx+size-1>=0&&dy<=0&&dy+size-1>=0))out.add(at);}
  return out;
 }
 private void removeMinis(Native950BossFight f){for(NPC n:f.battle().npcs())if(n.getId()==18936||n.getId()==18937)f.battle().remove(n);}
 public void died(Native950BossFight f,Player p){Native950BossHud.untrack(f.battle(),f.npc());generation++;removeMinis(f);for(Player member:f.eligible())Native950BossStatus.clear(member,MUD);f.setHome(initialHome);miniBuff=false;berserk=false;refresh(f);}
 public void respawned(Native950BossFight f){initialise(f);f.setHome(initialHome);}
 public void reset(Native950BossFight f){removeMinis(f);miniBuff=false;berserk=false;refresh(f);}
 private void message(Native950BossFight f,String text){for(Player p:f.eligible())p.sendMessage(text);}
 static final class Small implements Native950BossEncounter {
  final boolean baby;final Player target;Small(boolean baby,Player target){this.baby=baby;this.target=target;}
  public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(KEY,f.npc().getId()));f.setRespawn(baby?Native950BossFight.Respawn.ENGINE:Native950BossFight.Respawn.NEVER);if(target!=null)f.aggress(target);}
  public boolean aggressive(Native950BossFight f){return baby||target!=null;}
  public boolean tick(Native950BossFight f){Player p=f.target();if(p!=null&&f.now()>=f.nextAttackTick()&&f.inMelee(p)){f.hitLater(p,ATTACKS.attack(baby?"Baby melee":"Mini melee"),1);f.setNextAttack(4);}return false;}
  public void died(Native950BossFight f,Player p){if(baby&&p!=null)Native950BossLoot.dropExtra(f.battle(),p,new WorldTile(f.npc()),526,1);}
 }
}
