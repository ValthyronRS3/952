package com.rs.game.player.client;

import com.rs.game.WorldObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950WorldSkillObjectsTest {
    @Test public void miningUsesCacheOperationInAnySupportedSlot() {
        for (int slot=0;slot<5;slot++) {
            String[] options=new String[5];
            options[slot]="Prospect";
            assertEquals("Prospect",Native950Mining.operation(options,slot+1));
            options[slot]="Mine";
            assertEquals("Mine",Native950Mining.operation(options,slot+1));
        }
        assertNull(Native950Mining.operation(new String[]{"Search","Identify",null,"Prospect"},1));
        assertNull(Native950Mining.operation(new String[]{"Search","Identify",null,"Prospect"},2));
        assertNull(Native950Mining.operation(new String[]{"Mine"},2));
        assertNull(Native950Mining.operation(null,1));
        assertNull(Native950Mining.operation(new String[]{"Mine"},0));
        assertNull(Native950Mining.operation(new String[]{null,null,null,null,null,"Mine"},6));
    }

    private static final class TimerRegion extends com.rs.game.Region {
        TimerRegion(int id){super(id);objects=new it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap<WorldObject>();}
        @Override public void loadMusicIds(){}
        @Override public void checkLoadMap(){}
        void add(WorldObject tree){objects.put((short)(tree.getXInRegion()|tree.getYInRegion()<<6|OBJECT_SLOTS[tree.getType()]<<12|tree.getPlane()<<14),tree);}
    }

    @Test public void identifyingTimedTreeDoesNotStartOrResetSharedTimer() {
        WorldObject tree=new WorldObject(131907,10,0,900,900,0);
        TimerRegion region=new TimerRegion(tree.getRegionId());
        com.rs.game.Region previous=com.rs.game.World.getRegions().put(tree.getRegionId(),region);
        java.util.function.LongSupplier clock=Native950Woodcutting.timedClock;
        final long[] now={100_000L};Native950Woodcutting.timedClock=()->now[0];
        try {
            assertEquals(0,Native950Woodcutting.timedLifeSeconds(tree));
            region.add(tree);
            assertEquals(300,Native950Woodcutting.timedLifeSeconds(tree));
            now[0]+=600_000L;
            assertEquals(300,Native950Woodcutting.timedLifeSeconds(tree));
            assertFalse(Native950Woodcutting.timedLifeExpired(tree));
            now[0]+=10_000L;
            assertEquals(290,Native950Woodcutting.timedLifeSeconds(tree));
            assertEquals(290,Native950Woodcutting.timedLifeSeconds(tree));
            Native950Woodcutting.expireTimedLife(tree);
            assertEquals(0,Native950Woodcutting.timedLifeSeconds(tree));
            assertEquals(0,Native950Woodcutting.timedLifeSeconds(tree));
            assertTrue(Native950Woodcutting.timedLifeExpired(tree));
            assertEquals(300,Native950Woodcutting.timedLifeSeconds(tree));
            WorldObject upstairs=new WorldObject(131907,10,0,900,900,1);region.add(upstairs);
            assertEquals(300,Native950Woodcutting.timedLifeSeconds(upstairs));
            assertEquals(0,Native950Woodcutting.timedLifeSeconds(new WorldObject(tree)));
        } finally {
            Native950Woodcutting.expireTimedLife(tree);Native950Woodcutting.timedLifeExpired(tree);
            Native950Woodcutting.timedClock=clock;
            if(previous==null)com.rs.game.World.getRegions().remove(tree.getRegionId());
            else com.rs.game.World.getRegions().put(tree.getRegionId(),previous);
        }
    }
}
