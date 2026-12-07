package com.rs.game.player.client;

import com.rs.game.item.Item;
import java.io.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Durable economic state, byte bounds, exact conditional reward partitions and source admission. */
public final class Native950CluesTest {
 private static byte[] state(int phase,int index,int total,int done,int completed,Item[]... rewards)throws Exception{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
  out.writeByte(1);out.writeByte(phase);out.writeByte(index);out.writeByte(total);out.writeByte(done);out.writeInt(completed);out.writeShort(rewards.length);
  for(Item[] reward:rewards){out.writeByte(reward.length);for(Item i:reward){out.writeInt(i.getId());out.writeInt(i.getAmount());}}
  return bytes.toByteArray();
 }
 @Test public void absentStateIsCanonical(){Native950Clues.State s=Native950Clues.decode(null);assertNotNull(s);assertEquals(0,s.phase);assertEquals(-1,s.index);assertNull(Native950Clues.encode(s));}
 @Test public void everyActiveProgressAndBoxRoundTrips()throws Exception{
  for(int phase=1;phase<=2;phase++)for(int index=0;index<6;index++)for(int total=3;total<=5;total++)for(int done=phase==2?1:0;done<total;done++){
   byte[] raw=state(phase,index,total,done,17);Native950Clues.State s=Native950Clues.decode(raw);assertNotNull(s);assertArrayEquals(raw,Native950Clues.encode(s));
  }
 }
 @Test public void invalidProgressAndCountersFailClosed()throws Exception{
  for(int[] v:new int[][]{{0,0,0,0,0},{0,-1,3,0,0},{0,-1,0,1,0},{3,0,3,0,0},{1,-1,3,0,0},{1,6,3,0,0},{1,0,2,0,0},{1,0,6,0,0},{1,0,3,3,0},{2,0,3,0,0},{0,-1,0,0,-1}}){byte[] raw=state(v[0],v[1],v[2],v[3],v[4]);assertNull(Arrays.toString(v),Native950Clues.decode(raw));try{Native950Clues.validateSaved(raw);fail("Invalid save admitted");}catch(IOException expected){}}
 }
 @Test public void truncatedAndTrailingBytesAreRejected()throws Exception{
  byte[] raw=state(0,-1,0,0,1,new Item[]{new Item(995,5000),new Item(556,150)});
  for(int n=0;n<raw.length;n++)assertNull(Native950Clues.decode(Arrays.copyOf(raw,n)));
  assertNull(Native950Clues.decode(Arrays.copyOf(raw,raw.length+1)));raw[0]=2;assertNull(Native950Clues.decode(raw));
 }
 @Test public void invalidRewardIdentityAmountAndCountAreRejected()throws Exception{
  for(Item[] reward:new Item[][]{{},{new Item(995,1)},{new Item(995,0),new Item(556,150)},{new Item(995,5001),new Item(556,150)},{new Item(1205,1),new Item(556,150)},{new Item(42010,2),new Item(995,5000)}})assertNull(Native950Clues.decode(state(0,-1,0,0,1,reward)));
 }
 @Test public void maxQueueRoundTripsAndOverflowFails()throws Exception{
  Native950Clues.State s=new Native950Clues.State();s.completed=Integer.MAX_VALUE;
  for(int i=0;i<128;i++)s.caskets.add(new Item[]{new Item(995,5000),new Item(556,150)});
  assertEquals(128,Native950Clues.decode(Native950Clues.encode(s)).caskets.size());
  s.caskets.add(new Item[]{new Item(995,5000),new Item(556,150)});try{Native950Clues.encode(s);fail("Queue overflow accepted");}catch(IllegalArgumentException expected){}
 }
 @Test public void encoderCannotWrapIntegersIntoValidByteValues(){
  for(int value:new int[]{-1,256,Integer.MAX_VALUE}){Native950Clues.State s=new Native950Clues.State();s.phase=value;try{Native950Clues.encode(s);fail("Wrapped phase");}catch(IllegalArgumentException expected){}}
  Native950Clues.State s=new Native950Clues.State();s.phase=1;s.index=0;s.total=3;s.done=256;try{Native950Clues.encode(s);fail("Wrapped progress");}catch(IllegalArgumentException expected){}
 }
 @Test public void everyConditionalRewardWeightIsReachable(){
  Native950ClueRewards.verifyRows();for(char table:new char[]{'U','C','S'}){Map<Native950ClueRewards.Row,Integer> counts=new IdentityHashMap<>();int total=table=='U'?146:table=='C'?870:1920;
   for(int i=0;i<total;i++){Native950ClueRewards.Row row=Native950ClueRewards.choose(table,i);counts.put(row,counts.getOrDefault(row,0)+1);}
   for(Native950ClueRewards.Row row:Native950ClueRewards.ROWS)if(row.table==table)assertEquals(row.weight,(int)counts.get(row));
   for(int roll:new int[]{-1,total})try{Native950ClueRewards.choose(table,roll);fail("Out-of-range roll accepted");}catch(IllegalArgumentException expected){}
  }
 }
 // r6 drops: sources are the harvested wiki tables' "Sealed clue scroll (easy)" tertiary rows (drops-950.tsv), e.g.
 // Goblin, Goblin (Lumbridge) and Man at 1/128; 12356 (Goblin, drop table 1) now qualifies, cows and chickens never do.
 @Test public void easyClueSourcesFollowTheWikiDropTables(){for(int id:new int[]{3264,3265,3266,3267,12353,12354,12355,12356,12357,7873,1})assertTrue(""+id,Native950Clues.dropSource(id));for(int id:new int[]{-1,3263,3268,41,81,12352,12358,11259})assertFalse(""+id,Native950Clues.dropSource(id));Native950DropTables.Row goblin=Native950DropTables.easyClue(12353);assertEquals(1,goblin.numerator);assertEquals(128,goblin.denominator);}
 @Test public void invalidEconomicFeatureCannotBeRestored()throws Exception{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.EMPTY.with(14,new byte[]{1}).encode(new DataOutputStream(bytes));
  try{Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));fail("Corrupt economic feature ignored");}catch(IOException expected){}
 }
}
