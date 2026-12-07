package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.controllers.Controller;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950AugmentationDissolverAcceptance {
 static int checks,inputs;static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("augmentation-output")){run(f);}return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS augmentation dissolver outputs: "+checks+" checks / "+inputs+" encrypted inputs; broken Barrows/Drygore/Virtus, intact non-degrading items, refusal and custody");System.exit(0);}
 static void response(Native950InventionP2Fixture f,int child){ByteBuf b=Unpooled.buffer(7);b.writeByte(101+f.clientCipher.getAsInt());b.writeInt(848<<16|child);b.writeByte(255);b.writeByte(127);f.send(b);inputs++;}
 static Item setup(Native950InventionP2Fixture f,int base){Native950InventionScreens.closeAll(f.player);f.player.getControlerManager().forceStop();f.clearInventory();Item item=Native950InventionPerksAcceptance.augmented(base,81960,new int[]{Native950InventionPerks.PRECISE,3});f.player.getInventory().items.set(0,item);f.give(36961,2);f.player.getInventory().refresh();f.run(2);return item;}
 static void use(Native950InventionP2Fixture f,Item item){f.itemOnItem(36961,item.getId());inputs++;}
 static void run(Native950InventionP2Fixture f){f.inventor();Native950InventionDiscovery.discoverAll(f.player);Native950AugmentationDissolver.verify();
  int[][] rows={{4151,4151},{4712,4872},{4720,35585},{4749,4968},{11724,11724},{32645,32645},{6739,6739},{26579,26582},{25654,30494}};
  for(int[] row:rows){Item item=setup(f,row[0]);check(Native950AugmentationDissolver.outputId(item)==row[1],"Actual cache chain "+row[0]);use(f,item);
   check(Native950InventionConfirmUi.view(f.player)!=null&&f.last(3960).s(1).contains(Native950Production.name(row[1])),"Native confirmation names final form "+row[0]);
   response(f,12);check(f.player.getInventory().getItem(0)==item&&f.amount(36961)==2,"Cancellation retains augmented item "+row[0]);
   use(f,item);response(f,21);check(f.player.getInventory().getItem(0).getId()==row[1]&&Native950ItemState.capture(f.player.getInventory().getItem(0)).isEmpty(),"Ordinary final form and no gizmos/XP "+row[0]);
   check(f.amount(36961)==1&&f.amount(36720)==0,"Consumes one dissolver, destroys gizmos "+row[0]);response(f,21);check(f.amount(36961)==1,"Replay cannot repeat "+row[0]);
  }
  Item item=setup(f,4712);Native950ItemState before=Native950ItemState.capture(item);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});use(f,item);response(f,21);check(f.amount(36961)==2&&before.equals(Native950ItemState.capture(f.player.getInventory().getItem(0))),"Rejected broken output cannot consume anything");
  item=setup(f,4712);use(f,item);Item replacement=Native950ItemState.copy(item);f.player.getInventory().items.set(0,replacement);response(f,21);check(f.player.getInventory().getItem(0)==replacement&&f.amount(36961)==2,"Equal-copy replacement rejects dissolution");
  Native950InventionScreens.closeAll(f.player);f.clearInventory();InventionData data=new InventionData(0);data.setOriginalItemId(39648);Item built=new Item(39649,1);built.setInventionData(data);built=Native950ItemState.copy(built);f.player.getInventory().items.set(0,built);f.give(36961,1);f.player.getInventory().refresh();f.run(2);
  check(Native950AugmentationDissolver.outputId(built)==-1,"Manufactured device has no ordinary augmentation-removal recipe");use(f,built);check(Native950InventionConfirmUi.view(f.player)==null&&f.player.getInventory().getItem(0)==built&&f.amount(36961)==1,"Unmapped recipe cannot open a destructive confirmation");
  check(f.transport.unhandledFrameCount()==0,"All native frames mapped");
 }
}
