package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.function.LongSupplier;
import java.util.function.IntUnaryOperator;
import java.util.concurrent.ThreadLocalRandom;

/** Empty Throne Room crystal activity. Wiki37109914/36739248 and paired enum11870.
 * Four Auto-cycles and their separate cap are reserved for the independently verified movement pass.
 * The42-second colour schedule excludes the previous colour; the exact retail RNG distribution is unknown.
 */
public final class Native950EmptyThroneRoom {
 static final int TAG=218,RAW=39017,CELIA=23572,CAP=8000000,ENUM=11870;
 static final int[] Y={12646,12642,12632,12628};
 static LongSupplier clock=System::currentTimeMillis;
 static IntUnaryOperator rolls=bound->ThreadLocalRandom.current().nextInt(bound);
 private static int colour=-1;private static long next;
 private static final Object VISIT=new Object();
 private Native950EmptyThroneRoom(){}
 static final class State {
  final int divination,agility,letters;
  State(int d,int a,int l){divination=d;agility=a;letters=l;}
  byte[] encode(){return ByteBuffer.allocate(10).put((byte)1).putInt(divination).putInt(agility).put((byte)letters).array();}
 }
 static State decode(byte[] b){if(b==null)return new State(0,0,0);if(b.length!=10||b[0]!=1)return null;ByteBuffer in=ByteBuffer.wrap(b);in.get();int d=in.getInt(),a=in.getInt(),l=in.get()&255;return d>=0&&d<=CAP&&a>=0&&a<=CAP&&l<=4?new State(d,a,l):null;}
 static State state(Player p){return decode(Native950FeatureState.stored(p).get(TAG));}
 static boolean inside(WorldTile t){return t!=null&&t.getPlane()==2&&t.getX()>=2816&&t.getX()<2880&&t.getY()>=12608&&t.getY()<12672;}
 static boolean crystal(int id){return id==RAW||id>=39019&&id<=39022;}
 static boolean ready(Player p){return Native950QuestExchange.ready(p)&&inside(p)&&Native950HousingPortals.questRefusal(p,"The Dig Site")==null;}
 static boolean free(Player p){return Native950DivinationLocations.freeToStart(p);}
 static boolean level(Player p){return p.getSkills().getLevelForXp(Skills.DIVINATION)>=65;}
 static boolean available(Player p){State s=state(p);return ready(p)&&level(p)&&s!=null&&s.divination<CAP;}
 static void refusal(Player p){State s=state(p);String quest=Native950HousingPortals.questRefusal(p,"The Dig Site");p.sendMessage(quest!=null?quest:s==null?"Your saved excavation progress is unavailable.":!level(p)?"You need a base Divination level of 65 to transmute these crystals.":s.divination>=CAP?"You have reached the maximum amount of Divination XP that you can gain from this activity.":"Use these crystals inside the Empty Throne Room.");}
 static void verify(){Native950QuestPinFile.verify("/native950/empty-throne-room-950.properties");for(int n=0;n<4;n++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(39019+n);if(d.getCSOpcode(2640,-1)!=26||d.getCSOpcode(2645,-1)!=65||d.getCSOpcode(2655,-1)!=RAW||d.getCSOpcode(2697,-1)!=19)throw new IllegalStateException("Changed Throne Room crystal");}if(!"Withdraw".equals(ObjectDefinitions.getObjectDefinitions(105570).options[0]))throw new IllegalStateException("Changed crystal bin");}
 static WorldObject crate(int n){return World.getObjectWithType(new WorldTile(2822,Y[n],2),10);}
 static int empowered(){long now=clock.getAsLong();if(colour<0){colour=Math.floorMod(rolls.applyAsInt(4),4);next=now+42000;publishCrates();}else if(now>=next){colour=(colour+1+Math.floorMod(rolls.applyAsInt(3),3))%4;next=now+42000;publishCrates();}return colour;}
 private static void publishCrates(){for(int n=0;n<4;n++){WorldObject o=crate(n);if(o==null||o.getId()<105571||o.getId()>105578)continue;int id=105571+2*n+(n==colour?1:0);if(o.getId()!=id)World.spawnObject(new WorldObject(id,o.getType(),o.getRotation(),o));}}
 static int crateColour(WorldObject o){if(o==null||o.getType()!=10||o.getPlane()!=2||o.getX()!=2822)return -1;for(int n=0;n<4;n++)if(o.getY()==Y[n]&&(o.getId()==105571+2*n||o.getId()==105572+2*n))return n;return -1;}
 public static boolean accepts(WorldObject o,int option){if(o==null||option!=1)return false;return crateColour(o)>=0||o.getId()==105570&&o.getX()==2826&&o.getY()==12635&&o.getPlane()==2||o.getId()==105579&&o.getX()==3373&&o.getY()==3401&&o.getPlane()==0||o.getId()==105580&&o.getX()==2826&&o.getY()==12623&&o.getPlane()==2;}
 static boolean current(Player p,WorldObject o){return o!=null&&World.getObjectWithType(o,o.getType())==o&&Native950Mining.inReach(p,o);}
 public static void use(Player p,WorldObject o){if(!accepts(o,1)||!current(p,o)||!free(p))return;verify();if(o.getId()==105579||o.getId()==105580){travel(p,o);return;}if(!available(p)){refusal(p);return;}if(o.getId()==105570)withdraw(p,o);else deposit(p,o,crateColour(o));}
 static void travel(Player p,WorldObject o){boolean entering=o.getId()==105579;String quest=Native950HousingPortals.questRefusal(p,"The Dig Site");if(entering&&quest!=null){p.sendMessage(quest);return;}WorldTile to=entering?new WorldTile(2830,12627,2):new WorldTile(3374,3403,0);World.getRegion(to.getRegionId(),true);if(!World.canMoveNPC(to.getPlane(),to.getX(),to.getY(),1)){p.sendMessage("The excavation entrance is temporarily unavailable.");return;}Object controller=p.getControlerManager().getControler();WorldTile origin=new WorldTile(p);if(!p.getControlerManager().processObjectTeleport(to)||controller!=p.getControlerManager().getControler()||!origin.matches(p)||!current(p,o)||!free(p))return;p.setNextWorldTile(to);}
 static void withdraw(Player p,WorldObject o){int n=p.getInventory().getFreeSlots();if(n<1){p.sendMessage("You need some free inventory space.");return;}Object action=p.getActionManager().getAction();Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(RAW,n)},()->0,()->available(p)&&current(p,o)&&p.getActionManager().getAction()==action,()->{});}
 static boolean award(Player p,int tenths,Item[] consumed,Item[] produced,java.util.function.BooleanSupplier guard){State s=state(p);if(s==null||!available(p)||tenths<1)return false;int gain=Math.min(tenths,CAP-s.divination);double xp=Native950DivinationBoosts.experience(p,gain/10.0);Native950FeatureState before=Native950FeatureState.stored(p),after;try{after=before.with(TAG,new State(s.divination+gain,s.agility,s.letters).encode());if(!Native950FarmingPlanterPurchase.saveFits(p,after,TAG))return false;}catch(IllegalArgumentException full){return false;}boolean ok=Native950QuestExchange.exchange(p,consumed,produced,()->s.divination,()->available(p)&&Native950FeatureState.stored(p)==before&&guard.getAsBoolean(),()->after.commit(p));if(ok)p.getSkills().addXp(Skills.DIVINATION,xp);return ok;}
 static void deposit(Player p,WorldObject o,int c){if(c<0)return;int id=39019+c,n=p.getInventory().items.getNumberOf(id);if(n<1){p.sendMessage("You have no "+ItemDefinitions.getItemDefinitions(id).name.toLowerCase(Locale.ROOT)+"s to deposit.");return;}State s=state(p);n=Math.min(n,(CAP-s.divination+197)/198);final Object action=p.getActionManager().getAction();award(p,n*198,new Item[]{new Item(id,n)},new Item[0],()->current(p,o)&&p.getActionManager().getAction()==action);}
 public static boolean handles(int id,String option){return id==RAW&&"Transmute".equalsIgnoreCase(option);}
 public static void transmute(Player p,int slot){if(!free(p)||slot<0||slot>=28)return;Item selected=p.getInventory().getItem(slot);if(selected==null||selected.getId()!=RAW||!Native950QuestExchange.ordinary(selected))return;if(!available(p)){refusal(p);return;}verify();final Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();final WorldTile origin=new WorldTile(p);List<Native950ProductionMenu.Choice> choices=new ArrayList<>();for(int n=0;n<4;n++){final int c=n;Native950Production.Recipe recipe=new Native950Production.Recipe(ItemDefinitions.getItemDefinitions(39019+n).name,Skills.DIVINATION,65,1.9,-1,3,new Item[]{new Item(RAW)},new Item[]{new Item(39019+n)});choices.add(new Native950ProductionMenu.Choice(recipe,count->{if(free(p)&&available(p)&&origin.matches(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&p.getInventory().getItem(slot)==selected&&Native950QuestExchange.ordinary(selected))p.getActionManager().setAction(new Transmute(p,c,count));}));}int selectedColour=empowered();Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();menu.openChoices("Transmute crystals",choices);menu.preferNativeProduct(39019+selectedColour);}
 static final class Transmute extends Action {
  final int c;int left;final WorldTile origin;final Object channel,controller;boolean busy;
  Transmute(Player p,int c,int n){this.c=c;left=n;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();}
  public boolean start(Player p){if(left<1||left>28||!process(p))return false;setActionDelay(p,2);return true;}
  public boolean process(Player p){return left>0&&available(p)&&origin.matches(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&p.getInventory().items.getNumberOf(RAW)>0;}
  public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return -1;busy=true;try{int empowered=empowered(),xp=c==empowered?198:19;boolean ok=award(p,xp,new Item[]{new Item(RAW)},new Item[]{new Item(39019+c)},()->p.getActionManager().getAction()==this&&process(p)&&empowered()==empowered);if(!ok)return p.getActionManager().getAction()==this?-1:0;if(--left<1)return -1;return 2;}finally{busy=false;}}
  public void stop(Player p){setActionDelay(p,0);}
 }
 /** Crystals cannot be banked (cache param59). Leaving by any route clears them before the next action. */
 public static void tick(Player p){if(p==null||!p.isNative950())return;if(inside(p)){p.getTemporaryAttributtes().put(VISIT,Boolean.TRUE);empowered();publishCrates();return;}boolean found=false;List<Item> remove=new ArrayList<>();for(Item i:p.getInventory().items.getItems())if(i!=null&&crystal(i.getId())){found=true;remove.add(new Item(i.getId(),i.getAmount()));}if(found){Native950Containers c=Native950Skilling.containers(p);if(c!=null&&c.ownsInventory(p))c.exchangeItems(remove.toArray(new Item[0]),new Item[0]);}p.getTemporaryAttributtes().remove(VISIT);}
 public static boolean npc(NPC n,int option){return n!=null&&n.getId()==CELIA&&option==3;}
 public static void talk(Player p,NPC n,int option){if(!npc(n,option)||!p.withinDistance(n,4))return;State s=state(p);if(s==null){refusal(p);return;}p.sendMessage("So far you've gained <col=00ff00>"+(s.agility/10)+"</col>/800,000 experience in Agility, and <col=00ff00>"+(s.divination/10)+"</col>/800,000 experience in Divination.");p.sendMessage("You've also handed in <col=00ff00>"+s.letters+"</col> out of 4 Senntisten scrolls.");}
}
