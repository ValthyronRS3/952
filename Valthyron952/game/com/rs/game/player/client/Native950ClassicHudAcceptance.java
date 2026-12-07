package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Actual-cache, encrypted-button regression for the previously empty permanent quest/familiar tabs. */
public final class Native950ClassicHudAcceptance {
    private static int checks;
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(90,TimeUnit.SECONDS);
        System.out.println("PASS classic HUD: "+checks+" actual-cache checks, permanent quests, management return, truthful familiar state, controls, cargo and stale-input guards; pixels require live client verification.");
    }
    private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception{
        require(f.player.getInterfaceManager().getInterfaceParentId(1783)==hash(1477,377),"Quest list missing from HUD");
        require(f.player.getInterfaceManager().getInterfaceParentId(662)==hash(1477,126),"Familiar content missing from HUD");
        require(f.player.getVarsManager().getValue(1297)==0,"HUD initialization granted quest points");
        require(f.player.getVarsManager().getBitValue(316)==1&&f.player.getVarsManager().getBitValue(318)==0,"Initial filters hide quest catalogue");
        int[] questBefore=Native950QuestProgress.snapshot(f.player);
        java.lang.reflect.Field settingsField=Native950Interactions.class.getDeclaredField("settings");settingsField.setAccessible(true);
        Native950Settings settings=(Native950Settings)settingsField.get(f.input);
        f.nativeButton(1477,9,-1,-1);require(settings.isOpen(),"Settings fixture did not open");
        f.player.lock();f.nativeButton(1783,18,1,-1);
        require(f.player.getInterfaceManager().getInterfaceParentId(1783)==hash(1477,377)&&settings.isOpen(),"Locked HUD quest click replaced Settings");
        f.player.unlock();f.player.setHitpoints(0);f.nativeButton(1783,18,1,-1);
        require(f.player.getInterfaceManager().getInterfaceParentId(1783)==hash(1477,377),"Dead HUD quest click mounted management");
        f.player.setHitpoints(f.player.getMaxHitpoints());
        if(!settings.isOpen())f.nativeButton(1477,9,-1,-1);
        f.nativeButton(1783,18,1,-1);
        require(!settings.isOpen(),"HUD quest overview left Settings owner active");
        require(f.player.getInterfaceManager().getInterfaceParentId(1783)==hash(1448,3),"HUD selection did not move quest list into management");
        require(f.player.getVarsManager().getValue(3936)==1,"HUD selection did not open chosen quest");
        require(f.player.getInterfaceManager().getInterfaceParentId(1500)==hash(1448,5),"Quest overview absent after HUD selection");
        f.nativeButton(1477,718,1,-1);
        require(f.player.getInterfaceManager().getInterfaceParentId(1783)==hash(1477,377),"Closing management did not restore quest HUD");
        require(f.player.getInterfaceManager().getInterfaceParentId(1500)==-1,"Quest overview leaked after close");
        require(Arrays.equals(questBefore,Native950QuestProgress.snapshot(f.player)),"Browsing quest HUD changed progress");
        int selected=f.player.getVarsManager().getValue(3936);f.nativeButton(1783,18,2,1511);
        require(f.player.getVarsManager().getValue(3936)==selected,"Forged HUD quest item selected a quest");
        f.nativeButton(1783,11,-1,-1);require(f.player.getVarsManager().getBitValue(318)==1,"HUD completed filter ignored");
        f.nativeButton(1783,11,-1,-1);
        f.nativeButton(1783,32,-1,-1);f.nativeButton(662,54,-1,-1);f.nativeButton(1477,897,5,-1);
        require(f.player.getVarsManager().getBitValue(315)==0,"Quest HUD stole another service's shared dropdown row");

        List<Native950Packets.Packet> packets=new ArrayList<>();
        f.channel.pipeline().addLast("classic-capture",new io.netty.channel.ChannelOutboundHandlerAdapter(){
            @Override public void write(io.netty.channel.ChannelHandlerContext ctx,Object msg,io.netty.channel.ChannelPromise promise){if(msg instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)msg);ctx.write(msg,promise);}
        });
        Native950ClassicHud.bootstrap(f.player);f.drain();
        require(has(packets,Native950Packets.interfaceText(662,58,"No familiar summoned")),"Empty Familiar tab is blank");
        require(f.player.getVarsManager().getValue(1831)==-1&&f.player.getVarsManager().getValue(1784)==-1,"Empty tab shows a fabricated companion");
        for(int[] value:new int[][]{{1831,-1},{1784,-1},{1787,60},{4824,-1}})
            require(has(packets,Native950Packets.varp(value[0],value[1])),"Native familiar varp packet missing on mount: "+value[0]);
        for(int id:new int[]{6055,6054,19034,27403,25412,6051,28629})
            require(has(packets,Native950Packets.varbitLarge(id,0)),"Native familiar reset varbit packet missing on mount: "+id);
        packets.clear();Native950ClassicHud.tick(f.player);f.drain();require(packets.isEmpty(),"Idle familiar tab republished unchanged state");
        for(int[] bit:new int[][]{{6055,1786,7,15},{6054,1786,6,6},{19034,5194,0,15},{27403,5194,16,31},{25412,4823,0,8}}){
            VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(bit[0]);
            require(d.baseVar==bit[1]&&d.startBit==bit[2]&&d.endBit==bit[3],"Changed familiar varbit "+bit[0]);
        }
        f.level(Skills.SUMMONING,99);Native950Familiars.Profile wolf=Native950Familiars.profile(12047);
        f.player.getInventory().items.set(0,new Item(12047));f.player.getInventory().items.set(1,new Item(12047));
        require(Native950Familiars.summon(f.player,0,wolf)==null,"Cannot summon test familiar");
        try{
            NPC npc=Native950Familiars.activeNpc(f.player);packets.clear();Native950ClassicHud.tick(f.player);f.drain();
            require(f.player.getVarsManager().getValue(1831)==12047&&f.player.getVarsManager().getValue(1784)==wolf.npcId,"Wrong familiar identity published");
            require(has(packets,Native950Packets.varp(1831,12047))&&has(packets,Native950Packets.varp(1784,wolf.npcId)),"Native familiar identity did not reach packet stream");
            require(has(packets,Native950Packets.varp(4824,12425)),"Spirit wolf Howl scroll packet was dropped by legacy facade");
            require(has(packets,Native950Packets.varbitLarge(6051,Native950FamiliarSpecials.cost(12425))),"Familiar special cost packet missing");
            require(f.player.getVarsManager().getValue(1787)==60,"Wrong familiar special resource published");
            require(f.player.getVarsManager().getBitValue(6055)==16&&f.player.getVarsManager().getBitValue(6054)==0,"Wrong familiar lifetime unit");
            require(f.player.getVarsManager().getBitValue(19034)==npc.getHitpoints()*10&&f.player.getVarsManager().getBitValue(27403)==npc.getMaxHitpoints()*10,"Familiar HUD health is not actual NPC life points");
            require(f.player.getVarsManager().getBitValue(27403)==1100,"Spirit wolf HUD must show its1100 life points, not engine hitpoints");
            require(has(packets,Native950Packets.varbitLarge(6055,16))&&has(packets,Native950Packets.varbitLarge(27403,1100))
                &&has(packets,Native950Packets.varbitLarge(19034,1100)),"Native initial timer/health packets missing");
            require(has(packets,Native950Packets.interfaceText(662,58,wolf.name)),"Familiar name was not populated");
            f.player.getInventory().items.set(2,new Item(12425,5));packets.clear();f.nativeButton(662,78,-1,-1);f.drain();
            require(Native950FamiliarScrollStore.stored(f.player)==5&&has(packets,Native950Packets.varbitLarge(25412,5)),"Stored familiar scrolls did not reach native packet stream");
            packets.clear();button(f,662,78,-1,-1,2);
            require(Native950FamiliarScrollStore.stored(f.player)==0&&has(packets,Native950Packets.varbitLarge(25412,0)),"Taking familiar scrolls did not clear native counter");
            require(Native950Skilling.exchange(f.player,new Item[]{new Item(12425,5)},new Item[0]),"Could not clear returned test scrolls");
            packets.clear();int hp=Math.max(1,npc.getHitpoints()/2);npc.setHitpoints(hp);Native950ClassicHud.tick(f.player);f.drain();
            require(f.player.getVarsManager().getBitValue(19034)==hp*10,"Familiar damage did not update HUD life points");
            require(has(packets,Native950Packets.varbitLarge(19034,hp*10)),"Familiar damage packet was dropped");
            packets.clear();Native950Familiars.spendSpecial(f.player,7);Native950ClassicHud.tick(f.player);f.drain();
            require(has(packets,Native950Packets.varp(1787,53)),"Familiar special energy packet was dropped by legacy facade");
            for(int i=0;i<51;i++)Native950Familiars.tick(f.player);
            packets.clear();Native950ClassicHud.tick(f.player);f.drain();require(f.player.getVarsManager().getBitValue(6055)==15&&f.player.getVarsManager().getBitValue(6054)==1,"Familiar timer failed to tick down");
            require(has(packets,Native950Packets.varbitLarge(6055,15))&&has(packets,Native950Packets.varbitLarge(6054,1)),"Native half-minute timer packets missing");
            f.nativeButton(662,53,-1,1511);require(f.amount(12047)==1,"Forged item-bearing renew consumed pouch");
            f.nativeButton(662,53,-1,-1);require(f.amount(12047)==0&&Native950Familiars.snapshot(f.player)[1]==wolf.durationTicks,"Native Renew button did not renew using one pouch");
            f.nativeButton(662,54,-1,-1);require(Native950Familiars.activeNpc(f.player)==npc,"Recall replaced familiar state");npc.resetMasks();
            button(f,662,56,-1,-1,2);require(Native950Familiars.active(f.player)==null,"Native Dismiss Now failed");
            Native950ClassicHud.tick(f.player);require(f.player.getVarsManager().getValue(1831)==-1,"Dismiss retained stale client familiar");

            // Native BoB inventory uses container530; a forged slot/id may never release a different item.
            Native950Familiars.Profile yak=Native950Familiars.profile(12093);require(yak!=null&&yak.storage>0,"Missing pack yak fixture");
            f.player.getSkills().restoreSummoning();f.player.getInventory().items.set(0,new Item(yak.pouchId));
            require(Native950Familiars.summon(f.player,0,yak)==null,"Cannot summon BoB fixture");
            f.player.getInventory().items.set(1,new Item(1511));Native950ClassicHud.tick(f.player);
            f.nativeButton(662,105,-1,-1);require(Native950FamiliarStorage.used(f.player)==1&&f.amount(1511)==0,"Give BoB did not move backpack custody");
            f.nativeButton(662,5,0,1521);require(Native950FamiliarStorage.used(f.player)==1,"Forged BoB item withdrew cargo");
            f.nativeButton(662,5,0,1511);require(Native950FamiliarStorage.used(f.player)==0&&f.amount(1511)==1,"Native BoB slot withdrawal lost or duplicated item");
            f.player.getInterfaceManager().unregisterNativeOpen(662);button(f,662,56,-1,-1,2);
            require(Native950Familiars.active(f.player)!=null,"Unmounted familiar panel accepted stale dismissal");
        }finally{Native950Familiars.clear(f.player);f.channel.pipeline().remove("classic-capture");}
    }
    private static boolean has(List<Native950Packets.Packet> packets,Native950Packets.Packet expected){return packets.stream().anyMatch(p->p.type()==expected.type()&&Arrays.equals(p.payload(),expected.payload()));}
    private static int hash(int face,int component){return face<<16|component;}
    private static void button(Native950ProductionUiAcceptance.Fixture f,int face,int component,int slot,int item,int option){
        int h=hash(face,component);int[] opcodes={18,122};ByteBuf b=Unpooled.buffer(10);b.writeByte((opcodes[option-1]+f.clientCipher.getAsInt())&255);
        b.writeMedium(item);b.writeByte(h>>>16);b.writeByte(h>>>24);b.writeByte(h);b.writeByte(h>>>8);b.writeShort(slot);f.send(b);f.drain();
    }
    private static void require(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
}
