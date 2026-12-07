package com.rs.game.player.client;
import com.rs.cache.Cache;import java.nio.file.Paths;
public class SweptVerify {
  public static void main(String[]a)throws Exception{
    Cache.initFlatReadOnly(Paths.get(a[0]));
    boolean ok=Native950QuestRegistry.implemented(153);
    Object m=Native950QuestRegistry.implementation(153);
    System.out.println("implemented="+ok+" class="+(m==null?"null":m.getClass().getSimpleName()));
    if(m instanceof Native950QuestModule){
      try{ ((Native950QuestModule)m).verifyCacheBindings(); System.out.println("pins=OK"); }
      catch(Throwable t){ System.out.println("pins=FAIL "+t); t.printStackTrace(); }
    }
  }
}
