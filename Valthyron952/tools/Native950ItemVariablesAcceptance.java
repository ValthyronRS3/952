package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.channel.*;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Native cache semantics, immutable custody and actual encrypted skill/container publication. */
public final class Native950ItemVariablesAcceptance {
 private static int checks;
 public static void main(String[]args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  check(Native950ItemVariables.of(new Item(995,1)).length==0,"Ordinary container is cache-independent");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950ItemVariables.verifyCacheBindings();
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: native per-item variables "+checks+" checks");
 }
 private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception{
  List<Native950Packets.Packet> packets=new ArrayList<>();
  f.channel.pipeline().addLast("item-variable-audit",new ChannelOutboundHandlerAdapter(){@Override public void write(ChannelHandlerContext ctx,Object msg,ChannelPromise promise)throws Exception{
   if(msg instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)msg);super.write(ctx,msg,promise);
  }});
  for(Native950FletchingProjects.Row row:Native950FletchingProjects.all()){
   Item item=Native950FletchingUnfinished.create(row.product);Native950FletchingUnfinished.progress(item,row.progress/2);
   int[] vars=Native950ItemVariables.of(item);check(vars.length==4,"Fletching two integer variables");
   check(RS3ClientScriptMap.getMap(6535).getIntValue(vars[1]&65535)==row.product,"Native enum identifies actual project "+row.product);
   check(vars[1]>>>16==row.progress/2&&vars[3]==Math.round(row.xp*5),"Fletching progress and remaining base XP "+row.product);
  }
  for(Native950Tailoring.Product product:Native950Tailoring.products().values()){
   Item item=new Item(product.adornment?product.unfinished:product.draft,1);item.setCharges(Native950Tailoring.pack(product.id,2,40));item.generateUUID();
   int[] vars=Native950ItemVariables.of(item);check(vars.length==6,"Tailoring three integer variables");
   check(RS3ClientScriptMap.getMap(8465).getIntValue(vars[1]&65535)==product.id,"Tailoring enum identifies product "+product.id);
   check(vars[1]>>>16==40&&vars[5]==2,"Tailoring progress and miscuts "+product.id);
   item.setId(product.adornment?Native950Tailoring.DAMAGED_ADORNMENT:Native950Tailoring.DAMAGED_DRAFT);
   check(Native950ItemVariables.of(item).length==6,"Damaged piece keeps typed state");
   Item restored=Native950ItemState.decode(Native950ItemState.capture(item).encode()).materialize(item.getId(),1);
   check(Arrays.equals(Native950ItemVariables.of(item),Native950ItemVariables.of(restored)),"Saved item rebuilds exact tooltip fields");
  }
  check(Native950ItemVariables.of(new Item(58111,1)).length==0,"Untyped unfinished Fletching has no invented metadata");
  Item wrong=new Item(59006,1);wrong.setCharges(Native950Tailoring.pack(59014,1,601));
  check(Native950ItemVariables.of(wrong).length==0,"Out-of-range Tailoring state has no invented metadata");
  f.clear();f.level(Skills.FLETCHING,100);
  Item project=Native950FletchingUnfinished.create(58066);f.player.getInventory().items.set(0,project);f.run(2);packets.clear();
  f.button(58111,1);f.run(4);
  check(Native950FletchingUnfinished.progress(project)==20,"Encrypted Fletch performs real four-tick action");
  Map<Integer,int[]> backpack=last(packets,93);check((backpack.get(0)[1]>>>16)==20,"Observed backpack publishes changed item progress");
  check(has(packets,ServerPacket.UPDATE_INV_PARTIAL,93),"Legacy Inventory.refresh sends actual native partial metadata");
  f.input.walking();f.run(2);Native950Containers containers=Native950Skilling.containers(f.player);
  Native950Containers.Snapshot captured=containers.inventorySnapshot();int[] before=captured.itemVariables()[0];
  Native950FletchingUnfinished.progress(project,60);check(Arrays.equals(before,captured.itemVariables()[0]),"Wire snapshot cannot borrow later live item progress");
  check(containers.deposit(0,58111,1).moved==1,"Exact progressed item deposits into bank");
  packets.clear();invoke(f.input,"sendInventory");invoke(f.input,"sendBank");f.drain();
  Map<Integer,int[]> bank=last(packets,95);int bankSlot=bank.keySet().iterator().next();
  check(bank.get(bankSlot)[1]>>>16==60,"Bank full update retains per-item progress");
  check(!last(packets,93).containsKey(0),"Empty inventory slot clears old metadata");
  check(containers.withdraw(bankSlot,58111,1).moved==1,"Progressed item withdraws from bank");
  packets.clear();invoke(f.input,"sendInventory");f.drain();
  check(last(packets,93).get(0)[1]>>>16==60,"Withdrawn item rebuilds same native tooltip");
  f.player.getInventory().items.set(0,new Item(995,1));packets.clear();f.run(1);
  check(last(packets,93).isEmpty(),"Ordinary replacement clears variables even when flag2 is absent");
  f.clear();Item draft=new Item(59006,1);draft.setCharges(Native950Tailoring.pack(59014,2,40));draft.generateUUID();f.player.getInventory().items.set(0,draft);
  packets.clear();f.run(1);int[] vars=last(packets,93).get(0);
  check(vars[1]>>>16==40&&vars[5]==2,"Live Tailoring progress and miscuts publish through real router");
  f.player.getInventory().refresh(0);f.drain();check(has(packets,ServerPacket.UPDATE_INV_PARTIAL,93),"Tailoring sparse refresh retains typed state");
 }
 private static void invoke(Object o,String name)throws Exception{java.lang.reflect.Method m=o.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(o);}
 private static boolean has(List<Native950Packets.Packet> packets,ServerPacket type,int container){for(Native950Packets.Packet p:packets)if(p.type()==type&&((p.payload()[0]&255)<<8|(p.payload()[1]&255))==container)return true;return false;}
 private static Map<Integer,int[]> last(List<Native950Packets.Packet> packets,int container)throws Exception{
  Native950Packets.Packet selected=null;for(Native950Packets.Packet p:packets)if(p.type()==ServerPacket.UPDATE_INV_FULL&&((p.payload()[0]&255)<<8|(p.payload()[1]&255))==container)selected=p;
  check(selected!=null,"Actual full inventory packet for container "+container);
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(selected.payload()));in.readUnsignedShort();int flags=in.readUnsignedByte(),count=in.readUnsignedShort();Map<Integer,int[]> result=new HashMap<>();
  for(int slot=0;slot<count;slot++){
   int id=(in.readUnsignedByte()<<16)|(in.readUnsignedByte()<<8)|in.readUnsignedByte();int amount=in.readUnsignedByte();if(amount==255)amount=in.readInt();
   int n=(flags&2)==0?0:in.readUnsignedByte();int[] row=new int[n*2];for(int i=0;i<n;i++){row[i*2]=in.readUnsignedShort();row[i*2+1]=in.readInt();}
   if(n>0){check(id>0&&amount>0,"No metadata for empty or placeholder row");result.put(slot,row);}
  }
  check(in.available()==0,"Original950 full reader consumes exact packet boundary");return result;
 }
 private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
}
