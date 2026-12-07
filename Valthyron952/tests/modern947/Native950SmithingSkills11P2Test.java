package com.rs.game.player.client;
import com.google.gson.Gson;import org.junit.*;import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;import static org.junit.Assert.*;
/**
 * SKILLS11P2 Smithing: the masterwork roster rows against the RS3 wiki recipes (Masterwork melee plate, Curved/Untempered
 * pieces, Masterwork rivets, Masterwork melee armour trim, Trimmed masterwork melee armour, Armour spikes (alloy), Masterwork
 * 2h sword parts), the masterwork piece tables, and the tag 146/147 validators. No cache needed.
 */
public class Native950SmithingSkills11P2Test {
 static final class Ing{int id,amount;}
 static final class Row{int id,bar,level,progress,quantity,gate;double xp;boolean masterwork,single,metalBank;Ing[] inputs;}
 static final class Roster{Row[] rows;}
 static Map<Integer,Row> rows;
 @BeforeClass public static void load()throws IOException{
  try(InputStream in=Native950SmithingSkills11P2Test.class.getResourceAsStream("/native950/smithing-recipes-skills11p2-950.json")){
   assertNotNull("roster resource",in);Roster r=new Gson().fromJson(new InputStreamReader(in,StandardCharsets.UTF_8),Roster.class);
   rows=new LinkedHashMap<>();for(Row row:r.rows)rows.put(row.id,row);}
 }
 static int in(Row r,int id){for(Ing i:r.inputs)if(i.id==id)return i.amount;return 0;}
 @Test public void rosterSizeAndFlags(){
  assertEquals(Native950SmithingAssets.SKILLS11P2_ROWS,rows.size());
  for(Row r:rows.values())assertTrue(r.masterwork);
 }
 @Test public void masterworkPlateChainMatchesWiki(){
  Row plate=rows.get(45993),curved=rows.get(45995),untempered=rows.get(45997),piece=rows.get(45999);
  assertEquals(1,in(plate,45991));assertEquals(10000,plate.progress);assertEquals(10.0,plate.xp,0);assertEquals(99,plate.level);
  assertEquals(1,in(curved,45993));assertEquals(10000,curved.progress);assertEquals(1,in(untempered,45995));assertEquals(10000,untempered.progress);
  assertEquals(1,in(piece,45997));assertEquals(1000,piece.progress);assertEquals(10.0,piece.xp,0);
  for(Row r:new Row[]{plate,curved,untempered,piece})assertEquals("components are not gated (wiki: proceed as far as unfinished pieces)",0,r.gate);
 }
 @Test public void rivetsTrimsAndTrimmedPiecesMatchWiki(){
  Row rivets=rows.get(46003);assertEquals(10,rivets.quantity);assertEquals(75.0,rivets.xp,0);assertEquals(300,rivets.progress);assertEquals(1,in(rivets,2353));
  Row trim=rows.get(46036);assertEquals(100.0,trim.xp,0);assertEquals(1,in(trim,44844));assertEquals(1,in(trim,46032));assertEquals(1,in(trim,46034));assertEquals(2,trim.gate);
  int[][] trimmed={{46038,45955,2,200},{46043,45960,1,100},{46048,45965,1,100},{46053,45970,5,500},{46058,45975,3,300}};
  for(int[] t:trimmed){Row r=rows.get(t[0]);assertEquals(1,in(r,t[1]));assertEquals(t[2],in(r,46036));assertEquals(t[3],r.xp,0);assertEquals(2,r.gate);}
  Row spikes=rows.get(47872);assertEquals(1000,spikes.quantity);assertEquals(1000,in(spikes,47071));assertEquals(1,in(spikes,45984));assertEquals(100.0,spikes.xp,0);
 }
 @Test public void masterworkSwordRowsMatchWiki(){
  for(int id:new int[]{57446,57447,57449}){Row r=rows.get(id);assertEquals(2,in(r,2357));assertEquals(1,in(r,57444));assertEquals(110,r.level);assertTrue(r.single&&r.metalBank);}
  assertEquals(1,in(rows.get(57448),57461));assertEquals(5,in(rows.get(57453),57444));
  Row trim=rows.get(57452);assertEquals(1,in(trim,57435));assertEquals(4,in(trim,57440));assertEquals(4,in(trim,57442));assertEquals(2000,trim.progress);
  Row sword=rows.get(57462);assertEquals(200.0,sword.xp,0);assertEquals(3,sword.gate);
 }
 @Test public void pieceTablesMatchWiki(){
  // {unfinished, lined pieces, partially riveted, rivets, riveted, final, XP x10, ticks}
  int[][] want={{46007,2,46009,20,46010,45955,2000,10},{46012,5,46014,50,46015,45970,5000,25},{46017,3,46019,30,46020,45975,3000,15},{46022,1,46024,10,46025,45960,1000,5},{46027,1,46029,10,46030,45965,1000,5}};
  assertArrayEquals(want,Native950SmithingMasterwork.PIECES);
  assertEquals(1001,Native950SmithingMasterwork.FOLDS);assertEquals(60,Native950SmithingMasterwork.FOLD_SET);assertEquals(5,Native950SmithingMasterwork.RIVET_TICKS);
  int total=0;for(int[] p:want)total+=p[3];assertEquals("wiki: 120 rivets for a full set",120,total);
 }
 @Test public void savedStateValidators(){
  assertTrue(Native950SmithingMasterwork.validSaved(new byte[]{1,0,0,0x0F,(byte)0xFF}));
  assertFalse(Native950SmithingMasterwork.validSaved(new byte[]{1,0,0,0x10,0}));
  assertFalse(Native950SmithingMasterwork.validSaved(new byte[]{1,0,0,0,0}));
  assertTrue(Native950SmithingWorkshop.validSaved(new byte[]{1,0,0x0F,0x42,0x40,0,0,0,0x7F}));
  assertFalse(Native950SmithingWorkshop.validSaved(new byte[]{1,0,0x0F,0x42,0x41,0,0,0,0}));
  assertFalse(Native950SmithingWorkshop.validSaved(new byte[]{2,0,0,0,1,0,0,0,0}));
 }
}
