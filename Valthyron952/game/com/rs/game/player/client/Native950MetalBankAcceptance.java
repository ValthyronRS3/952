package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.player.controllers.Controller;import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import java.io.*;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Real cache, world scheduler, encrypted forge controls, storage codec; never writes a player account. */
public final class Native950MetalBankAcceptance {
 static int checks;
 public static void main(String[]args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950MetalBank.verify();
  Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){check(f);}return null;}).get(180,TimeUnit.SECONDS);
  require(com.rs.cores.CoresManager.getNative950Scheduler().failed()==0,"Scheduler failures");System.out.println("PASS metal bank: "+checks+" checks; 49 materials, notes, int cap, typed refusals, ore boxes, encrypted forge/X/readonly/production and saved economic validation. No player accounts written.");
 }
 static boolean flagOpen(Native950ProductionThirdPassAcceptance.Fixture f){byte[] expected=com.rs.network.protocol.modern950.Native950Packets.varbitSmall(43235,0).payload();for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket p:f.captured)if(p.kind==ServerPacket.VARBIT_SMALL&&Arrays.equals(p.body,expected))return true;return false;}
 static int wireBalance(Native950ProductionThirdPassAcceptance.Fixture f,int id)throws IOException{
  byte[] last=null;for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket frame:f.captured)if(frame.kind==ServerPacket.UPDATE_INV_FULL&&frame.body.length>=5&&((frame.body[0]&255)<<8|(frame.body[1]&255))==858)last=frame.body;
  require(last!=null,"Native metal container858 was not published");DataInputStream in=new DataInputStream(new ByteArrayInputStream(last));require(in.readUnsignedShort()==858&&in.readUnsignedByte()==0,"Metal container flag");int count=in.readUnsignedShort(),found=0;require(count==49,"Wrong metal container span");
  for(int i=0;i<count;i++){int item=(in.readUnsignedByte()<<16|in.readUnsignedShort())-1,amount=in.readUnsignedByte();if(amount==255)amount=in.readInt();if(item==id)found+=amount;}require(in.available()==0,"Extra metal container bytes");return found;
 }
 static void require(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static Native950ForgeUi forge(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{java.lang.reflect.Field v=Native950Interactions.class.getDeclaredField("forgeUi");v.setAccessible(true);return(Native950ForgeUi)v.get(f.input);}
 static void reset(Native950ProductionThirdPassAcceptance.Fixture f){f.clear();Native950FeatureState.put(f.player,9,null);f.player.getOreBoxContents().clear();}
 static int balance(Native950ProductionThirdPassAcceptance.Fixture f,int id){return Native950MetalBank.amount(f.player,id);}
 static void button(Native950ProductionThirdPassAcceptance.Fixture f,int component,int slot,int id,int op){Native950ItemSetsAcceptance.button(f,37,component,slot,id,op);}
 static void inventory(Native950ProductionThirdPassAcceptance.Fixture f,int id,int cacheOption){int[] codes={18,122,89,49,66};int h=1473<<16|5;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((codes[cacheOption-1]+f.clientCipher.getAsInt())&255);b.writeMedium(id);b.writeByte(h>>>16);b.writeByte(h>>>24);b.writeByte(h);b.writeByte(h>>>8);b.writeShort(f.slot(id));f.send(b);}
 static int[] path(int id,boolean smelt){for(int[] p:new int[][]{Native950ForgeUi.materialPath(Native950ForgeUi.pathForProduct(smelt?2349:1205,smelt)[0],smelt)}){if(p!=null&&p[2]==id)return p;}throw new AssertionError("Material path "+id);}
 static void check(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
  for(int id:Native950MetalBank.items()){
   reset(f);f.give(id,2);f.run(2);require(Native950MetalBank.deposit(f.player,id,Integer.MAX_VALUE,false),"Deposit "+id);require(balance(f,id)==2&&f.amount(id)==0,"Deposit conservation "+id);
   require(Native950MetalBank.withdraw(f.player,id,1,false),"Withdraw "+id);require(balance(f,id)==1&&f.amount(id)==1,"Withdraw conservation "+id);
   int note=Native950MetalBank.note(id);if(note>0){f.give(note,100000);f.run(1);require(Native950MetalBank.deposit(f.player,id,Integer.MAX_VALUE,false),"Noted deposit "+id);
    require(balance(f,id)==100002&&f.amount(note)==0,"Noted count "+id);require(Native950MetalBank.withdraw(f.player,id,100002,true),"Noted withdrawal "+id);require(f.amount(note)==100002&&balance(f,id)==0,"Noted conservation "+id);
   }else require(id==60295&&!Native950MetalBank.withdraw(f.player,id,1,true)&&balance(f,id)==1,"Unnotable ore converted");
  }
  reset(f);f.give(437,Integer.MAX_VALUE);f.run(1);require(Native950MetalBank.deposit(f.player,436,Integer.MAX_VALUE,false),"INTMAX deposit");f.give(436,1);f.run(1);require(!Native950MetalBank.deposit(f.player,436,1,false)&&f.amount(436)==1&&balance(f,436)==Integer.MAX_VALUE,"Overflow lost ore");
  f.clear();f.give(1511,28);f.run(1);require(!Native950MetalBank.withdraw(f.player,436,1,false)&&balance(f,436)==Integer.MAX_VALUE,"Full inventory lost storage");
  f.clear();f.give(1511,27);f.run(1);require(Native950MetalBank.withdraw(f.player,436,28,false)&&f.amount(436)==1&&balance(f,436)==Integer.MAX_VALUE-1,"Space-bound withdrawal incorrect");
  reset(f);f.give(436,1);f.player.getInventory().getItem(0).setCharges(8);f.run(1);require(!Native950MetalBank.deposit(f.player,436,1,false)&&f.amount(436)==1&&balance(f,436)==0,"Modified ore deposited");
  reset(f);f.give(44779,1);f.run(1); // Bronze ore-box identity is checked below, never guessed into production.
  if(Native950OreBox.held(f.player)==null){f.clear();int box=Native950MiningData.boxes().iterator().next().itemId;f.give(box,1);f.run(1);}
  f.player.getOreBoxContents().put(436,100);f.player.getOreBoxContents().put(44808,500); // Spirit row is excluded by the metal catalogue.
  require(Native950MetalBank.deposit(f.player,-1,Integer.MAX_VALUE,true)&&balance(f,436)==100&&Native950OreBox.stored(f.player,436)==0,"Box-only deposit");require(Native950OreBox.stored(f.player,44808)==500,"Deposit consumed stone spirits");
  byte[] saved=Native950MetalBank.encode(Native950MetalBank.balances(f.player));require(Native950MetalBank.decode(saved).get(436)==100,"Metal codec roundtrip");
  Native950FeatureState all=Native950FeatureState.capture(f.player);ByteArrayOutputStream b=new ByteArrayOutputStream();all.encode(new DataOutputStream(b));Native950FeatureState reload=Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(b.toByteArray())));require(Arrays.equals(saved,reload.get(9)),"Feature tail omitted metals");
  byte[] bad=saved.clone();bad[4]=(byte)255;bad[5]=(byte)255;bad[6]=(byte)255;bad[7]=(byte)255;boolean rejected=false;try{Native950MetalBank.validateSaved(bad);}catch(IOException expected){rejected=true;}require(rejected,"Negative stored balance admitted");
  reset(f);f.give(436,1);f.run(1);f.player.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canDeleteInventoryItem(int id,int count){f.player.getInventory().items.set(0,new Item(436,1));return true;}});
  require(!Native950MetalBank.deposit(f.player,436,1,false)&&balance(f,436)==0&&f.amount(436)==1,"Callback-swapped ore consumed");f.player.getControlerManager().forceStop();
  f.player.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canDeleteInventoryItem(int id,int count){Native950FeatureState.put(f.player,9,Native950MetalBank.encode(Collections.singletonMap(436,17)));return true;}});
  require(!Native950MetalBank.deposit(f.player,436,1,false)&&balance(f,436)==17&&f.amount(436)==1,"Callback balance overwritten");f.player.getControlerManager().forceStop();
  f.player.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canAddInventoryItem(int id,int count){f.player.lock();return true;}});
  require(!Native950MetalBank.withdraw(f.player,436,1,false)&&balance(f,436)==17,"Post-policy lock ignored");f.player.unlock();f.player.getControlerManager().forceStop();
  Native950SkillProgress progress=Native950SkillProgress.capture(f.player);Native950Save save=Native950Skilling.containers(f.player).saveSnapshot("metal",f.player.getX(),f.player.getY(),f.player.getPlane()).withSkillProgress(progress);
  byte[] whole=Native950SaveStore.encode(save);java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save restored=(Native950Save)decode.invoke(null,whole,"metal");Native950FeatureState.put(f.player,9,null);restored.skillProgress().restore(f.player);require(balance(f,436)==17,"Full save lost metal storage");
  reset(f);f.level(Skills.SMITHING,99);WorldObject furnace=f.station(11010);f.give(436,3);f.give(438,3);f.run(2);f.object(furnace,1);f.run(3);require(forge(f).isOpen(),"Furnace UI absent");
  f.player.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean processButtonClick(int face,int component,int slot,int id,int packet){if(face==37&&component==167)f.player.getInventory().items.set(0,new Item(436,1));return true;}});
  button(f,167,-1,-1,1);require(balance(f,436)==0&&f.amount(436)==3,"Button policy replaced items before deposit");f.player.getControlerManager().forceStop();
  require(Native950ItemSetsAcceptance.events(f,37,52,0,255,62),"Metal grid options not armed");button(f,167,-1,-1,1);require(balance(f,436)==3&&balance(f,438)==3&&f.amount(436)==0,"Encrypted Deposit-all failed");f.run(1);require(wireBalance(f,436)==3&&wireBalance(f,438)==3,"Container858 wire counts differ from storage");
  int[] row=Native950ForgeUi.pathForProduct(2349,true),mat=Native950ForgeUi.materialPath(row[0],true);button(f,mat[0],mat[1],mat[2],1);button(f,row[1],row[2],row[3],1);f.nativeButton(37,35,1,-1);button(f,163,-1,-1,1);f.run(25);
  require(f.amount(2349)==2&&balance(f,436)==1&&balance(f,438)==1,"Stored ore production lost/bypassed quantities");
  f.object(furnace,1);f.run(3);int[] copper=path(436,true);button(f,copper[0],copper[1],436,5);Native950ItemSetsAcceptance.quantity(f,1);require(f.amount(436)==1&&balance(f,436)==0,"Encrypted Withdraw-X failed");Native950ItemSetsAcceptance.quantity(f,1);require(f.amount(436)==1,"Quantity replay duplicated ore");
  button(f,copper[0],copper[1],436,3);f.player.getInventory().items.set(f.slot(436),new Item(436,1));Native950ItemSetsAcceptance.quantity(f,1);require(f.amount(436)==1&&balance(f,436)==0,"Replaced source passed pending deposit");
  button(f,copper[0],copper[1],436,2);require(f.amount(436)==0&&balance(f,436)==1,"Deposit-all material failed");button(f,170,-1,-1,1);require(f.amount(437)==1&&f.amount(439)==1&&balance(f,436)==0,"Withdraw-all notes failed");
  reset(f);WorldObject anvil=f.station(11497);f.give(2350,4);f.run(2);f.object(anvil,1);f.run(3);button(f,167,-1,-1,1);row=Native950ForgeUi.pathForProduct(1205,false);mat=Native950ForgeUi.materialPath(row[0],false);button(f,mat[0],mat[1],mat[2],1);button(f,row[1],row[2],row[3],1);button(f,163,-1,-1,1);f.run(60);require(f.amount(1205)==1&&balance(f,2349)==2,"Stored bars did not smith: daggers="+f.amount(1205)+" bronze="+balance(f,2349)+" project="+(Native950SmithingProject.of(f.player)==null?"none":Native950SmithingProject.of(f.player).progress()));
  f.object(anvil,1);f.run(3);f.input.walking();button(f,170,-1,-1,1);require(balance(f,2349)==2,"Closed forge withdrew bars");
  reset(f);int box=Native950MiningData.boxes().iterator().next().itemId;f.give(box,1);f.run(2);int option=0;String[] ops=f.player.getInventory().getItem(0).getDefinitions().inventoryOptions;for(int i=0;i<ops.length;i++)if("View metal bank".equalsIgnoreCase(ops[i]))option=i+1;require(option>0,"No ore-box view option");inventory(f,box,option);f.run(2);
  require(flagOpen(f)&&f.player.getInterfaceManager().getInterfaceParentId(487)==(1477<<16|727)&&f.scripts.contains(16589),"Ore box did not open native readonly screen");Native950ItemSetsAcceptance.button(f,487,121,-1,-1,1);require(f.player.getInterfaceManager().getInterfaceParentId(487)==-1,"Metal view did not close");
 }
}
