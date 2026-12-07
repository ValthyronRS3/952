package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950FirstAgeCoinAcceptance {
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));try{Native950World.getInstance().execute(()->{try(Native950MagicFourthPassAcceptance.Fixture f=new Native950MagicFourthPassAcceptance.Fixture()){
  for(boolean high:new boolean[]{false,true}){f.clear();f.level(Skills.MAGIC,99);f.give(44819,1);f.give(554,high?5:3);f.give(561,1);f.run(2);double xp=f.xp(Skills.MAGIC),rate=f.rate(Skills.MAGIC);f.cast(561,44819,high?"High Level Alchemy":"Low Level Alchemy");f.run(10);if(f.amount(44819)!=0||f.amount(995)!=(high?1000000:666666)||f.amount(554)!=0||f.amount(561)!=0||Math.abs(f.xp(Skills.MAGIC)-xp-(high?65:31)*rate)>0.01)throw new AssertionError("First Age coin cast "+high);}
 }return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}System.out.println("PASS Native950FirstAgeCoinAcceptance: actual low/high alchemy inputs, coins, runes and XP");System.exit(0);}
}
