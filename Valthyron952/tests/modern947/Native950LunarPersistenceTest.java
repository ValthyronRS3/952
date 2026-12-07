package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real skill/feature save envelope, not Java object serialization of transient attributes. */
public final class Native950LunarPersistenceTest {
    @Test public void armedShieldAndOriginalDeadlineSurviveCharacterRoundTripButVengeanceDoesNot()throws Exception{
        try(Pair f=new Pair()){
            Native950LunarCombat.armShield(f.a);Native950LunarCombat.armVengeance(f.a);
            Object deadline=f.a.getTemporaryAttributtes().get(Native950LunarCombat.SHIELD_READY);
            reload(f.a,f.b);
            assertTrue(Native950LunarCombat.shieldActive(f.b));assertFalse(Native950LunarCombat.vengeanceActive(f.b));
            assertEquals(deadline,f.b.getTemporaryAttributtes().get(Native950LunarCombat.SHIELD_READY));
            assertNotNull(Native950LunarCombat.shieldRefusal(f.b));
        }
    }
    @Test public void consumedShieldCannotReappearFromThePreviouslyLoadedFeatureTag()throws Exception{
        try(Pair f=new Pair()){
            Native950LunarCombat.armShield(f.a);reload(f.a,f.b);
            assertTrue(Native950LunarCombat.consumeShield(f.b,100));
            reload(f.b,f.a);
            assertFalse(Native950LunarCombat.shieldActive(f.a));
            assertNotNull(Native950LunarCombat.shieldRefusal(f.a));
            assertFalse(Native950LunarCombat.consumeShield(f.a,100));
        }
    }
    @Test public void expiredCastDeadlineDoesNotExpireTheUnspentShield()throws Exception{
        try(Pair f=new Pair()){
            Native950LunarCombat.armShield(f.a);
            f.a.getTemporaryAttributtes().put(Native950LunarCombat.SHIELD_READY,Utils.currentTimeMillis()-1);
            reload(f.a,f.b);
            assertTrue(Native950LunarCombat.shieldActive(f.b));
            assertNull(f.b.getTemporaryAttributtes().get(Native950LunarCombat.SHIELD_READY));
            assertTrue(Native950LunarCombat.consumeShield(f.b,100));
            assertNull(Native950LunarCombat.shieldRefusal(f.b));
            reload(f.b,f.a);assertNull(Native950FeatureState.stored(f.a).get(Native950LunarCombat.SAVE_TAG));
        }
    }
    @Test public void malformedShieldDropsOnlyItsBoundedField()throws Exception{
        for(byte[] bad:new byte[][]{new byte[0],new byte[]{1,1},new byte[10],java.nio.ByteBuffer.allocate(10).put((byte)1).put((byte)1).putLong(-1).array()}){
            Native950FeatureState state=Native950FeatureState.EMPTY.with(Native950LunarCombat.SAVE_TAG,bad).with(65500,new byte[]{7});
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();state.encode(new DataOutputStream(bytes));
            Native950FeatureState loaded=Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
            assertNull(loaded.get(Native950LunarCombat.SAVE_TAG));assertArrayEquals(new byte[]{7},loaded.get(65500));
        }
        try(Pair f=new Pair()){
            Native950LunarCombat.restoreShield(f.a,java.nio.ByteBuffer.allocate(10).put((byte)1).put((byte)1).putLong(Long.MAX_VALUE).array());
            assertFalse(Native950LunarCombat.shieldActive(f.a));assertNull(Native950LunarCombat.shieldRefusal(f.a));
        }
    }
    private static void reload(Player from,Player to)throws Exception{
        byte[] bytes=Native950SkillProgress.capture(from).encode();
        Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes))).restore(to);
    }
    private static final class Pair implements AutoCloseable{
        final EmbeddedChannel ca=new EmbeddedChannel(),cb=new EmbeddedChannel();
        final Player a=Player.createNative950("lunar-save",new WorldTile(3200,3200,0),ca),b=Player.createNative950("lunar-load",new WorldTile(3200,3200,0),cb);
        public void close(){ca.finishAndReleaseAll();cb.finishAndReleaseAll();}
    }
}
