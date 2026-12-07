package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.rs.game.player.client.Native950RangedShots.Fate.*;
public class Native950RangedAmmoEconomyTest {
    @Test public void baselineDistributionPreservesOldFatesAndBoundary(){
        assertEquals(DESTROYED,Native950RangedAmmoEconomy.distribution(false,false,.149999,0,false));
        assertEquals(DROPPED,Native950RangedAmmoEconomy.distribution(false,false,.15,0,false));
        assertEquals(RETURNED,Native950RangedAmmoEconomy.distribution(false,true,.15,0,false));
        assertEquals(DESTROYED,Native950RangedAmmoEconomy.distribution(true,true,.999999,0,false));
        assertEquals(DESTROYED,Native950RangedAmmoEconomy.distribution(true,true,1,.5,false));
        assertEquals(DROPPED,Native950RangedAmmoEconomy.distribution(false,false,1,0,false));
    }
    @Test public void twoHandsAndCapeProtectDifferentEvents(){
        assertArrayEquals(new int[]{6750,76500,16750},counts(false,false,.5,true));
        assertArrayEquals(new int[]{6750,0,93250},counts(false,true,.5,true));
        assertArrayEquals(new int[]{11250,85000,3750},counts(false,false,.25,false));
        assertArrayEquals(new int[]{13500,76500,10000},counts(false,false,0,true));
    }
    @Test public void ConsumablesHaveNoBreakEventButMasterCapeCanSaveThem(){
        assertArrayEquals(new int[]{100000,0,0},counts(true,true,.5,false));
        assertArrayEquals(new int[]{90000,0,10000},counts(true,false,.5,true));
    }
    private static int[] counts(boolean consumed,boolean collected,double protection,boolean cape){int[] result=new int[3];for(int i=0;i<100000;i++){
        Native950RangedShots.Fate fate=Native950RangedAmmoEconomy.distribution(consumed,collected,(i+.5)/100000,protection,cape);
        result[fate==DESTROYED?0:fate==DROPPED?1:2]++;}return result;}
}
