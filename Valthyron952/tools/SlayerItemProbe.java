import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.*;
import java.util.*;

/** Slayer fourth-pass audit probe: item identity, equip requirements (params 749..760), options and SHA-256 pins. */
public final class SlayerItemProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] ids={4155,4156,4158,13290,4160,13280,4161,4162,4164,4166,4168,4551,6570,6660,6664,6696,6708,6720,7051,7053,7159,7421,7431,8921,8901,8923,9786,9787,10952,11749,13263,13277,13281,14636,14637,15398,15488,34960,34961,34962,34963,32644};
        StringBuilder out=new StringBuilder("itemId\tname\tequipSlot\trequirements(skill:level)\toptions\tstackable\tsha256\n");
        for(int id:ids){
            byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
            StringBuilder req=new StringBuilder();
            if(d.clientScriptData!=null)for(int pair=0;pair<6;pair++){Object s=d.clientScriptData.get(749+pair*2),l=d.clientScriptData.get(750+pair*2);if(s!=null||l!=null)req.append(s).append(':').append(l).append(' ');}
            StringBuilder o=new StringBuilder();if(d.inventoryOptions!=null)for(String s:d.inventoryOptions)o.append(s==null?"-":s).append('|');
            o.append(" equip:");if(d.getEquipmentOptions()!=null)for(String s:d.getEquipmentOptions())o.append(s==null?"-":s).append('|');
            out.append(id).append('\t').append(d.getName()).append('\t').append(d.getEquipSlot()).append('\t').append(req).append('\t').append(o).append('\t').append(d.isStackable())
               .append('\t').append(raw==null?"":com.rs.game.player.client.ui.Native950Bindings.sha256(raw)).append('\n');
        }
        Files.write(Paths.get(args[1]),out.toString().getBytes("UTF-8"));
        System.out.println("wrote "+ids.length+" rows");
    }
}
