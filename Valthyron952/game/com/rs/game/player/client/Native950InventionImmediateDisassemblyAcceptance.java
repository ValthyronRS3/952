package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950InventionImmediateDisassemblyAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: immediate native disassembly "+checks+" checks");
 }
 private static void run(Native950ProductionUiAcceptance.Fixture f){
  for(int skill:new int[]{Skills.CRAFTING,Skills.SMITHING,Skills.DIVINATION,Skills.INVENTION})f.level(skill,80);
  f.clear();f.give(1514,61);f.run(2);double xp=f.xp(Skills.INVENTION);drop(f,f.slot(1514),1514,Native950InventionUi.SLOT);
  check(!f.menu().isOpen()&&f.player.getActionManager().getAction()!=null,"Actual inventory drop immediately begins action without choice dialogue");
  check(f.amount(1514)==61,"Action preserves normal first-tick delay");f.run(140);check(f.amount(1514)==1&&f.xp(Skills.INVENTION)>xp,"Exactly60 noted-log batches per drag");
  f.response(1188,8);f.run(5);check(f.amount(1514)==1,"Retired dialogue cannot consume the remaining item");drop(f,f.slot(1514),1514,Native950InventionUi.SLOT);f.run(8);check(f.amount(1514)==0,"Second drag uses the remaining batch");
  f.clear();f.give(39,3051);f.run(2);check(Native950Invention.disassembly(39).getRequiredQuantity()==50,"Native ammunition batch size50");drop(f,f.slot(39),39,Native950InventionUi.SLOT);f.run(140);check(f.amount(39)==51,"60 ammunition batches consume3000 rather than60 arrows");
  drop(f,f.slot(39),39,Native950InventionUi.SLOT);f.run(8);check(f.amount(39)==1,"Incomplete ammunition batch is retained");
  f.clear();f.give(1513,3);f.run(2);drop(f,f.slot(1513),1513,Native950InventionUi.SLOT);f.input.walking();f.run(8);check(f.amount(1513)==3,"Walking cancels automatic disassembly before first completion");
  drop(f,f.slot(1513),1514,Native950InventionUi.SLOT);f.run(8);check(f.amount(1513)==3&&!f.menu().isOpen(),"Forged source identity cannot disassemble");
  drop(f,f.slot(1513),1513,Native950InventionUi.SLOT+1);f.run(8);check(f.amount(1513)==3,"Forged pouch actor cannot disassemble");
  f.player.lock();drop(f,f.slot(1513),1513,Native950InventionUi.SLOT);check(f.player.isLocked()&&f.amount(1513)==3,"Locked action retains ownership");f.player.unlock();f.run(3);
  f.level(Skills.CRAFTING,79);drop(f,f.slot(1513),1513,Native950InventionUi.SLOT);f.run(8);check(f.amount(1513)==3,"Earned unlock requirements remain enforced");f.level(Skills.CRAFTING,80);
  f.clear();Item modified=new Item(1513);modified.setCharges(7);modified.generateUUID();f.player.getInventory().items.set(0,modified);f.run(2);drop(f,0,1513,Native950InventionUi.SLOT);f.run(8);check(f.player.getInventory().getItem(0)==modified,"Modified ordinary item cannot enter bulk disassembly");
 }
 private static void drop(Native950ProductionUiAcceptance.Fixture f,int slot,int id,int targetSlot){int source=(1473<<16)|5,target=Native950InventionUi.HASH;ByteBuf b=Unpooled.buffer(19);b.writeByte((12+f.clientCipher.getAsInt())&255);b.writeShortLE(slot);b.writeByte(source>>>8);b.writeByte(source);b.writeByte(source>>>24);b.writeByte(source>>>16);b.writeMediumLE(id);b.writeShortLE(targetSlot);b.writeByte(target>>>16);b.writeByte(target>>>24);b.writeByte(target);b.writeByte(target>>>8);b.writeByte(255);b.writeByte(255);b.writeByte(255);f.send(b);}
 private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
}
