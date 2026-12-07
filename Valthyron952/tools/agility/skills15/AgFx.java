import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.util.Arrays;

/**
 * SKILLS15 agility presentation probe. Args: cache then obj=1,2 npc=3 struct=4 enum=5,key.
 * obj: name, options, objectAnimation (the loc's own sequences), varbit/varp + transforms.
 */
public class AgFx {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            String[] kv = args[i].split("=", 2);
            if (kv.length != 2) continue;
            for (String s : kv[1].split(",")) {
                if (s.isEmpty()) continue;
                int id = Integer.parseInt(s.trim().split(":")[0]);
                switch (kv[0]) {
                    case "obj": {
                        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                        System.out.println("obj\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\tanim=" + Arrays.toString(d.objectAnimation)
                                + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId + "\ttransforms=" + Arrays.toString(d.transforms));
                        break;
                    }
                    case "npc": {
                        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                        System.out.println("npc\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.menuOptions) + "\tsize=" + d.size + "\trender=" + d.renderEmote);
                        break;
                    }
                    case "struct": {
                        RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(id);
                        System.out.println("struct\t" + id + "\t" + (m == null ? "null" : m.getValues()));
                        break;
                    }
                    case "enum": {
                        String[] p = s.split(":");
                        RS3ClientScriptMap m = RS3ClientScriptMap.getMap(Integer.parseInt(p[0]));
                        System.out.println("enum\t" + p[0] + "[" + p[1] + "]\t" + (m == null ? "null" : m.getValue(Long.parseLong(p[1]))));
                        break;
                    }
                    default:
                }
            }
        }
    }
}
