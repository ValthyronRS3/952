package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950CraftingBowWaxAcceptance {
 static void empty(Native950ProductionUiAcceptance.Fixture f){int hash=(1473<<16)|5;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((49+f.clientCipher.getAsInt())&255);b.writeMedium(60292);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(f.slot(60292));f.send(b);}
 static int checks;static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
 static void setup(Native950ProductionUiAcceptance.Fixture f,int count){f.clear();f.level(Skills.CRAFTING,90);f.give(30,count);f.give(1929,count);f.run(2);}
 static void start(Native950ProductionUiAcceptance.Fixture f,int count){f.use(30,1929);check(f.menu().isNativeOpen()&&f.menu().selectedDisplayId()==60292&&f.menu().maximumQuantity()==count,"Actual wax/water native6541 selected/bounded");f.choose(0);f.choose(0);}
 public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950CraftingBowWax.verify();
 Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  setup(f,1);f.use(30,1929);check(f.menu().maximumQuantity()==0,"Earned achievement required");f.input.walking();Native950FletchQuestAcceptance.earned(f);
  setup(f,2);double xp=f.xp(Skills.CRAFTING);start(f,2);f.run(3);check(f.amount(60292)==0&&f.xp(Skills.CRAFTING)==xp,"No old cache3tick completion");f.run(1);check(f.amount(60292)==1&&f.amount(30)==1&&f.amount(1929)==1&&f.xp(Skills.CRAFTING)==xp+10,"Wiki fourticks tenXP exact buckets");
  f.run(2);empty(f);check(f.amount(60292)==0&&f.amount(1925)==1,"Actual Empty returns one bucket");
  setup(f,1);for(int n=f.player.getInventory().getFreeSlots();n>0;n--)f.give(1511,1);start(f,1);f.run(4);check(f.amount(60292)==1&&f.amount(30)==0&&f.amount(1929)==0,"Full backpack succeeds atomically");
  setup(f,1);f.use(1929,30);check(f.menu().isNativeOpen(),"Reverse pair opens same native card");f.input.walking();f.level(Skills.CRAFTING,89);f.use(30,1929);check(f.menu().maximumQuantity()==0,"Below90 refuses");f.input.walking();f.player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,90);start(f,1);f.run(4);check(f.amount(60292)==1,"Boosted90 accepted");
  for(int mode=0;mode<7;mode++){setup(f,1);final int m=mode;double before=f.xp(Skills.CRAFTING);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){if(id!=60292)return true;if(m==0)return false;if(m==1)player.getInventory().items.set(f.slot(30),new Item(30));if(m==2)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));if(m==3)player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,89);if(m==4)Native950FeatureState.put(player,205,null);if(m==5)player.getActionManager().forceStop();if(m==6)player.getActionManager().setAction(new Native950CraftingBowProjectsAcceptance.Replacement());return true;}});start(f,1);f.run(4);check(f.amount(30)==1&&f.amount(1929)==1&&f.amount(60292)==0&&f.xp(Skills.CRAFTING)==before,"Callback conservation "+mode);if(mode==6)check(f.player.getActionManager().getAction() instanceof Native950CraftingBowProjectsAcceptance.Replacement,"Replacement preserved");f.player.getControlerManager().removeControlerWithoutCheck();if(mode==4)Native950FletchQuestAcceptance.earned(f);}
  setup(f,1);f.use(30,1929);f.player.getInventory().items.set(f.slot(30),new Item(30));f.choose(0);f.choose(0);f.run(4);check(f.amount(60292)==0&&f.amount(1929)==1,"Lookalike selection replacement refused");
  setup(f,1);int slot=f.slot(30);Native950CraftingBowWax.use(f.player,slot,f.slot(1929),()->f.player.getInventory().items.set(slot,new Item(30)));check(!f.menu().isOpen(),"Cleanup replacement cannot open");
  f.clear();f.give(60292,1);f.run(2);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});empty(f);check(f.amount(60292)==1&&f.amount(1925)==0,"Empty veto conserves bucket");f.player.getControlerManager().removeControlerWithoutCheck();
 }return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" current refined-wax native recipe/empty/timing/custody checks");}
}
