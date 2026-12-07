import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
public class CraftingAuditProbe950 {
    static String name(int id){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);return d==null||!d.loaded?"?":d.name;}
    public static void main(String[] a)throws Exception{
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String mode=a.length>1?a[1]:"crafting";
        if(mode.equals("crafting")){
            System.out.println("id\tname\tout\toutName\tlvl\tqty\txp\tp2641\tp2698out\tinputs\talts\ttools\totherParams\toutOptions");
            for(int id=0;id<63420;id++){
                ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d==null||!d.loaded||d.clientScriptData==null)continue;
                if(d.getCSOpcode(2640,-1)!=11)continue;
                int out=d.getCSOpcode(2989,id);ItemDefinitions o=ItemDefinitions.getItemDefinitions(out);
                StringBuilder in=new StringBuilder();for(int i=0;i<10;i++){int x=d.getCSOpcode(2655+i,0);if(x==0)continue;in.append(x).append("x").append(d.getCSOpcode(2665+i,0)).append("(").append(name(x)).append(") ");}
                StringBuilder alts=new StringBuilder();for(int i=0;i<10;i++){int s=d.getCSOpcode(2675+i,0);if(s==0)continue;alts.append("struct").append(s).append("[");RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(s);for(int n=0;n<10;n++){int x=m.getIntValue(2655+n);if(x<=0)continue;alts.append(x).append("x").append(m.getIntValue(2665+n)).append("(").append(name(x)).append(") ");}alts.append("] ");}
                StringBuilder tools=new StringBuilder();for(int i=0;i<3;i++){int t=d.getCSOpcode(2650+i,0);if(t>0)tools.append(t).append("(").append(name(t)).append(") ");}
                StringBuilder other=new StringBuilder();List<Integer> keys=new ArrayList<>(d.clientScriptData.keySet());Collections.sort(keys);
                for(int k:keys){if(k==2640||k==2645||k==2653||k==2989||(k>=2650&&k<=2684))continue;other.append(k).append("=").append(d.clientScriptData.get(k)).append(" ");}
                System.out.println(id+"\t"+d.name+"\t"+out+"\t"+(o.loaded?o.name:"?")+"\t"+d.getCSOpcode(2645,0)+"\t"+d.getCSOpcode(2653,1)+"\t"+(o.getCSOpcode(2697,-1)/10.0)+"\t"+d.getCSOpcode(2641,0)+"\t"+o.getCSOpcode(2698,0)+"\t"+in+"\t"+alts+"\t"+tools+"\t"+other+"\t"+Arrays.toString(o.inventoryOptions));
            }
        } else if(mode.equals("params")){
            for(int i=2;i<a.length;i++){int id=Integer.parseInt(a[i]);ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+"\t"+d.name+"\tstackable="+d.isStackable()+"\topts="+Arrays.toString(d.inventoryOptions)+"\tparams="+(d.clientScriptData==null?"{}":new TreeMap<>(d.clientScriptData)));}
        } else if(mode.equals("struct")){
            for(int i=2;i<a.length;i++){int id=Integer.parseInt(a[i]);RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(id);System.out.println("struct "+id+"\t"+(m==null?"null":new TreeMap<>(m.getValues())));}
        } else if(mode.equals("objects")){
            Set<String> names=new HashSet<>(Arrays.asList(a).subList(2,a.length));
            for(String line:Files.readAllLines(Paths.get("C:/Users/developer/Desktop/950RevTest/dumps/objects.txt"),StandardCharsets.UTF_8)){
                String[] c=line.split("\t");if(c.length<2||!c[0].matches("[0-9]+"))continue;
                if(!names.contains(c[1].toLowerCase(Locale.ROOT)))continue;int id=Integer.parseInt(c[0]);ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
                System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.options)+"\ttransforms="+(d.transforms!=null)+"\tsize="+d.sizeX+"x"+d.sizeY+"\tcfgFile="+d.configFileId+"\tcfg="+d.configId);
            }
        } else if(mode.equals("npcs")){
            for(int i=2;i<a.length;i++){int id=Integer.parseInt(a[i]);NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.menuOptions)+"\tcombat="+d.combatLevel+"\tsize="+d.size+"\ttransforms="+(d.transformTo!=null));}
        } else if(mode.equals("names")){
            for(int i=2;i<a.length;i++){int id=Integer.parseInt(a[i]);ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+"\t"+d.name+"\tstack="+d.isStackable()+"\tnoted="+d.isNoted()+"\topts="+Arrays.toString(d.inventoryOptions)+"\tp2640="+d.getCSOpcode(2640,-1)+"\tp2645="+d.getCSOpcode(2645,-1)+"\tp2697="+d.getCSOpcode(2697,-1)+"\tp2696="+d.getCSOpcode(2696,-1));}
        } else if(mode.equals("seq")){
            for(int i=2;i<a.length;i++){int id=Integer.parseInt(a[i]);byte[] b=Cache.STORE.getIndexes()[20].getFile(id>>>7,id&127);System.out.println("sequence "+id+"	"+(b==null?"MISSING":b.length+" bytes"));}
        } else if(mode.equals("search")){
            String q=a[2].toLowerCase(Locale.ROOT);
            for(int id=0;id<63420;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d==null||!d.loaded||d.name==null||d.isNoted())continue;if(d.name.toLowerCase(Locale.ROOT).matches(q))System.out.println(id+"\t"+d.name+"\tstack="+d.isStackable()+"\topts="+Arrays.toString(d.inventoryOptions)+"\tp2640="+d.getCSOpcode(2640,-1)+"\tp2645="+d.getCSOpcode(2645,-1)+"\tp2697="+d.getCSOpcode(2697,-1)+"\tp2696="+d.getCSOpcode(2696,-1));}
        }
    }
}
