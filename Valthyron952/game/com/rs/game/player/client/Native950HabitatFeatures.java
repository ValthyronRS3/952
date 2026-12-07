package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;
import java.util.function.BooleanSupplier;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Personal Habitat environmental features. Cache459/9611 supplies the actual selector and models. */
final class Native950HabitatFeatures {
 static final int TAG=220,OBJECT=56803,BIT=16083,FACE=459;
 static final String[] NAMES={"Nothing","Pond","Tall grass","Abandoned house","Thermal vent","Standing stones","Dark pit","Boneyard"};
 static final int[] LEVELS={0,65,62,57,59,70,80,56},FORMS={56802,56795,56796,56797,56798,56800,56799,56801};
 private static final Object BUSY=new Object();
 private Native950HabitatFeatures(){}
 static final class State {final int feature;final boolean seeds;State(int f,boolean s){feature=f;seeds=s;}}
 static State decode(byte[] b){return b==null?new State(0,false):b.length==3&&b[0]==1&&(b[1]&255)<8&&(b[2]&255)<2?new State(b[1],b[2]==1):null;}
 static State state(Player p){return decode(Native950FeatureState.stored(p).get(TAG));}
 static byte[] bytes(State s){return new byte[]{1,(byte)s.feature,(byte)(s.seeds?1:0)};}
 static int feature(Player p){State s=state(p);return s==null?-1:s.feature;}
 static void verify(){Native950QuestPinFile.verify("/native950/herblore-habitat-features-950.properties");}
 static WorldObject object(){WorldTile t=new WorldTile(2951,2908,0);World.getRegion(t.getRegionId(),true);return World.getObjectWithId(t,OBJECT);}
 static boolean actual(WorldObject o){return o!=null&&o==object()&&o.getType()==10&&o.getRotation()==2;}
 static boolean ready(Player p,WorldObject o){return Native950QuestExchange.ready(p)&&actual(o)&&Native950Woodcutting.inReach(p,o)&&!p.hasWalkSteps()&&p.getNextWorldTile()==null;}
 static boolean matches(WorldObject o,int clicked,Player p){int f=feature(p);return actual(o)&&f>=0&&(clicked==OBJECT||clicked==FORMS[f]);}
 static void project(Player p){if(!Native950HerbloreHabitat.nearby(p))return;Native950ArchaeologyUi.View v=Native950ArchaeologyUi.view(p);int f=v!=null&&v.screen instanceof FeatureScreen&&Native950ArchaeologyUi.isOpen(p,FACE)?v.selected:feature(p);Native950ArchaeologyUi.varbit(p,BIT,Math.max(0,f));}
 static void open(Player p,WorldObject o){if(!ready(p,o)||!Native950DgFarming.freeToStart(p))return;verify();if(state(p)==null){p.sendMessage("Your habitat progress is unavailable.");return;}Native950ArchaeologyUi.open(p,new FeatureScreen(p,o));}
 static final class FeatureScreen implements Native950ArchaeologyUi.Screen {
  final WorldObject object;final Native950FeatureState before;final Object controller;final WorldTile origin;
  FeatureScreen(Player p,WorldObject o){object=o;before=Native950FeatureState.stored(p);controller=p.getControlerManager().getControler();origin=new WorldTile(p);}
  public int face(){return FACE;}public int width(){return 512;}public int height(){return 334;}public int closeComponent(){return 13;}
  boolean current(Player p,Native950ArchaeologyUi.View v){return Native950ArchaeologyUi.view(p)==v&&v.screen==this&&Native950ArchaeologyUi.isOpen(p,FACE)&&ready(p,object)&&origin.matches(p)&&p.getControlerManager().getControler()==controller&&p.getActionManager().getAction()==null&&p.getDialogueManager().getDialogue()==null&&Native950FeatureState.stored(p)==before;}
  public void publish(Player p,Native950ArchaeologyUi.View v){v.selected=feature(p);project(p);v.write(Native950Packets.interfaceEvents(FACE,3,0,7,2));v.write(Native950Packets.interfaceEvents(FACE,4,-1,-1,2));v.write(Native950Packets.runClientScript(9611));}
  public boolean button(Player p,Native950ArchaeologyUi.View v,Native950Actions.InterfaceAction a){if(!current(p,v)){Native950ArchaeologyUi.close(p);project(p);return true;}if(a.option()!=1||a.itemId()!=-1)return true;
   if(a.componentId()==3&&a.slot()>=0&&a.slot()<8){v.selected=a.slot();project(p);v.write(Native950Packets.runClientScript(9611));return true;}
   if(a.componentId()==4&&a.slot()==-1){int f=v.selected;if(p.getSkills().getLevel(Skills.CONSTRUCTION)<LEVELS[f]){p.sendMessage("You need level "+LEVELS[f]+" Construction, or you can pay Papa Mambo to build this for you.");return true;}
    if(change(p,f,false,()->current(p,v))){Native950ArchaeologyUi.close(p);project(p);}}return true;}
  public void tick(Player p,Native950ArchaeologyUi.View v){if(!current(p,v)){Native950ArchaeologyUi.close(p);project(p);}}
 }
 static boolean change(Player p,int f,boolean paid,BooleanSupplier live){
  State s=state(p);if(s==null||f<0||f>7||s.feature==f||!Native950QuestExchange.ready(p)||!live.getAsBoolean()||p.getTemporaryAttributtes().containsKey(BUSY))return false;
  if(!paid&&p.getSkills().getLevel(Skills.CONSTRUCTION)<LEVELS[f])return false;
  Native950FeatureState before=Native950FeatureState.stored(p),after;try{after=before.with(TAG,bytes(new State(f,s.seeds)));if(!Native950FarmingPlanterPurchase.saveFits(p,after,TAG))return false;}catch(RuntimeException e){return false;}
  long pouch=p.getMoneyPouchValue(),cost=paid?LEVELS[f]*1000L:0,fromPouch=Math.min(pouch,cost);int coins=(int)(cost-fromPouch);
  if(pouch<0||pouch>Native950Coins.MAX||coins>0&&!Native950QuestExchange.ordinaryHeld(p,995,coins)){p.sendMessage("You don't have enough coins.");return false;}
  Object action=p.getActionManager().getAction(),dialogue=p.getDialogueManager().getDialogue(),controller=p.getControlerManager().getControler(),channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
  Item[] exact=p.getInventory().items.getItems().clone(),copies=new Item[28];for(int i=0;i<28;i++)copies[i]=Native950ItemState.copy(exact[i]);
  BooleanSupplier guard=()->live.getAsBoolean()&&Native950FeatureState.stored(p)==before&&p.getMoneyPouchValue()==pouch&&p.getActionManager().getAction()==action&&p.getDialogueManager().getDialogue()==dialogue&&p.getControlerManager().getControler()==controller&&p.getRealChannel()==channel&&origin.matches(p)&&(paid||p.getSkills().getLevel(Skills.CONSTRUCTION)>=LEVELS[f]);
  p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
   if(fromPouch>0&&!p.getControlerManager().processMoneyPouch()||!guard.getAsBoolean())return false;
   for(int i=0;i<28;i++)if(p.getInventory().getItem(i)!=exact[i]||!Native950ItemState.same(exact[i],copies[i]))return false;
   return Native950QuestExchange.exchange(p,coins==0?new Item[0]:new Item[]{new Item(995,coins)},new Item[0],()->pouch,()->guard.getAsBoolean()&&Native950FarmingPlanterPurchase.saveFits(p,after,TAG),()->{p.setMoneyPouchValue(pouch-fromPouch);Native950FeatureState.put(p,TAG,after.get(TAG));project(p);Native950HerbloreHabitat.tick(p);});
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
 static boolean near(Player p,NPC n){return Native950QuestExchange.ready(p)&&n!=null&&n.getId()==3122&&n.isNative950()&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&n.getPlane()==p.getPlane()&&p.withinDistance(n,3)&&n.withinDistance(Native950DndJadinko.MAMBO_TILE,12)&&p.getNextWorldTile()==null&&!p.hasWalkSteps();}
 static List<Step> introduction(Player p,NPC n){return steps(say(3122,"Heh heh heh. What can I do for you, my friend?"),menu("Select an Option",labels("I'd like you to build something for me.","Do you have any free seeds?","I'll come back later."),steps(act(()->page(p,n,false))),steps(act(()->gift(p,n))),steps(END)));}
 static List<Step> page(Player p,NPC n,boolean second){int[] ids=second?new int[]{4,5,6,7}:new int[]{0,1,2,3};String[] labels=new String[5];List<List<Step>> rows=new ArrayList<>();for(int i=0;i<4;i++){int f=ids[i];labels[i]=NAMES[f]+".";rows.add(steps(act(()->confirm(p,n,f))));}labels[4]=second?"Back.":"More choices.";rows.add(steps(act(()->page(p,n,!second))));return steps(new Menu("Select an Option",labels,rows));}
 static List<Step> confirm(Player p,NPC n,int f){State s=state(p);if(s==null||!near(p,n))return steps(END);if(s.feature==f)return steps(say(3122,"You already have that feature."),END);Native950FeatureState before=Native950FeatureState.stored(p);return steps(say(3122,f==0?"Oh, starting from scratch, are we?":"That will cost you "+(LEVELS[f]*1000)+" gold coins."),menu("Select an Option",labels(f==0?"Yes, remove the feature.":"Pay Papa Mambo to build the feature.","Don't pay Papa Mambo."),steps(act(()->{boolean done=change(p,f,true,()->near(p,n)&&Native950FeatureState.stored(p)==before);if(done)p.sendMessage("Papa Mambo changes your environmental feature to "+NAMES[f].toLowerCase(java.util.Locale.ROOT)+".");return steps(END);})),steps(END)));}
 static List<Step> gift(Player p,NPC n){State s=state(p);if(s==null||s.seeds||!near(p,n))return steps(say(3122,"I've already given you your gift of seeds."),END);Native950FeatureState before=Native950FeatureState.stored(p),after;try{after=before.with(TAG,bytes(new State(s.feature,true)));}catch(IllegalArgumentException full){return steps(say(3122,"Your character cannot save this gift right now."),END);}boolean done=Native950FarmingPlanterPurchase.saveFits(p,after,TAG)&&Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(19922),new Item(19927),new Item(19932)},()->0,()->near(p,n)&&Native950FeatureState.stored(p)==before&&Native950FarmingPlanterPurchase.saveFits(p,after,TAG),()->Native950FeatureState.put(p,TAG,after.get(TAG)));return steps(say(3122,done?"Use them to make this vine bloom an' blossom, so many jadinkos will come.":"Alas, you not 'ave room for this gift."),END);}
}
