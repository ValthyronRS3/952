package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.*;

/** Fully-grown Daemonheim textiles. 1/3 room density and unrestricted tier roll retain the legacy
 * generator; uniform1..5 shared stock is a bounded policy, not a published retail distribution.
 * Salve6.1 follows the skill overview/legacy; its individual page says6 and the cache guide gives no XP.
 * Legacy delay2 (three-tick cadence)/sequence3659 are retained legacy behaviour, not new retail audio/timing proof. */
final class Native950DgTextiles {
 static final int[] BASE={49826,49846,49866,53791,55534};
 static final String[] NAMES={"Salve nettles","Wildercress","Blightleaf","Roseblood","Bryll","Duskweed","Soulbell","Ectograss","Runeleaf","Spiritbloom"};
 static final double[] XP={6.1,9.2,12.8,17.4,23.5,31.6,42.2,55.8,72.9,94};
 private static final Map<Native950DgFloor,List<Node>> NODES=new IdentityHashMap<>();
 private Native950DgTextiles(){}
 static int item(int tier){return 17448+2*tier;}
 static int level(int tier){return Math.max(1,10*tier);}
 static void addIds(Set<Integer> ids){for(int base:BASE)for(int i=0;i<20;i++)ids.add(base+i);}
 static void verify(){Native950QuestPinFile.verify("/native950/dg-textiles-950.properties");for(int base:BASE)for(int t=0;t<10;t++){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(base+2*t);if(!NAMES[t].equals(d.name)||!"Pick".equals(d.options[0])||d.transforms!=null||d.sizeX!=1||d.sizeY!=1)throw new IllegalStateException("Daemonheim textile definition changed");}}
 static boolean room(Native950DgFloor f,Native950DgFloor.RoomState r){return f!=null&&!f.ended&&f.high&&r!=null&&f.rooms.get(r.room)==r&&r.revealed&&!r.room.start()&&!r.room.boss()&&r.puzzle==null;}
 static final class Node {
  final Native950DgFloor floor;final Native950DgFloor.RoomState room;final int tier,type,rotation;final WorldTile tile;WorldObject object;int remaining;Harvest delivery;
  Node(Native950DgFloor f,Native950DgFloor.RoomState r,WorldObject o,int tier,int stock){floor=f;room=r;object=o;this.tier=tier;remaining=stock;type=o.getType();rotation=o.getRotation();tile=new WorldTile(o);}
  boolean current(){List<Node> nodes=NODES.get(floor);return nodes!=null&&nodes.contains(this)&&room(floor,room)&&floor.roomAt(tile)==room.room&&object.getId()==BASE[floor.theme]+2*tier+(remaining==0?1:0)&&object.getType()==type&&object.getRotation()==rotation&&tile.matches(object)&&World.getObjectWithType(tile,type)==object;}
 }
 /** Called only once when an ordinary high-complexity room is revealed. Independent room RNG
  * leaves existing floor generation unchanged even if a room is visited in a different order. */
 static void reveal(Native950DgFloor f,Native950DgFloor.RoomState r){if(!room(f,r))return;for(Node n:nodes(f))if(n.room==r)return;
  Random rng=new Random(f.seed^0x54455854494c4553L^((long)r.room.x<<32)^r.room.y);if(rng.nextInt(3)!=0)return;int tier=rng.nextInt(10),stock=1+rng.nextInt(5);
  for(int tries=0;tries<300;tries++){int rotation=rng.nextInt(4),side=1+rng.nextInt(14);if(side>=6&&side<=8)continue;int x=rotation==0?14:rotation==2?1:side,y=rotation==1?1:rotation==3?14:side;WorldTile tile=f.tile(r.room,x,y);if(spawn(f,r,tier,stock,tile,rotation)!=null)return;}
 }
 static Node spawn(Native950DgFloor f,Native950DgFloor.RoomState r,int tier,int stock,WorldTile tile,int rotation){if(!room(f,r)||tier<0||tier>=10||stock<1||stock>5||tile==null||f.roomAt(tile)!=r.room||rotation<0||rotation>3||World.getObjectWithSlot(tile,2)!=null||!World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),1))return null;
  // A clear neighbouring tile must exist so a spawned plant is actually reachable.
  boolean reach=false;for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)if((dx!=0||dy!=0)&&f.roomAt(tile.transform(dx,dy,0))==r.room&&World.isFloorFree(tile.getPlane(),tile.getX()+dx,tile.getY()+dy,1))reach=true;if(!reach)return null;
  verify();WorldObject o=new WorldObject(BASE[f.theme]+2*tier,10,rotation,tile);World.spawnObject(o);if(World.getObjectWithType(tile,10)!=o)return null;Node n=new Node(f,r,o,tier,stock);NODES.computeIfAbsent(f,k->new ArrayList<>()).add(n);return n;
 }
 static List<Node> nodes(Native950DgFloor f){List<Node> n=NODES.get(f);return n==null?Collections.emptyList():Collections.unmodifiableList(n);}
 static void end(Native950DgFloor f){NODES.remove(f);}
 static Node node(Player p,WorldObject o){Native950DgFloor f=Native950DgFloor.of(p);for(Node n:nodes(f))if(n.object==o&&n.current()&&n.remaining>0&&f.member(p))return n;return null;}
 static boolean accepts(Player p,WorldObject o,int option){return option==1&&node(p,o)!=null;}
 static void handle(Player p,WorldObject o,int option){Node n=node(p,o);if(option!=1||n==null||n.delivery!=null||!Native950DgFarming.freeToStart(p))return;p.getActionManager().setAction(new Harvest(p,n));}
 static final class Harvest extends Action {
  final Node node;final WorldObject object;final WorldTile origin;final Object channel,controller,dialogue,view,central;boolean stopped,delivering;
  Harvest(Player p,Node n){node=n;object=n.object;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();dialogue=p.getDialogueManager().getDialogue();view=Native950ArchaeologyUi.view(p);central=Native950InventionScreens.central(p);}
  boolean valid(Player p){return !stopped&&(node.delivery==null||node.delivery==this)&&node.current()&&node.object==object&&node.remaining>0&&Native950DgFloor.of(p)==node.floor&&node.floor.member(p)&&node.floor.contains(p)&&origin.matches(p)&&Native950QuestExchange.ready(p)&&!p.hasWalkSteps()&&p.getNextWorldTile()==null&&!p.isUnderCombat()&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&p.getDialogueManager().getDialogue()==dialogue&&Native950ArchaeologyUi.view(p)==view&&Native950InventionScreens.central(p)==central&&p.getSkills().getLevel(Skills.FARMING)>=level(node.tier)&&Native950Mining.inReach(p,object);}
  public boolean start(Player p){if(!valid(p)){p.sendMessage("You need a Farming level of "+level(node.tier)+" to pick this plant, or the plant has changed.");return false;}p.setNextAnimation(new Animation(Native950DgFarming.ANIMATION));setActionDelay(p,2);return true;}
  public boolean process(Player p){return p.getActionManager().getAction()==this&&valid(p);}
  public int processWithDelay(Player p){if(delivering||node.delivery!=null)return 0;if(!process(p))return done(p);delivering=true;node.delivery=this;try{Native950DgSkillerEffects.Claim extra=Native950DgSkillerEffects.gather(p);boolean committed=Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(item(node.tier),extra.extra?2:1)},()->node.remaining,()->process(p)&&extra.current(),()->{node.remaining--;p.getSkills().addXp(Skills.FARMING,XP[node.tier]);if(node.remaining==0){World.removeObject(node.object);node.object=new WorldObject(BASE[node.floor.theme]+2*node.tier+1,node.type,node.rotation,node.tile);World.spawnObject(node.object);}});if(!committed||node.remaining==0)return done(p);p.setNextAnimation(new Animation(Native950DgFarming.ANIMATION));return 2;}finally{delivering=false;if(node.delivery==this)node.delivery=null;}}
  int done(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}public void stop(Player p){stopped=true;}
 }
}
