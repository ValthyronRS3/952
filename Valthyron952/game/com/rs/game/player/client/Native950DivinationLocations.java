package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

/** Existing divine trees remain usable after the March2026 creation removal.
 * Wiki Divine location37081998, individual current tree pages, Guthixian Cache37177947.
 * Six trees and thirteen deterministic-ore rocks are admitted; creation and other families remain separate.
 * Bronze mixed-ore distribution is not inferred from its incomplete reward table.
 */
public final class Native950DivinationLocations {
 static final int TAG=217;
 static final String PINS="/native950/divination-locations-950.properties";
 static volatile LongSupplier clock=System::currentTimeMillis;
 static volatile IntSupplier rolls=()->ThreadLocalRandom.current().nextInt(100);
 private static final Map<Long,Node> NODES=new LinkedHashMap<>();
 private static final Object CONTRIBUTION_BUSY=new Object();
 private Native950DivinationLocations(){}
 static final class Location {
  final int item,object,resource,level,weight,skill,ownerChance;final double xp;final long life;final String name;
  Location(int ordinal,String name,int resource,int level,double xp,int weight,long life){item=29304+ordinal;object=87274+ordinal;this.name=name;this.resource=resource;this.level=level;this.xp=xp;this.weight=weight;this.life=life;skill=Skills.WOODCUTTING;ownerChance=40;}
  Location(int item,int object,String name,int resource,int level,double xp,int weight,long life,int ownerChance){this.item=item;this.object=object;this.name=name;this.resource=resource;this.level=level;this.xp=xp;this.weight=weight;this.life=life;this.skill=Skills.MINING;this.ownerChance=ownerChance;}
 }
 static final Location[] TREES={new Location(0,"Divine tree",1511,1,25,1,30000),new Location(1,"Divine oak tree",1521,10,37.5,1,30000),new Location(2,"Divine willow tree",1519,20,67.5,1,30000),new Location(3,"Divine maple tree",1517,40,100,1,30000),new Location(4,"Divine yew tree",1515,70,175,1,30000),new Location(5,"Divine magic tree",1513,80,250,2,25000)};
 static final Location[] ROCKS={new Location(29295,57572,"Divine iron rock",440,10,35,1,30000,40),
  new Location(29296,87266,"Divine coal rock",453,20,50,1,30000,40),
  new Location(29297,87267,"Divine mithril rock",447,30,80,1,30000,40),
  new Location(29298,87268,"Divine adamantite rock",449,40,95,3,30000,30),
  new Location(44774,112741,"Divine luminite rock",44820,40,95,6,30000,40),
  new Location(29299,87269,"Divine runite rock",451,50,125,6,15000,20),
  new Location(47824,112742,"Divine orichalcite rock",44822,60,200,25,15000,40),
  new Location(47825,29223,"Divine drakolith rock",44824,60,200,25,15000,40),
  new Location(47826,112743,"Divine necrite rock",44826,70,325,25,15000,40),
  new Location(47827,32443,"Divine phasmatite rock",44828,70,325,25,15000,40),
  new Location(47828,112744,"Divine banite rock",21778,80,475,25,15000,40),
  new Location(47829,112745,"Divine light animica rock",44830,90,600,25,15000,40),
  new Location(47830,32444,"Divine dark animica rock",44832,90,600,25,15000,40)};
 static List<Location> locations(){List<Location> all=new ArrayList<>(Arrays.asList(TREES));all.addAll(Arrays.asList(ROCKS));return all;}
 static Location item(int id){for(Location t:locations())if(t.item==id)return t;return null;}
 static Location object(int id){for(Location t:locations())if(t.object==id)return t;return null;}
 static void verify(){Native950QuestPinFile.verify(PINS);Native950QuestPinFile.verify("/native950/divination-mining-locations-950.properties");for(Location t:locations()){
  ItemDefinitions i=ItemDefinitions.getItemDefinitions(t.item),resource=ItemDefinitions.getItemDefinitions(t.resource);ObjectDefinitions o=ObjectDefinitions.getObjectDefinitions(t.object);
  if(!t.name.equals(i.getName())||!"Place".equals(i.inventoryOptions[0])||!"Check limit".equals(i.inventoryOptions[2])||!o.loaded||!t.name.equalsIgnoreCase(o.name)||!(t.skill==Skills.MINING?"Mine":"Chop").equals(o.options[0])||o.sizeX!=1||o.sizeY!=1||o.transforms!=null||resource.certId<1||!ItemDefinitions.getItemDefinitions(resource.certId).isNoted())throw new IllegalStateException("Divine location binding changed "+t.item);
  if(t.skill==Skills.MINING&&(i.clientScriptData==null||!Integer.valueOf(t.resource).equals(i.clientScriptData.get(2656))||!Integer.valueOf(t.level).equals(i.clientScriptData.get(2645))))throw new IllegalStateException("Divine rock material/level changed "+t.item);
 }}
 static int animation(Player p,Location t){return t.skill==Skills.MINING?Native950Mining.animation(Native950Mining.bestPickaxe(p)):Native950Woodcutting.bestHatchet(p)==null?-1:Native950Woodcutting.animation(Native950Woodcutting.bestHatchet(p));}
 static int outfit(Player p,Location t){return t.skill==Skills.MINING?Native950MiningBoosts.experiencePercent(p):Native950WoodcuttingBoosts.experiencePercent(p);}
 static final class State {
  final int day,cap,used;
  State(int day,int cap,int used){this.day=day;this.cap=cap;this.used=used;}
  byte[] encode(){return ByteBuffer.allocate(9).put((byte)1).putInt(day).putShort((short)cap).putShort((short)used).array();}
 }
 static State decode(byte[] b){if(b==null)return null;if(b.length!=9||b[0]!=1)return null;ByteBuffer in=ByteBuffer.wrap(b);in.get();int day=in.getInt(),cap=in.getShort()&65535,used=in.getShort()&65535;return day>=1&&day<=100000&&cap>=1&&cap<=250&&used<=cap?new State(day,cap,used):null;}
 static int day(){return (int)Math.max(1,Math.min(100000,clock.getAsLong()/86400000L));}
 static int cap(Player p){return Math.max(1,Math.min(2500,p.getSkills().getTotalLevel())/10);}
 static State state(Player p){return p==null?null:decode(Native950FeatureState.stored(p).get(TAG));}
 /** A soft UTC reset: login alone advances an existing day's snapshot, never a midnight tick. */
 public static void onLogin(Player p){if(p==null||!p.isNative950())return;byte[] b=Native950FeatureState.stored(p).get(TAG);State s=decode(b);if(b!=null&&s==null)return;if(s==null||s.day<day()){Native950FeatureState before=Native950FeatureState.stored(p);try{Native950FeatureState after=before.with(TAG,new State(day(),cap(p),0).encode());if(Native950FarmingPlanterPurchase.saveFits(p,after,TAG))after.commit(p);}catch(IllegalArgumentException full){/* Original custody is retained when the save is full. */}}}
 static State ensure(Player p){if(Native950FeatureState.stored(p).get(TAG)==null)onLogin(p);return state(p);}
 public static boolean handles(int id,String option){return item(id)!=null&&("Place".equalsIgnoreCase(option)||"Check limit".equalsIgnoreCase(option));}
 static String limit(Player p){State s=ensure(p);return s==null?"Your divine-location limit is unavailable; no resources have been spent.":"You have gathered "+s.used+"/"+s.cap+" items from divine locations today.";}
 public static void item(Player p,int slot,String option){Item held=slot<0||slot>=28?null:p.getInventory().getItem(slot);if(held==null||!handles(held.getId(),option))return;verify();if("Check limit".equalsIgnoreCase(option)){p.sendMessage(limit(p));return;}if(!place(p,slot))p.sendMessage("You cannot place this divine location here right now.");}
 static long key(WorldTile t){return ((long)t.getPlane()<<32)|((long)t.getX()<<16)|(t.getY()&65535L);}
 static final class Node {
  final Player owner;final Object ownerChannel;final Location location;final WorldObject object;final long idleUntil;long activeUntil;
  final LinkedHashSet<Player> visitors=new LinkedHashSet<>();
  Node(Player p,Location t,WorldObject o){owner=p;ownerChannel=p.getRealChannel();location=t;object=o;idleUntil=clock.getAsLong()+300000;}
  long until(){return activeUntil==0?idleUntil:activeUntil;}
 }
 static Node node(WorldObject object){if(object==null)return null;Node n=NODES.get(key(object));return n!=null&&n.object==object&&current(n)?n:null;}
 static boolean current(Node n){return n!=null&&NODES.get(key(n.object))==n&&clock.getAsLong()<n.until()&&World.getObjectWithType(n.object,10)==n.object;}
 static boolean clear(WorldTile tile){return World.canMoveNPC(tile.getPlane(),tile.getX(),tile.getY(),1)&&World.getObject(tile)==null&&!NODES.containsKey(key(tile));}
 static boolean placementReady(Player p){return Native950QuestExchange.ready(p)&&Native950Instances.of(p)==null&&!(p.getControlerManager().getControler() instanceof com.rs.game.player.controllers.DungeonController);}
 static WorldTile site(Player p){for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){WorldTile tile=new WorldTile(p.getX()+d[0],p.getY()+d[1],p.getPlane());if(clear(tile))return tile;}return null;}
 static boolean place(Player p,int slot){
  if(!placementReady(p)||slot<0||slot>=28)return false;verify();Item held=p.getInventory().getItem(slot);Location t=held==null?null:item(held.getId());if(t==null||held.getAmount()!=1||!Native950QuestExchange.ordinary(held))return false;
  final WorldTile tile=site(p);if(tile==null)return false;final Object action=p.getActionManager().getAction();final WorldObject obj=new WorldObject(t.object,10,0,tile);
  return Native950QuestExchange.exchangeSlot(p,slot,t.item,new Item[0],()->0,()->placementReady(p)&&clear(tile)&&p.getActionManager().getAction()==action,()->{World.spawnObject(obj);NODES.put(key(obj),new Node(p,t,obj));p.faceObject(obj);});
 }
 public static boolean accepts(WorldObject object,int option){return option==1&&object!=null&&object(object.getId())!=null&&object.getType()==10&&node(object)!=null;}
 public static String examine(Player p,WorldObject object){return node(object)==null?null:limit(p);}
 static boolean freeToStart(Player p){return p!=null&&p.getActionManager().getAction()==null&&p.getDialogueManager().getDialogue()==null&&Native950ArchaeologyUi.view(p)==null&&Native950InventionScreens.central(p)==null&&!p.getInterfaceManager().containsInterfaceIn(com.rs.game.player.content.InterfaceManager.MainInterfaceComponents.CENTRAL_INTERFACE);}
 public static boolean start(Player p,WorldObject object){Node n=node(object);return freeToStart(p)&&n!=null&&p.getActionManager().setAction(new Harvest(n));}
 public static void tick(){for(Node n:new ArrayList<>(NODES.values()))if(!current(n)){NODES.remove(key(n.object));if(World.getObjectWithType(n.object,10)==n.object)World.removeObject(n.object);}}
 static boolean shared(Player p){return Native950DivinationMemorial.active(p,Native950DivinationMemorial.Engram.DRUID);}
 static boolean allowed(Player p,Node n){return p==n.owner||!p.isATypeOfIronman()||p.canGimInteractWith(n.owner);}
 static boolean ready(Player p,Node n,boolean harvest){return Native950QuestExchange.ready(p)&&current(n)&&Native950Mining.inReach(p,n.object)&&allowed(p,n)&&(!harvest||p.getSkills().getLevelForXp(n.location.skill)>=n.location.level&&animation(p,n.location)>=0);}
 static void exhausted(Player p){p.sendMessage("You have already gathered your limit from divine locations today.");}
 static boolean room(Player p,Location t){State s=ensure(p);return s!=null&&s.cap-s.used>=t.weight;}
 static void threshold(Player p,State before,State after){if(before.used*2<before.cap&&after.used*2>=after.cap)p.sendMessage("You have used 50% of your daily gathering limit for divine locations.");}
 static double experience(Player p,Location t,boolean knowledge,boolean bonus){return t.xp*(1+(knowledge?.25:0)+(knowledge&&bonus?.25:0))*(1+outfit(p,t)/100.0);}
 static final class Harvest extends Action {
  final Node node;Object channel,controller;WorldTile origin;boolean stopped,busy;
  Harvest(Node n){node=n;}
  int interval(Player p){return 3;} // The owner cadence is published; visitor cadence remains a documented conservative policy.
  public boolean start(Player p){verify();if(!ready(p,node,true)){p.sendMessage("You need the required base gathering level, a usable tool and access to this divine location.");return false;}if(!room(p,node.location)){exhausted(p);return false;}channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);if(node.activeUntil==0)node.activeUntil=clock.getAsLong()+node.location.life;if(p!=node.owner)node.visitors.add(p);p.faceObject(node.object);p.setNextAnimation(new Animation(animation(p,node.location)));setActionDelay(p,interval(p)-1);return true;}
  public boolean process(Player p){return !stopped&&ready(p,node,true)&&origin.matches(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&room(p,node.location);}
  public int processWithDelay(Player p){if(busy)return 0;busy=true;try{if(!process(p))return -1;if(!receive(p,node,this,false)){if(p.getActionManager().getAction()==this)p.sendMessage("You cannot gather another resource right now.");return p.getActionManager().getAction()==this?-1:0;}contribution(node,p);if(p.getActionManager().getAction()!=this)return 0;if(!room(p,node.location)){exhausted(p);return -1;}p.setNextAnimation(new Animation(animation(p,node.location)));return interval(p)-1;}finally{busy=false;}}
  public void stop(Player p){stopped=true;node.visitors.remove(p);p.setNextAnimation(new Animation(-1));}
 }
 static boolean receive(Player p,Node n,Harvest action,boolean contribution){
  State s=ensure(p);if(s==null||s.cap-s.used<n.location.weight)return false;
  boolean knowledge=shared(p);int outfit=outfit(p,n.location);long boost=Native950DivinationCacheBoost.expiry(p);boolean bonus=Native950DivinationCacheBoost.active(p)&&rolls.getAsInt()<10;
  Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return false;
  int id=contribution?ItemDefinitions.getItemDefinitions(n.location.resource).certId:n.location.resource;boolean missed=false;
  Item[] outputs=knowledge?new Item[0]:new Item[]{new Item(id,bonus?2:1)};
  if(!knowledge&&bonus&&!containers.canReceiveItems(outputs)){outputs=new Item[]{new Item(id,1)};missed=true;}
  Native950FeatureState before=Native950FeatureState.stored(p),after;State next=new State(s.day,s.cap,s.used+n.location.weight);
  try{after=before.with(TAG,next.encode());if(!Native950FarmingPlanterPurchase.saveFits(p,after,TAG))return false;}catch(IllegalArgumentException full){return false;}
  final boolean quotedBonus=bonus;final double xp=experience(p,n.location,knowledge,bonus);final Object expectedAction=p.getActionManager().getAction();
  java.util.function.BooleanSupplier guard=()->Native950FeatureState.stored(p)==before&&shared(p)==knowledge&&outfit(p,n.location)==outfit
   &&(!quotedBonus||Native950DivinationCacheBoost.expiry(p)==boost&&Native950DivinationCacheBoost.active(p))&&p.getActionManager().getAction()==expectedAction&&current(n)
   &&(contribution?eligibleOwner(n):action!=null&&p.getActionManager().getAction()==action&&action.process(p));
  boolean ok=contribution?ownerReceive(p,outputs,guard,()->after.commit(p)):Native950QuestExchange.exchange(p,new Item[0],outputs,()->s.used,guard,()->after.commit(p));
  if(!ok)return false;p.getSkills().addXp(n.location.skill,xp);threshold(p,s,next);
  if(bonus)p.sendMessage(missed?"You would have received double loot due to recently completing a Guthixian Cache. However, you did not have enough space.":knowledge?"Your recent Guthixian Cache grants extra experience in place of bonus divine-location loot.":"You received double loot, as you recently completed a Guthix cache!");return true;
 }
 static boolean eligibleOwner(Node n){Player p=n.owner;return current(n)&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()==n.ownerChannel&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&room(p,n.location);}
 /** Passive noted rewards do not require the owner to stand still or abandon an unrelated action. */
 static boolean ownerReceive(Player p,Item[] outputs,java.util.function.BooleanSupplier guard,Runnable commit){
  if(p.getTemporaryAttributtes().containsKey(CONTRIBUTION_BUSY)||!guard.getAsBoolean())return false;
  Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;
  Native950Containers.EquipmentChange tx;try{tx=outputs.length==0?c.prepareStateCheck():c.prepareItemExchange(new int[0],new int[0],new int[0],outputs);}catch(IllegalArgumentException|IllegalStateException bad){return false;}if(tx==null||tx.result.moved==0)return false;
  Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler(),dialogue=p.getDialogueManager().getDialogue();WorldTile origin=new WorldTile(p);
  p.getTemporaryAttributtes().put(CONTRIBUTION_BUSY,Boolean.TRUE);try{
   for(Item out:outputs)if(!p.getControlerManager().canAddInventoryItem(out.getId(),out.getAmount()))return false;
   if(!guard.getAsBoolean()||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||p.getDialogueManager().getDialogue()!=dialogue||!origin.matches(p)||Native950Skilling.containers(p)!=c||!c.ownsInventory(p))return false;
   try{if(tx.commit().moved==0)return false;}catch(IllegalArgumentException|IllegalStateException stale){return false;}commit.run();return true;
  }finally{p.getTemporaryAttributtes().remove(CONTRIBUTION_BUSY);}
 }
 static void contribution(Node n,Player visitor){if(visitor==n.owner||!eligibleOwner(n)||n.owner.isATypeOfIronman()&&!n.owner.canGimInteractWith(visitor))return;
  int count=0;boolean eligible=false;for(Iterator<Player> it=n.visitors.iterator();it.hasNext();){Player p=it.next();Action a=p.getActionManager().getAction();if(!(a instanceof Harvest)||((Harvest)a).node!=n||p!=visitor&&!((Harvest)a).process(p)){it.remove();continue;}if(++count<=5&&p==visitor)eligible=true;}
  if(eligible&&rolls.getAsInt()<n.location.ownerChance)receive(n.owner,n,null,true);
 }
 static List<WorldObject> live(){List<WorldObject> r=new ArrayList<>();for(Node n:NODES.values())if(current(n))r.add(n.object);return r;}
 static void clearForTest(){for(Node n:new ArrayList<>(NODES.values()))if(World.getObjectWithType(n.object,10)==n.object)World.removeObject(n.object);NODES.clear();}
}
