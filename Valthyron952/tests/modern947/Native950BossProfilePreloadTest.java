package com.rs.game.player.client;

import java.util.Properties;
import org.junit.Test;
import static org.junit.Assert.*;

/** Regression for passive encounter forms poisoning the global registry preload. */
public class Native950BossProfilePreloadTest {
    @Test public void everyAffectedFamilyLoadsWithoutInventingRowsForPlacedOrUnusedForms() {
        String[] keys={"kree-arra","nex-angel-of-death","araxxor","solak","rise-of-the-six","dragonkin-laboratory","the-shadow-reef"};
        int[][] unprofiled={{17096,17097},{24003,24015},{19470,19471,19472},
                {25504,25505,25506,25507,25508,25509,25510,25511,25512,25514,25524,25528},
                {18552},{25661},{26052,26055,26067,26068,26069}};
        for(int n=0;n<keys.length;n++) {
            Native950BossRegistry.preloadProfiles(Native950BossKey.of(keys[n]));
            for(int id:unprofiled[n]) assertFalse(keys[n]+":"+id,Native950BossProfiles.rows(keys[n]).containsKey(id));
        }
    }
    @Test public void combatAddsLoadEvenWhenOnlyBossesAreListedInTheTestIdentity() {
        Native950BossRegistry.preloadProfiles(identity("kree-arra","6222","17095","6222,17095"));
        assertEquals(5,Native950BossProfiles.rows("kree-arra").size());
        assertEquals(1000,Native950BossProfiles.profile("kree-arra",6223).hp);
        assertEquals(1000,Native950BossProfiles.profile("kree-arra",6225).hp);
        assertEquals(1000,Native950BossProfiles.profile("kree-arra",6227).hp);
    }
    @Test public void missingNormalKillProfileStillFails() {
        refuses(identity("king-black-dragon","17096","","50,17096"),17096);
    }
    @Test public void missingHardKillProfileStillFails() {
        refuses(identity("king-black-dragon","50","17096","50,17096"),17096);
    }
    private static Native950BossKey identity(String key,String kills,String hard,String forms) {
        Properties p=new Properties();p.setProperty("key",key);p.setProperty("name",key);
        p.setProperty("killIds",kills);p.setProperty("hardModeKillIds",hard);p.setProperty("forms",forms);
        return Native950BossKey.parse(key,p);
    }
    private static void refuses(Native950BossKey key,int missing) {
        try { Native950BossRegistry.preloadProfiles(key);fail("Missing kill profile accepted"); }
        catch(IllegalArgumentException expected) { assertTrue(expected.getMessage(),expected.getMessage().contains(key.key+":"+missing)); }
    }
}
