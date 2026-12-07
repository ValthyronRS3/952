import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.player.client.Native950CacheItems;
import com.rs.game.player.client.Native950EquipmentTypes;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Read-only Necromancy audit probe: decodes items, NPCs, objects and production params from the 950 cache. */
public final class NecromancyProbe {
 static String sha(int index,int id,int shift){
  try{byte[] b=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));if(b==null)return "ABSENT";
   StringBuilder s=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format("%02x",v&255));return s.toString();}
  catch(Exception e){return "ERR "+e;}
 }
 static String params(Map<Integer,Object> m){if(m==null)return "{}";TreeMap<Integer,Object> t=new TreeMap<>(m);return t.toString();}
 static void item(int id){
  ItemDefinitions d=Native950CacheItems.definition(id);
  if(d==null){System.out.println("ITEM "+id+" UNRESOLVED");return;}
  String req="";try{Native950EquipmentTypes.Type t=Native950EquipmentTypes.resolve(id);req=t==null?"type=null":("req="+t.requirements+" slot="+t.slot+" twoH="+t.twoHanded);}catch(RuntimeException e){req="type-err";}
  System.out.println("ITEM "+id+" '"+d.name+"' slot="+d.equipSlot+" stack="+d.stackable+" ops="+Arrays.toString(d.inventoryOptions)+" cert="+d.certTemplateId+" value="+d.value+" "+req+" sha="+sha(19,id,8));
  System.out.println("  params="+params(d.clientScriptData));
  int struct=d.getCSOpcode(686,-1);
  if(struct>0){RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(struct);System.out.println("  weaponStruct "+struct+" "+(m==null?"null":m.getValues())+" sha="+sha(22,struct,5));}
 }
 static void npc(int id){
  NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
  if(d==null){System.out.println("NPC "+id+" UNRESOLVED");return;}
  System.out.println("NPC "+id+" '"+d.name+"' cb="+d.combatLevel+" size="+d.size+" ops="+Arrays.toString(d.menuOptions)+" models="+(d.models==null?"null":d.models.length)+" transformTo="+(d.transformTo==null?"null":Arrays.toString(d.transformTo))+" varbit="+d.varbitId+" varp="+d.varId+" sha="+sha(18,id,7));
  System.out.println("  params="+params(d.clientScriptData));
 }
 static void object(int id){
  ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
  if(d==null){System.out.println("OBJ "+id+" UNRESOLVED");return;}
  System.out.println("OBJ "+id+" '"+d.name+"' ops="+Arrays.toString(d.options)+" size="+d.sizeX+"x"+d.sizeY+" transforms="+(d.transforms==null?"null":Arrays.toString(d.transforms))+" varbit="+d.configFileId+" varp="+d.configId+" sha="+sha(16,id,8));
  }
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  String mode=a.length>1?a[1]:"all";
  if(mode.equals("all")||mode.equals("items")){
   int[] items={55502,55503,55504,55506,55508,55510,55512,55514,55516,55518,55520,55522,55524,55526,55532,55534,55540,55542,55528,55529,
    55341,55342,55343,55344,55345,55346,55348,55350,55352,55354,55356,55358,55366,55368,55376,55378,55386,55388,55396,55398,55410,55412,55424,55426,
    55438,55440,55442,55444,55446,55452,55454,55466,55468,
    55336,55337,55338,55339,55340,55594,55595,55596,55597,55598,55599,55600,55601,55602,55604,55606,55608,55610,55612,55614,55616,55618,55620,55621,55622,
    55623,55625,55627,55629,55631,55634,55635,55636,55637,55663,55662,55664,55665,55666,55667,55644,55645,55646,55650,55651,55652,55659,55660,55661,
    55235,55236,55237,55238,55244,55245,55246,55248,55180,55191,55197,55220,55221,55222,55224,55554,56138,56143,55576,55593,55591,55564,55570,
    526,532,530,536,6729,18830,4834,1937,592,4286,56,55299,55300,55308,55316,55324,40, 55203,55208};
   for(int id:items)item(id);
  }
  if(mode.equals("all")||mode.equals("npcs")){
   int[] npcs={30430,30431,30433,30434,30435,30436,30438,30440,30442,30444,30446,30448,30450,30452,30454,30456,30458,30460,30462,30464,30466,30468,30470,30472,30474,30476,30478,30480,30484,30485,30490,30491,30494,30500,30166,30167,30168,30425,30426,30432,30482,30483,30486,30487,30488,30489,30492,30493,30495,30496,30497,30498,30499,30915,30916,30308,30285,30260,30261,30169,30200,30017,30018,30019,30020,30021,30022,30026,30033,30034,30035,30036,30119,30123,30303,30304,30362,30371,30379};
   for(int id:npcs)npc(id);
  }
  if(mode.equals("all")||mode.equals("objects")){
   int[] objs={127203,127206,127207,127208,127209,127224,127225,127315,127316,127318,127319,127326,127332,127340,127369,127370,127373,127374,127376,127380,127382,127383,127205,127371,127372,127273,127311,127317,127320,127321,127322,127323,127324,127325,127345,127352,127362,126833,126834,126520,127381,127678,127186,127187,127188,127189,127210,128807,127267,127268,127136,129025,129026,126565,126569,126570,126577,126684};
   for(int id:objs)object(id);
  }
  if(mode.equals("ids")){String kind=a[2];for(int i=3;i<a.length;i++){int id=Integer.parseInt(a[i]);if(kind.equals("item"))item(id);else if(kind.equals("npc"))npc(id);else object(id);}}
  if(mode.equals("all")||mode.equals("scan")){
   // production category scan over item index for ids 55000..57000 and category histogram
   Index index=Cache.STORE.getIndexes()[19];Map<Integer,Integer> cats=new TreeMap<>();List<String> rows=new ArrayList<>();
   for(int group:index.getTable().getValidArchiveIds())for(int file:index.getTable().getArchives()[group].getValidFileIds()){
    int id=(group<<8)|file;ItemDefinitions d=Native950CacheItems.definition(id);if(d==null||d.clientScriptData==null)continue;
    int cat=d.getCSOpcode(2640,-1);if(cat>=0)cats.merge(cat,1,Integer::sum);
    boolean necro=false;for(int k:new int[]{2655,2656,2657,2658,2659,2660,2661,2662,2663,2664}){int in=d.getCSOpcode(k,0);if(in>=55180&&in<=55700)necro=true;}
    int out=d.getCSOpcode(2989,id);
    if(cat>=0&&(necro||(id>=55180&&id<=55700)||(out>=55180&&out<=55700)))rows.add("PROD "+id+" '"+d.name+"' cat="+cat+" lvl="+d.getCSOpcode(2645,0)+" qty="+d.getCSOpcode(2653,1)+" out="+out+" xp10="+ItemDefinitions.getItemDefinitions(out).getCSOpcode(2697,-1)+" outcat="+ItemDefinitions.getItemDefinitions(out).getCSOpcode(2696,-1)+" params="+params(d.clientScriptData));
    // also items whose skill requirement pairs (749..760) reference skill 28
    for(int pair=0;pair<6;pair++){Object s=d.clientScriptData.get(749+pair*2);if(Integer.valueOf(28).equals(s)&&(id<55180||id>55700))rows.add("REQ28 "+id+" '"+d.name+"' lvl="+d.clientScriptData.get(750+pair*2)+" slot="+d.equipSlot+" p23="+d.getCSOpcode(23,-1)+" p8898="+d.getCSOpcode(8898,-1));}
   }
   System.out.println("CATEGORIES(2640)="+cats);
   for(String r:rows)System.out.println(r);
  }
 }
}
