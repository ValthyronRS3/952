import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Audit-only probe: decodes the 950 spell structs, spellbook enum/layout evidence, staves, jewellery and alchemy inputs. */
public class MagicAuditProbe {
    static String sha(byte[] b) throws Exception { StringBuilder h=new StringBuilder(); for(byte v:MessageDigest.getInstance("SHA-256").digest(b)) h.append(String.format("%02x",v&255)); return h.toString(); }
    static byte[] file(int index,int id,int shift){ return Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1)); }
    static String pin(String kind,int index,int id,int shift) throws Exception { byte[] b=file(index,id,shift); return b==null?kind+"."+id+"=MISSING":kind+"."+id+"="+sha(b); }
    static int iv(RS3GeneralRequirementMap m,int k){ Object o=m.getValues()==null?null:m.getValues().get((long)k); return o instanceof Integer?(Integer)o:-1; }
    static String sv(RS3GeneralRequirementMap m,int k){ Object o=m.getValues()==null?null:m.getValues().get((long)k); return o instanceof String?(String)o:null; }
    static final int[][] RUNE_PARAMS={{2898,556,0},{2900,555,0},{2899,557,0},{2901,554,0},{2902,558,0},{2903,559,0},{2904,562,0},{2905,560,0},{2906,565,0},{2907,566,0},{2908,9075,0},{2909,561,0},{2910,564,0},{2911,563,0},{2912,21773,0}};
    static String runes(RS3GeneralRequirementMap m){ StringBuilder s=new StringBuilder(); for(int[] r:RUNE_PARAMS){int n=iv(m,r[0]); if(n>0){ if(s.length()>0)s.append(","); s.append(ItemDefinitions.getItemDefinitions(r[1]).name).append("x").append(n);} } return s.toString(); }
    static String allInts(RS3GeneralRequirementMap m){ if(m.getValues()==null)return "{}"; TreeMap<Long,Object> t=new TreeMap<>(m.getValues()); StringBuilder s=new StringBuilder("{"); for(Map.Entry<Long,Object> e:t.entrySet()){ s.append(e.getKey()).append("=").append(e.getValue() instanceof String?"\""+e.getValue()+"\"":e.getValue()).append(" "); } return s.append("}").toString(); }
    static String params(ItemDefinitions d){ if(d.clientScriptData==null)return "{}"; TreeMap<Integer,Object> t=new TreeMap<>(d.clientScriptData); StringBuilder s=new StringBuilder("{"); for(Map.Entry<Integer,Object> e:t.entrySet()) s.append(e.getKey()).append("=").append(e.getValue()).append(" "); return s.append("}").toString(); }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String mode=args.length>1?args[1]:"all";
        if(mode.equals("all")||mode.equals("spells")){
            System.out.println("== ENUM 6740 (spell component -> struct) ==");
            RS3ClientScriptMap e=RS3ClientScriptMap.getMap(6740);
            System.out.println("size="+e.getSize()+" defaultInt="+e.getDefaultIntValue()+" "+pin("enum",17,6740,8));
            TreeMap<Long,Object> ev=new TreeMap<>(e.getValues()==null?new HashMap<Long,Object>():e.getValues());
            TreeSet<Integer> structs=new TreeSet<>();
            for(Map.Entry<Long,Object> en:ev.entrySet()){ if(en.getValue() instanceof Integer){structs.add((Integer)en.getValue());} }
            System.out.println("entries="+ev.size()+" distinct structs="+structs.size());
            int shown=0; for(Map.Entry<Long,Object> en:ev.entrySet()){ if(shown++<400) System.out.println("  key="+en.getKey()+" -> "+en.getValue()); }
            // Wiki infobox ids for standard spells plus every struct in the enum
            int[] wiki={14738,14739,14741,14742,14743,14745,14746,14747,14748,14749,14751,14752,14753,14754,14755,14756,14757,14758,14759,14761,14762,14763,14764,14765,14766,14768,14769,14770,14771,14772,14773,14774,14775,14776,14777,14778,14779,14780,14781,14782,14783,14784,14785,14786,14787,14789,14790,14791,14793,14795,14796,14797,14798,14800,14875,14880,28493,51273,14740,14744,14750,14760,14767,14788,14792,14794,14799,14801,14802,14803,14804,14805};
            for(int id:wiki)structs.add(id);
            System.out.println("== SPELL STRUCTS (id name level book elem autocast type xp10 runes tele) ==");
            for(int id:structs){
                RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(id);
                String name=sv(m,2794); if(name==null&&iv(m,2807)<0)continue;
                System.out.println(id+"\t"+name+"\tlvl="+iv(m,2807)+"\tbook="+iv(m,2871)+"\telem="+iv(m,2873)+"\tauto="+iv(m,2874)+"\ttype="+iv(m,2880)+"\txp10="+iv(m,2891)+"\trunes="+runes(m)+"\ttele="+iv(m,2941)+"\t"+pin("struct",22,id,5));
            }
            System.out.println("== RAW STRUCT PARAMS for elemental sample and skilling spells ==");
            for(int id:new int[]{14738,14741,14748,14761,14779,14793,14800,14751,14770,14762,14742,14797,14747,14776,14753,14757,14875,14783,51273,14739,14766}){
                System.out.println(id+" "+allInts(RS3GeneralRequirementMap.getMap(id)));
            }
        }
        if(mode.equals("all")||mode.equals("layout")){
            System.out.println("== ENUM 7716 layout slots (key -> struct; 3505 attach, 3503 wrapper) ==");
            RS3ClientScriptMap e=RS3ClientScriptMap.getMap(7716);
            TreeMap<Long,Object> ev=new TreeMap<>(e.getValues()==null?new HashMap<Long,Object>():e.getValues());
            for(Map.Entry<Long,Object> en:ev.entrySet()){
                if(!(en.getValue() instanceof Integer))continue; int st=(Integer)en.getValue();
                RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(st);
                int attach=iv(m,3505),wrap=iv(m,3503); String nm=sv(m,3506); if(nm==null)nm=sv(m,3504); if(nm==null)nm=sv(m,3507);
                System.out.println("  key="+en.getKey()+" struct="+st+" attach="+(attach<0?-1:attach>>>16)+":"+(attach<0?-1:attach&65535)+" wrapper="+(wrap<0?-1:wrap>>>16)+":"+(wrap<0?-1:wrap&65535)+" "+allInts(m));
            }
            System.out.println("== interface groups in index 3 ==");
            for(int id:new int[]{1430,1460,1461,1452,1449,1458,1462,1473,1477,1092,1370,1371,192,193,430,1188,1185,1183,1191}){
                byte[] table=null; int files=-1;
                try{ files=Cache.STORE.getIndexes()[3].getTable().getArchives()[id]==null?-1:Cache.STORE.getIndexes()[3].getTable().getArchives()[id].getValidFileIds().length; }catch(Throwable t){ files=-2; }
                String h="n/a"; try{ byte[] f0=Cache.STORE.getIndexes()[3].getFile(id,0); h=f0==null?"nofile0":sha(f0).substring(0,16); }catch(Throwable t){ h="err"; }
                System.out.println("  iface "+id+" files="+files+" file0sha="+h);
            }
        }
        if(mode.equals("all")||mode.equals("items")){
            System.out.println("== STAVES / WANDS (id name equipSlot params) ==");
            for(int id:new int[]{1379,1381,1383,1385,1387,1389,1391,1393,1395,1397,1399,1401,1403,1405,1407,3053,3054,6562,6563,11736,11738,21777,41885,33532,31765,15486,15598,15599,16169,23044,24457,24458,24459,23050,6914,9084}){
                ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); if(!d.loaded){System.out.println(id+" UNLOADED");continue;}
                System.out.println(id+"\t"+d.name+"\tslot="+d.equipSlot+"\tvalue="+d.value+"\t"+params(d)+"\t"+pin("item",19,id,8));
            }
            System.out.println("== RUNES ==");
            for(int id:new int[]{554,555,556,557,558,559,560,561,562,563,564,565,566,9075,21773,4694,4695,4696,4697,4698,4699,995}){
                ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
                System.out.println(id+"\t"+d.name+"\tstack="+d.isStackable()+"\tvalue="+d.value+"\t"+params(d)+"\t"+pin("item",19,id,8));
            }
            System.out.println("== JEWELLERY (unenchanted -> enchanted per 910 Enchanting table + hydrix) ==");
            int[][] jew={{1637,2550},{1656,3853},{1694,1727},{11072,11074},{1639,2552},{1658,5521},{1696,1729},{11076,11079},{1641,2568},{1660,11194},{1698,1725},{11085,11088},{1643,2570},{1662,11090},{1700,1731},{11092,11095},{1645,20659},{1664,11105},{1702,1712},{11115,11118},{6575,6583},{6577,11128},{6581,6585},{11130,11133},{31857,31869},{31859,31872},{31863,31875},{31865,31878}};
            for(int[] j:jew){ ItemDefinitions a=ItemDefinitions.getItemDefinitions(j[0]),b=ItemDefinitions.getItemDefinitions(j[1]);
                System.out.println(j[0]+"\t"+a.name+"\tvalue="+a.value+"\t"+params(a)+"\t->\t"+j[1]+"\t"+b.name+"\tvalue="+b.value+"\t"+pin("item",19,j[0],8)+"\t"+pin("item",19,j[1],8)); }
            System.out.println("== BONES / FRUIT / ORBS / ORES / BARS ==");
            for(int id:new int[]{526,528,530,532,2859,3125,3179,3183,4812,4830,4832,4834,6729,536,534,1963,6883,567,569,571,573,575,1391,436,438,440,442,444,447,449,451,453,2349,2351,2353,2355,2357,2359,2361,2363,44820,44822,44824,44826,44828,44830,45162,45164,45166,45168,45170,45172,45174,45176,45178,45180,45182}){
                ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); if(!d.loaded){System.out.println(id+" UNLOADED");continue;}
                System.out.println(id+"\t"+d.name+"\tvalue="+d.value+"\tstack="+d.isStackable()+"\tnoted="+d.isNoted()+"\tcert="+d.certId+"\topts="+Arrays.toString(d.inventoryOptions)+"\t"+params(d)+"\t"+pin("item",19,id,8));
            }
            System.out.println("== ALCH VALUE SAMPLES (value, param 2946?) ==");
            for(int id:new int[]{1127,1163,1201,861,859,1079,995,1436,1391,2357,4587,1333,1319,11732,563,2}){ ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); System.out.println(id+"\t"+d.name+"\tvalue="+d.value+"\ttradeable? params="+params(d)); }
            System.out.println("== OBELISKS ==");
            for(int id:new int[]{2150,2151,2152,2153,29350,29351,29352,29353,53100,53101}){ ObjectDefinitions o=ObjectDefinitions.getObjectDefinitions(id); if(!o.loaded){System.out.println(id+" UNLOADED");continue;} System.out.println(id+"\t"+o.name+"\topts="+Arrays.toString(o.options)+"\t"+pin("object",16,id,8)); }
        }
    }
}
