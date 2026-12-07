package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import java.nio.file.Paths;
public final class AnticipationPresentationProbe{
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  System.out.println("ANTICIPATION "+GeneralRequirementMap.getMap(14710).getValues());
  HexPresentationProbe.sequence(18094);
  Native950AbilityPresentation.Visual v=Native950AbilityPresentation.resolve(Native950AbilityBook.byName("Anticipation"),18094);
  System.out.println("BUNDLE sequence="+v.sequence+" cast="+v.cast+" impact="+v.impact+" projectile="+v.projectile);
  System.exit(0);
 }
}
