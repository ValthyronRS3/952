package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** The authored tooltip readers, real encrypted Fill inputs and both native inventory packet layouts. */
public final class Native950CraftingGemTooltipAcceptance {
    private static int checks, inputs;
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        check(Native950ItemVariables.of(new Item(18338)).length==0,"Context-free bag does not invent shared counts");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: native gem hover grids "+checks+" checks, "+inputs+" encrypted inputs");
    }
    private static void run() throws Exception {
        Native950CraftingGemTooltip.verify();
        Native950QuestTestFixture f=new Native950QuestTestFixture("gem-hover",new WorldTile(3217,3258,0));
        try {
            f.give(18338,1);int slot=f.slot(18338);
            int[] noted={1624,1622,1620,1618};
            for(int i=0;i<4;i++)f.give(noted[i],(i+1)*10);
            f.run(2);f.frames.clear();f.itemOption(slot,1);f.run(2);
            int packed=10|(20<<8)|(30<<16)|(40<<24);
            check(Native950CraftingGemTooltip.packed(f.player)==packed,"Encrypted Fill packs sapphire/emerald/ruby/diamond in the actual reader order");
            assertVariables(last(f,ServerPacket.UPDATE_INV_FULL,93).get(slot),packed,"Observed full backpack carries all four native counts");
            check(Native950ItemState.capture(f.player.getInventory().getItem(slot)).isEmpty(),"Hover publication does not add charges or UUID to shared-storage bag");
            Native950Containers c=Native950Skilling.containers(f.player);
            Native950Containers.Snapshot before=c.inventorySnapshot(),copy=before.detachedCopy();
            Native950CraftingGemBags.State state=Native950CraftingGemBags.state(f.player);state.regular[0]=9;Native950CraftingGemBags.save(f.player,state);
            check(!before.same(c.inventorySnapshot()),"Storage-only change invalidates observed inventory snapshot");
            assertVariables(before.itemVariables()[slot],packed,"Captured snapshot remains immutable after shared stock changes");
            assertVariables(copy.itemVariables()[slot],packed,"Detached snapshot retains its captured counts");
            f.frames.clear();f.run(1);packed--;
            assertVariables(last(f,ServerPacket.UPDATE_INV_FULL,93).get(slot),packed,"Next ordinary tick publishes storage-only update");
            f.frames.clear();f.player.getInventory().refresh(slot);f.drain();
            assertVariables(last(f,ServerPacket.UPDATE_INV_PARTIAL,93).get(slot),packed,"Sparse inventory refresh includes owner-aware counts");
            f.frames.clear();f.player.getPackets().sendItems(93,f.player.getInventory().items);f.drain();
            assertVariables(last(f,ServerPacket.UPDATE_INV_FULL,93).get(slot),packed,"Dispatcher full update includes owner-aware counts");
            check(c.deposit(slot,18338,1).moved==1,"Filled ordinary bag deposits without changing shared stock");
            f.run(1);
            int bankSlot=find(c.bankSnapshot(),18338);Native950Containers.Snapshot bank=c.bankSnapshot();
            assertVariables(bank.itemVariables()[bankSlot],packed,"Bank snapshot captures same counts");
            f.frames.clear();f.player.getPackets().sendItems(95,f.player.getBank().bankTabs[0]);f.drain();
            assertVariables(last(f,ServerPacket.UPDATE_INV_FULL,95).get(bankSlot),packed,"Bank full native packet retains bag contents");
            f.frames.clear();f.player.getPackets().sendUpdateItems(95,f.player.getBank().bankTabs[0],bankSlot);f.drain();
            assertVariables(last(f,ServerPacket.UPDATE_INV_PARTIAL,95).get(bankSlot),packed,"Bank sparse native packet retains bag contents");
            check(c.withdraw(bankSlot,18338,1).moved==1,"Bag withdraws without lost contents");
            f.frames.clear();f.run(1);slot=f.slot(18338);
            assertVariables(last(f,ServerPacket.UPDATE_INV_FULL,93).get(slot),packed,"Withdrawn bag retains native packed contents");
            f.frames.clear();f.player.getPackets().sendItems(139,new Item[]{new Item(18338)});f.drain();
            check(last(f,ServerPacket.UPDATE_INV_FULL,139).isEmpty(),"Shop or preview container cannot borrow player's shared stocks");
            Item forged=new Item(18338);forged.setCharges(1);
            check(Native950ItemVariables.of(f.player,forged).length==0,"Nonordinary bag metadata is not repurposed");
            check(Native950ItemVariables.of(f.player,new Item(18338,2)).length==0,"Impossible stacked bags do not receive slot fields");
            state=new Native950CraftingGemBags.State();state.regular[3]=100;Native950CraftingGemBags.save(f.player,state);
            assertVariables(c.inventorySnapshot().itemVariables()[slot],100<<24,"Maximum diamond count fits the native 31-bit reader");

            f.give(31455,1);for(int i=0;i<8;i++)f.give(Native950CraftingPerks.GEMS[i]+1,i+1);
            f.run(2);f.itemOption(f.slot(31455),1);f.run(2);
            state=Native950CraftingGemBags.state(f.player);
            for(int i=0;i<8;i++){check(state.upgraded[i]==i+1,"Real upgraded Fill stores correct gem "+i);check(bit(f,Native950CraftingGemTooltip.UPGRADED[i])==i+1,"Upgraded native reader shows exact gem "+i);}
            Native950CraftingPerks.State measure=new Native950CraftingPerks.State();
            measure.stacks=6;measure.expiry=System.currentTimeMillis()+300000;
            for(int i=0;i<8;i++)measure.gems[i]=90+i;
            Native950CraftingPerks.save(f.player,measure);
            Native950ArchaeologyUi.varbit(f.player,Native950CraftingPerks.STACK_VARBIT,6);
            // Preserve siblings outside the shared measure count fields in two partially-used parents.
            Native950ArchaeologyUi.varp(f.player,9580,(f.player.getVarsManager().getValue(9580)&~31)|21);
            Native950ArchaeologyUi.varp(f.player,13474,f.player.getVarsManager().getValue(13474)|0x40000000);
            f.run(1);
            for(int i=0;i<8;i++)check(bit(f,Native950CraftingGemTooltip.MEASURE[i])==90+i,"Measure native reader shows separate gem "+i);
            check(bit(f,Native950CraftingPerks.STACK_VARBIT)==6,"Gem publication preserves actual Artificer buff stacks");
            check((f.player.getVarsManager().getValue(9580)&31)==21&&(f.player.getVarsManager().getValue(13474)&0x40000000)!=0,"Gem publication preserves unrelated parent bits");
            f.frames.clear();f.run(2);check(gemVarps(f)==0,"Unchanged stocks do not repeat gem-grid packets");
            try(Native950QuestTestFixture other=new Native950QuestTestFixture("gem-other",new WorldTile(3218,3258,0),2)){
                other.give(18338,1);other.run(1);
                assertVariables(last(other,ServerPacket.UPDATE_INV_FULL,93).get(other.slot(18338)),0,"Another player's bag has no borrowed regular counts");
                for(int id:Native950CraftingGemTooltip.UPGRADED)check(bit(other,id)==0,"Another player has no upgraded stock "+id);
                for(int id:Native950CraftingGemTooltip.MEASURE)check(bit(other,id)==0,"Another player has no measure stock "+id);
            }
            inputs+=f.inputs;f=f.relog("gem-relog");f.run(2);
            check(Native950CraftingGemBags.state(f.player).regular[3]==100,"Real save/relog preserves regular custody");
            f.player.getPackets().sendItems(93,f.player.getInventory().items);f.drain();
            assertVariables(last(f,ServerPacket.UPDATE_INV_FULL,93).get(f.slot(18338)),100<<24,"New channel republishes saved regular counts");
            for(int i=0;i<8;i++){check(bit(f,Native950CraftingGemTooltip.UPGRADED[i])==i+1,"Relog restores upgraded native grid "+i);check(bit(f,Native950CraftingGemTooltip.MEASURE[i])==90+i,"Relog restores measure native grid "+i);}
            byte[] invalid={2};Native950FeatureState.put(f.player,191,invalid);Native950FeatureState.put(f.player,188,invalid);f.run(1);
            for(int id:Native950CraftingGemTooltip.UPGRADED)check(bit(f,id)==0,"Malformed upgraded custody clears stale display "+id);
            for(int id:Native950CraftingGemTooltip.MEASURE)check(bit(f,id)==0,"Malformed measure custody clears stale display "+id);
            check(Arrays.equals(invalid,Native950FeatureState.stored(f.player).get(191))&&Arrays.equals(invalid,Native950FeatureState.stored(f.player).get(188)),"Read-only tooltip never repairs or overwrites malformed custody");
            assertVariables(c=Native950Skilling.containers(f.player),f.slot(18338),0,"Malformed regular custody clears prior slot fields");
            Native950FeatureState.put(f.player,191,null);Native950FeatureState.put(f.player,188,null);
            f.frames.clear();f.player.getInventory().items.set(f.slot(18338),new Item(995));f.run(1);
            check(last(f,ServerPacket.UPDATE_INV_FULL,93).isEmpty(),"Ordinary replacement clears old regular-bag metadata");
        } finally {inputs+=f.inputs;f.close();}
    }
    private static int gemVarps(Native950QuestTestFixture f){int count=0;Set<Integer> parents=new HashSet<>();for(int[] a:new int[][]{Native950CraftingGemTooltip.UPGRADED,Native950CraftingGemTooltip.MEASURE})for(int id:a)parents.add(VarBitDefinitions.getClientVarpBitDefinitions(id).baseVar);for(Native950QuestTestFixture.Frame frame:f.frames)if(frame.kind==ServerPacket.VARP_LARGE){byte[] b=frame.body;int id=((b[0]-128)&255)|((b[1]&255)<<8);if(parents.contains(id))count++;}return count;}
    private static int bit(Native950QuestTestFixture f,int id){VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(id);Integer value=f.varps.get(d.baseVar);check(value!=null,"Native wire published parent for reader "+id);return (value>>>d.startBit)&(int)((1L<<(d.endBit-d.startBit+1))-1);}
    private static int find(Native950Containers.Snapshot snapshot,int id){for(int i=0;i<snapshot.ids.length;i++)if(snapshot.ids[i]==id)return i;throw new AssertionError("Missing bank item "+id);}
    private static void assertVariables(Native950Containers c,int slot,int packed,String why){assertVariables(c.inventorySnapshot().itemVariables()[slot],packed,why);}
    private static void assertVariables(int[] row,int packed,String why){check(Arrays.equals(row,new int[]{0,packed}),why);}
    private static Map<Integer,int[]> last(Native950QuestTestFixture f,ServerPacket kind,int container)throws Exception{
        Native950QuestTestFixture.Frame selected=null;for(Native950QuestTestFixture.Frame frame:f.frames)if(frame.kind==kind&&((frame.body[0]&255)<<8|(frame.body[1]&255))==container)selected=frame;
        check(selected!=null,"Actual "+kind+" packet for container "+container);
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(selected.body));in.readUnsignedShort();int flags=in.readUnsignedByte(),count=kind==ServerPacket.UPDATE_INV_FULL?in.readUnsignedShort():-1;Map<Integer,int[]> result=new HashMap<>();int ordinal=0;
        while(count>=0?ordinal<count:in.available()>0){int slot=ordinal++;if(count<0){slot=in.readUnsignedByte();if(slot>=128)slot=((slot-128)<<8)|in.readUnsignedByte();}int id=(in.readUnsignedByte()<<16)|(in.readUnsignedByte()<<8)|in.readUnsignedByte();if(count<0&&id==0)continue;int amount=in.readUnsignedByte();if(amount==255)amount=in.readInt();int n=(flags&2)==0?0:in.readUnsignedByte();int[] row=new int[n*2];for(int i=0;i<n;i++){row[2*i]=in.readUnsignedShort();row[2*i+1]=in.readInt();}if(n>0){check(id>0&&amount>0,"Metadata belongs to occupied item slot");result.put(slot,row);}}
        check(in.available()==0,"Native inventory decoder consumes exact frame boundary");return result;
    }
    private static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
}
