package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.Paths;
public class RoguesDenVerify {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    Native950ObjectDestinations.verifyCacheBindings();
    System.out.println("nav pins OK");
    System.out.println("martin authored="+Native950RoguesDen.isAuthoredRow(2270,3040,4964,0));
    System.out.println("emerald authored="+Native950RoguesDen.isAuthoredRow(14707,3030,4958,0));
    System.out.println("region="+Native950RoguesDen.REGION);
    System.out.println("PASS");
  }
}
