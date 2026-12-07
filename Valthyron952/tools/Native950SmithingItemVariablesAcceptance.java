package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.channel.*;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Per-instance Smithing tooltip data through real forging, banking and native container packets. */
public final class Native950SmithingItemVariablesAcceptance {
    private static int checks;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        check(Native950ItemVariables.of(new Item(995,1)).length==0,"Ordinary items remain cache independent");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: native Smithing item variables "+checks+" checks");
    }
    private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception {
        Native950ItemVariables.verifyCacheBindings();
        for(Native950SmithingAssets.Row row:Native950SmithingAssets.rows()) {
            Item item=Native950SmithingUnfinished.create(row.id,123);Native950SmithingUnfinished.update(item,123,row.progress/2,true);
            int[] vars=Native950ItemVariables.of(item);
            check(vars.length==6&&vars[0]==1&&vars[2]==2&&vars[4]==3,"Three exact integer variables for "+row.id);
            check(RS3ClientScriptMap.getMap(15095).getIntValue(vars[1]&65535)==row.id,"Actual enum product key "+row.id);
            check(vars[1]>>>16==row.progress/2&&vars[5]==123,"Actual project progress and heat "+row.id);
            check(vars[3]==Math.round(Native950SmithingProject.view(null,item).xpRemaining()*10),"Intrinsic remaining project pool "+row.id);
        }
        check(Native950ItemVariables.of(new Item(47068,1)).length==0,"Unmarked unfinished item publishes no fabricated project");
        check(Native950ItemVariables.of(Native950SmithingUnfinished.create(995,100)).length==0,"Unknown project product fails closed");
        Item malformed=Native950SmithingUnfinished.create(1205,5001);check(Native950ItemVariables.of(malformed).length==0,"Out-of-bound saved heat fails closed");
        Native950SmithingUnfinished.update(malformed,20,Native950Smithing.row(1205).progress+1,false);check(Native950ItemVariables.of(malformed).length==0,"Out-of-bound saved progress fails closed");
        Item folded=new Item(45990,1);check(Native950ItemVariables.of(folded).length==0,"Unmarked folded bar publishes no fabricated state");
        Native950SmithingMasterwork.setCounter(folded,1000);check(Arrays.equals(Native950ItemVariables.of(folded),new int[]{1,1000}),"Fold counter uses native ten-bit field");
        Native950SmithingMasterwork.setCounter(folded,1001);check(Native950ItemVariables.of(folded).length==0,"Completed count cannot remain a partially folded tooltip");
        f.clear();f.level(Skills.SMITHING,99);f.level(Skills.FIREMAKING,99);f.give(2347,1);
        Item project=Native950SmithingUnfinished.create(1205,500);f.player.getInventory().items.set(0,project);f.give(2347,1);
        Item restored=Native950ItemState.decode(Native950ItemState.capture(project).encode()).materialize(47068,1);
        check(Arrays.equals(Native950ItemVariables.of(restored),Native950ItemVariables.of(project)),"Saved charges and UUID rebuild tooltip without a second state store");
        List<Native950Packets.Packet> packets=new ArrayList<>();
        f.channel.pipeline().addLast("smith-variable-audit",new ChannelOutboundHandlerAdapter(){@Override public void write(ChannelHandlerContext ctx,Object msg,ChannelPromise promise)throws Exception{if(msg instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)msg);super.write(ctx,msg,promise);}});
        WorldObject anvil=f.station(11497);packets.clear();f.object(anvil,1);f.run(4);
        check(Native950SmithingUnfinished.progress(project)>0&&Native950SmithingUnfinished.heat(project)<500,"Encrypted anvil Smith advances the actual saved project");
        check(Arrays.equals(last(packets,93).get(0),Native950ItemVariables.of(project)),"Real observed full backpack includes current Smithing state");
        check(has(packets,ServerPacket.UPDATE_INV_PARTIAL,93),"In-place strike also emits actual sparse native metadata");
        f.input.walking();f.run(2);Native950Containers containers=Native950Skilling.containers(f.player);Native950Containers.Snapshot snapshot=containers.inventorySnapshot();int[] old=snapshot.itemVariables()[0];
        Native950SmithingUnfinished.update(project,300,100,false);check(Arrays.equals(old,snapshot.itemVariables()[0]),"Earlier container snapshot cannot see later heat/progress");
        check(containers.deposit(0,47068,1).moved==1,"Exact progressed project deposits");packets.clear();invoke(f.input,"sendInventory");invoke(f.input,"sendBank");f.drain();
        Map<Integer,int[]> bank=last(packets,95);int slot=bank.keySet().iterator().next();check(bank.get(slot)[1]>>>16==100&&bank.get(slot)[5]==300,"Bank packet preserves actual per-item progress/heat");
        check(last(packets,93).isEmpty(),"Empty old slot clears project tooltip");check(containers.withdraw(slot,47068,1).moved==1,"Exact banked project withdraws");
        Item withdrawn=f.player.getInventory().getItem(f.slot(47068));Native950SmithingUnfinished.update(withdrawn,0,Native950Smithing.row(1205).progress-1,false);
        packets.clear();f.object(anvil,1);f.run(4);check(f.amount(1205)==1&&f.amount(47068)==0,"Original completion creates bronze dagger");check(last(packets,93).isEmpty(),"Completed ordinary output clears unfinished metadata");
        f.clear();f.give(2347,1);folded=new Item(45990,1);Native950SmithingMasterwork.setCounter(folded,60);f.player.getInventory().items.set(1,folded);f.run(2);packets.clear();f.object(anvil,1);f.run(4);
        check(Native950SmithingMasterwork.counter(folded)>60,"Actual anvil resumes folding");check(last(packets,93).get(1)[1]==Native950SmithingMasterwork.counter(folded),"Native folding tooltip advances from saved per-item counter");
        f.input.walking();f.run(2);check(containers.deposit(1,45990,1).moved==1,"Partially folded bar banks independently");packets.clear();invoke(f.input,"sendBank");f.drain();
        check(last(packets,95).values().stream().anyMatch(v->v.length==2&&v[1]>60),"Bank custody retains folded-bar item variable");
    }
    private static void invoke(Object o,String name)throws Exception{java.lang.reflect.Method m=o.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(o);}
    private static boolean has(List<Native950Packets.Packet> packets,ServerPacket type,int container){for(Native950Packets.Packet p:packets)if(p.type()==type&&((p.payload()[0]&255)<<8|(p.payload()[1]&255))==container)return true;return false;}
    private static Map<Integer,int[]> last(List<Native950Packets.Packet> packets,int container)throws Exception {
        Native950Packets.Packet selected=null;for(Native950Packets.Packet p:packets)if(p.type()==ServerPacket.UPDATE_INV_FULL&&((p.payload()[0]&255)<<8|(p.payload()[1]&255))==container)selected=p;
        check(selected!=null,"Actual full inventory packet for container "+container);
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(selected.payload()));in.readUnsignedShort();int flags=in.readUnsignedByte(),count=in.readUnsignedShort();Map<Integer,int[]> result=new HashMap<>();
        for(int slot=0;slot<count;slot++){int id=(in.readUnsignedByte()<<16)|(in.readUnsignedByte()<<8)|in.readUnsignedByte();int amount=in.readUnsignedByte();if(amount==255)amount=in.readInt();int n=(flags&2)==0?0:in.readUnsignedByte();int[] row=new int[n*2];for(int i=0;i<n;i++){row[i*2]=in.readUnsignedShort();row[i*2+1]=in.readInt();}if(n>0){check(id>0&&amount>0,"Metadata belongs to a real occupied item");result.put(slot,row);}}
        check(in.available()==0,"Original950 reader consumes exact packet boundary");return result;
    }
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
}
