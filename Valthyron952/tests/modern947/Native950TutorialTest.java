package com.rs.game.player.client;
import org.junit.Test;import static org.junit.Assert.*;
/** Corrupt optional progress must never become a completed tutorial or wrap to a valid byte. */
public final class Native950TutorialTest {
 @Test public void absentExtensionMeansNotStarted(){Native950Tutorial.State s=Native950Tutorial.decode(null);assertNotNull(s);assertEquals(0,s.status);assertEquals(0,s.stage);assertNull(Native950Tutorial.encode(s));}
 @Test public void everyPausedStageAndPartialOreSurvives(){for(int status=1;status<=3;status++)for(int stage=0;stage<=4;stage++)for(int bits=0;bits<=(stage==2?2:0);bits++){Native950Tutorial.State old=new Native950Tutorial.State(status,stage,bits);Native950Tutorial.State s=Native950Tutorial.decode(Native950Tutorial.encode(old));assertNotNull(s);assertEquals(status,s.status);assertEquals(stage,s.stage);assertEquals(bits,s.ores);}}
 @Test public void noncanonicalCompletionAndOreStatesAreRejected(){for(byte[] b:new byte[][]{{1,4,4,0},{1,1,5,0},{1,0,1,0},{1,1,2,3},{1,1,3,1},{2,1,1,0},{1,1,1},{1,1,1,0,0},{1,-1,0,0}})assertNull(Native950Tutorial.decode(b));assertNotNull(Native950Tutorial.decode(new byte[]{1,4,5,0}));}
 @Test public void encodingCannotWrapOutOfRangeValues(){for(Native950Tutorial.State s:new Native950Tutorial.State[]{new Native950Tutorial.State(256,0,0),new Native950Tutorial.State(1,256,0),new Native950Tutorial.State(1,2,256),new Native950Tutorial.State(-1,0,0)}){try{Native950Tutorial.encode(s);fail("Integer overflow accepted");}catch(IllegalArgumentException expected){}}}
}