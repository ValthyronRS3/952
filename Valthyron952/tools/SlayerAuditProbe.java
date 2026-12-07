import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.Native950IdValidity;
import com.rs.game.player.client.Native950NpcCombatCatalog;
import com.rs.game.player.client.Native950NpcCombatProfile;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import java.nio.file.*;
import java.util.*;

/** Slayer fourth-pass audit probe: cache identity, combat admission and SHA-256 pins for candidate NPC ids. */
public final class SlayerAuditProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty("valthyron952.data","C:/Users/developer/Desktop/950RevTest/Valthyron952/data");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init();
        List<String> lines=Files.readAllLines(Paths.get(args[1]));
        StringBuilder out=new StringBuilder("npcId\tname\tcombatLevel\tsize\toptions\tsafe\tprofile\treason\tprofileHp\thpDiv10\tsha256\n");
        for(String line:lines){
            line=line.trim(); if(line.isEmpty())continue; int id=Integer.parseInt(line);
            byte[] raw=Cache.STORE.getIndexes()[18].getFile(id>>>7,id&127);
            String name="",opts="",sha="";int cb=-1,size=-1;
            if(raw!=null){
                try{NPCDefinitions d=NPCDefinitions.decodeStrict947(id,raw,null);name=d.name;cb=d.combatLevel;size=d.size;
                    StringBuilder o=new StringBuilder();if(d.menuOptions!=null)for(String s:d.menuOptions)o.append(s==null?"-":s).append('|');opts=o.toString();
                }catch(RuntimeException e){name="<decode:"+e.getMessage()+">";}
                sha=com.rs.game.player.client.ui.Native950Bindings.sha256(raw);
            }
            boolean safe=Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC,id);
            Native950NpcCombatCatalog.Resolution r=Native950NpcCombatCatalog.inspectRunningCache(id);
            Native950NpcCombatProfile p=r.profile;
            out.append(id).append('\t').append(name).append('\t').append(cb).append('\t').append(size).append('\t').append(opts).append('\t').append(safe)
               .append('\t').append(p!=null).append('\t').append(r.reason==null?"":r.reason).append('\t').append(p==null?"":String.valueOf(p.hp))
               .append('\t').append(p==null?"":String.valueOf(p.hp/10)).append('\t').append(sha).append('\n');
        }
        Files.write(Paths.get(args[2]),out.toString().getBytes("UTF-8"));
        System.out.println("wrote "+lines.size()+" rows to "+args[2]);
    }
}
