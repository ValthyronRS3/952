package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
public final class FishingAuditProbe {
  static String sha(int index,int shift,int id)throws Exception{byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));if(raw==null)return "MISSING";StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format("%02x",b&255));return h.toString();}
  public static void main(String[] a)throws Exception{
    Cache.initFlatReadOnly(Paths.get(a[0]));
    Native950IdValidity v=Native950IdValidity.get();
    int[] npcs={233,234,235,236,309,310,311,312,313,314,315,316,317,318,319,320,321,322,323,324,325,326,327,328,329,330,800,927,952,1174,1176,1177,1178,1189,1190,1236,1237,1238,1331,1332,1333,1399,1405,1406,2067,2068,2722,2724,2859,3019,3574,3575,3804,3848,4908,5470,5471,5748,5749,6267,6996,7044,7045,7046,7636,7862,7863,8647,13274,13275,13276,14907,15020,20104,21020,21021,21022,21157,21778,21779,21780,22033,22344,23132,23133,23134,24571,24572,24573,24574,25215,25285,26458,26459,26460,26461,26462,26463,26464,26945,26946,26947,26948,26949,26950,26951,28871,30755,32755,32756,32757,32758,32759,32760,32761,32777,8841,8842,23136,25221,25222,25247,25223,25224,25218,25219,25230,25232,25234,7415,23192,23193,411,19298,21776,21777,25225,25226,22083,22084,23135};
    System.out.println("== NPCS: id\tname\tsize\tcombat\toptions\tverdict\tparams\tsha");
    for(int id:npcs){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);String opts=Arrays.toString(d.menuOptions);
      System.out.println("NPC\t"+id+"\t"+d.name+"\t"+d.size+"\t"+d.combatLevel+"\t"+opts+"\t"+v.verdict(Native950IdValidity.Kind.NPC,id)+"\t"+(d.clientScriptData==null?"{}":new TreeMap<Integer,Object>(d.clientScriptData))+"\t"+sha(18,7,id));}
    int[] items={301,303,305,307,309,311,313,314,10087,11323,13431,11324,11326,15263,3157,3159,1585,10129,14109,14101,35719,35720,36953,36959,42276,42241,30076,51306,55302,60684,37762,5001,5004,3379,2148,15264,15270,42249,42256,42265,40287,40289,40291,37764,37766,37768,35721,35722,35723,34727,19947,21520,405,407,401,1059,1061,11328,11330,11332,3150,3142,10138,7944,389,395,383,371,359,377,363,341,353,349,331,335,345,327,321,317,13435,6209,6660,6664,2514,20908,43853,43859,47880,47881,29656,29664,1925,11334,11336,11338,11340,11342,11344,11346,11348,11350,11352,11354,11356,11358,11360,11362,11364,11366};
    System.out.println("== ITEMS: id\tname\tstack\tequipSlot\tinvOptions\tverdict\tparams\tsha");
    for(int id:items){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
      System.out.println("ITEM\t"+id+"\t"+d.name+"\t"+d.stackable+"\t"+d.equipSlot+"\t"+Arrays.toString(d.inventoryOptions)+"\t"+v.verdict(Native950IdValidity.Kind.ITEM,id)+"\t"+(d.clientScriptData==null?"{}":new TreeMap<Integer,Object>(d.clientScriptData))+"\t"+sha(19,8,id));}
    int[] structs={39732,39733,39734,39735,39736,39737,39738,39739};
    System.out.println("== STRUCTS");
    for(int s:structs){RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(s);System.out.println("STRUCT\t"+s+"\t"+(m==null?"null":m.getValues())+"\t"+sha(22,5,s));}
    int[] seqs={618,619,620,621,622,1193,897,6709,6710,6711,6704,6705,6707,6708,623,10269,10270,10271,10272,10273,10274,10275,10276,10277,10278,10279,10280,10281,10282,10283,10284,10285,10286,10287,10288,10289,10290,10291,10292,10293,10294,10295,10296,10297,10298,10299,10300,26017,28292,20298,17084,23793,31055,31417,1030,1031,3037,4007,5420};
    System.out.println("== SEQUENCES");
    for(int s:seqs){AnimationDefinitions d=null;try{d=AnimationDefinitions.getAnimationDefinitions(s);}catch(Throwable t){}System.out.println("SEQ\t"+s+"\t"+(d==null?"null":("dur="+d.getEmoteTime()+" frames="+(d.anIntArray2139==null?-1:d.anIntArray2139.length)))+"\t"+sha(20,7,s));}
  }
}
