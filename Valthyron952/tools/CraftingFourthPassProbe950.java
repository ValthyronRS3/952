import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass Crafting probe.
 *   urns      - every urn record chain with the reward skill id carried by param2696
 *   tanners   - every NPC whose menu carries "Tan hide"/"Tan"/"Trade" plus the tanning item records
 *   stations  - loom / potter's wheel / oven / sand pit objects with their option strings
 *   seq       - sequence file presence
 *   pins      - regenerate resources/native950/crafting-fourthpass-950.properties from the TSV
 */
public class CraftingFourthPassProbe950 {
    static String name(int id){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);return d==null||!d.loaded?"?":d.name;}
    static int p(int id,int param,int def){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);return d==null||!d.loaded?def:d.getCSOpcode(param,def);}

    public static void main(String[] a)throws Exception{
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String mode=a.length>1?a[1]:"urns";
        if(mode.equals("urns")){
            for(int id=0;id<63420;id++){
                ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
                if(d==null||!d.loaded||d.name==null||d.clientScriptData==null)continue;
                if(d.getCSOpcode(2640,-1)!=11)continue;
                if(!d.name.toLowerCase(Locale.ROOT).contains("urn"))continue;
                StringBuilder in=new StringBuilder();
                for(int i=0;i<10;i++){int x=d.getCSOpcode(2655+i,0);if(x==0)continue;in.append(x).append("x").append(d.getCSOpcode(2665+i,0)).append(" ");}
                System.out.println(id+"\t"+d.name+"\tlvl="+d.getCSOpcode(2645,0)+"\txp="+(d.getCSOpcode(2697,-1)/10.0)
                    +"\tp2696="+d.getCSOpcode(2696,-1)+"\tp2698="+d.getCSOpcode(2698,-1)+"\tqty="+d.getCSOpcode(2653,1)+"\tin="+in+"\tstack="+d.isStackable());
            }
        } else if(mode.equals("tanners")){
            for(String line:Files.readAllLines(Paths.get("C:/Users/developer/Desktop/950RevTest/dumps/npcs.txt"),StandardCharsets.UTF_8)){
                String[] c=line.split("\t");if(c.length<2||!c[0].matches("[0-9]+"))continue;
                int id=Integer.parseInt(c[0]);NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
                if(d==null||d.name==null||d.menuOptions==null)continue;boolean tan=false;
                for(String o:d.menuOptions)if(o!=null&&o.toLowerCase(Locale.ROOT).startsWith("tan"))tan=true;
                if(!tan)continue;
                System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.menuOptions)+"\ttransforms="+(d.transformTo!=null)+"\tsize="+d.size);
            }
        } else if(mode.equals("stations")){
            Set<String> want=new HashSet<>(Arrays.asList("loom","sand pit","sandpit","potter's wheel","pottery wheel","pottery oven","clay oven","spinning wheel","furnace"));
            for(String line:Files.readAllLines(Paths.get("C:/Users/developer/Desktop/950RevTest/dumps/objects.txt"),StandardCharsets.UTF_8)){
                String[] c=line.split("\t");if(c.length<2||!c[0].matches("[0-9]+"))continue;
                if(!want.contains(c[1].toLowerCase(Locale.ROOT)))continue;
                int id=Integer.parseInt(c[0]);ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
                System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.options)+"\ttransforms="+(d.transforms!=null)+"\tsize="+d.sizeX+"x"+d.sizeY);
            }
        } else if(mode.equals("seq")){
            for(int i=2;i<a.length;i++){int id=Integer.parseInt(a[i]);byte[] b=Cache.STORE.getIndexes()[20].getFile(id>>>7,id&127);System.out.println("sequence "+id+"\t"+(b==null?"MISSING":b.length+" bytes"));}
        } else if(mode.equals("record")){
            for(int i=2;i<a.length;i++){int id=Integer.parseInt(a[i]);ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
                System.out.println(id+"\t"+d.name+"\tstack="+d.isStackable()+"\tnoted="+d.isNoted()+"\tlent="+d.isLended()+"\topts="+Arrays.toString(d.inventoryOptions)+"\tparams="+(d.clientScriptData==null?"{}":new TreeMap<>(d.clientScriptData)));}
        } else if(mode.equals("struct")){
            for(int i=2;i<a.length;i++){int id=Integer.parseInt(a[i]);RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(id);System.out.println("struct "+id+"\t"+(m==null?"null":new TreeMap<>(m.getValues())));}
        } else if(mode.equals("pins")){
            pins(a[2],a[3]);
        }
    }

    /** Walks the fourth-pass TSV and emits one SHA-256 pin for every cache identity the rows depend on. */
    static void pins(String tsv,String out)throws Exception{
        Set<Integer> items=new TreeSet<>(),structs=new TreeSet<>(),sequences=new TreeSet<>(),objects=new TreeSet<>(),npcs=new TreeSet<>();
        for(String line:Files.readAllLines(Paths.get(tsv),StandardCharsets.ISO_8859_1)){
            line=line.trim();if(line.isEmpty()||line.startsWith("#"))continue;
            String[] c=line.split("\t",-1);
            String family=c[0];
            if(family.equals("object")){objects.add(Integer.parseInt(c[1]));continue;}
            if(family.equals("npc")){npcs.add(Integer.parseInt(c[1]));continue;}
            if(family.equals("sequence")){sequences.add(Integer.parseInt(c[1]));continue;}
            if(family.equals("item")){items.add(Integer.parseInt(c[1]));continue;}
            int product=Integer.parseInt(c[1]);
            int animation=Integer.parseInt(c[2]);
            if(animation>=0)sequences.add(animation);
            for(String extra:split(c.length>4?c[4]:""))items.add(Integer.parseInt(extra));
            for(String extra:split(c.length>5?c[5]:""))items.add(Integer.parseInt(extra));
            for(String extra:split(c.length>6?c[6]:""))items.add(Integer.parseInt(extra.split(":")[0]));
            collect(product,items,structs);
        }
        StringBuilder sb=new StringBuilder();
        sb.append("# Crafting fourth pass (skill 12): SHA-256 pins for every 950 cache identity the fourth-pass rows read.\n");
        sb.append("# Generated by tools/CraftingFourthPassProbe950.java mode 'pins' from resources/native950/crafting-fourthpass-950.tsv.\n");
        int n=0;
        n+=emit(sb,"item",items,19,8);
        n+=emit(sb,"struct",structs,22,5);
        n+=emit(sb,"sequence",sequences,20,7);
        n+=emit(sb,"object",objects,16,8);
        n+=emit(sb,"npc",npcs,18,7);
        Files.write(Paths.get(out),sb.toString().getBytes(StandardCharsets.ISO_8859_1));
        System.out.println("Wrote "+n+" pins to "+out+" (items "+items.size()+", structs "+structs.size()+", sequences "+sequences.size()+", objects "+objects.size()+", npcs "+npcs.size()+")");
    }
    private static List<String> split(String value){
        List<String> out=new ArrayList<>();
        if(value==null)return out;
        for(String part:value.split(","))if(!part.trim().isEmpty())out.add(part.trim());
        return out;
    }
    /** The record itself plus the reward, every input, every alternative struct member and every tool. */
    private static void collect(int product,Set<Integer> items,Set<Integer> structs){
        items.add(product);
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(product);
        if(d==null||!d.loaded)return;
        items.add(d.getCSOpcode(2989,product));
        for(int i=0;i<10;i++){int x=d.getCSOpcode(2655+i,0);if(x>0)items.add(x);}
        for(int i=0;i<3;i++){int t=d.getCSOpcode(2650+i,0);if(t>0)items.add(t);}
        for(int i=0;i<10;i++){
            int s=d.getCSOpcode(2675+i,0);if(s==0)continue;structs.add(s);
            RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(s);
            if(m==null)continue;
            for(int k=0;k<10;k++){int x=m.getIntValue(2655+k);if(x>0)items.add(x);}
        }
    }
    private static int emit(StringBuilder sb,String kind,Set<Integer> ids,int index,int shift)throws Exception{
        int n=0;
        for(int id:ids){
            byte[] b=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
            if(b==null){System.out.println("MISSING "+kind+"."+id);continue;}
            StringBuilder hex=new StringBuilder();
            for(byte v:MessageDigest.getInstance("SHA-256").digest(b))hex.append(String.format("%02x",v&255));
            sb.append(kind).append('.').append(id).append('=').append(hex).append('\n');n++;
        }
        return n;
    }
}
