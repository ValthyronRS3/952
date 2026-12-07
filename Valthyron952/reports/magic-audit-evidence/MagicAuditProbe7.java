import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;
/** Audit-only probe 7: cache item value (opcode 12) for common alchemy targets, to validate the 60%/40% coin rule. */
public class MagicAuditProbe7 {
 static String params(ItemDefinitions d){ if(d.clientScriptData==null)return "{}"; TreeMap<Integer,Object> t=new TreeMap<>(d.clientScriptData); StringBuilder s=new StringBuilder("{"); for(Map.Entry<Integer,Object> e:t.entrySet()) s.append(e.getKey()).append("=").append(e.getValue()).append(" "); return s.append("}").toString(); }
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  int[] ids={45543,45528,45538,45541,45539,45546,45548,1127,1079,1163,1201,1333,1319,861,1391,1393,4587,1215,1187,11732,2349,2351,2353,2359,2361,2363,9245,1731,1712,995,1965,532,1511,1521,1519,1517,1515,1513,5698,4151,1275,1359,1249,6585,31875};
  for(int id:ids){ ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); if(d==null){System.out.println(id+" null");continue;}
   System.out.println(id+"\t"+d.name+"\tvalue="+d.value+"\tstack="+d.isStackable()+"\tnoted="+(d.certTemplateId>=0)+"\tparams="+params(d)); }
 }
}
