package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.game.player.controllers.Controller;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;import io.netty.buffer.*;
public final class Native950HerbloreDoseCustodyAcceptance {
 static int checks,inputs;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS Native950HerbloreDoseCustodyAcceptance: "+checks+" checks / "+inputs+" encrypted inputs");System.exit(0);}
 static void pair(Native950InventionP2Fixture f,int as,int bs){int a=f.player.getInventory().getItem(as).getId(),b=f.player.getInventory().getItem(bs).getId(),h=1473<<16|5;ByteBuf out=Unpooled.buffer(19);out.writeByte((69+f.clientCipher.getAsInt())&255);out.writeByte(as>>>8);out.writeByte(as+128);out.writeByte(a>>>16);out.writeByte(a);out.writeByte(a>>>8);out.writeByte(h>>>8);out.writeByte(h);out.writeByte(h>>>24);out.writeByte(h>>>16);out.writeShort(bs);out.writeByte(h>>>8);out.writeByte(h);out.writeByte(h>>>24);out.writeByte(h>>>16);out.writeMediumLE(b);f.send(out);inputs++;f.run(2);}

 static final class Replacement extends com.rs.game.player.actions.Action {
  int stops;public boolean start(Player p){setActionDelay(p,50);return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 50;}public void stop(Player p){stops++;}
 }
 static void reset(Native950InventionP2Fixture f){f.player.getControlerManager().removeControlerWithoutCheck();f.input.walking();f.player.getActionManager().forceStop();Native950InventionScreens.closeAll(f.player);Native950GameSettings.set(f.player,41565,0);f.clearInventory();f.run(2);}
 static void give(Native950InventionP2Fixture f,int... ids){for(int id:ids)f.give(id,1);f.run(2);}
 static void count(Native950InventionP2Fixture f,java.util.Map<Integer,Integer> expected,String why){int total=0;for(java.util.Map.Entry<Integer,Integer> e:expected.entrySet()){check(f.amount(e.getKey())==e.getValue(),why+" item "+e.getKey());total+=e.getValue();}int actual=0;for(Item i:f.player.getInventory().items.getItems())if(i!=null)actual+=i.getAmount();check(actual==total,why+" no unexpected item");}
 static void add(java.util.Map<Integer,Integer> m,int id){m.put(id,m.getOrDefault(id,0)+1);}
 static void run()throws Exception{
  try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("decant79")){
   give(f,125,125,121);Item untouched=f.player.getInventory().getItem(0);pair(f,1,2);
   check(f.amount(2428)==1&&f.amount(229)==1&&f.amount(125)==1,"Ordinary manual dose receipt");check(f.player.getInventory().getItem(0)==untouched,"Unselected duplicate vial is retained by identity");
   for(int anchor:new int[]{125,23203,32948}){
    Native950HerbloreDoses.Chain c=Native950HerbloreDoses.chain(anchor);
    for(int a=1;a<=c.cap;a++)for(int b=1;b<=c.cap;b++){
     reset(f);give(f,c.at(a),c.at(b));Item first=f.player.getInventory().getItem(0),second=f.player.getInventory().getItem(1);double xp=f.player.getSkills().getXp(com.rs.game.player.Skills.HERBLORE);
     pair(f,0,1);java.util.Map<Integer,Integer> expected=new java.util.HashMap<>();
     if(b==c.cap){add(expected,c.at(a));add(expected,c.at(b));check(f.player.getInventory().getItem(0)==first&&f.player.getInventory().getItem(1)==second,"Full target retains both selected objects");}
     else{int moved=Math.min(a,c.cap-b);add(expected,c.at(b+moved));if(a>moved)add(expected,c.at(a-moved));else if(c.empty>0)add(expected,c.empty);}
     count(f,expected,c.family+" "+a+" to "+b);check(f.player.getSkills().getXp(com.rs.game.player.Skills.HERBLORE)==xp,"Manual decant awards no XP");
    }
   }
   for(int doses=1;doses<=4;doses++)for(int reverse=0;reverse<2;reverse++){
    reset(f);Native950HerbloreDoses.Chain c=Native950HerbloreDoses.chain(125);give(f,c.at(doses),229);pair(f,reverse,1-reverse);java.util.Map<Integer,Integer> expected=new java.util.HashMap<>();
    if(reverse==1||doses==1){add(expected,c.at(doses));add(expected,229);}else{add(expected,c.at((doses+1)/2));add(expected,c.at(doses/2));}count(f,expected,"Empty vial split "+doses+"/"+reverse);
   }
   for(int reverse=0;reverse<2;reverse++)for(int discard=0;discard<2;discard++){
    reset(f);give(f,2428,23191,123);Native950GameSettings.set(f.player,41565,discard);pair(f,reverse,1-reverse);
    check(f.amount(23195)==1&&f.amount(229)==(discard==1?0:2)&&f.amount(123)==0&&f.amount(2428)==0&&f.amount(23191)==0,"Flask fill uses exact source plus extra vial and discard policy "+reverse+"/"+discard);
   }
   reset(f);give(f,123,123,123);untouched=f.player.getInventory().getItem(0);pair(f,1,2);check(f.amount(123)==1&&f.amount(2428)==1&&f.amount(229)==1&&f.player.getInventory().getItem(0)==untouched,"Equal-ID pair consumes only selected two");
   reset(f);give(f,125,121);for(int i=0;i<26;i++)f.give(17468,1);f.run(2);check(f.player.getInventory().getFreeSlots()==0,"Verified nonstackable full backpack");pair(f,0,1);check(f.amount(2428)==1&&f.amount(229)==1&&f.amount(17468)==26&&f.player.getInventory().getFreeSlots()==0,"Selected slots admit same-size receipt in full backpack");
   callbacks(f);
   reset(f);give(f,125,121);Item source=f.player.getInventory().getItem(0);Native950HerbloreDoses.Result result=Native950HerbloreDoses.useSelected(f.player,0,125,1,121,()->f.player.getInventory().items.set(0,new Item(125)));
   check(result.handled&&!result.accepted&&f.amount(2428)==0&&f.amount(121)==1&&f.player.getInventory().getItem(0)!=source,"Cleanup cannot substitute selected source");
   reset(f);give(f,2428,23191,123);result=Native950HerbloreDoses.useSelected(f.player,0,2428,1,23191,()->f.player.getInventory().items.set(2,new Item(123)));
   check(result.handled&&!result.accepted&&f.amount(23195)==0&&f.amount(2428)==1&&f.amount(23191)==1,"Cleanup cannot substitute auto-selected extra vial");
   reset(f);give(f,125,121);source=f.player.getInventory().getItem(0);source.setAttributes(new java.util.concurrent.ConcurrentHashMap<com.rs.game.player.TemporaryAttributes.Key,Object>());source.setCharges(1);pair(f,0,1);check(f.amount(2428)==0&&f.player.getInventory().getItem(0)==source&&source.getCharges()==1,"Typed potion is refused intact");
   reset(f);give(f,125,121);Item malformed=f.player.getInventory().getItem(0);malformed.setCharges(2);
   result=Native950HerbloreDoses.useSelected(f.player,0,125,1,121,()->{});check(result.handled&&!result.accepted&&f.amount(2428)==0&&f.player.getInventory().getItem(0)==malformed,"Malformed selected state refuses without exception or debit");malformed.setCharges(0);
   check(f.transport.unhandledFrameCount()==0,"Every encrypted item-pair input was mapped");
  }
 }
 static void callbacks(Native950InventionP2Fixture f){
  for(int callback=0;callback<2;callback++)for(int mode=0;mode<13;mode++){
   reset(f);give(f,125,121);final int test=mode,phase=callback;final Item first=f.player.getInventory().getItem(0),second=f.player.getInventory().getItem(1);final boolean[] called={false};final Replacement replacement=new Replacement();
   f.player.getControlerManager().startControler(new Controller(){public void start(){}
    boolean decide(){if(called[0])return true;called[0]=true;
     if(test==1)return false;
     if(test==2)player.getInventory().items.set(0,new Item(125));
     if(test==3)player.getInventory().items.set(1,new Item(121));
     if(test==4){first.setAttributes(new java.util.concurrent.ConcurrentHashMap<com.rs.game.player.TemporaryAttributes.Key,Object>());first.setCharges(1);}
     if(test==5)first.setAmount(2);
     if(test==6)player.getControlerManager().removeControlerWithoutCheck();
     if(test==7)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
     if(test==8)player.getActionManager().setAction(replacement);
     if(test==9)Native950InventionScreens.openCentral(player,848,400,240);
     if(test==10)Native950GameSettings.set(player,41565,1);
     if(test==11){Native950HerbloreDoses.Result nested=Native950HerbloreDoses.useSelected(player,0,125,1,121,()->{});check(nested.handled&&!nested.accepted,"Reentrant manual decant refused");}
     if(test==12){player.getActionManager().setAction(replacement);return false;}return true;
    }
    public boolean canDeleteInventoryItem(int id,int n){return phase==0?decide():true;}
    public boolean canAddInventoryItem(int id,int n){return phase==1?decide():true;}
   });
   double xp=f.player.getSkills().getXp(com.rs.game.player.Skills.HERBLORE);pair(f,0,1);check(called[0],"Actual policy callback reached "+phase+"/"+test);
   if(test==0||test==11)check(f.amount(2428)==1&&f.amount(125)==0&&f.amount(121)==0,"Ordinary or reentrant-safe callback commits exactly once "+phase+"/"+test);
   else{check(f.amount(2428)==0&&f.amount(229)==0&&f.amount(125)==(test==5?2:1)&&f.amount(121)==1,"Refused callback preserves current materials "+phase+"/"+test);
    if(test!=2)check(f.player.getInventory().getItem(0)==first,"Exact first object preserved "+phase+"/"+test);
    if(test!=3)check(f.player.getInventory().getItem(1)==second,"Exact second object preserved "+phase+"/"+test);
    if(test==8||test==12)check(f.player.getActionManager().getAction()==replacement&&replacement.stops==0,"Replacement action survives decant refusal "+phase+"/"+test);
    if(test==9)check(Native950InventionScreens.isOpen(f.player,848),"Replacement modal survives decant refusal");
    if(test==4)check(first.getCharges()==1,"Callback typed state retained");
   }
   check(f.player.getSkills().getXp(com.rs.game.player.Skills.HERBLORE)==xp,"Callback gives no decant XP "+phase+"/"+test);
  }
  for(int callback=0;callback<2;callback++){
   reset(f);give(f,2428,23191,123);final int phase=callback;final boolean[] called={false};final Item extra=f.player.getInventory().getItem(2);
   f.player.getControlerManager().startControler(new Controller(){public void start(){}boolean decide(){if(!called[0]){called[0]=true;player.getInventory().items.set(2,new Item(123));}return true;}public boolean canDeleteInventoryItem(int id,int n){return phase==0?decide():true;}public boolean canAddInventoryItem(int id,int n){return phase==1?decide():true;}});
   pair(f,0,1);check(called[0]&&f.amount(23195)==0&&f.amount(2428)==1&&f.amount(23191)==1&&f.amount(123)==1&&f.player.getInventory().getItem(2)!=extra,"Extra filling vial callback replacement is refused "+phase);
  }
 }
}
