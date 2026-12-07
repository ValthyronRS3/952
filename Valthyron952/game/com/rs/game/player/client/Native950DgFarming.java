package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.*;

/** The twelve original crops on an exactly registered, constructed Daemonheim patch.
 * Current individual seed pages say two30-second cycles; the overview's approximate3minutes conflicts.
 * Fixed five base picks follows the fully-grown patch prose; published1..5 ranges do not give a distribution.
 * Plant1/harvest2-tick action cadence and sequence3659 retain the old implementation, not new retail proof.
 */
final class Native950DgFarming {
 static final int USE_MODE=188,ANIMATION=3659;
 static final int[] EMPTY={53136,53173,53210,53702,55609};
 static final class Crop {final int seed,produce,level,index;final double xp;Crop(int n,int product,int level,double xp){index=n;seed=17823+n;produce=product;this.level=level;this.xp=xp;}}
 static final Crop[] CROPS={new Crop(0,17817,1,1.3),new Crop(1,17819,34,3.5),new Crop(2,17821,68,5.7),
  new Crop(3,17494,7,15),new Crop(4,17496,18,18.1),new Crop(5,17498,29,21.9),new Crop(6,17500,40,27.1),
  new Crop(7,17502,51,34.4),new Crop(8,17504,62,44.5),new Crop(9,17506,73,58.1),new Crop(10,17508,84,75.9),new Crop(11,17510,95,98.6)};
 private static final Map<Native950DgFloor,Patch> PATCHES=new IdentityHashMap<>();
 private static final Map<Player,PlantClaim> PLANTING=new IdentityHashMap<>();
 private Native950DgFarming(){}
 static Crop crop(int id){return id>=17823&&id<=17834?CROPS[id-17823]:null;}
 static boolean isDungeonItem(int id){if(crop(id)!=null)return true;for(Crop c:CROPS)if(c.produce==id)return true;return false;}
 static void addIds(Set<Integer> ids){for(int base:EMPTY)for(int n=0;n<=36;n++)ids.add(base+n);}
 static void verify(){Native950QuestPinFile.verify("/native950/dg-farming-950.properties");for(int base:EMPTY){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(base);if(!"Inspect".equals(d.options[0])||!"Replace".equals(d.options[4]))throw new IllegalStateException("Dungeon patch options changed");for(Crop c:CROPS){for(int stage=1;stage<=3;stage++){d=ObjectDefinitions.getObjectDefinitions(base+3*c.index+stage);if(stage<3?!"Inspect".equals(d.options[0]):!"Harvest".equals(d.options[1])||!"Clear".equals(d.options[2])||!"Replace".equals(d.options[4]))throw new IllegalStateException("Dungeon crop stage changed");}}}}
 static final class Patch {
  final Native950DgFloor floor;final WorldTile tile;final int base,type,rotation;WorldObject object;Crop crop;int elapsed,remaining;String planter;boolean busy;
  Patch(Native950DgFloor f,WorldObject o){floor=f;object=o;tile=new WorldTile(o);base=o.getId();type=o.getType();rotation=o.getRotation();}
  int id(){return crop==null?base:base+3*crop.index+(elapsed<50?1:elapsed<100?2:3);}
  boolean current(){return PATCHES.get(floor)==this&&!floor.ended&&floor.contains(tile)&&object!=null&&object.getId()==id()&&object.getType()==type&&object.getRotation()==rotation&&tile.matches(object)&&World.getObjectWithType(tile,type)==object;}
 }
 static boolean register(Native950DgFloor f,WorldObject o){if(f==null||o==null||f.ended||!f.high||f.theme<0||f.theme>=EMPTY.length||o.getId()!=EMPTY[f.theme]||!f.contains(o)||World.getObjectWithType(o,o.getType())!=o||PATCHES.containsKey(f))return false;verify();PATCHES.put(f,new Patch(f,o));return true;}
 static WorldObject current(Native950DgFloor f){Patch p=PATCHES.get(f);return p!=null&&p.current()?p.object:null;}
 static boolean unregister(Native950DgFloor f,WorldObject o){Patch p=PATCHES.get(f);if(p==null||p.object!=o)return false;PATCHES.remove(f);PLANTING.entrySet().removeIf(e->e.getValue().patch==p);return true;}
 static void end(Native950DgFloor f){Patch p=PATCHES.remove(f);if(p!=null)PLANTING.entrySet().removeIf(e->e.getValue().patch==p);}
 static void morph(Patch p){WorldObject old=p.object;World.removeObject(old);p.object=new WorldObject(p.id(),p.type,p.rotation,p.tile);World.spawnObject(p.object);}
 static void tick(Native950DgFloor f){Patch p=PATCHES.get(f);if(p==null)return;if(!p.current()){end(f);return;}if(p.crop!=null&&p.elapsed<100){int old=p.id();p.elapsed++;if(p.id()!=old)morph(p);}}
 static boolean local(Player p,Patch a){return p!=null&&a!=null&&a.current()&&a.floor.high&&a.floor.member(p)&&Native950DgFloor.of(p)==a.floor&&a.floor.contains(p)&&Native950QuestExchange.ready(p)&&p.getNextWorldTile()==null&&!p.hasWalkSteps()&&!p.isUnderCombat();}
 static Patch patch(Player p,WorldObject o){Native950DgFloor f=Native950DgFloor.of(p);Patch a=PATCHES.get(f);return a!=null&&a.object==o&&a.current()&&a.floor.member(p)?a:null;}
 static boolean accepts(Player p,WorldObject o,int op){Patch a=patch(p,o);return a!=null&&(op==1&&(a.crop==null||a.elapsed<100)||a.crop!=null&&a.elapsed>=100&&(op==2||op==3));}
 static boolean freeToStart(Player p){return p.getActionManager().getAction()==null&&p.getDialogueManager().getDialogue()==null&&Native950ArchaeologyUi.view(p)==null&&Native950InventionScreens.central(p)==null&&!p.getInterfaceManager().containsInterfaceIn(com.rs.game.player.content.InterfaceManager.MainInterfaceComponents.CENTRAL_INTERFACE);}
 static void handle(Player p,WorldObject o,int op){Patch a=patch(p,o);if(!freeToStart(p)||!accepts(p,o,op)||!local(p,a)||!Native950Mining.inReach(p,o))return;if(op==1){p.sendMessage(a.crop==null?"There are no crops growing in this farming patch.":"There are some "+(a.elapsed<50?"freshly planted":"half-grown")+" crops planted by "+a.planter+" growing here.");return;}p.getActionManager().setAction(new Harvest(p,a,op==3));}
 static boolean acceptsItem(Player p,WorldObject o,int id){Patch a=patch(p,o);return a!=null&&crop(id)!=null;}
 /** Captured before approaching: a replacement seed stack with the same id is never selected implicitly. */
 static boolean capture(Player p,WorldObject o,int slot,int id){cancel(p);Patch a=patch(p,o);Crop c=crop(id);if(a==null||c==null||a.crop!=null||slot<0||slot>=28)return false;PlantClaim claim=new PlantClaim(p,a,c,slot);if(!claim.current(p,false))return false;PLANTING.put(p,claim);return true;}
 static void cancel(Player p){PLANTING.remove(p);}
 static boolean captureReady(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isStunned()&&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
 static void plant(Player p,WorldObject o,int slot,int id){PlantClaim c=PLANTING.remove(p);if(!freeToStart(p)||c==null||c.slot!=slot||c.crop.seed!=id||c.patch.object!=o||!c.current(p,true))return;p.getActionManager().setAction(new Plant(p,c));}
 static final class PlantClaim {
  final Patch patch;final Crop crop;final int slot,amount;final Item source;final Object channel,controller;final Native950Containers containers;
  PlantClaim(Player p,Patch a,Crop c,int slot){patch=a;crop=c;this.slot=slot;source=p.getInventory().getItem(slot);amount=source==null?0:source.getAmount();channel=p.getRealChannel();controller=p.getControlerManager().getControler();containers=Native950Skilling.containers(p);}
  boolean current(Player p,boolean reach){return patch.current()&&patch.crop==null&&!patch.busy&&patch.floor.member(p)&&Native950DgFloor.of(p)==patch.floor&&patch.floor.contains(p)&&captureReady(p)&&(!reach||Native950QuestExchange.ready(p))&&p.getNextWorldTile()==null&&!p.isUnderCombat()&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&containers!=null&&Native950Skilling.containers(p)==containers&&containers.ownsInventory(p)&&p.getSkills().getLevel(Skills.FARMING)>=crop.level&&source!=null&&p.getInventory().getItem(slot)==source&&source.getId()==crop.seed&&source.getAmount()==amount&&amount>0&&Native950QuestExchange.ordinary(source)&&(!reach||!p.hasWalkSteps()&&Native950Mining.inReach(p,patch.object));}
 }
 static final class Plant extends Action {
  final PlantClaim claim;final WorldTile origin;final Object dialogue,view,central;boolean stopped;
  Plant(Player p,PlantClaim claim){this.claim=claim;origin=new WorldTile(p);dialogue=p.getDialogueManager().getDialogue();view=Native950ArchaeologyUi.view(p);central=Native950InventionScreens.central(p);}
  public boolean start(Player p){if(!claim.current(p,true))return false;verify();p.setNextAnimation(new Animation(ANIMATION));setActionDelay(p,1);return true;}
  public boolean process(Player p){return !stopped&&p.getActionManager().getAction()==this&&origin.matches(p)&&p.getDialogueManager().getDialogue()==dialogue&&Native950ArchaeologyUi.view(p)==view&&Native950InventionScreens.central(p)==central&&claim.current(p,true);}
  public int processWithDelay(Player p){if(claim.patch.busy)return 0;if(!process(p))return done(p);Patch a=claim.patch;Native950Containers.EquipmentChange plan=claim.containers.prepareItemExchange(new int[]{claim.slot},new int[]{claim.crop.seed},new int[]{1},new Item[0]);if(plan.result.moved==0)return done(p);a.busy=true;try{boolean allowed=p.getControlerManager().canDeleteInventoryItem(claim.crop.seed,1);a.busy=false;if(!allowed||!process(p)||plan.commit().moved==0)return done(p);a.crop=claim.crop;a.elapsed=0;a.remaining=5;a.planter=p.getDisplayName();morph(a);p.sendMessage("You plant a "+Native950Production.name(claim.crop.seed).toLowerCase(java.util.Locale.ROOT)+" in the patch.");return done(p);}finally{a.busy=false;}}
  int done(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}public void stop(Player p){stopped=true;}
 }
 static final class Harvest extends Action {
  final Patch patch;final Crop crop;final WorldObject object;final WorldTile origin;final Object channel,controller,dialogue,view,central;final boolean clear;boolean stopped,delivering;
  Harvest(Player p,Patch a,boolean clear){patch=a;crop=a.crop;object=a.object;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();dialogue=p.getDialogueManager().getDialogue();view=Native950ArchaeologyUi.view(p);central=Native950InventionScreens.central(p);this.clear=clear;}
  boolean valid(Player p){return !stopped&&local(p,patch)&&!patch.busy&&patch.object==object&&patch.crop==crop&&patch.elapsed>=100&&patch.remaining>0&&origin.matches(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&p.getDialogueManager().getDialogue()==dialogue&&Native950ArchaeologyUi.view(p)==view&&Native950InventionScreens.central(p)==central&&p.getSkills().getLevel(Skills.FARMING)>=crop.level&&Native950Mining.inReach(p,object);}
  public boolean start(Player p){if(!valid(p)){p.sendMessage("Your Farming level is too low to harvest this crop, or the patch has changed.");return false;}p.setNextAnimation(new Animation(ANIMATION));setActionDelay(p,2);return true;}
  public boolean process(Player p){return p.getActionManager().getAction()==this&&valid(p);}
  public int processWithDelay(Player p){if(delivering)return 0;if(!process(p))return done(p);delivering=true;try{final Native950DgSkillerEffects.Claim gathering=clear?null:Native950DgSkillerEffects.gather(p);final int count=gathering!=null&&gathering.extra?2:1;boolean committed=Native950QuestExchange.exchange(p,new Item[0],clear?new Item[0]:new Item[]{new Item(crop.produce,count)},()->patch.remaining,()->process(p)&&(gathering==null||gathering.current()),()->{if(clear)patch.remaining=0;else {patch.remaining--;p.getSkills().addXp(Skills.FARMING,crop.xp);}if(patch.remaining==0){patch.crop=null;patch.elapsed=0;patch.planter=null;morph(patch);}});if(!committed||clear||patch.remaining==0)return done(p);p.setNextAnimation(new Animation(ANIMATION));return 2;}finally{delivering=false;}}
  int done(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}public void stop(Player p){stopped=true;}
 }
}
