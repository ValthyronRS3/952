package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.*;
import java.util.*;import java.util.function.DoubleSupplier;
import static com.rs.game.player.client.Native950QDesertTreasure.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Exact installed four-floor route; trap probabilities and hazard intervals are local timing approximations. */
final class Native950QDesertPyramid implements Native950QuestModule {
 static final int AZZANADRA=1971;
 static final int[] OBELISKS={6482,6488,6485,6491};
 static final WorldTile[] CORNERS={t(3220,2909,0),t(3244,2885,0),t(3244,2909,0),t(3220,2885,0)};
 static final Native950BossAreas.Area[] FLOORS={Native950BossAreas.rect(2880,4928,2943,4991,3),Native950BossAreas.rect(2816,4928,2879,4991,2),Native950BossAreas.rect(2752,4928,2815,4991,1),Native950BossAreas.rect(3200,9280,3263,9343,0)};
 static DoubleSupplier rolls=Math::random;
 final Native950QDesertTreasure q;final Map<Player,Traversal> runs=new IdentityHashMap<>();final Map<Player,Pending> pending=new IdentityHashMap<>();
 final class Pending{final long word;final int next;final Native950QDesertSmoke.Arrival arrival;Pending(Player p,int next,WorldTile tile){word=q.word(p);this.next=next;arrival=new Native950QDesertSmoke.Arrival(p,tile);}}
 Native950QDesertPyramid(Native950QDesertTreasure q){this.q=q;}
 @Override public int key(){return KEY;}@Override public int status(Player p){return q.status(p);}@Override public boolean start(Player p){return false;}@Override public void publish(Player p){}
 @Override public int[] npcIds(){return new int[]{1970,AZZANADRA,1958,1961,1962,1963,1964,2001};}
 @Override public int[] objectIds(){return new int[]{6482,6488,6485,6491,6483,6484,6486,6487,6489,6490,6492,6493,6497,6498,6499,6500,6501,6502,6503,6504,6553,6555,6481,6550,6551,6512,6513,6514,6515,6516,6517};}
 @Override public int[] itemIds(){int[] ids=Arrays.copyOf(DIAMONDS,DIAMONDS.length+Native950QDesertMummies.LIT.length);System.arraycopy(Native950QDesertMummies.LIT,0,ids,DIAMONDS.length,Native950QDesertMummies.LIT.length);return ids;}
 @Override public int populateRegion(int region){Native950QDesertMummies.populate(region);return 0;}
 @Override public List<Native950QuestSpawns.Spawn> spawns(){return Collections.singletonList(Native950QuestSpawns.at(AZZANADRA,3233,9317,0).shownTo((p,n)->q.valid(p)&&q.stage(p)==PYRAMID));}
 static boolean at(WorldObject o,int id,int x,int y,int z){return Native950QTrollStrongholdRoute.at(o,id,x,y,z);}
 static int corner(WorldObject o){if(o==null)return-1;for(int i=0;i<4;i++)if(o.matches(CORNERS[i])&&o.getId()>=OBELISKS[i]&&o.getId()<=OBELISKS[i]+2)return i;return-1;}
 static int floor(WorldTile p){for(int i=0;i<4;i++)if(FLOORS[i].contains(p))return i+1;return 0;}
 static int route(WorldObject o){
  if(at(o,6497,3233,2897,0))return 1;if(at(o,6498,2909,4964,3))return 2;if(at(o,6499,2846,4973,2))return 3;if(at(o,6500,2784,4941,1))return 4;
  if(at(o,6504,2913,4953,3))return -1;if(at(o,6503,2845,4964,2))return -2;if(at(o,6502,2782,4973,1))return -3;if(at(o,6501,3232,9293,0))return -4;return 0;
 }
 static boolean door(WorldObject o){return at(o,6555,3233,9324,0)||at(o,6553,3234,9324,0);}
 static boolean tunnel(WorldObject o){return at(o,6481,3233,2887,0);}
 static boolean portal(WorldObject o){return o!=null&&(o.getId()==6550||o.getId()==6551)&&o.getX()==3233&&o.getY()==9312&&o.getPlane()==0;}
 @Override public boolean matches(WorldObject o,int clicked,Player p){int i=corner(o);if(i>=0)return q.valid(p)&&clicked==OBELISKS[i]+(q.installed(p,DIAMONDS[i])?2:1);return portal(o)&&q.status(p)==2&&clicked==6551;}
 @Override public boolean acceptsObject(Player p,WorldObject o,int op){return op==1&&(corner(o)>=0||route(o)!=0||door(o)||tunnel(o)||portal(o));}
 @Override public boolean acceptsItemOnObject(Player p,WorldObject o,int id){int i=corner(o);return i>=0&&id==DIAMONDS[i];}
 @Override public void useItemOnObject(Player p,WorldObject o,int slot,int id){if(!acceptsItemOnObject(p,o,id)||!beside(p,o)||!q.at(p,PYRAMID)||!q.diamondsWon(p)||q.installed(p,id))return;int i=corner(o);Native950QuestExchange.exchangeSlot(p,slot,id,new Item[0],()->q.word(p),()->beside(p,o)&&q.at(p,PYRAMID)&&q.diamondsWon(p)&&!q.installed(p,id),()->{q.set(p,PYRAMID,q.flags(p)|(1<<(INSTALLED_SHIFT+i)));p.sendMessage("The diamond settles into the obelisk and fills it with light.");});}
 boolean beside(Player p,WorldObject o){return q.valid(p)&&Native950QDesertTrace.valid(p)&&Native950QuestReach.beside(p,o);}
 @Override public WorldTile approach(Player p,WorldObject o,int op){if(!door(o))return null;return Native950QuestDoors.approach(p,t(3233,9323,0),t(3233,9325,0));}
 @Override public void useObject(Player p,WorldObject o,int op){if(!acceptsObject(p,o,op))return;
  if(door(o)){if(q.status(p)!=2&&(!q.at(p,PYRAMID)||q.installedMask(p)!=15||q.intro(p)!=11))return;Native950QuestDoors.pass(p,o,t(3233,9323,0),t(3233,9325,0),pl->q.status(pl)==2||q.at(pl,PYRAMID)&&q.intro(pl)==11&&q.installedMask(pl)==15,null);return;}
  if(!beside(p,o))return;
  if(corner(o)>=0){int i=corner(o);if(q.installed(p,DIAMONDS[i]))p.sendMessage("A diamond is already installed in this obelisk.");else useItemOnObject(p,o,Native950QuestExchange.findOrdinary(p,DIAMONDS[i]),DIAMONDS[i]);return;}
  if(tunnel(o)||portal(o)){if(q.status(p)!=2){p.sendMessage("That passage is sealed until Azzanadra is freed.");return;}Native950QTrollStrongholdRoute.move(p,tunnel(o)?t(3233,9313,0):t(3233,2886,0));return;}
  int r=route(o);if(q.status(p)!=2&&(!q.at(p,PYRAMID)||q.installedMask(p)!=15)){p.sendMessage("You must place all four diamonds in the obelisks first.");return;}
  int current=floor(p);if(r>0&&r!=current+1||r<0&&-r!=current)return;
  if(q.status(p)!=2&&q.intro(p)!=7+current){p.sendMessage("You must follow the passage down from the pyramid entrance.");return;}
  WorldTile tile=r==1?t(2913,4954,3):r==2?t(2845,4965,2):r==3?t(2782,4972,1):r==4?t(3232,9294,0):r==-1?t(3233,2896,0):r==-2?t(2909,4963,3):r==-3?t(2845,4973,2):t(2784,4942,1);
  int next=r>0?r:current-1;move(p,tile,next);
 }
 void move(Player p,WorldTile tile,int next){if(!Native950BossAreas.floorFree(tile,1)){p.sendMessage("The passage cannot be used just now.");return;}clear(p);p.useStairs(-1,tile,0,1);if(q.at(p,PYRAMID))pending.put(p,new Pending(p,next,tile));}
 boolean azz(NPC n){return n!=null&&n.getId()==AZZANADRA&&n.getPlane()==0&&n.withinDistance(t(3233,9317,0),4);}
 boolean completeReady(Player p,NPC n){return q.at(p,PYRAMID)&&Native950QDesertTrace.valid(p)&&q.intro(p)==11&&q.installedMask(p)==15&&floor(p)==4&&azz(n)&&Native950QuestReach.nearNpc(p,n);}
 @Override public boolean visible(Player p,NPC n){return !azz(n)||q.at(p,PYRAMID);}
 @Override public boolean handlesNpc(Player p,NPC n,int op){return op==1&&azz(n)&&q.at(p,PYRAMID);}
 @Override public void interactNpc(Player p,NPC n,int op){if(!completeReady(p,n))return;p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(say(AZZANADRA,"You have restored the diamonds and broken the seal that confined me. Much has changed since I was imprisoned here."),say(AZZANADRA,"You have my gratitude. I will teach you the ancient magic of Zaros."),act(()->{if(Native950QuestRewards.complete(p,q,PYRAMID,q.introFlags(p,7),REWARD,()->completeReady(p,n))){Native950MagicBooks.setBook(p,Native950MagicBooks.ANCIENT);clear(p);}return steps(END);})),()->completeReady(p,n)));}
 static double trapChance(Player p){double weight=Math.max(0,p.getWeight()),agility=Math.min(99,p.getSkills().getLevel(Skills.AGILITY));return (weight<=0?0.0005:weight<=20?0.01:0.035)*(1.0-agility/150.0);}
 final class Traversal {
  final Player p;final Object channel,controller;final int floor;long idleAt,hazardAt;WorldTile last;Native950QDesertCombat.Actor hazard;
  Traversal(Player p,int floor){this.p=p;this.floor=floor;channel=p.getRealChannel();controller=p.getControlerManager().getControler();last=new WorldTile(p);idleAt=Native950QuestNpcs.tick()+10;hazardAt=Native950QuestNpcs.tick()+8;}
  boolean valid(){return Native950QDesertCombat.here(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&q.valid(p)&&Native950QDesertTrace.valid(p)&&(q.status(p)==2||q.at(p,PYRAMID)&&q.intro(p)==7+floor)&&FLOORS[floor-1].contains(p);}
  void tick(){if(p.getNextWorldTile()!=null)return;if(!valid()){clear(p);return;}long now=Native950QuestNpcs.tick();if(!last.matches(p)){last=new WorldTile(p);idleAt=now+10;if(floor<4&&rolls.getAsDouble()<trapChance(p)){trap();return;}}else if(floor<4&&now>=idleAt){idleAt=now+10;if(rolls.getAsDouble()<trapChance(p)*3){trap();return;}}
   if(hazard!=null&&!hazard.valid()){if(!hazard.completed)hazard.retire();hazard=null;hazardAt=now+12;}
   if(!Native950QDesertMummies.safe(p)&&hazard==null&&now>=hazardAt){hazardAt=now+12;if(rolls.getAsDouble()<0.35)spawnHazard();}
  }
  void trap(){p.sendMessage("A hidden floor trap opens beneath you!");move(p,t(3233,2886,0),0);}
  void spawnHazard(){WorldTile tile=null;for(int[]d:new int[][]{{1,0},{0,1},{-1,0},{0,-1}}){WorldTile at=t(p.getX()+d[0],p.getY()+d[1],p.getPlane());if(FLOORS[floor-1].contains(at)&&Native950BossAreas.floorFree(at,1)){tile=at;break;}}if(tile==null)return;boolean scarab=rolls.getAsDouble()<0.5;if(!scarab&&Native950QDesertMummies.coffin(p)==null)return;int id=scarab?2001:1958;Native950QDesertCombat.Actor a=scarab?new Native950QDesertCombat.Actor(q.shadow,p,14,id,tile,900,9,9,FLOORS[floor-1],()->runs.get(p)==this&&valid()){
    @Override boolean questReady(){return q.ready(p)||q.valid(p)&&q.status(p)==2&&Native950QDesertTrace.valid(p);}
    @Override void committedDeath(){}
    @Override public boolean tick(Native950BossFight f){if(!valid())return false;if(f.inMelee(p)&&f.now()>=f.nextAttackTick()){f.setNextAttack(profile.attackSpeed);f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Scarab swarm bite").range(0,45).poisons(38).build());}return false;}
   }:new Native950QDesertMummies.Mummy(this,tile);hazard=a;if(!a.spawn())hazard=null;else {p.resetWalkSteps();p.lock(2);if(!scarab)a.n.setNextForceTalk(new ForceTalk("Rawr!"));p.sendMessage(scarab?"A scarab swarm bursts out of the floor!":"A mummy emerges from its sarcophagus!");}}
 }
 @Override public void playerTick(Player p){Pending travel=pending.get(p);if(travel!=null){if(travel.arrival.waiting(p))return;pending.remove(p);if(travel.arrival.reached(p)&&q.at(p,PYRAMID)&&q.word(p)==travel.word&&q.installedMask(p)==15){q.set(p,PYRAMID,q.introFlags(p,7+travel.next));if(travel.next>0)runs.put(p,new Traversal(p,travel.next));return;}}Traversal r=runs.get(p);if(r!=null){r.tick();return;}int floor=floor(p);if(q.valid(p)&&q.status(p)==2&&floor>0&&p.getNextWorldTile()==null){runs.put(p,new Traversal(p,floor));return;}if(q.at(p,PYRAMID)&&q.intro(p)>7&&p.getNextWorldTile()==null){if(floor==q.intro(p)-7)runs.put(p,new Traversal(p,floor));else q.set(p,PYRAMID,q.introFlags(p,7));}}
 @Override public void onLogout(Player p){clear(p);}@Override public void onPlayerDeath(Player p){clear(p);if(q.at(p,PYRAMID))q.set(p,PYRAMID,q.introFlags(p,7));}
 void clear(Player p){pending.remove(p);Traversal r=runs.remove(p);if(r!=null&&r.hazard!=null)r.hazard.retire();}
}
