package com.rs.game.player.client;

import org.junit.Test;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;
import static org.junit.Assert.*;

/** Character-envelope validation preserves real legacy state and rejects corrupted custody. */
public final class Native950ProductionSaveCustodyTest {
    private static byte[] encode(Native950FeatureState value)throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        value.encode(new DataOutputStream(bytes));return bytes.toByteArray();
    }
    private static Native950FeatureState read(byte[] bytes,boolean saved)throws IOException {
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));
        return saved?Native950FeatureState.decodeSaved(in):Native950FeatureState.decode(in);
    }
    private static void roundTrip(int tag,byte[] value)throws IOException {
        byte[] unrelated={9,8,7};
        byte[] bytes=encode(Native950FeatureState.EMPTY.with(tag,value).with(60000,unrelated));
        for(boolean saved:new boolean[]{false,true}) {
            Native950FeatureState decoded=read(bytes,saved);
            assertArrayEquals(value,decoded.get(tag));
            assertArrayEquals(unrelated,decoded.get(60000));
            assertArrayEquals(bytes,encode(decoded));
        }
    }
    private static void reject(int tag,byte[] value)throws IOException {
        Native950FeatureState source=Native950FeatureState.EMPTY.with(60000,new byte[]{8,7}).with(tag,value);
        byte[] before=encode(source);
        for(boolean saved:new boolean[]{false,true}) {
            try {read(before,saved);fail("Malformed custody accepted for tag "+tag);}
            catch(Native950FeatureState.CustodyException expected) { }
        }
        assertArrayEquals(value,source.get(tag));
        assertArrayEquals(before,encode(source));
    }
    private static byte[] cleaners(boolean extended,int mask,int flags) {
        ByteBuffer b=ByteBuffer.allocate(extended?25:17).put((byte)(extended?2:1));
        b.putInt(7).putInt(7).putInt(31).putInt(511);
        if(extended)b.putInt(mask).putInt(flags);
        return b.array();
    }
    private static byte[] timers(boolean extended,int power,long prolong,int flags) {
        ByteBuffer b=ByteBuffer.allocate(extended?14:13).put((byte)(extended?2:1)).putInt(power).putLong(prolong);
        if(extended)b.put((byte)flags);return b.array();
    }
    private static byte[] dnd(String[] keys,long[] values)throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        DataOutputStream out=new DataOutputStream(bytes);out.writeByte(1);out.writeShort(keys.length);
        for(int i=0;i<keys.length;i++){out.writeUTF(keys[i]);out.writeLong(values[i]);}
        return bytes.toByteArray();
    }
    @Test public void legacyAndExtendedCleanerSettingsRetainAllOtherCleaners()throws Exception {
        roundTrip(48,cleaners(false,0,0));
        roundTrip(48,cleaners(true,(1<<17)-1,3));
    }
    @Test public void malformedCollectorCannotResetPurchasedUpgrade()throws Exception {
        reject(48,cleaners(true,0,2));
        reject(48,cleaners(true,1<<17,1));
        byte[] bad=cleaners(false,0,0);bad[4]=8;reject(48,bad);
        reject(48,new byte[]{3});
    }
    @Test public void herbBagAndUnrelatedDndKeysSurviveTheSameEnvelope()throws Exception {
        roundTrip(90,dnd(new String[]{"herbbag.199","herby.bought.BAG_UPGRADE","other.future.reward"},new long[]{100,1,Long.MAX_VALUE}));
        roundTrip(90,dnd(new String[]{"old.minigame.counter"},new long[]{-7}));
        roundTrip(90,dnd(new String[0],new long[0]));
    }
    @Test public void malformedHerbBagCannotBeLoadedAsEmptyStorage()throws Exception {
        reject(90,dnd(new String[]{"herbbag.199"},new long[]{101}));
        reject(90,dnd(new String[]{"herbbag.199"},new long[]{-1}));
        reject(90,dnd(new String[]{"herbbag.999999"},new long[]{1}));
        reject(90,dnd(new String[]{"herby.bought.BAG_UPGRADE"},new long[]{2}));
        reject(90,dnd(new String[]{"other.counter","other.counter"},new long[]{1,2}));
        reject(90,new byte[]{1,0,0,1});
    }
    @Test public void bothProteanTimerVersionsPreserveExactPaidDuration()throws Exception {
        roundTrip(199,timers(false,12000,Long.MAX_VALUE,0));
        roundTrip(199,timers(true,0,0,1));
        roundTrip(199,timers(true,500,1000,0));
    }
    @Test public void malformedProteanDurationCannotResetToNoEffect()throws Exception {
        reject(199,timers(false,12001,1,0));
        reject(199,timers(true,-1,1,0));
        reject(199,timers(true,1,-1,0));
        reject(199,timers(true,1,1,2));
        reject(199,new byte[]{3});
    }
    @Test public void threadReservationAndEveryValidPartialReelSurvive()throws Exception {
        for(int left=0;left<=5;left++)roundTrip(203,new byte[]{1,(byte)left});
    }
    @Test public void malformedThreadCannotRestartAUsedReel()throws Exception {
        for(byte[] bad:new byte[][]{new byte[0],{1},{1,-1},{1,6},{2,1},{1,1,0}})reject(203,bad);
    }
}
