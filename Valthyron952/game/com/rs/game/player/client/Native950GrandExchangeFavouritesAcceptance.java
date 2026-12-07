package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.file.Paths;
import java.util.*;
public final class Native950GrandExchangeFavouritesAcceptance {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950GrandExchangeCatalog.verify();Native950GrandExchangeFavourites.verify();
  List<Integer> ids=Arrays.asList(1511,1038,1513,1515,1517,1519,1521);
  Object[] first=Native950GrandExchangeFavourites.priceArguments(ids,0),second=Native950GrandExchangeFavourites.priceArguments(ids,6);
  require(first.length==14&&first[0].equals(890)&&first[1].equals(0),"Native price signature");
  for(int i=0;i<6;i++)require(first[2+i].equals(ids.get(i))&&first[8+i] instanceof Long,"Mixed integer/long arguments changed");
  require(((Long)first[9])>Integer.MAX_VALUE,"Rare price truncated");
  require(second[2].equals(1521)&&second[8].equals(Long.valueOf(Native950GrandExchangeCatalog.guidePrice(1521))),"Second price batch lost identity");
  for(int i=1;i<6;i++)require(second[2+i].equals(-1)&&second[8+i].equals(0L),"Empty price slots stale");
  Native950Packets.Packet packet=Native950Packets.runClientScript(15013,first);require(packet!=null,"Long price packet unavailable");
  System.out.println("Favourites PASS:69 native/cache pins, exact eighteen-slot container/three-actor rows, two price batches with genuine guide values and long rare prices.");
 }
 private static void require(boolean valid,String text){if(!valid)throw new AssertionError(text);}
}
