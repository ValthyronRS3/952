import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Audit-only probe #2: enchant-link structs, enchantable jewellery scan, obelisk objects, teleport tiles. */
public class MagicAuditProbe2 {
    static String sha(byte[] b) throws Exception { StringBuilder h=new StringBuilder(); for(byte v:MessageDigest.getInstance("SHA-256").digest(b)) h.append(String.format("%02x",v&255)); return h.toString(); }
    static byte[] file(int index,int id,int shift){ return Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1)); }
    static String pin(String kind,int index,int id,int shift) throws Exception { byte[] b=file(index,id,shift); return b==null?kind+"."+id+"=MISSING":kind+"."+id+"="+sha(b); }
    static String allInts(RS3GeneralRequirementMap m){ if(m.getValues()==null)return "{}"; TreeMap<Long,Object> t=new TreeMap<>(m.getValues()); StringBuilder s=new StringBuilder("{"); for(Map.Entry<Long,Object> e:t.entrySet()){ s.append(e.getKey()).append("=").append(e.getValue() instanceof String?"\""+e.getValue()+"\"":e.getValue()).append(" "); } return s.append("}").toString(); }
    static String params(ItemDefinitions d){ if(d.clientScriptData==null)return "{}"; TreeMap<Integer,Object> t=new TreeMap<>(d.clientScriptData); StringBuilder s=new StringBuilder("{"); for(Map.Entry<Integer,Object> e:t.entrySet()) s.append(e.getKey()).append("=").append(e.getValue()).append(" "); return s.append("}").toString(); }
    static int p(ItemDefinitions d,int k){ Object o=d.clientScriptData==null?null:d.clientScriptData.get(k); return o instanceof Integer?(Integer)o:-1; }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("== STRUCTS 11355..11370 (jewellery param 4800 targets) and 43271 ==");
        for(int id=11355;id<=11370;id++){ RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(id); if(m.getValues()!=null&&!m.getValues().isEmpty()) System.out.println(id+" "+allInts(m)); }
        System.out.println("43271 "+allInts(RS3GeneralRequirementMap.getMap(43271)));
        System.out.println("== ITEMS with param 4800 (enchantable jewellery link), scanning 0..60000 ==");
        int count=0;
        for(int id=0;id<60000;id++){
            ItemDefinitions d; try{ d=ItemDefinitions.getItemDefinitions(id);}catch(Throwable t){continue;}
            if(d==null||!d.loaded||d.clientScriptData==null||d.name==null||d.name.equals("null")||d.isNoted())continue;
            int link=p(d,4800); if(link<0)continue; count++;
            System.out.println(id+"\t"+d.name+"\tvalue="+d.value+"\t4800="+link+"\t2640="+p(d,2640)+"\t2645="+p(d,2645)+"\t2697="+p(d,2697)+"\t"+pin("item",19,id,8));
        }
        System.out.println("count="+count);
        System.out.println("== ITEMS named *bones* (unnoted) with params 238/8949 ==");
        for(int id=0;id<60000;id++){
            ItemDefinitions d; try{ d=ItemDefinitions.getItemDefinitions(id);}catch(Throwable t){continue;}
            if(d==null||!d.loaded||d.name==null||d.isNoted())continue;
            String n=d.name.toLowerCase(Locale.ROOT); if(!n.endsWith("bones")&&!n.contains(" bones"))continue;
            System.out.println(id+"\t"+d.name+"\tvalue="+d.value+"\t238="+p(d,238)+"\t8949="+p(d,8949)+"\topts="+Arrays.toString(d.inventoryOptions));
        }
        System.out.println("== OBJECTS named Obelisk* ==");
        for(int id=0;id<130000;id++){
            ObjectDefinitions o; try{ o=ObjectDefinitions.getObjectDefinitions(id);}catch(Throwable t){continue;}
            if(o==null||!o.loaded||o.name==null)continue; String n=o.name.toLowerCase(Locale.ROOT); if(!n.startsWith("obelisk"))continue;
            System.out.println(id+"\t"+o.name+"\topts="+Arrays.toString(o.options)+"\t"+pin("object",16,id,8));
        }
        System.out.println("== TELEPORT TILES from standard-book teleport structs ==");
        RS3ClientScriptMap e=RS3ClientScriptMap.getMap(6740);
        TreeSet<Integer> structs=new TreeSet<>(); for(Object v:e.getValues().values()) if(v instanceof Integer) structs.add((Integer)v);
        for(int id:structs){ RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(id); Object book=m.getValues()==null?null:m.getValues().get(2871L); Object tele=m.getValues()==null?null:m.getValues().get(2941L); if(!(tele instanceof Integer)||(Integer)tele<=0)continue; int t=(Integer)tele; int plane=t>>>28, x=(t>>14)&16383, y=t&16383; System.out.println(id+"\t"+m.getValues().get(2794L)+"\tbook="+book+"\ttile="+x+","+y+","+plane+"\tlvl="+m.getValues().get(2807L)+"\txp10="+m.getValues().get(2891L)); }
        System.out.println("== ANIMATION/GFX ids referenced by standard spells (2914 anim,2919 alt anim,2920 gfx,2933,2940) ==");
        for(int id:structs){ RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(id); if(m.getValues()==null)continue; Object book=m.getValues().get(2871L); if(!(book instanceof Integer)||(Integer)book!=0)continue; Object lvl=m.getValues().get(2807L); if(!(lvl instanceof Integer)||(Integer)lvl>99)continue;
            System.out.println(id+"\t"+m.getValues().get(2794L)+"\tanim="+m.getValues().get(2914L)+"\talt="+m.getValues().get(2919L)+"\tgfx="+m.getValues().get(2920L)+"\tp2933="+m.getValues().get(2933L)+"\tp2940="+m.getValues().get(2940L)+"\tcool="+m.getValues().get(2796L)+"\tmem="+m.getValues().get(2809L)+"\tdmg10="+m.getValues().get(2877L)+"\tscale="+m.getValues().get(2879L)+"\tcat="+m.getValues().get(5542L)+"\tp2875="+m.getValues().get(2875L)+"\tp2876="+m.getValues().get(2876L)+"\tp2913="+m.getValues().get(2913L)); }
    }
}
