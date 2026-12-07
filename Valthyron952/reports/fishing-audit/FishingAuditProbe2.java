package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
/** Supplementary audit probe: tool variants, DSF baits, extra spot NPCs not covered by FishingAuditProbe. */
public final class FishingAuditProbe2 {
  static String sha(int index,int shift,int id)throws Exception{byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));if(raw==null)return "MISSING";StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format("%02x",b&255));return h.toString();}
  public static void main(String[] a)throws Exception{
    Cache.initFlatReadOnly(Paths.get(a[0]));
    Native950IdValidity v=Native950IdValidity.get();
    int[] items={50153,60101,60102,60103,20891,20892,42238,42239,42240,42237,51309,52970,43853,43859,47880,47881,20907,20902,304,308,310,312,302,306,13432,17794,17795,17796,42277,10130,6893,7956,406,1060,1062,5005,3380,26896,43858,43862,44555,44556,44557,40288,40290,40292,10139,11325,11327,11329,11331,11333,2140,2142,2144,2146,2150,2152,2154,2156};
    System.out.println("== ITEMS: id\tname\tstack\tequipSlot\tinvOptions\tverdict\tparams\tsha");
    for(int id:items){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d==null){System.out.println("ITEM\t"+id+"\tnull");continue;}
      System.out.println("ITEM\t"+id+"\t"+d.name+"\t"+d.stackable+"\t"+d.equipSlot+"\t"+Arrays.toString(d.inventoryOptions)+"\t"+v.verdict(Native950IdValidity.Kind.ITEM,id)+"\t"+(d.clientScriptData==null?"{}":new TreeMap<Integer,Object>(d.clientScriptData))+"\t"+sha(19,8,id));}
    int[] npcs={2725,21628,2726,2727,2724,2859,13276,26998,7862,7863,14907,15020,23132,25285,32755,32756};
    System.out.println("== NPCS: id\tname\tsize\tcombat\toptions\tverdict\tparams\tsha");
    for(int id:npcs){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);if(d==null){System.out.println("NPC\t"+id+"\tnull");continue;}
      System.out.println("NPC\t"+id+"\t"+d.name+"\t"+d.size+"\t"+d.combatLevel+"\t"+Arrays.toString(d.menuOptions)+"\t"+v.verdict(Native950IdValidity.Kind.NPC,id)+"\t"+(d.clientScriptData==null?"{}":new TreeMap<Integer,Object>(d.clientScriptData))+"\t"+sha(18,7,id));}
  }
}
