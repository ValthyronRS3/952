package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.*;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/** Actual-cache, encrypted menu and original Fishing action coverage for shark consume mode. */
public final class Native950FishingOutfitAcceptance {
    static int checks, frames;
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {try(Fixture f=new Fixture()){menus(f);catches(f);perks(f);save(f);}return null;}).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failure");
        System.out.println("PASS: shark consume mode, "+checks+" checks and "+frames+" parsed encrypted frames; no account save/listener");
    }
    static void menus(Fixture f) {
        for(int id:new int[]{34200,34205,34210,34215}) {
            f.clear();f.give(id,1);f.run(2);
            check("Consume options".equals(ItemDefinitions.getItemDefinitions(id).inventoryOptions[3]),"Backpack cache menu "+id);
            check("Consume options".equals(ItemDefinitions.getItemDefinitions(id).getEquipmentOptions()[2]),"Worn cache menu "+id);
            Native950FishingOutfit.select(f.p,false);
            f.button(49,1473,5,f.p.getInventory().items.lookupSlot(id),id);
            check(f.p.getNative950Dialogues().isOpen(1188),"Encrypted backpack consume menu "+id);
            f.response(8);check(Native950FishingOutfit.consumeSelected(f.p),"Consume selection "+id);
            f.button(49,1473,5,f.p.getInventory().items.lookupSlot(id),id);f.response(13);
            check(!Native950FishingOutfit.consumeSelected(f.p),"Catch selection "+id);
            f.clear();f.wear(id);f.run(2);
            f.button(89,1462,31,0,id);
            check(f.p.getNative950Dialogues().isOpen(1188),"Encrypted worn consume menu "+id);
            f.response(8);check(Native950FishingOutfit.consumeSelected(f.p),"Worn selection "+id);
        }
        f.clear();f.give(34215,1);f.run(2);Native950FishingOutfit.select(f.p,false);
        f.button(49,1473,5,0,34215);
        f.p.getInventory().items.set(0,new Item(34215,1));f.response(8);
        check(!Native950FishingOutfit.consumeSelected(f.p),"A replaced same-ID head must invalidate an open dialogue");
        f.clear();f.wear(34215);f.run(2);f.button(89,1462,31,0,34215);
        f.p.getEquipment().getItems().set(0,null);f.response(8);
        check(!Native950FishingOutfit.consumeSelected(f.p),"Removing the selected worn head must invalidate its dialogue");
        System.out.println("PASS: all four head menus, backpack/worn encrypted routes, catch/consume choices and stale identity refusal");
    }
    static void catches(Fixture f) {
        f.clear();f.wear(34200,34201,34202,34203,34204);Native950FishingOutfit.select(f.p,true);
        check(Native950FishingOutfit.consumes(f.p,317),"Complete base shark set consumes");
        for(int id:new int[]{35721,35722,35723,407,401,405,1059,1061,10978,7991,7993,7995})
            check(!Native950FishingOutfit.consumes(f.p,id),"Urchin/junk/trophy excluded "+id);
        f.p.getEquipment().getItems().set(4,new Item(34206,1));
        check(!Native950FishingOutfit.consumes(f.p,317),"Mixed base variants must not consume");
        f.wear(34200,34201,34202,34203,34204);f.give(303,1);f.give(20346,1);
        for(int s=2;s<28;s++)f.p.getInventory().items.set(s,new Item(1511,1));
        f.p.getEquipment().getItems().set(17,new Item(29275,1));Native950DivinationPorter.tick(f.p);
        int charges=Native950DivinationPorter.charges(f.p),count=f.p.getFishCaught();
        Native950ArchaeologyState.Relics relics=new Native950ArchaeologyState.Relics();
        relics.unlocked=1L<<19;relics.loadouts[0][0]=19;Native950ArchaeologyState.storeRelics(f.p,relics);
        f.run(2);double xp=f.p.getSkills().getXp(Skills.FISHING),cooking=f.p.getSkills().getXp(Skills.COOKING);
        check(Native950Fishing.start(f.p,f.npc,1),"Consume mode can fish with a full backpack");
        for(int t=0;t<120&&f.p.getFishCaught()==count;t++)f.run(1);
        f.p.getActionManager().forceStop();
        check(f.p.getFishCaught()>count&&f.p.getSkills().getXp(Skills.FISHING)>xp,"Consumed catch counter and Fishing XP");
        check(f.p.getInventory().getAmountOf(317)==0&&f.p.getInventory().getAmountOf(321)==0,"Consumed catch kept no raw fish");
        check(f.p.getSkills().getXp(Skills.COOKING)>cooking&&f.p.getInventory().getAmountOf(315)==0,"Bait and Switch still pays Cooking XP without a cooked item");
        check(f.p.getInventory().getAmountOf(20347)==1&&f.p.getInventory().getItem(1).getCharges()>0,"Consumed fish still fill a Fishing urn");
        check(Native950DivinationPorter.charges(f.p)==charges&&f.p.getBank().getItem(317)==null&&f.p.getBank().getItem(321)==null,"Consume bypasses porter and retains charges");
        Native950FishingOutfit.select(f.p,false);f.p.resetMasks();
        check(!Native950Fishing.start(f.p,f.npc,1),"Catch mode still refuses a full bag");
        Native950FishingOutfit.select(f.p,true);f.wear(34215,34216,34217,34218,34219);
        Native950FishingTables.Catch fish=Native950FishingTables.fish("SHRIMPS");
        xp=f.p.getSkills().getXp(Skills.FISHING);count=f.p.getFishCaught();
        check(Native950Fishing.awardFuryCatch(f.p,fish,0),"Fury duplicate is consumed even with a full bag");
        check(f.p.getSkills().getXp(Skills.FISHING)>xp&&f.p.getFishCaught()==count+1&&f.p.getInventory().getAmountOf(317)==0,"Consumed Fury duplicate grants XP without item");
        f.clear();f.wear(34200,34201,34202,34203,34204);f.give(307,1);f.give(313,1);f.run(2);
        count=f.p.getFishCaught();check(Native950Fishing.start(f.p,f.npc,3),"Baited consume catch starts");
        for(int t=0;t<120&&f.p.getFishCaught()==count;t++)f.run(1);
        f.p.getActionManager().forceStop();
        check(f.p.getFishCaught()>count&&f.p.getInventory().getAmountOf(313)==0,"Consume mode still spends bait");
        check(f.p.getInventory().getAmountOf(327)==0&&f.p.getInventory().getAmountOf(345)==0,"Baited fish consumed");
        System.out.println("PASS: full-bag consume/catch, matching set gate, bait, urns, porter bypass, Fury duplicates and Bait and Switch");
    }
    static void perks(Fixture f) {
        f.clear();f.wear();
        Native950ChargePack.close(f.p);Native950FeatureState.put(f.p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        Item rod=Native950InventionPerksAcceptance.augmented(42276,0,new int[]{Native950InventionPerks.FURNACE,4});
        f.p.getEquipment().getItems().set(3,rod);f.give(383,1);
        Native950InventionToolPerks.random=new Native950InventionPerksAcceptance.Always();
        double before=rod.getInventionData().getXp();
        check(Native950InventionToolPerks.fishingXp(f.p,383,110,true)==220,"Furnace boosts a shark-consumed catch");
        check(f.p.getInventory().getAmountOf(383)==1&&rod.getInventionData().getXp()>before,"Consumed Furnace keeps earlier fish and awards tool XP");
        Native950InventionToolPerks.random=null;
        double cooking=f.p.getSkills().getXp(Skills.COOKING);
        Native950ArchaeologyRelicEffects.baitAndSwitch(f.p,383,true);
        check(f.p.getInventory().getAmountOf(383)==1&&f.p.getInventory().getAmountOf(385)==0&&f.p.getSkills().getXp(Skills.COOKING)>cooking,
                "Consumed Bait and Switch keeps earlier fish while granting Cooking XP");
    }
    static void save(Fixture f) throws Exception {
        Native950FishingOutfit.select(f.p,true);Native950FeatureState.put(f.p,65000,new byte[]{1,2});
        ByteArrayOutputStream out=new ByteArrayOutputStream();Native950FeatureState.capture(f.p).encode(new DataOutputStream(out));
        Native950FishingOutfit.select(f.p,false);
        Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(out.toByteArray()))).restore(f.p);
        check(Native950FishingOutfit.consumeSelected(f.p),"Saved consume preference restored");
        f.p.reset(true);f.drain();check(Native950FishingOutfit.consumeSelected(f.p),"Preference persists through death");
        check(java.util.Arrays.equals(new byte[]{1,2},Native950FeatureState.stored(f.p).get(65000)),"Unrelated save field retained");
        for(byte[] bad:new byte[][]{new byte[0],{1,2},{2,1},{1,1,1}}) {
            Native950FeatureState.put(f.p,Native950FishingOutfit.TAG,bad);
            check(!Native950FishingOutfit.consumeSelected(f.p),"Unknown/corrupt preference never destroys catches");
            check(java.util.Arrays.equals(bad,Native950FeatureState.capture(f.p).get(Native950FishingOutfit.TAG)),"Unknown preference remains opaque");
        }
    }
    static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}

    static final class Fixture implements AutoCloseable {
        final int[] in={9,5,0,8},out={59,55,50,58};
        final Native950Isaac client=new Native950Isaac(in),cipher=new Native950Isaac(out);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(in),new Native950Isaac(out),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);
        final Player p;final Native950Interactions input;final NPC npc;
        final java.util.List<String> messages=new java.util.ArrayList<String>();
        Fixture(){
            p=Player.createNative950("shark-eat",new WorldTile(3217,3258,0),channel);p.setActive(true);p.setRunning(true);Native950World.installVarpSink(p);
            World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            Native950Content.EquipmentUi equipment=new Native950Content.EquipmentUi(1462,31,94,Collections.emptyList());
            input=new Native950Interactions(p,channel,new Native950Content(catalog,bank,null,equipment,new Native950Appearance(new int[]{0,0,0,0,0,0,0,0,0,0,0,0,1,1,0,0,0,1,0})),null,null);
            for(int s=0;s<28;s++)p.getInventory().items.set(s,null);input.bootstrap();
            for(int skill:new int[]{Skills.FISHING,Skills.COOKING,Skills.INVENTION,Skills.CRAFTING,Skills.SMITHING,Skills.DIVINATION}) {
                int level=skill==Skills.INVENTION?120:99;p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,level));p.getSkills().setLevelWithoutRefresh(skill,level);
            }
            Native950InventionDiscovery.discoverAll(p);
            npc=NPC.createNative950(327,p.transform(1,0,0),1);World.addNative950Npc(npc);World.updateEntityRegion(npc);run(2);
        }
        void clear(){input.walking();p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.resetMasks();for(int s=0;s<28;s++)p.getInventory().items.set(s,null);run(2);}
        void wear(int... ids){for(int s=0;s<p.getEquipment().getItems().getSize();s++)p.getEquipment().getItems().set(s,null);for(int id:ids)p.getEquipment().getItems().set(ItemDefinitions.getItemDefinitions(id).getEquipSlot(),new Item(id,1));}
        void give(int id,int amount){check(Native950Skilling.giveItem(p,id,amount),"Fixture give "+id);}
        void run(int count){for(int t=0;t<count;t++){input.beginTick();p.processEntity();p.processEntityUpdate();input.afterMovement();channel.write(Native950Packets.tickEnd());drain();p.resetMasks();}}
        void button(int opcode,int face,int component,int slot,int id){int hash=(face<<16)|component;ByteBuf b=Unpooled.buffer(10);b.writeByte((opcode+client.getAsInt())&255);b.writeMedium(id);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);send(b);}
        void response(int component){ByteBuf b=Unpooled.buffer(7);b.writeByte((101+client.getAsInt())&255);b.writeInt((1188<<16)|component);b.writeByte(255);b.writeByte(127);send(b);}
        void send(ByteBuf b){channel.writeInbound(b);channel.runPendingTasks();check(transport.drainActions(input::handle)==1,"Encrypted action dispatch");drain();}
        void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try{
            check(message instanceof ByteBuf,"Expected encrypted bytes");ByteBuf b=(ByteBuf)message;
            while(b.isReadable()){int opcode=(b.readUnsignedByte()-cipher.getAsInt())&255;if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-cipher.getAsInt())&255);
                ServerPacket kind=null;for(ServerPacket row:ServerPacket.values())if(row.opcode()==opcode){kind=row;break;}check(kind!=null,"Known output opcode");
                int n=kind.size();if(n==-1)n=b.readUnsignedByte();else if(n==-2)n=b.readUnsignedShort();check(n>=0&&n<=b.readableBytes(),"Bounded frame");if(kind==ServerPacket.MESSAGE_GAME){byte[] raw=new byte[n];b.getBytes(b.readerIndex(),raw);messages.add(new String(raw,java.nio.charset.StandardCharsets.ISO_8859_1));}b.skipBytes(n);frames++;}
        }finally{ReferenceCountUtil.release(message);}channel.checkException();check(channel.isActive()&&transport.terminalFailure()==null,"Healthy transport");}
        public void close(){p.getActionManager().forceStop();input.close();World.removeNative950Npc(npc);World.removeNative950Player(p);channel.finishAndReleaseAll();}
    }
}
