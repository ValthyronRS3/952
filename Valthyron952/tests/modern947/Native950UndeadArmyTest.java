package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950UndeadArmyTest {
    @Test public void explicitEmptySurvivesReloadAndNeverReturnsToLegacyDefaults(){try(Fixture f=new Fixture()){
        assertFalse(Native950UndeadArmy.configured(f.p));assertArrayEquals(new int[]{1,2,3,4},Native950UndeadArmy.selection(f.p));
        byte[] legacy=Native950FeatureState.stored(f.p).get(Native950AbilityUnlocks.TAG);
        for(int i=0;i<4;i++)assertTrue(Native950UndeadArmy.remove(f.p,i));
        assertTrue(Native950UndeadArmy.configured(f.p));assertArrayEquals(new int[4],Native950UndeadArmy.selection(f.p));
        byte[] saved=Native950FeatureState.stored(f.p).get(Native950AbilityUnlocks.TAG);Native950FeatureState.put(f.p,Native950AbilityUnlocks.TAG,legacy);
        assertArrayEquals(new int[]{1,2,3,4},Native950UndeadArmy.selection(f.p));Native950FeatureState.put(f.p,Native950AbilityUnlocks.TAG,saved);
        assertArrayEquals(new int[4],Native950UndeadArmy.selection(f.p));Native950UndeadArmy.close(f.p);assertArrayEquals(new int[4],Native950UndeadArmy.selection(f.p));
    }}
    @Test public void selectionKeepsOrderHolesAndCapacityWithoutDuplicateSpirits(){try(Fixture f=new Fixture()){
        for(int i=0;i<4;i++)Native950UndeadArmy.remove(f.p,i);level(f.p,99);
        assertTrue(Native950UndeadArmy.select(f.p,4));assertTrue(Native950UndeadArmy.select(f.p,3));assertTrue(Native950UndeadArmy.select(f.p,1));assertFalse(Native950UndeadArmy.select(f.p,2));assertFalse(Native950UndeadArmy.select(f.p,3));
        assertArrayEquals(new int[]{4,3,1,0},Native950UndeadArmy.selection(f.p));assertTrue(Native950UndeadArmy.remove(f.p,1));assertTrue(Native950UndeadArmy.select(f.p,2));assertArrayEquals(new int[]{4,2,1,0},Native950UndeadArmy.selection(f.p));
        level(f.p,106);assertTrue(Native950UndeadArmy.select(f.p,3));assertArrayEquals(new int[]{4,2,1,3},Native950UndeadArmy.selection(f.p));
    }}
    @Test public void invalidStoredSelectionsFailClosedAndInputSlotsUseNativeGroups(){
        for(long corrupt:new long[]{1,0x10005,0x10011,0x20000,Long.MAX_VALUE})assertArrayEquals(new int[4],Native950UndeadArmy.decode(corrupt));
        int[] selected={4,0,3,1};assertArrayEquals(selected,Native950UndeadArmy.decode(Native950UndeadArmy.encode(selected)));
        for(int i=1;i<=4;i++){assertEquals(((i+15)<<8)+1,Native950UndeadArmy.selectSlot(i));assertEquals(i,Native950UndeadArmy.selectId(Native950UndeadArmy.selectSlot(i)));assertEquals(-1,Native950UndeadArmy.selectId(i));assertEquals(-1,Native950UndeadArmy.selectId(Native950UndeadArmy.selectSlot(i)+1));}
    }
    @Test public void selectionRequiresBothLearnedTalentAndCurrentBaseLevel(){try(Fixture f=new Fixture()){
        for(int i=0;i<4;i++)Native950UndeadArmy.remove(f.p,i);level(f.p,39);
        assertFalse(Native950UndeadArmy.select(f.p,3));assertFalse(Native950UndeadArmy.select(f.p,4));assertTrue(Native950UndeadArmy.select(f.p,1));
        Native950FeatureState.put(f.p,Native950AbilityUnlocks.TAG,null);level(f.p,120);
        assertArrayEquals(new int[4],Native950UndeadArmy.selection(f.p));assertFalse(Native950UndeadArmy.select(f.p,1));assertFalse(Native950UndeadArmy.select(f.p,4));
    }}
    private static void level(Player p,int n){p.getSkills().setXpWithoutRefresh(Skills.NECROMANCY,Skills.getXPForLevel(Skills.NECROMANCY,n));p.getSkills().set(Skills.NECROMANCY,n);}
    private static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel=new EmbeddedChannel();final Player p=Player.createNative950("army-contract",new WorldTile(3200,3200,0),channel);
        Fixture(){p.setActive(true);level(p,120);for(String talent:new String[]{"skeleton","zombie","ghost","phantom","army"})Native950AbilityUnlocks.grant(p,"necro_talent_"+talent);}
        public void close(){Native950UndeadArmy.close(p);channel.finishAndReleaseAll();}
    }
}
