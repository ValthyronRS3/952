package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950TelemetryPackets;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;
public final class Native950RuneMetricsTest {
 @Test public void nativeFullGridFixtureHasColumnMajorCellsAndAbsentSentinel() throws Exception {
  int[] cols={7,9};int[] rows={1,2};int[][] cells={{10,Integer.MIN_VALUE},{20,-1}};
  Native950TelemetryPackets.Grid grid=new Native950TelemetryPackets.Grid(4,cols,rows,cells);
  cols[0]=999;rows[0]=999;cells[0][0]=999;
  byte[] body=Native950TelemetryPackets.full(grid).payload();
  assertArrayEquals(hex("01 00000004 02 00000007 00000009 02 00000001 00000002 ff 01 0000000a 00 ff 01 00000014 01 ffffffff"),body);
  byte[] frame=Native950TelemetryPackets.full(grid).frame(()->0);assertEquals(128,frame[0]&255);assertEquals(185,frame[1]&255);assertEquals(body.length,((frame[2]&255)<<8)|(frame[3]&255));
 }
 @Test public void nativeDeltasUpdateOnlyCellsWithoutResettingLayout(){
  Native950TelemetryPackets.Grid grid=new Native950TelemetryPackets.Grid(4,new int[]{7},new int[]{1,2},new int[][]{{10,-1}});
  assertArrayEquals(hex("00 00 00 0000000a 01 ffffffff ff ff ff"),Native950TelemetryPackets.values(grid).payload());
  assertArrayEquals(hex("ff"),Native950TelemetryPackets.values().payload());
 }
 @Test public void nativeLimitsAndDuplicateKeysRefuseMalformedGrid() {
  rejects(()->new Native950TelemetryPackets.Grid(1,new int[]{1,1},new int[]{1},new int[][]{{1},{2}}));
  rejects(()->new Native950TelemetryPackets.Grid(1,new int[]{1},new int[]{1,1},new int[][]{{1,2}}));
  rejects(()->new Native950TelemetryPackets.Grid(1,new int[40],new int[0],new int[40][0]));
  Native950TelemetryPackets.Grid g=new Native950TelemetryPackets.Grid(1,new int[0],new int[0],new int[0][]);
  rejects(()->Native950TelemetryPackets.full(g,g));
 }
 @Test public void savedMetricsRoundTripIncludesEverySkillAndBoundedDrops() {
  Native950RuneMetrics.State s=new Native950RuneMetrics.State();s.paused=true;s.elapsed=99999;s.damage=32;s.kills=5;s.deaths=1;s.maxHit=31;s.dropsValue=900;
  for(int i=0;i<29;i++)s.xp[i]=1234567L*i;for(int i=0;i<32;i++)s.drops.put(i,1000+i);
  byte[] bytes=Native950RuneMetrics.encode(s);assertTrue(bytes.length<1024);
  Native950RuneMetrics.State read=Native950RuneMetrics.decode(bytes);assertArrayEquals(bytes,Native950RuneMetrics.encode(read));assertEquals(29,read.xp.length);
  for(int i=0;i<bytes.length;i++)assertEquals(0,Native950RuneMetrics.decode(Arrays.copyOf(bytes,i)).kills);
  byte[] unknown=bytes.clone();unknown[0]=4;assertEquals(0,Native950RuneMetrics.decode(unknown).elapsed);
 }
 @Test public void arithmeticClampsWithoutWrapping() {
  assertEquals(Long.MAX_VALUE,Native950RuneMetrics.add(Long.MAX_VALUE-2,3));assertEquals(Integer.MAX_VALUE,Native950RuneMetrics.rate(Long.MAX_VALUE,1,3600000));
  assertEquals(600,Native950RuneMetrics.rate(100,600000,3600000));assertEquals(0,Native950RuneMetrics.rate(100,0,3600000));
  assertEquals(0,Native950RuneMetrics.clamp(-1));assertEquals(Integer.MAX_VALUE,Native950RuneMetrics.clamp(Long.MAX_VALUE));
 }
 @Test public void actualXpDeltaIsNotSeededFromOldProgressAndSurvivesRelog() {
  EmbeddedChannel c=new EmbeddedChannel();Player p=Player.createNative950("metric-test",new WorldTile(3217,3257,0),c);
  try {
   p.getSkills().setXp(Skills.WOODCUTTING,1000);Native950RuneMetrics.bootstrap(p);
   assertEquals(0,Native950RuneMetrics.state(p).xp[Skills.WOODCUTTING]);
   p.getSkills().setXp(Skills.WOODCUTTING,1025);Native950RuneMetrics.tick(p);
   assertEquals(250,Native950RuneMetrics.state(p).xp[Skills.WOODCUTTING]);
   Native950RuneMetrics.damage(p,10);Native950RuneMetrics.kill(p);Native950RuneMetrics.death(p);
   Native950RuneMetrics.State s=Native950RuneMetrics.state(p);assertEquals(100,s.damage);assertEquals(100,s.maxHit);assertEquals(1,s.kills);assertEquals(1,s.deaths);
   s.paused=true;p.getSkills().setXp(Skills.WOODCUTTING,1050);Native950RuneMetrics.tick(p);s.paused=false;Native950RuneMetrics.tick(p);assertEquals(250,s.xp[Skills.WOODCUTTING]);
   Native950RuneMetrics.close(p);Native950RuneMetrics.bootstrap(p);assertEquals(250,Native950RuneMetrics.state(p).xp[Skills.WOODCUTTING]);
  } finally {Native950RuneMetrics.close(p);c.finishAndReleaseAll();}
 }
 @Test public void equippedPreviewPreservesGearAndMasksOnlyBodyKits()throws Exception {
  int[] kits={1,2,3,4,5,6,7},colours=new int[10],gear=new int[16];Arrays.fill(gear,-1);gear[3]=58486;gear[4]=1117;
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(Native950Packets.appearancePreview(true,kits,colours,gear,1<<6).payload()));
  assertEquals(0,in.readUnsignedByte());int[] positions=new int[16];for(int i=0;i<16;i++)positions[i]=leb(in);
  assertEquals(58486+2048,positions[3]);assertEquals(1117+2048,positions[4]);assertEquals(0,positions[6]);assertEquals(8,positions[7]);assertEquals(0,in.readUnsignedShort());assertEquals(22,in.available());
 }
 @Test public void absentEtaIsOmittedFromPositionalDeltas(){Native950TelemetryPackets.Grid g=new Native950TelemetryPackets.Grid(1,new int[]{0},new int[]{1,4},new int[][]{{10,Integer.MIN_VALUE}});assertArrayEquals(hex("00 00 00 0000000a ff ff ff"),Native950TelemetryPackets.values(g).payload());}
 @Test public void selectedRowsUseActualClientLabelsAndHiddenRowsRestore(){Native950RuneMetrics.State s=new Native950RuneMetrics.State();assertArrayEquals(new int[]{0},Native950RuneMetrics.xpRows(s));assertEquals(1,Native950RuneMetrics.rowGroup(1681,30));assertEquals(2,Native950RuneMetrics.rowGroup(1681,24));assertEquals(3,Native950RuneMetrics.rowGroup(1588,15));assertEquals(-1,Native950RuneMetrics.keyForRow(s,2,0));assertEquals(32,Native950RuneMetrics.keyForRow(s,2,1));assertEquals(31,Native950RuneMetrics.keyForRow(s,3,1));assertTrue(Native950RuneMetrics.addRow(s,18));assertArrayEquals(new int[]{0,18},Native950RuneMetrics.xpRows(s));assertEquals(18,Native950RuneMetrics.keyForRow(s,1,1));assertTrue(Native950RuneMetrics.rowAction(s,18,6));assertFalse(Native950RuneMetrics.shown(s,18));assertEquals(-1,Native950RuneMetrics.keyForRow(s,1,1));assertTrue(Native950RuneMetrics.addRow(s,18));assertTrue(Native950RuneMetrics.rowAction(s,18,7));assertEquals(0,s.selectedRows&(1L<<18));assertTrue(Native950RuneMetrics.addRow(s,18));assertEquals(0,s.suppressedRows&(1L<<18));assertFalse(Native950RuneMetrics.addRow(s,33));}
 @Test public void rowResetPreservesOtherRowsAndGraphTotals(){Native950RuneMetrics.State s=new Native950RuneMetrics.State();s.xp[Skills.WOODCUTTING]=1000;s.xp[Skills.FISHING]=250;s.elapsed=5000;Native950RuneMetrics.addRow(s,18);assertTrue(Native950RuneMetrics.rowAction(s,18,9));assertEquals(1000,s.xpReset[18]);assertEquals(5000,s.xpResetTime[18]);assertEquals(1250,Native950RuneMetrics.xpTotal(s,0));assertEquals(1000,Native950RuneMetrics.xpTotal(s,18));assertEquals(0,s.xpReset[15]);s.damage=800;s.kills=2;assertTrue(Native950RuneMetrics.rowAction(s,32,9));assertEquals(0,s.damage);assertEquals(0,s.kills);assertEquals(5000,s.combatStart);}
 @Test public void rowPreferencesAndSparseResetsMigrateVersion2() {Native950RuneMetrics.State s=new Native950RuneMetrics.State();s.xp[8]=500;s.elapsed=9000;byte[] current=Native950RuneMetrics.encode(s);byte[] old=Arrays.copyOf(current,current.length-41);old[0]=2;Native950RuneMetrics.State migrated=Native950RuneMetrics.decode(old);assertEquals(500,migrated.xp[8]);assertArrayEquals(new int[]{0},Native950RuneMetrics.xpRows(migrated));Native950RuneMetrics.addRow(s,18);Native950RuneMetrics.rowAction(s,18,9);Native950RuneMetrics.rowAction(s,18,6);byte[] raw=Native950RuneMetrics.encode(s);Native950RuneMetrics.State restored=Native950RuneMetrics.decode(raw);assertArrayEquals(raw,Native950RuneMetrics.encode(restored));assertEquals(500,restored.xpReset[18]);assertFalse(Native950RuneMetrics.shown(restored,18));assertTrue(Native950RuneMetrics.addRow(restored,18));assertEquals(500,restored.xpReset[18]);}
 private static int leb(DataInputStream in)throws Exception{int value=0,b,shift=0;do{b=in.readUnsignedByte();value|=(b&127)<<shift;shift+=7;}while((b&128)!=0);return value;}
 private static void rejects(Runnable r){try{r.run();fail("expected rejection");}catch(IllegalArgumentException expected){}}
 private static byte[] hex(String v){String[] parts=v.replace(" ","").split("(?<=\\G..)");byte[] b=new byte[parts.length];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(parts[i],16);return b;}
}
