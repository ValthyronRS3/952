package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.channel.*;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual encrypted backpack/worn Check, native1711/script12199, metadata and stale-source custody. */
public final class Native950InventionCheckUiAcceptance {
    private static int checks,inputs;
    private static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        check(Native950ItemVariables.of(new Item(995)).length==0,"Ordinary item remains cache independent");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("check-invention")){run(f);}return null;}).get(150,TimeUnit.SECONDS);
        System.out.println("PASS native augmented Check1711: "+checks+" checks / "+inputs+" encrypted inputs; XP/perks/ranks/ancient provenance, charge units, inventory/equipment/bank metadata and stale source guards. No rendered-client claim.");System.exit(0);
    }
    private static Item made(int base,double xp){return Native950InventionPerksAcceptance.augmented(base,xp,new int[]{30,3},new int[]{4,2});}
    private static void setup(Native950InventionP2Fixture f,Item item){
        f.player.getActionManager().forceStop();f.player.getControlerManager().forceStop();Native950InventionScreens.closeAll(f.player);f.clearInventory();
        for(int s=0;s<15;s++)f.player.getEquipment().getItems().set(s,null);
        f.player.getInventory().items.set(0,item);f.player.getInventory().refresh();f.run(2);f.reset();
    }
    private static void open(Native950InventionP2Fixture f,Item item){int option=f.option(item.getId(),"Check");check(option>0,"Authored backpack Check");f.item(item.getId(),option);inputs++;}
    private static void run(Native950InventionP2Fixture f)throws Exception{
        f.inventor();Native950InventionDiscovery.discoverAll(f.player);Native950InventionItemVariables.verify();
        Native950FeatureState.put(f.player,8,new Native950ChargePack.Balance(true,123456789012L).encode());
        List<Native950Packets.Packet> packets=new ArrayList<>();
        f.channel.pipeline().addLast("check-audit",new ChannelOutboundHandlerAdapter(){public void write(ChannelHandlerContext c,Object value,ChannelPromise promise)throws Exception{if(value instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)value);super.write(c,value,promise);}});
        Item whip=made(4151,81960.75);setup(f,whip);Native950ItemState before=Native950ItemState.capture(whip);byte[] pack=Native950FeatureState.stored(f.player).get(8);packets.clear();
        open(f,whip);check(Native950InventionCheckUi.isOpen(f.player)&&f.opened(1711),"Encrypted Check opens actual native1711");
        Native950InventionP2Fixture.Script script=f.last(12199);check(script!=null&&script.args.length==4&&script.i(0)==93&&script.i(1)==0&&script.i(2)==Native950InventionCheckUi.selectedDrain(f.player,whip)&&script.i(3)==-1,"Authored four-integer population script");
        check(f.varps.get(5984)==370370367&&f.varps.get(5991)==0,"Charge units and empty combat loadout");
        int[] vars=Native950ItemVariables.of(whip);check(Arrays.equals(vars,new int[]{0,81960,1,30|(4<<15),2,0,3,3|(2<<4)}),"XP/four perk fields exact domain5 packing");
        check(Arrays.equals(last(packets,93).get(0),vars),"Actual full inventory supplies selected metadata before population");
        check(before.equals(Native950ItemState.capture(whip))&&Arrays.equals(pack,Native950FeatureState.stored(f.player).get(8)),"Inspection changes neither item nor charges");
        for(int child:new int[]{13,73,59}){f.button(1711,child,-1,-1,1);inputs++;check(Native950InventionCheckUi.isOpen(f.player),"Local client button stays in owned inspector "+child);}
        f.button(1711,76,-1,-1,2);inputs++;check(Native950InventionCheckUi.isOpen(f.player),"Wrong Close operation ignored");
        f.button(1711,76,-1,-1,1);inputs++;check(!Native950InventionCheckUi.isOpen(f.player),"Authored Close button retires inspector");
        open(f,whip);f.player.getInventory().items.set(0,Native950ItemState.copy(whip));f.run(1);check(!Native950InventionCheckUi.isOpen(f.player),"Equal-state replacement cannot inherit selected view");
        whip=f.player.getInventory().getItem(0);open(f,whip);f.input.walking();check(!Native950InventionCheckUi.isOpen(f.player),"Walking closes owned inspector");
        Item tool=made(6739,1000000);int[][] used=new int[9][2];for(int[] row:used)Arrays.fill(row,-1);
        tool.getInventionData().getGizmos()[1]=new Gizmo(new Perk[]{new Perk(28,6),new Perk(64,4)},used);setup(f,tool);open(f,tool);
        vars=Native950ItemVariables.of(tool);check(vars[1]==1000000&&vars[5]==(28|(64<<15))&&vars[7]==(3|(2<<4)|(6<<8)|(4<<12)|(1<<20)),"Second ancient gizmo fields and maximum XP");
        check(f.last(12199).i(2)==Native950InventionCheckUi.selectedDrain(f.player,tool)&&f.last(12199).i(3)==-1,"Client selects tool mode from authored param5524");
        Native950Containers c=Native950Skilling.containers(f.player);Native950Containers.Snapshot captured=c.inventorySnapshot();int[] original=captured.itemVariables()[0];
        tool.getInventionData().setXp(972440);check(Arrays.equals(original,captured.itemVariables()[0]),"Captured metadata is immutable across later item XP changes");
        f.run(1);check(!Native950InventionCheckUi.isOpen(f.player),"Changed item status retires snapshot instead of showing stale XP");
        packets.clear();f.player.getInventory().refresh(0);f.drain();check(has(packets,ServerPacket.UPDATE_INV_PARTIAL,93),"Sparse inventory refresh preserves native metadata path");
        check(c.deposit(0,tool.getId(),1).moved==1,"Augmented tool deposits with typed state");packets.clear();invoke(f.input,"sendBank");f.drain();
        check(last(packets,95).values().iterator().next()[1]==972440,"Bank publishes augmented XP and all gizmos");
        int bankSlot=-1;for(int i=0;i<f.player.getBank().bankTabs[0].length;i++)if(f.player.getBank().bankTabs[0][i].getId()==tool.getId())bankSlot=i;
        check(c.withdraw(bankSlot,tool.getId(),1).moved==1,"Augmented tool withdraws retaining state");
        check(Arrays.equals(Native950ItemVariables.of(f.player.getInventory().getItem(0)),Native950ItemVariables.of(tool)),"Withdrawal restores exact native fields");
        whip=made(4151,11760);setup(f,whip);f.player.getInventory().items.set(0,null);f.player.getEquipment().getItems().set(3,whip);f.player.getEquipment().refresh(3);f.run(1);f.reset();packets.clear();
        int worn=-1;String[] options=Native950CacheItems.definition(whip.getId()).getEquipmentOptions();for(int i=0;i<options.length;i++)if("Check".equalsIgnoreCase(options[i]))worn=i+1;
        check(worn>0,"Authored worn Check exists");f.button(1462,31,3,whip.getId(),worn);inputs++;
        check(Native950InventionCheckUi.isOpen(f.player)&&f.last(12199).i(0)==94&&f.last(12199).i(1)==3,"Actual worn actor opens exact container94 source");
        check(f.varps.get(5991)==Native950InventionCheckUi.selectedDrain(f.player,whip)&&Arrays.equals(last(packets,94).get(3),Native950ItemVariables.of(whip)),"Combined combat drain plus worn per-item variables");
        f.player.getEquipment().getItems().set(3,null);f.run(1);check(!Native950InventionCheckUi.isOpen(f.player),"Removed equipped source closes");
        Item callback=made(4151,0);setup(f,callback);final Item replacement=made(4151,1);
        f.player.getActionManager().setAction(new Action(){public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 10;}public void stop(Player p){p.getInventory().items.set(0,replacement);}});
        check(!Native950InventionCheckUi.open(f.player,93,0,callback.getId())&&f.player.getInventory().getItem(0)==replacement,"Action cleanup replacement is retained and inspector refused");
        setup(f,made(4151,0));final Item callbackWindow=f.player.getInventory().getItem(0);
        f.player.getActionManager().setAction(new Action(){public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 10;}public void stop(Player p){Native950InventionScreens.openCentral(p,1709,512,334);}});
        check(!Native950InventionCheckUi.open(f.player,93,0,callbackWindow.getId())&&Native950InventionScreens.isOpen(f.player,1709),"Cleanup-created window survives refused inspector");
        setup(f,made(4151,0));final int[] nested={0};
        f.player.getActionManager().setAction(new Action(){public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 10;}public void stop(Player p){if(Native950InventionCheckUi.open(p,93,0,36621))nested[0]++;}});
        check(Native950InventionCheckUi.open(f.player,93,0,36621)&&nested[0]==0,"Nested cleanup cannot re-enter inspector open");
        setup(f,made(4151,0));Item current=f.player.getInventory().getItem(0);open(f,current);
        // Simulate a replacement same-face central owner without invoking normal closeAll.
        java.lang.reflect.Field key=Native950InventionScreens.class.getDeclaredField("KEY");key.setAccessible(true);
        f.player.getTemporaryAttributtes().put(key.get(null),new Native950InventionScreens.Central(1711,f.channel));Native950InventionCheckUi.close(f.player);
        check(Native950InventionScreens.isOpen(f.player,1711),"Stale inspector close preserves replacement same-face owner");Native950InventionScreens.closeAll(f.player);
        setup(f,made(4151,0));Native950FeatureState.put(f.player,8,new byte[]{99});check(!Native950InventionCheckUi.open(f.player,93,0,36621),"Malformed charge custody cannot be displayed as zero");
        Native950FeatureState.put(f.player,8,pack);Item bad=new Item(36621);check(Native950ItemVariables.of(bad).length==0,"Untyped augmented item has no invented XP/perks");
        check(!Native950InventionCheckUi.open(f.player,95,0,36621),"Unsupported container cannot claim inspector");
    }
    private static void invoke(Object target,String name)throws Exception{java.lang.reflect.Method m=target.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(target);}
    private static boolean has(List<Native950Packets.Packet> packets,ServerPacket kind,int container){for(Native950Packets.Packet p:packets)if(p.type()==kind&&(((p.payload()[0]&255)<<8)|(p.payload()[1]&255))==container)return true;return false;}
    private static Map<Integer,int[]> last(List<Native950Packets.Packet> packets,int container)throws Exception{
        Native950Packets.Packet found=null;for(Native950Packets.Packet p:packets)if(p.type()==ServerPacket.UPDATE_INV_FULL&&(((p.payload()[0]&255)<<8)|(p.payload()[1]&255))==container)found=p;
        check(found!=null,"Full native inventory "+container);DataInputStream in=new DataInputStream(new ByteArrayInputStream(found.payload()));in.readUnsignedShort();int flags=in.readUnsignedByte(),count=in.readUnsignedShort();Map<Integer,int[]> rows=new HashMap<>();
        for(int slot=0;slot<count;slot++){int id=(in.readUnsignedByte()<<16)|(in.readUnsignedByte()<<8)|in.readUnsignedByte();int amount=in.readUnsignedByte();if(amount==255)amount=in.readInt();int n=(flags&2)==0?0:in.readUnsignedByte();int[] vars=new int[n*2];for(int i=0;i<n;i++){vars[i*2]=in.readUnsignedShort();vars[i*2+1]=in.readInt();}if(n>0)rows.put(slot,vars);}
        check(in.available()==0,"Exact full-packet reader boundary");return rows;
    }
}
