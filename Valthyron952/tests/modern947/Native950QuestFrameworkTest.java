package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;
public final class Native950QuestFrameworkTest {
    @Test public void missingDefinitionsCannotAdmitAQuest() {
        EmbeddedChannel c=new EmbeddedChannel();
        try {
            Player p=Player.createNative950("quest-gate",new WorldTile(3217,3258,0),c);
            assertFalse(Native950QuestRequirements.met(p,null));
            assertNotNull(Native950QuestRequirements.refusal(p,null));
        }finally {c.finishAndReleaseAll();}
    }
    @Test public void duplicateRegistrationPreservesTheOriginalQuest() {
        Native950QuestRegistry.Native950Quest first=quest(),second=quest();
        Native950QuestRegistry.register(first);
        try {Native950QuestRegistry.register(second);fail("Duplicate accepted");}
        catch(IllegalStateException expected) {}
        assertSame(first,Native950QuestRegistry.implementation(60000));
    }
    private static Native950QuestRegistry.Native950Quest quest() {
        return new Native950QuestRegistry.Native950Quest() {
            public int key(){return 60000;}
            public int status(Player p){return 0;}
            public boolean start(Player p){return false;}
        };
    }
}
