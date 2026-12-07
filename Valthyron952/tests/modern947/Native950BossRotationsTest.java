package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import java.time.Instant;
import static org.junit.Assert.*;
public final class Native950BossRotationsTest {
    private static long at(String time){return Instant.parse(time).toEpochMilli();}
    @Test public void wikiEpochBoundariesAndPreviousCycleUseUtcFlooring(){
        String[] keys={"araxxor","vorago","rise-of-the-six"};
        String[] epochs={"2025-08-21T00:00:00Z","2025-07-23T00:00:00Z","2025-08-20T00:00:00Z"};
        int[] periods={4,7,1},counts={3,6,20};
        for(int i=0;i<keys.length;i++){
            long epoch=at(epochs[i]),span=periods[i]*Native950BossRotations.DAY;
            assertEquals(0,Native950BossRotations.index(keys[i],epoch));
            assertEquals(counts[i]-1,Native950BossRotations.index(keys[i],epoch-1));
            assertEquals(epoch,Native950BossRotations.nextChangeMillis(keys[i],epoch-1));
            assertEquals(epoch+span,Native950BossRotations.nextChangeMillis(keys[i],epoch));
            assertEquals(0,Native950BossRotations.index(keys[i],epoch+span*counts[i]));
        }
    }
    @Test public void currentDateAndAraxxorOpenPathsMatchWikiTable(){
        assertEquals(1,Native950BossRotations.index("araxxor",at("2026-09-26T12:00:00Z")));
        assertEquals(at("2026-09-29T00:00:00Z"),Native950BossRotations.nextChangeMillis("araxxor",at("2026-09-26T12:00:00Z")));
        for(int rotation=0;rotation<3;rotation++){
            int open=0;for(int path=1;path<=3;path++)if(Native950BossRotations.araxxorPathOpen(rotation,path))open++;
            assertEquals(2,open);
        }
        assertFalse(Native950BossRotations.araxxorPathOpen(1,1));
        assertTrue(Native950BossRotations.araxxorPathOpen(1,2));
        assertTrue(Native950BossRotations.araxxorPathOpen(1,3));
    }
    @Test public void araxxorResetsOnlyOnNextDayLoginAndTelosPersists(){
        EmbeddedChannel ch=new EmbeddedChannel();Player p=Player.createNative950("enrage-test",new WorldTile(3222,3218,0),ch);
        try {
            long day=at("2026-09-26T00:00:00Z");Native950BossEnrage.onLogin(p,day);
            Native950BossEnrage.set(p,"araxxor",280);assertEquals(300,Native950BossEnrage.add(p,"araxxor",20));
            assertEquals(300,Native950BossEnrage.add(p,"araxxor",20));
            Native950BossEnrage.onLogin(p,day+1000);assertEquals(300,Native950BossEnrage.get(p,"araxxor"));
            Native950BossEnrage.set(p,"telos",4000);Native950BossEnrage.setStreak(p,"telos",200);
            assertEquals(0,Native950BossEnrage.best(p,"telos"));
            Native950BossEnrage.completed(p,"telos",3000);
            Native950BossEnrage.onLogin(p,day+Native950BossRotations.DAY);
            assertEquals(0,Native950BossEnrage.get(p,"araxxor"));
            assertEquals(4000,Native950BossEnrage.get(p,"telos"));assertEquals(200,Native950BossEnrage.streak(p,"telos"));
            assertEquals(3000,Native950BossEnrage.best(p,"telos"));
            assertEquals(0,Native950BossEnrage.add(p,"araxxor",Integer.MIN_VALUE));
        }finally{ch.finishAndReleaseAll();}
    }
    @Test(expected=IllegalArgumentException.class)public void unsupportedBossCannotAcquireEnrage(){Native950BossEnrage.get(null,"solak");}
    @Test(expected=IllegalArgumentException.class)public void unknownCalendarRefuses(){Native950BossRotations.index("telos",0);}
}
