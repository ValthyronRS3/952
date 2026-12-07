import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 fishing: dump item params (item=ids) or npc facts (npc=ids). */
public class ItemParams {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for(int i=1;i<args.length;i++){
            String[] kv=args[i].split("=",2);
            for(String s:kv[1].split(",")){
                int id=Integer.parseInt(s.trim());
                if(kv[0].equals("item")){
                    ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
                    System.out.println("item\t"+id+"\t"+d.getName()+"\tinv="+Arrays.toString(d.inventoryOptions)+"\tground="+Arrays.toString(d.groundOptions)+"\tstack="+d.isStackable()+"\tnote="+d.getCertId()+"\tparams="+new TreeMap<Integer,Object>(d.clientScriptData==null?new HashMap<Integer,Object>():d.clientScriptData));
                }else if(kv[0].equals("npc")){
                    NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
                    System.out.println("npc\t"+id+"\t"+d.name+"\topts="+Arrays.toString(d.menuOptions)+"\tsize="+d.size+"\tlevel="+d.combatLevel+"\tstand="+d.renderEmote+"\ttransform="+(d.transformTo==null?"-":Arrays.toString(d.transformTo))+"\tvarbit="+d.varbitId+"\tvarp="+d.varId+"\tparams="+(d.clientScriptData==null?"{}":new TreeMap<Integer,Object>(d.clientScriptData)));
                }
            }
        }
    }
}
