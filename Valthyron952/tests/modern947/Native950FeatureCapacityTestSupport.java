package com.rs.game.player.client;
import com.rs.game.player.Player;import java.io.*;
/** Saturates the configured envelope, preserving every pre-existing feature under test. */
final class Native950FeatureCapacityTestSupport {
 static void fill(Player p,int slack){try{int tag=60000;while(true){ByteArrayOutputStream b=new ByteArrayOutputStream();Native950FeatureState.stored(p).encode(new DataOutputStream(b));int size=Math.max(8,b.size());int remaining=Native950FeatureState.MAX_BYTES-size-slack;if(remaining<6)return;int n=Math.min(Native950FeatureState.MAX_FIELD_BYTES,remaining-6);Native950FeatureState.put(p,tag++,new byte[n]);}}catch(IOException impossible){throw new AssertionError(impossible);}}
}
