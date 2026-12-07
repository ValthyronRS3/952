package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Cache-pinned compound getter inversion, real native dropdown routing and full saved-profile replay. */
public final class Native950CompoundSettingsAcceptance {
    private static int checks,inputs;
    private static void check(boolean pass,String why){checks++;if(!pass)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        try{
            System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
            Cache.initFlatReadOnly(Paths.get(args[0]));Native950CompoundGameSettings.verify();
            Native950World.getInstance().manualTicksForTest(true);
            Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
            System.out.println("PASS Native950CompoundSettingsAcceptance: "+checks+" checks, "+inputs+" encrypted dropdown/checkbox inputs; PvP flags, pet enum inversion, two-profile font, animation checkbox, bounds and full-profile replay");
            System.exit(0);
        }catch(Throwable failure){failure.printStackTrace(System.out);System.exit(1);}
    }
    private static void run()throws Exception {
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Player p=f.player;Native950Abilities.attach(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            f.nativeButton(1431,0,7,-1);f.nativeButton(1477,715,3,-1);f.drain();
            check(p.getInterfaceManager().getInterfaceParentId(365)==((1448<<16)|3),"Gameplay mounted");
            check((mask(f,10496)&(1<<24))!=0,"cooldown enum retains native selection event bit");
            for(int row=10756;row<=10824;row+=4)for(int field=0;field<3;field++)
                check((mask(f,row+field)&(1<<24))!=0,"binding enum retains native selection event bit"+(row+field));
            boolean shift=Native950CombatPreferences.shiftDrop(p);Integer bank=Native950CombatPreferences.settingValue(p,41511);
            select(f,9474,0);select(f,10753,0);
            check(Native950CombatPreferences.shiftDrop(p)==shift&&Native950CombatPreferences.settingValue(p,41511).equals(bank),"forged enum events cannot toggle checkbox-only preference rows");
            for(int key=0;key<3;key++){
                int packets=f.count(ServerPacket.VARBIT_LARGE);select(f,11018,key);
                check(Native950GameSettings.get(p,41779)==key,"PvP dropdown stores key"+key);
                check(p.getVarsManager().getBitValue(41260)==(key==2?0:1)&&p.getVarsManager().getBitValue(41261)==(key==1?0:1),"PvP publishes both independent flags"+key);
                check(Native950CompoundGameSettings.current(p,41779)==key,"PvP getter reverses flags"+key);
                check(f.count(ServerPacket.VARBIT_LARGE)>=packets+2,"PvP emits both native flag packets");
            }
            pets(f,25701,19207,28964,new int[]{4,3,6});pets(f,25702,19208,28965,new int[]{5,4,3,8,9,6});
            for(int key=0;key<=6;key++){
                select(f,13316,key);check(Native950GameSettings.get(p,40648)==key,"font stores UI key"+key);
                check(p.getVarsManager().getBitValue(47982)==key&&p.getVarsManager().getBitValue(49712)==key,"font publishes both cache-selected profiles"+key);
                check(Native950CompoundGameSettings.current(p,40648)==key,"font equal-field fallback"+key);
            }
            byte[] before=Native950GameSettings.raw(p);select(f,13316,7);select(f,19207,3);select(f,19208,6);select(f,11018,3);
            check(Arrays.equals(before,Native950GameSettings.raw(p)),"invalid native enum keys preserve saved bytes");
            check(!Native950CompoundGameSettings.publish(p,41779,3)&&p.getVarsManager().getBitValue(41260)==0&&p.getVarsManager().getBitValue(41261)==1,"invalid compound value cannot partially change flags");
            f.nativeButton(365,19,21505,-1);inputs++;f.drain();
            check(p.getVarsManager().getBitValue(60439)==1&&Native950GameSettings.get(p,52681)==1,"animation customisation checkbox writes actual clamped getter field");
            p.getVarsManager().setVarBit(49712,0);check(Native950CompoundGameSettings.current(p,40648)==0,"conflicting unsaved font profiles use documented default");
            check(Native950GameSettings.get(p,40648)==6,"saved font key takes precedence over native fallback");
            p.getVarsManager().setVarBit(28964,0);check(Native950CompoundGameSettings.current(p,25701)==0,"invalid native pet code defaults to first enum entry");
            byte[] saved=Native950SkillProgress.capture(p).encode();EmbeddedChannel channel=new EmbeddedChannel();
            Player restored=Player.createNative950("compound-settings-relog",new WorldTile(p),channel);restored.setActive(true);
            try{
                Native950World.installVarpSink(restored);Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(saved))).restore(restored);Native950GameSettings.bootstrap(restored);
                check(Native950GameSettings.get(restored,41779)==2&&restored.getVarsManager().getBitValue(41260)==0&&restored.getVarsManager().getBitValue(41261)==1,"PvP key and both flags survive actual profile replay");
                check(Native950GameSettings.get(restored,25701)==2&&restored.getVarsManager().getBitValue(28964)==6,"pet key and enum code survive profile replay");
                check(Native950GameSettings.get(restored,25702)==5&&restored.getVarsManager().getBitValue(28965)==6,"legendary pet key and enum code survive profile replay");
                check(Native950GameSettings.get(restored,40648)==6&&restored.getVarsManager().getBitValue(47982)==6&&restored.getVarsManager().getBitValue(49712)==6,"font saved key repairs both native profiles on replay");
                check(restored.getVarsManager().getBitValue(60439)==1,"animation checkbox survives profile replay");
            }finally{channel.finishAndReleaseAll();}
            p.getInterfaceManager().closeSettings();before=Native950GameSettings.raw(p);select(f,19207,0);
            check(Arrays.equals(before,Native950GameSettings.raw(p)),"closed modal rejects stale compound dropdown");
            Native950Abilities.close(p);
        }
    }
    private static int mask(Native950ProductionThirdPassAcceptance.Fixture f,int row){
        int result=0;for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket packet:f.captured){
            if(packet.kind!=ServerPacket.IF_SETEVENTS||packet.body.length!=12)continue;byte[] b=packet.body;
            int hash=(b[8]&255)|(b[9]&255)<<8|(b[10]&255)<<16|(b[11]&255)<<24;
            int last=(b[4]&255)<<8|b[5]&255,first=(b[6]&255)<<8|((b[7]&255)-128)&255;
            if(hash==(365<<16|19)&&row>=first&&row<=last)result=(b[0]&255)<<8|b[1]&255|(b[2]&255)<<24|(b[3]&255)<<16;
        }return result;
    }
    private static void pets(Native950ProductionThirdPassAcceptance.Fixture f,int struct,int row,int bit,int[] codes){
        for(int key=0;key<codes.length;key++){
            select(f,row,key);check(Native950GameSettings.get(f.player,struct)==key,"pet preference stores enum key"+struct+":"+key);
            check(f.player.getVarsManager().getBitValue(bit)==codes[key],"pet native field uses enum output"+struct+":"+key);
            check(Native950CompoundGameSettings.current(f.player,struct)==key,"pet getter reverses native enum output"+struct+":"+key);
        }
    }
    private static void select(Native950ProductionThirdPassAcceptance.Fixture f,int row,int key){
        ByteBuf b=Unpooled.buffer(12);b.writeByte(124+f.clientCipher.getAsInt());b.writeByte(key>>>8);b.writeByte(key);b.writeByte(key>>>24);b.writeByte(key>>>16);b.writeShort(row);b.writeIntLE(365<<16|19);b.writeByte(127);f.send(b);f.drain();inputs++;
    }
}
