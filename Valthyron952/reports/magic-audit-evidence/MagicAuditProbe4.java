import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Audit-only probe 4: Enchant Crossbow Bolt data (enum 6761 + production params on enchanted bolt items). */
public class MagicAuditProbe4 {
    static String sha(byte[] b) throws Exception { StringBuilder h=new StringBuilder(); for(byte v:MessageDigest.getInstance("SHA-256").digest(b)) h.append(String.format("%02x",v&255)); return h.toString(); }
    static byte[] file(int index,int id,int shift){ return Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1)); }
    static String pin(String kind,int index,int id,int shift) throws Exception { byte[] b=file(index,id,shift); return b==null?kind+"."+id+"=MISSING":kind+"."+id+"="+sha(b); }
    static String params(ItemDefinitions d){ if(d.clientScriptData==null)return "{}"; TreeMap<Integer,Object> t=new TreeMap<>(d.clientScriptData); StringBuilder s=new StringBuilder("{"); for(Map.Entry<Integer,Object> e:t.entrySet()) s.append(e.getKey()).append("=").append(e.getValue()).append(" "); return s.append("}").toString(); }
    static String name(int id){ ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); return d==null?"?":d.name; }
    static String recipe(ItemDefinitions d) throws Exception {
        StringBuilder s=new StringBuilder();
        s.append("cat=").append(d.getCSOpcode(2640,0)).append(" lvl=").append(d.getCSOpcode(2645,0)).append(" skill=").append(d.getCSOpcode(2696,0)).append(" xp10=").append(d.getCSOpcode(2697,0)).append(" qty=").append(d.getCSOpcode(2653,0)).append(" inputs=");
        for(int i=0;i<10;i++){int it=d.getCSOpcode(2655+i,0);if(it<=0)continue;int n=d.getCSOpcode(2665+i,0);s.append(it).append(" ").append(name(it)).append(" x").append(n).append("; ");}
        return s.toString();
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("== ENUM 6761 ==");
        RS3ClientScriptMap e=RS3ClientScriptMap.getMap(6761);
        System.out.println("size="+e.getSize()+" "+pin("enum",17,6761,8));
        TreeMap<Long,Object> ev=new TreeMap<>(e.getValues()==null?new HashMap<Long,Object>():e.getValues());
        for(Map.Entry<Long,Object> en:ev.entrySet()){
            Object v=en.getValue(); System.out.print("  key="+en.getKey()+" -> "+v);
            if(v instanceof Integer){ int id=(Integer)v; ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); if(d!=null)System.out.print("  item "+d.name+"  "+recipe(d)); }
            System.out.println();
        }
        System.out.println("== ITEMS named '*bolts (e)' with production params ==");
        int total=60000;
        for(int id=0;id<total;id++){
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
            if(d==null||d.name==null)continue;
            String n=d.name.toLowerCase();
            if(!(n.endsWith("bolts (e)")))continue;
            if(d.certTemplateId>=0)continue;
            System.out.println(id+"\t"+d.name+"\t"+recipe(d)+"\t"+pin("item",19,id,8));
            for(int i=0;i<10;i++){int it=d.getCSOpcode(2655+i,0);if(it>0)System.out.println("\t"+pin("item",19,it,8)+"\t"+name(it));}
        }
        System.out.println("== ENUM 681 (requirement type -> skill) sample ==");
        RS3ClientScriptMap s=RS3ClientScriptMap.getMap(681);
        System.out.println("size="+s.getSize());
    }
}
