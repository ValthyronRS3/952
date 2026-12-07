import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** combatmath r6: which NPC params carry accuracy per style, and what item param 2870 holds. Read-only. */
public final class R6CmParamProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int max=0;
        // census of low-numbered NPC params
        TreeMap<Integer,Integer> census=new TreeMap<>();
        int npcCount=0;
        for(int id=0;id<60000;id++){
            byte[] raw=Cache.STORE.getIndexes()[18].getFile(id>>>7,id&127);
            if(raw==null)continue;
            NPCDefinitions d;
            try{d=NPCDefinitions.decodeStrict947(id,raw,null);}catch(RuntimeException e){continue;}
            npcCount++;
            if(d.clientScriptData==null)continue;
            for(Object k:d.clientScriptData.keySet()){int key=((Number)k).intValue();if(key<120||(key>=2840&&key<2880)||key==641||key==643||key==965)census.merge(key,1,Integer::sum);}
        }
        System.out.println("npc defs="+npcCount+" param census (key=count): "+census);
        for(String a:args.length>1?args[1].split(","):new String[0]){
            int id=Integer.parseInt(a.trim());
            byte[] raw=Cache.STORE.getIndexes()[18].getFile(id>>>7,id&127);
            NPCDefinitions d=NPCDefinitions.decodeStrict947(id,raw,null);
            TreeMap<Integer,Object> m=new TreeMap<>();
            if(d.clientScriptData!=null)for(Map.Entry<?,?> e:d.clientScriptData.entrySet())m.put(((Number)e.getKey()).intValue(),e.getValue());
            System.out.println("npc "+id+" "+d.name+" lvl="+d.combatLevel+" params="+m);
        }
        for(String a:args.length>2?args[2].split(","):new String[0]){
            int id=Integer.parseInt(a.trim());
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
            System.out.println("item "+id+" "+d.getName()+" slot="+d.equipSlot+" 2870="+d.getCSOpcode(2870,0)+" 2821="+d.getCSOpcode(2821,0)+" 2822="+d.getCSOpcode(2822,0)+" 2823="+d.getCSOpcode(2823,0)+" 2824="+d.getCSOpcode(2824,0)+" 8897="+d.getCSOpcode(8897,0)+" 4596="+d.getCSOpcode(4596,-1)+" 641="+d.getCSOpcode(641,0)+" 3267="+d.getCSOpcode(3267,0)+" 14="+d.getCSOpcode(14,0));
        }
        System.exit(0);
    }
}
