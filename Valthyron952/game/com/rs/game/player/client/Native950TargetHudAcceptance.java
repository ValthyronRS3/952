package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import io.netty.channel.*;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.buffer.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real NPC combat selection and encrypted spell input, with native outbound frames and raw mask checks. */
public final class Native950TargetHudAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Native950TargetHudAcceptance: "+checks+" native context, health, encrypted hex and lifecycle checks");System.exit(0);
    }
    private static void run(){
        Native950TargetHud.verify();
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;WorldTile tile=new WorldTile(3259,3235,0);p.setLocation(tile);p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.MAGIC,Skills.DEFENCE,Skills.HITPOINTS})f.level(skill,99);
            p.setHitpoints(990);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));
            NPC first=NPC.createNative950(12353,new WorldTile(3258,3235,0),1),second=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);
            World.addNative950Npc(first);World.updateEntityRegion(first);World.addNative950Npc(second);World.updateEntityRegion(second);
            Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}});
            List<Native950Packets.Packet> packets=new ArrayList<>();
            f.channel.pipeline().addLast("target-hud-proof",new ChannelOutboundHandlerAdapter(){
                public void write(ChannelHandlerContext context,Object message,ChannelPromise promise)throws Exception{
                    if(message instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)message);super.write(context,message,promise);
                }});
            java.util.function.LongSupplier oldClock=Native950TargetModifiers.clock;java.util.function.DoubleSupplier oldRoll=Native950Hexes.rolls;
            long[] clock={1000000};EmbeddedChannel otherChannel=new EmbeddedChannel();
            Player other=Player.createNative950("other-target-view",tile,otherChannel);other.setActive(true);Native950TargetHud.attach(other);
            try{
                combat.attach(p);combat.register(first);combat.register(second);
                // The production/crafting fixture supplies transport and input, but deliberately
                // omits the combat session lifecycle installed by Native950World on real login.
                Native950Abilities.attach(p);Native950Abilities.bootstrap(p);f.drain();
                check(Native950TargetHud.mounted(p),"target host mounts in the named native root slot");
                check(has(packets,Native950Packets.openSub(1477,811,1488,true))&&!has(packets,Native950Packets.openSub(1477,595,1488,true)),
                        "over-head mode (varbit22332=0) mounts 1488 on full-window root layer 1477:811, not in the 200x100 Combat Target slot");
                check(has(packets,Native950Packets.hideInterface(1477,593,true))&&!has(packets,Native950Packets.hideInterface(1477,593,false)),
                        "over-head mode leaves the Combat Target slot window hidden (CS7702)");
                check(p.getVarsManager().getValue(623)==-1&&p.getVarsManager().getValue(616)==-1,"empty HUD clears both typed selected-actor variables");
                check(combat.attack(p,first)==null&&combat.engagedTarget(p)==first,"accepted combat attack selects the real creature");
                packets.clear();Native950TargetHud.tick(p);f.drain();
                check(Native950TargetHud.target(p)==first&&p.getVarsManager().getValue(623)==first.getIndex(),"HUD selection follows real combat ownership");
                check(has(packets,Native950Packets.openSubActiveNpc(1488,4,1490,true,first.getIndex())),"verified opcode42 binds the selected NPC context");
                check(f.output.contains(com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.IF_OPENSUB_ACTIVE_NPC),"active context survives encrypted outbound transport");
                packets.clear();Native950TargetHud.tick(p);check(packets.isEmpty(),"unchanged HUD does not reopen or resend statuses");
                p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,Native950InventionPerksAcceptance.augmented(4151,0,Native950InventionPerksAcceptance.perk(Native950InventionPerks.FLANKING,4)));
                Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
                first.setNextFaceEntity(null);first.setDirection(4096);Native950TargetHud.tick(p);
                check(p.getVarsManager().getBitValue(44123)==1,"held powered Flanking perk plus rear position publishes authored eligibility");
                first.setNextFaceEntity(p);Native950TargetHud.tick(p);
                check(p.getVarsManager().getBitValue(44123)==0,"turning to face the player clears Flanking immediately");
                first.setNextFaceEntity(null);first.setDirection(4096);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));Native950TargetHud.tick(p);
                check(p.getVarsManager().getBitValue(44123)==0,"rear position without a held perk does not fabricate eligibility");first.setNextFaceEntity(p);
                health(first,p,123);health(first,p,200); // Damage and healing use the same metric, without hitsplat dependence.
                Native950TargetModifiers.clock=()->clock[0];Native950Hexes.rolls=()->0;
                Native950MagicBooks.setBook(p,Native950MagicBooks.ANCIENT);Native950PowersUi.bootstrap(p);Native950Abilities.reset(p);
                for(int rune:new int[]{556,562,565,566})f.give(rune,100);
                ByteBuf spell=Unpooled.buffer(13);spell.writeByte((19+f.clientCipher.getAsInt())&255);spell.writeShort(first.getIndex());spell.writeMediumLE(0xffffff);
                spell.writeByte(0);spell.writeShortLE(Native950MagicSkills11Acceptance.slot(Native950Hexes.SMOKE_CLOUD));spell.writeInt((1461<<16)|1);f.send(spell);
                Native950TargetHud.tick(p);f.drain();
                check(Native950TargetModifiers.active(first,Native950TargetModifiers.SMOKE_CLOUD,"smoke-cloud")&&p.getVarsManager().getBitValue(49448)==1,"encrypted Smoke Cloud publishes the authored selected-target icon bit");
                Native950TargetHud.select(other,second);check(other.getVarsManager().getBitValue(49448)==0,"another viewer's different target has no copied icon");
                Native950TargetHud.select(other,first);check(other.getVarsManager().getBitValue(49448)==1,"another viewer sees the actual shared creature debuff");
                int dirty=p.getVarsManager().getValue(895);packets.clear();clock[0]+=120000;Native950TargetHud.tick(p);
                check(p.getVarsManager().getBitValue(49448)==0&&p.getVarsManager().getValue(895)!=dirty,"exact expiry clears icon and fires the native repaint listener");
                check(has(packets,Native950Packets.varbitSmall(49448,0)),"expiry clear reaches the native wire");
                for(Native950Hexes.Row row:Native950Hexes.ROWS)Native950TargetModifiers.apply(first,row.family,row.member,row.stat,row.factor,60000);
                Native950TargetHud.tick(p);
                for(int bit:new int[]{1936,1937,1938,1939,1940,1941,49448})check(p.getVarsManager().getBitValue(bit)==1,"authored target status bit "+bit);
                combat.stop(p);check(combat.attack(p,second)==null,"switch to another actual encounter");Native950TargetHud.tick(p);
                check(Native950TargetHud.target(p)==second&&p.getVarsManager().getBitValue(1939)==0&&p.getVarsManager().getBitValue(49448)==0,"target switch clears previous creature statuses");
                packets.clear();p.getInterfaceManager().unregisterNativeOpen(1490);Native950TargetHud.tick(p);
                check(has(packets,Native950Packets.openSubActiveNpc(1488,4,1490,true,second.getIndex())),"lost content mount restores the actual target context");
                packets.clear();Native950TargetHud.bootstrap(p);
                check(has(packets,Native950Packets.openSubActiveNpc(1488,4,1490,true,second.getIndex())),"root remount preserves current NPC identity");
                p.getVarsManager().setVarBit(22332,1);packets.clear();Native950TargetHud.bootstrap(p);
                check(Native950TargetHud.mounted(p)&&has(packets,Native950Packets.closeSub(1477,811))&&has(packets,Native950Packets.openSub(1477,595,1488,true))
                        &&has(packets,Native950Packets.hideInterface(1477,593,false)),"undocked mode (varbit22332=1) moves 1488 into the movable Combat Target slot");
                p.getVarsManager().setVarBit(22332,0);packets.clear();Native950TargetHud.bootstrap(p);
                check(Native950TargetHud.mounted(p)&&has(packets,Native950Packets.closeSub(1477,595))&&has(packets,Native950Packets.openSub(1477,811,1488,true))
                        &&has(packets,Native950Packets.openSubActiveNpc(1488,4,1490,true,second.getIndex())),"returning to over-head mode remounts on 1477:811 with the same NPC");
                health(second,p,0);Native950TargetHud.tick(p);
                check(Native950TargetHud.target(p)==null&&p.getVarsManager().getValue(623)==-1,"target death closes stale context");
                Native950TargetHud.reset(p);check(p.getVarsManager().getValue(616)==-1,"reset leaves no false player target");
                Native950TargetHud.close(other);check(Native950TargetHud.target(other)==null,"closed session cannot retain target authority");
                f.drain();
            }finally{
                Native950TargetModifiers.clock=oldClock;Native950Hexes.rolls=oldRoll;Native950TargetModifiers.clear(first);Native950TargetModifiers.clear(second);
                Native950TargetHud.close(other);otherChannel.finishAndReleaseAll();combat.detach(p);World.removeNative950Npc(first);World.removeNative950Npc(second);
                f.channel.pipeline().remove("target-hud-proof");
            }
        }
    }
    private static void health(NPC npc,Player viewer,int engine){
        npc.setHitpoints(engine);npc.resetMasks();Native950NpcMasks.Update update=Native950EntityMasks.npcMasks(npc,false,viewer);
        check(update!=null&&update.mask()==Native950NpcMasks.MASK_METRICS,"selected target emits a standalone health metric without a hit");
        byte[] body=Native950NpcMasks.maskBlock(update);
        check(body.length==14&&(body[5]&255)==1&&(body[6]&255)==131,"native bit19 count and life-point index");
        long current=(body[7]&255L)|((body[8]&255L)<<8)|((body[9]&255L)<<16)|((body[10]&255L)<<24);
        int maximum=((body[11]&255)<<16)|(body[12]&255)|((body[13]&255)<<8);
        check(current==npc.getHitpoints()*10L&&maximum==npc.getMaxHitpoints()*10,"current and maximum use identical modern life-point units");
    }
    private static boolean has(List<Native950Packets.Packet> packets,Native950Packets.Packet expected){
        for(Native950Packets.Packet p:packets)if(p.type()==expected.type()&&Arrays.equals(p.payload(),expected.payload()))return true;return false;
    }
}
