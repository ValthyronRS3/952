import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** combatmath r6: style accuracy params (3/4/29) by NPC combat class (26). Read-only. */
public final class R6CmParamProbe2 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[][] counts=new int[20][8];
        Map<Integer,List<String>> examples=new TreeMap<>();
        for(int id=0;id<60000;id++){
            byte[] raw=Cache.STORE.getIndexes()[18].getFile(id>>>7,id&127);
            if(raw==null)continue;
            NPCDefinitions d;
            try{d=NPCDefinitions.decodeStrict947(id,raw,null);}catch(RuntimeException e){continue;}
            if(d.clientScriptData==null||!d.clientScriptData.containsKey(26))continue;
            int cls=((Number)d.clientScriptData.get(26)).intValue();
            if(cls<0||cls>=20)continue;
            counts[cls][0]++;
            Object p3=d.clientScriptData.get(3),p4=d.clientScriptData.get(4),p29=d.clientScriptData.get(29);
            if(p3!=null)counts[cls][1]++;if(p4!=null)counts[cls][2]++;if(p29!=null)counts[cls][3]++;
            if(p3!=null&&((Number)p3).intValue()>0)counts[cls][4]++;if(p4!=null&&((Number)p4).intValue()>0)counts[cls][5]++;if(p29!=null&&((Number)p29).intValue()>0)counts[cls][6]++;
            List<String> ex=examples.computeIfAbsent(cls,k->new ArrayList<>());
            if(ex.size()<12&&d.combatLevel>0&&d.combatLevel<60)ex.add(id+" "+d.name+" lvl"+d.combatLevel+" p3="+p3+" p4="+p4+" p29="+p29+" arm="+d.clientScriptData.get(2865)+" 641="+d.clientScriptData.get(641)+" 643="+d.clientScriptData.get(643)+" 965="+d.clientScriptData.get(965));
        }
        for(int c=0;c<20;c++)if(counts[c][0]>0)System.out.println("class "+c+": n="+counts[c][0]+" has3="+counts[c][1]+" has4="+counts[c][2]+" has29="+counts[c][3]+" pos3="+counts[c][4]+" pos4="+counts[c][5]+" pos29="+counts[c][6]);
        for(Map.Entry<Integer,List<String>> e:examples.entrySet()){System.out.println("-- class "+e.getKey());for(String s:e.getValue())System.out.println("   "+s);}
        System.exit(0);
    }
}
