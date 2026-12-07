package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import java.nio.file.Paths;
import java.nio.ByteBuffer;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;
/** Encrypted Fill/Empty and lossless schema checkpoint for large stone-spirit stacks. */
public final class Native950OreBoxWideAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception {
  if(args.length!=1)throw new IllegalArgumentException("Supply950cache");System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){check(f);}return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS:encrypted ore-box Fill/Empty,200000/MAX_VALUE spirits, complete save codec, partial overflow capacity and full backpack; "+checks+" assertions. No account files.");
 }
 private static void check(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception {
  for(int count:new int[]{200000,Integer.MAX_VALUE}) {
   f.clear();f.player.getOreBoxContents().clear();f.give(44779,1);f.give(44799,count);f.run(2);f.button(44779,1);f.run(1);
   require(f.amount(44799)==0&&Native950OreBox.stored(f.player,44799)==count,"Fill truncated spirits "+count);
   Native950SkillProgress progress=Native950SkillProgress.capture(f.player);require(ByteBuffer.wrap(progress.encode()).getInt()==6,"Wide contents used narrow save");
   Native950Save save=Native950Skilling.containers(f.player).saveSnapshot("orewide",f.player.getX(),f.player.getY(),f.player.getPlane()).withSkillProgress(progress);
   byte[] encoded=Native950SaveStore.encode(save);Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
   Native950Save reloaded=(Native950Save)decode.invoke(null,encoded,"orewide");f.player.getOreBoxContents().clear();reloaded.skillProgress().restore(f.player);
   require(Native950OreBox.stored(f.player,44799)==count,"Complete profile lost stored spirits");
   f.button(44779,2);f.run(1);require(f.amount(44799)==count&&Native950OreBox.stored(f.player,44799)==0,"Empty truncated spirits "+count);
   f.button(44779,2);f.run(1);require(f.amount(44799)==count,"Repeated Empty duplicated spirits");
  }
  f.clear();f.player.getOreBoxContents().clear();f.give(44779,1);f.give(44799,25);f.player.getOreBoxContents().put(44799,Integer.MAX_VALUE-10);f.run(2);
  f.button(44779,1);f.run(1);require(f.amount(44799)==15&&Native950OreBox.stored(f.player,44799)==Integer.MAX_VALUE,"Fill lost excess beyond stack limit");
  f.button(44779,2);f.run(1);require(f.amount(44799)==Integer.MAX_VALUE&&Native950OreBox.stored(f.player,44799)==15,"Empty overflow lost remainder");
  f.clear();f.player.getOreBoxContents().clear();f.player.getOreBoxContents().put(44799,200000);f.give(44779,1);f.give(1511,27);f.run(2);f.button(44779,2);f.run(1);
  require(f.amount(44799)==0&&Native950OreBox.stored(f.player,44799)==200000,"Full backpack lost stored spirits");
  f.player.getInventory().items.set(27,null);f.run(2);f.button(44779,2);f.run(1);require(f.amount(44799)==200000,"Freed backpack slot could not accept spirits");
 }
 private static void require(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
}
