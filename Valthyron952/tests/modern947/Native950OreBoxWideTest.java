package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.nio.ByteBuffer;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;
public class Native950OreBoxWideTest {
 @Rule public TemporaryFolder temp=new TemporaryFolder();
 private final EmbeddedChannel channel=new EmbeddedChannel();
 private final Player p=Player.createNative950("orewide",new WorldTile(3217,3258,0),channel);
 @After public void close(){channel.finishAndReleaseAll();}
 private Native950SkillProgress roundTrip(Native950SkillProgress before)throws Exception {
  return Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(before.encode())));
 }
 @Test public void spiritsHaveStackCapacityWhileOresKeepTheirPublishedLimits(){
  assertEquals(Integer.MAX_VALUE,Native950MiningData.boxItem(44799).capacity(1));
  assertEquals(Integer.MAX_VALUE,Native950MiningData.boxItem(44802).capacity(99));
  assertEquals(100,Native950MiningData.boxItem(436).capacity(1));assertEquals(120,Native950MiningData.boxItem(436).capacity(99));
 }
 @Test public void spiritCountsAboveBothOldLimitsSurviveEntireSaveAndFeatureTail()throws Exception {
  p.getOreBoxContents().put(436,120);p.getOreBoxContents().put(44799,200000);p.getOreBoxContents().put(44800,Integer.MAX_VALUE);
  Native950FeatureState.put(p,13,new byte[]{5,4,3});
  Native950SkillProgress before=Native950SkillProgress.capture(p);assertEquals(6,ByteBuffer.wrap(before.encode()).getInt());
  assertEquals(before,roundTrip(before));
  int[] ids=new int[28];Arrays.fill(ids,-1);Native950Save save=new Native950Save("orewide",3217,3258,0,ids,new int[28],new int[0],new int[0]).withSkillProgress(before);
  Native950SaveStore store=new Native950SaveStore(temp.newFolder().toPath());store.save(save);Native950SkillProgress after=store.load("orewide").skillProgress();
  p.getOreBoxContents().clear();after.restore(p);
  assertEquals(200000,Native950OreBox.stored(p,44799));assertEquals(Integer.MAX_VALUE,Native950OreBox.stored(p,44800));assertEquals(120,Native950OreBox.stored(p,436));
  assertArrayEquals(new byte[]{5,4,3},Native950FeatureState.stored(p).get(13));
 }
 @Test public void existingSmallStacksKeepTheVersionFiveLayout()throws Exception {
  p.getOreBoxContents().put(44799,120);Native950SkillProgress before=Native950SkillProgress.capture(p);
  assertEquals(5,ByteBuffer.wrap(before.encode()).getInt());assertEquals(before,roundTrip(before));
  p.getOreBoxContents().put(44799,65535);before=Native950SkillProgress.capture(p);
  assertEquals(5,ByteBuffer.wrap(before.encode()).getInt());assertEquals(before,roundTrip(before));
 }
 @Test public void availableSpiritsKeepStackPriorityWithoutOverflowWhenBothSourcesAreLarge(){
  p.getOreBoxContents().put(44799,Integer.MAX_VALUE);
  p.getInventory().items.set(1,new com.rs.game.item.Item(44779)); // The boxed stack must actually be carried.
  p.getInventory().items.set(0,new com.rs.game.item.Item(44799,500));
  assertEquals(500,Native950OreBox.availableSpirits(p,44799)); // Never top up one batch from a second source.
  p.getInventory().items.set(0,new com.rs.game.item.Item(44799,Integer.MAX_VALUE));
  assertEquals(Integer.MAX_VALUE,Native950OreBox.availableSpirits(p,44799)); // Two max-sized stacks cannot wrap.
  p.getInventory().items.set(0,null);
  assertEquals(Integer.MAX_VALUE,Native950OreBox.availableSpirits(p,44799)); // The carried box becomes the source.
  p.getInventory().items.set(1,null);
  assertEquals(0,Native950OreBox.availableSpirits(p,44799)); // Banked or otherwise absent boxes are unavailable.
 }
 @Test public void invalidOreCountIsStillRefusedInsteadOfSilentlyClamped(){
  try{Native950OreBox.validateSnapshot(new int[]{436,151});fail("Overfull ore accepted");}catch(IllegalArgumentException expected){}
  assertArrayEquals(new int[]{44799,Integer.MAX_VALUE},Native950OreBox.validateSnapshot(new int[]{44799,Integer.MAX_VALUE}));
 }
}
