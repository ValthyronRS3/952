package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import static org.junit.Assert.*;

/** Actual world roster membership/removal must not use NPC's inherited coordinate equality. */
public final class Native950NpcRosterTest {
    @Test public void removingSecondColocatedNpcLeavesFirstRegisteredAndTicked()throws Exception {
        Native950World world=Native950World.getInstance();
        world.execute(()->{
            NPC first=npc(),second=npc();List<NPC> roster=world.nativeNpcs();
            try{
                World.addNative950Npc(first);World.updateEntityRegion(first);roster.add(first);
                World.addNative950Npc(second);World.updateEntityRegion(second);roster.add(second);
                assertEquals(first,second);assertNotSame(first,second);
                world.removeAuthoredNpc(second);World.removeNative950Npc(second);
                assertTrue(roster.contains(first));assertFalse(roster.contains(second));
                assertSame(first,World.getNPCs().get(first.getIndex()));assertTrue(World.containsNPC(first));
                assertTrue(second.hasFinished());assertEquals(0,second.getIndex());
                first.enableNative950Movement();first.setNextWorldTile(new WorldTile(3218,3257,0));
                Method tick=Native950World.class.getDeclaredMethod("worldTick");tick.setAccessible(true);tick.invoke(world);
                assertEquals("The surviving NPC must still run through the real world movement phase",3218,first.getX());
                assertSame(first,World.getNPCs().get(first.getIndex()));assertNull(first.getNextWorldTile());
                return null;
            }finally{cleanup(roster,first,second);}
        }).get(5,TimeUnit.SECONDS);
    }
    @Test public void failedAdmissionCleanupOfNonmemberCannotRemoveColocatedLiveNpc()throws Exception {
        Native950World world=Native950World.getInstance();
        world.execute(()->{
            NPC first=npc(),failed=npc();List<NPC> roster=world.nativeNpcs();
            try{
                World.addNative950Npc(first);World.updateEntityRegion(first);roster.add(first);
                World.addNative950Npc(failed);World.updateEntityRegion(failed);
                assertEquals(first,failed);assertFalse(roster.contains(failed));
                assertEquals(-1,roster.indexOf(failed));assertEquals(-1,roster.lastIndexOf(failed));
                // Admission rollback removes the global registration before touching the roster.
                World.removeNative950Npc(failed);assertFalse(roster.remove(failed));
                assertTrue(roster.contains(first));assertSame(first,World.getNPCs().get(first.getIndex()));
                assertTrue(World.containsNPC(first));assertFalse(first.hasFinished());
                return null;
            }finally{cleanup(roster,first,failed);}
        }).get(5,TimeUnit.SECONDS);
    }
    @Test public void existingMutableListCallersRemoveTheExactEntityAndPreserveOrder()throws Exception {
        Native950World world=Native950World.getInstance();
        world.execute(()->{
            NPC first=npc(),second=npc();List<NPC> roster=world.nativeNpcs();
            try{
                int start=roster.size();roster.add(first);roster.add(second);
                assertEquals(start,roster.indexOf(first));assertEquals(start+1,roster.indexOf(second));
                assertEquals(start,roster.lastIndexOf(first));assertEquals(start+1,roster.lastIndexOf(second));
                assertTrue(roster.remove(second));assertFalse(roster.remove(second));
                assertSame(first,roster.get(start));assertEquals(start+1,roster.size());
                return null;
            }finally{cleanup(roster,first,second);}
        }).get(5,TimeUnit.SECONDS);
    }
    private static NPC npc(){return NPC.createNative950(494,new WorldTile(3217,3257,0),1);}
    private static void cleanup(List<NPC> roster,NPC first,NPC second){
        roster.removeIf(npc->npc==first||npc==second);
        World.removeNative950Npc(first);World.removeNative950Npc(second);
    }
}
