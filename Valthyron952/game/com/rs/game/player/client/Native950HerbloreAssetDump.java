package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Regenerates {@code resources/native950/herblore-recipes-950.tsv} and
 * {@code resources/native950/herblore-fourthpass-950.properties} from the read-only950 cache.
 *
 * <p>Usage: {@code s4_run herblore com.rs.game.player.client.Native950HerbloreAssetDump <resourcesDir>}.
 * It is a development tool, never called by the server.</p>
 */
public final class Native950HerbloreAssetDump {
    private Native950HerbloreAssetDump(){}

    /** Quest, Daemonheim, Barbarian-training, ingredient-set and 120-cape unlock indices stay out of reach. */
    private static final Set<Integer> EXCLUDED_UNLOCKS=new TreeSet<>(Arrays.asList(
        5,22,23,25,26,27,28,29,30,42,73,75,91,96,143,144,210));
    /** Tar rows are already served, unchanged, by Native950ProductionRecipes. */
    private static final Set<Integer> EXCLUDED_RECORDS=new TreeSet<>(Arrays.asList(10142,10143,10144,10145,58819));
    /**
     * The groups whose products are mixed from vial-borne ingredients, so a leftover vial can come back. The
     * juju families are deliberately absent from recipe leftovers: their container is a juju vial and
     * the wiki records no remaining_vial for them.
     */
    private static final Set<String> RETURNS_VIALS=new LinkedHashSet<>(Arrays.asList(
        "standard","combination","adrenaline","bomb","powerburst","renewal"));
    private static final Pattern DOSE=Pattern.compile(".*\\((\\d)\\)$");
    /** Splits "Attack potion (3)" into its family and its dose; the two are one item id in the cache. */
    private static final Pattern DOSE_SUFFIX=Pattern.compile("^(.*) \\((\\d)\\)$");
    /** The Daemonheim potion block (17494..17628): Dungeoneering vials that never leave the dungeon. */
    private static final int DAEMONHEIM_FIRST=17400,DAEMONHEIM_LAST=17700;
    private static final int PULP=48966,EXTRACT=48962,CRYSTAL_FLASK=32843,ADRENALINE_CRYSTAL=39067;
    private static final int LUCK=37963,ENHANCED_LUCK=39820,CHOCOLATE_DUST=1975;
    /** Primal fruit pulp yields per fruit (Primal fruit pulp, creation infoboxes); the record carries no param2653. */
    private static final int[][] FRUITS={{48584,4},{48578,5},{48588,5},{48586,6},{48580,6},{48771,7},{48582,7},{48773,8}};

    public static void main(String[] args)throws Exception {
        if(args.length<2){System.out.println("Usage: Native950HerbloreAssetDump <cache> <resourcesDir>");return;}
        Cache.initFlatReadOnly(Paths.get(args[0]));
        java.nio.file.Path resources=Paths.get(args[1]);
        List<Native950HerbloreAssets.Row> rows=new ArrayList<>();
        List<String> skipped=new ArrayList<>();
        for(int id=0;id<70000;id++){
            ItemDefinitions d;
            try{d=ItemDefinitions.getItemDefinitions(id);}catch(Throwable broken){continue;}
            if(d==null||!d.loaded||d.isNoted())continue;
            if(d.getCSOpcode(2640,0)!=9)continue;
            String reason=refuse(d,id);
            if(reason!=null){skipped.add(id+"\t"+d.name+"\t"+reason);continue;}
            Native950HerbloreAssets.Row row=row(d,id);
            if(row==null){skipped.add(id+"\t"+d.name+"\tno group");continue;}
            rows.add(row);
        }
        // The crush of a primal fruit is stored as a Cooking record with a Herblore requirement and award.
        ItemDefinitions pulp=ItemDefinitions.getItemDefinitions(PULP);
        if(pulp.loaded&&pulp.getCSOpcode(2640,0)==16&&pulp.getCSOpcode(2641,0)==9)
            for(int[] fruit:FRUITS)rows.add(new Native950HerbloreAssets.Row(PULP,"pulp",1,fruit[0],fruit[1],0,0,
                pulp.getCSOpcode(2646,0),pulp.getCSOpcode(2699,-1)/10.0,
                "Crush "+name(fruit[0])+"; yield from the wiki (record carries no param2653)"));
        resolveVariants(rows);
        // Chocolate dust is a wiki Herblore grinding row that950 stores as a Cooking record.
        ItemDefinitions chocolate=ItemDefinitions.getItemDefinitions(CHOCOLATE_DUST);
        if(chocolate.loaded&&chocolate.getCSOpcode(2640,0)==16&&chocolate.getCSOpcode(2696,0)==16)
            rows.add(new Native950HerbloreAssets.Row(CHOCOLATE_DUST,"cgrind",0,0,0,0,0,chocolate.getCSOpcode(2645,0),
                chocolate.getCSOpcode(2697,-1)/10.0,"wiki Herblore grinding; the950 record awards Cooking experience"));
        Collections.sort(rows,new Comparator<Native950HerbloreAssets.Row>(){
            @Override public int compare(Native950HerbloreAssets.Row a,Native950HerbloreAssets.Row b){
                int byLevel=Integer.compare(a.level,b.level);
                return byLevel!=0?byLevel:Integer.compare(a.record*100+a.pick%100,b.record*100+b.pick%100);
            }
        });
        try(PrintWriter out=new PrintWriter(Files.newBufferedWriter(resources.resolve("herblore-recipes-950.tsv"),
                java.nio.charset.StandardCharsets.ISO_8859_1))){
            out.println("# Herblore production records admitted from the950 cache (fourth skill pass).");
            out.println("# Generated by Native950HerbloreAssetDump; level/xp are a snapshot the loader re-checks against the cache.");
            out.println("# record\tgroup\tdelay\tpick\toutCount\treturns\tvariantOf\tlevel\txp\tnote");
            for(Native950HerbloreAssets.Row row:rows)
                out.println(row.record+"\t"+row.group+"\t"+row.delay+"\t"+row.pick+"\t"+row.outCount+"\t"+row.returns
                    +"\t"+row.variantOf+"\t"+row.level+"\t"+trim(row.xp)+"\t"+row.note);
        }
        List<String> doses=doses(rows,resources),water=water(resources);
        // Pins: every identity every admitted row touches, plus the two Herblore animations.
        TreeSet<String> keys=new TreeSet<>(new Comparator<String>(){
            @Override public int compare(String a,String b){
                String ka=a.substring(0,a.indexOf('.')),kb=b.substring(0,b.indexOf('.'));
                int byKind=ka.compareTo(kb);
                return byKind!=0?byKind:Integer.compare(Integer.parseInt(a.substring(a.indexOf('.')+1)),Integer.parseInt(b.substring(b.indexOf('.')+1)));
            }
        });
        for(Native950HerbloreAssets.Row row:rows)keys.addAll(Native950HerbloreAssets.identities(row));
        keys.addAll(doses);
        keys.addAll(water);
        keys.add("sequence."+Native950HerbloreAssets.MIX_ANIMATION);
        keys.add("sequence."+Native950HerbloreAssets.GRIND_ANIMATION);
        keys.add("item."+Native950HerbloreAssets.VIAL);
        keys.add("item."+Native950HerbloreAssets.PESTLE);
        int written=0;
        try(PrintWriter out=new PrintWriter(Files.newBufferedWriter(resources.resolve("herblore-fourthpass-950.properties"),
                java.nio.charset.StandardCharsets.ISO_8859_1))){
            out.println("# SHA-256 of every950 cache definition the Herblore fourth-pass tables depend on.");
            out.println("# Generated by Native950HerbloreAssetDump. item=index19 shift8, sequence=20/7, struct=22/5.");
            for(String key:keys){
                String kind=key.substring(0,key.indexOf('.'));
                int id=Integer.parseInt(key.substring(key.indexOf('.')+1));
                String hash=sha256(Native950HerbloreAssets.index(kind),id,Native950HerbloreAssets.shift(kind));
                if(hash==null){System.out.println("MISSING DEFINITION "+key);continue;}
                out.println(key+"="+hash);written++;
            }
        }
        System.out.println("rows="+rows.size()+" pins="+written+" skipped="+skipped.size());
        for(String line:skipped)System.out.println("SKIP "+line);
        for(String extra:new String[]{"1975","3153","4622","7650","37254","11266"}){
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(Integer.parseInt(extra));
            System.out.println("DIAG "+extra+" "+d.name+" 2640="+d.getCSOpcode(2640,0)+" 2641="+d.getCSOpcode(2641,0)
                +" 2645="+d.getCSOpcode(2645,0)+" 2696="+d.getCSOpcode(2696,0)+" 2697="+d.getCSOpcode(2697,-1)
                +" 2698="+d.getCSOpcode(2698,0)+" 2699="+d.getCSOpcode(2699,-1)+" options="+Arrays.toString(d.inventoryOptions));
        }
    }

    /**
     * Derive the dose ladders of every potion the admitted table can actually produce and write
     * {@code herblore-doses-950.tsv}. A ladder is one container's 1..cap items of one potion; the cache
     * distinguishes them by name ("Attack potion (3)", "Relicym's balm flask (5)") and by the backpack
     * options a container carries: an ordinary vial offers Drink/Apply plus Empty, while potion and crystal
     * flasks have no Empty because they shatter. Powerburst and Daemonheim vials are left out;
     * juju ladders have their own four-dose container and19996 empty vial.
     *
     * @return the pin keys the table needs.
     */
    private static List<String> doses(List<Native950HerbloreAssets.Row> rows,java.nio.file.Path resources)throws Exception {
        Set<Integer> touched=new TreeSet<>();
        for(Native950HerbloreAssets.Row row:rows)
            for(String key:Native950HerbloreAssets.identities(row))
                if(key.startsWith("item."))touched.add(Integer.parseInt(key.substring(5)));
        Map<String,Map<Integer,List<Integer>>> families=new TreeMap<>();
        for(int id=0;id<70000;id++){
            ItemDefinitions d;
            try{d=ItemDefinitions.getItemDefinitions(id);}catch(Throwable broken){continue;}
            if(d==null||!d.loaded||d.name==null||d.isNoted()||d.lendTemplateId>=0||d.bindTemplateId>=0)continue;
            if(id>=DAEMONHEIM_FIRST&&id<=DAEMONHEIM_LAST)continue;
            Matcher m=DOSE_SUFFIX.matcher(d.name);
            if(!m.matches())continue;
            // 950 spells one family two ways ("Extreme prayer (4)" beside "Extreme prayer potion (3)", and
            // "Extended super antifire  (2)" with a double space), so the ladders are keyed canonically.
            families.computeIfAbsent(canonical(m.group(1)),key->new TreeMap<Integer,List<Integer>>())
                .computeIfAbsent(Integer.parseInt(m.group(2)),key->new ArrayList<Integer>()).add(id);
        }
        List<String> lines=new ArrayList<>(),keys=new ArrayList<>(),skipped=new ArrayList<>();
        Set<String> admitted=new TreeSet<>();
        // Vial ladders first, so a flask ladder is only admitted beside the potion it can be filled from.
        for(String container:new String[]{"vial","flask"}){
            for(Map.Entry<String,Map<Integer,List<Integer>>> family:families.entrySet()){
                String name=family.getKey();
                boolean flaskName=name.endsWith(" flask");
                if(flaskName!=container.equals("flask"))continue;
                if(excludedContainer(name)){skipped.add(name+"\tcontainer this pass does not model");continue;}
                String potion=flaskName?name.substring(0,name.length()-" flask".length()):name;
                if(flaskName&&!admitted.contains(potion)){
                    skipped.add(name+"\tno admitted vial ladder to fill it from");continue;}
                boolean juju=jujuFamily(potion);
                String kind=flaskName?"flask":juju?"juju":maxDose(family.getValue())==6?"crystal":"vial";
                int cap=kind.equals("vial")||kind.equals("juju")?4:6;
                int[] ids=new int[cap];
                boolean complete=true,used=false;
                for(int dose=1;dose<=cap;dose++){
                    int picked=0;
                    for(int candidate:family.getValue().containsKey(dose)?family.getValue().get(dose):Collections.<Integer>emptyList()){
                        if(!options(candidate,kind))continue;
                        if(picked==0||better(candidate,picked,touched))picked=candidate;
                    }
                    if(picked==0){complete=false;break;}
                    ids[dose-1]=picked;used|=touched.contains(picked);
                }
                if(!complete){skipped.add(name+"\tincomplete "+kind+" ladder");continue;}
                if(!used&&!flaskName&&!juju){skipped.add(name+"\tno admitted recipe produces or consumes it");continue;}
                int empty=kind.equals("juju")?Native950HerbloreDoses.JUJU_VIAL:kind.equals("vial")?Native950HerbloreDoses.VIAL:0;
                StringBuilder cells=new StringBuilder();
                for(int dose=1;dose<=cap;dose++){if(dose>1)cells.append(',');cells.append(ids[dose-1]);keys.add("item."+ids[dose-1]);}
                lines.add(name+"\t"+kind+"\t"+cap+"\t"+empty+"\t"+cells);
                admitted.add(flaskName?name:potion);
            }
        }
        keys.add("item."+Native950HerbloreDoses.VIAL);
        keys.add("item."+Native950HerbloreDoses.JUJU_VIAL);
        keys.add("item."+Native950HerbloreDoses.POTION_FLASK);
        try(PrintWriter out=new PrintWriter(Files.newBufferedWriter(resources.resolve("herblore-doses-950.tsv"),
                java.nio.charset.StandardCharsets.ISO_8859_1))){
            out.println("# Dose ladders of every950 potion the admitted Herblore table can produce, for manual decanting.");
            out.println("# Generated by Native950HerbloreAssetDump. vial caps at4 and hands back Vial229; potion and");
            out.println("# Juju vials cap at4 and return19996. Potion and crystal flasks cap at6 and shatter when emptied (Decanting; Potion flask; Combination potions).");
            out.println("# family\tcontainer\tcap\tempty\tids (dose1..cap)");
            for(String line:lines)out.println(line);
        }
        System.out.println("doses: ladders="+lines.size()+" skipped="+skipped.size());
        for(String line:skipped)System.out.println("DOSE-SKIP "+line);
        return keys;
    }
    /**
     * Scene census of the water sources standing on the paired 950 surface, for filling vials. A source is
     * scenery whose cache name is one of the wiki's water sources ("Water source") and which carries the
     * {@code Fill} option the 950 map gives every one of them; the tile is the first example found, used by
     * the report and by {@code ;;nxt herblore}.
     *
     * @return the pin keys the table needs.
     */
    private static List<String> water(java.nio.file.Path resources)throws Exception {
        int[][] areas={
            {3180,3400,3260,3520},{3180,3190,3260,3260},{2940,3320,3060,3400},{2880,3400,2960,3500},
            {2600,3280,2700,3360},{3080,3480,3140,3520},{2440,3080,2500,3140}};
        Map<Integer,String[]> found=new TreeMap<>();
        for(int[] area:areas){
            Set<Integer> regions=new TreeSet<>();
            for(int x=area[0];x<=area[2];x+=8)for(int y=area[1];y<=area[3];y+=8)regions.add(((x>>6)<<8)|(y>>6));
            List<com.rs.game.WorldObject> objects=new ArrayList<>();
            for(int region:regions){try{objects.addAll(com.rs.game.World.getRegion(region,true).getObjects().values());}catch(Throwable absent){}}
            for(com.rs.game.WorldObject o:objects){
                if(o.getX()<area[0]||o.getX()>area[2]||o.getY()<area[1]||o.getY()>area[3]||o.getPlane()!=0)continue;
                if(found.containsKey(o.getId()))continue;
                com.rs.cache.loaders.ObjectDefinitions d;
                try{d=o.getDefinitions();}catch(RuntimeException broken){continue;}
                if(d==null||!d.loaded||d.name==null||d.options==null)continue;
                if(!WATER_NAMES.contains(d.name.toLowerCase(Locale.ROOT)))continue;
                boolean fill=false;
                for(String option:d.options)if(Native950HerbloreWater.FILL.equalsIgnoreCase(option))fill=true;
                if(!fill)continue;
                found.put(o.getId(),new String[]{d.name,String.valueOf(o.getX()),String.valueOf(o.getY())});
            }
        }
        List<String> keys=new ArrayList<>();
        try(PrintWriter out=new PrintWriter(Files.newBufferedWriter(resources.resolve("herblore-water-950.tsv"),
                java.nio.charset.StandardCharsets.ISO_8859_1))){
            out.println("# Water sources standing on the paired950 surface, for filling an empty Vial (wiki \"Water source\").");
            out.println("# Generated by Native950HerbloreAssetDump from a scene scan; each row is a pinned object id.");
            out.println("# object\tname\texampleX\texampleY");
            for(Map.Entry<Integer,String[]> entry:found.entrySet()){
                out.println(entry.getKey()+"\t"+entry.getValue()[0]+"\t"+entry.getValue()[1]+"\t"+entry.getValue()[2]);
                keys.add("object."+entry.getKey());
            }
        }
        keys.add("item."+Native950HerbloreWater.VIAL);
        keys.add("item."+Native950HerbloreWater.VIAL_OF_WATER);
        System.out.println("water: sources="+found.size());
        for(Map.Entry<Integer,String[]> entry:found.entrySet())
            System.out.println("WATER "+entry.getKey()+"\t"+entry.getValue()[0]+"\t"+entry.getValue()[1]+","+entry.getValue()[2]);
        return keys;
    }
    /** The wiki's water-source vocabulary, as the 950 cache spells it. */
    private static final Set<String> WATER_NAMES=new TreeSet<>(Arrays.asList(
        "fountain","sink","well","water pump","waterpump","pump","water trough","water barrel","tap","geyser","water pool"));

    private static int maxDose(Map<Integer,List<Integer>> family){
        int max=0;for(int dose:family.keySet())max=Math.max(max,dose);return max;
    }
    /**
     * One canonical spelling per potion: collapse repeated spaces and drop the trailing " potion", so
     * "Attack potion"/"Attack flask" and "Extreme prayer"/"Extreme prayer potion" meet on one key.
     */
    private static String canonical(String name){
        String trimmed=name.trim().replaceAll("\\s+"," ");
        return trimmed.endsWith(" potion")?trimmed.substring(0,trimmed.length()-" potion".length()):trimmed;
    }
    /** Prefer the id an admitted recipe already uses, then the one with a real Drink/Apply caption. */
    private static boolean better(int candidate,int current,Set<Integer> touched){
        if(touched.contains(candidate)!=touched.contains(current))return touched.contains(candidate);
        boolean a=drinkable(candidate),b=drinkable(current);
        if(a!=b)return a;
        return candidate<current;
    }
    private static boolean drinkable(int id){
        String[] options=ItemDefinitions.getItemDefinitions(id).inventoryOptions;
        return options!=null&&options.length>0&&("Drink".equals(options[0])||"Apply".equals(options[0]));
    }
    /** Families with a distinct juju vial, including the four potion names without a juju prefix. */
    private static boolean jujuFamily(String name){
        return name.startsWith("Juju ")||name.startsWith("Perfect juju ")||name.equals("Guthix's gift")
                ||name.equals("Saradomin's blessing")||name.equals("Zamorak's favour")||name.equals("Scentless");
    }
    /** Powerburst and keg manual ladders remain separately implemented by the NPC decanter. */
    private static boolean excludedContainer(String name){
        String lower=name.toLowerCase(Locale.ROOT);
        return lower.startsWith("powerburst of")
            ||lower.contains("keg")||lower.contains("ogre flask");
    }
    /**
     * An ordinary vial carries the Empty caption in operation slot4 (that is the vial it hands back); a
     * potion or crystal flask has no Empty at all because it shatters. Guthix balance has Empty without a
     * Drink caption and the Daemonheim copies have Drink without Empty, so the two rules are separate.
     */
    private static boolean options(int id,String kind){
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        String[] options=d.inventoryOptions;
        if(options==null||options.length<5)return false;
        if(kind.equals("vial")||kind.equals("juju"))return "Empty".equals(options[3]);
        if(kind.equals("flask")&&(d.name.startsWith("Juju cooking flask (")||d.name.startsWith("Juju hunter flask (")))return options[0]==null&&options[3]==null;
        return drinkable(id)&&options[3]==null;
    }

    /**
     * An "improved recipe" record supersedes exactly one base record: the admitted row with the same output
     * that shares the most ingredient identities (Adrenaline renewal has two independent ingredient routes,
     * each with its own pair of improved records), breaking ties by record proximity.
     */
    private static void resolveVariants(List<Native950HerbloreAssets.Row> rows){

        for(int i=0;i<rows.size();i++){
            Native950HerbloreAssets.Row row=rows.get(i);
            if(row.variantOf!=-1)continue;
            Set<Integer> mine=ingredients(row.record);
            int out=Native950HerbloreAssets.output(row.record),base=0,bestScore=-1,bestGap=Integer.MAX_VALUE;
            for(Native950HerbloreAssets.Row candidate:rows){
                if(candidate.variantOf!=0||Native950HerbloreAssets.output(candidate.record)!=out||candidate.record==row.record)continue;
                Set<Integer> theirs=new TreeSet<>(ingredients(candidate.record));
                theirs.retainAll(mine);
                int gap=Math.abs(candidate.record-row.record);
                if(theirs.size()>bestScore||(theirs.size()==bestScore&&gap<bestGap)){bestScore=theirs.size();bestGap=gap;base=candidate.record;}
            }
            rows.set(i,new Native950HerbloreAssets.Row(row.record,row.group,row.delay,row.pick,row.outCount,row.returns,
                base,row.level,row.xp,row.note));
        }

    }
    private static Set<Integer> ingredients(int record){
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(record);
        Set<Integer> result=new TreeSet<>();
        for(int i=0;i<10;i++){int input=d.getCSOpcode(2655+i,0);if(input>0)result.add(input);}
        for(int i=0;i<10;i++){int struct=d.getCSOpcode(2675+i,0);if(struct>0)result.add(-struct);}
        return result;
    }

    private static String refuse(ItemDefinitions d,int id){
        if(EXCLUDED_RECORDS.contains(id))return "served elsewhere or quest reward";
        if(d.name!=null&&d.name.contains("rotean"))return "promotional consumable";
        if(d.name!=null&&d.name.indexOf('?')>=0)return "unnamed placeholder record";
        // The Sanctum of Rebirth oil/antisanguine block is newer than the wiki's Herblore tables and its
        // ingredients have no source in this port; it is not ordinary training content.
        if(id>=60400&&id<60700)return "Sanctum of Rebirth oil chain";
        for(int i=0;i<4;i++){
            int requirement=d.getCSOpcode(2641+i,0);
            if(requirement==0)continue;
            int value=d.getCSOpcode(2646+i,0);
            if(requirement==64)return "bank ingredient-set record";
            if(requirement==62&&EXCLUDED_UNLOCKS.contains(value))return "unlock index "+value;
            if(requirement==62)continue;
            if(requirement<29)return "skill requirement "+requirement+" level "+value;
            return "requirement type "+requirement;
        }
        int out=d.getCSOpcode(2989,id);
        ItemDefinitions reward=ItemDefinitions.getItemDefinitions(out);
        if(!reward.loaded)return "output missing";
        if(d.getCSOpcode(2696,0)!=9)return "record is not a Herblore experience record";
        if(d.getCSOpcode(2697,-1)<1)return "record awards no experience";
        int level=d.getCSOpcode(2645,0);
        if(level<1||level>120)return "level "+level;
        boolean any=false;
        for(int i=0;i<10;i++)any|=d.getCSOpcode(2655+i,0)>0||d.getCSOpcode(2675+i,0)>0;
        return any?null:"no ingredients";
    }

    private static Native950HerbloreAssets.Row row(ItemDefinitions d,int id){
        int out=d.getCSOpcode(2989,id);
        ItemDefinitions reward=ItemDefinitions.getItemDefinitions(out);
        String name=reward.name==null?"":reward.name;
        String recordName=d.name==null?"":d.name;
        List<int[]> inputs=new ArrayList<>();
        for(int i=0;i<10;i++){int input=d.getCSOpcode(2655+i,0);if(input>0)inputs.add(new int[]{input,d.getCSOpcode(2665+i,0)});}
        boolean struct=false;
        for(int i=0;i<10;i++)struct|=d.getCSOpcode(2675+i,0)>0;
        String group;
        if(inputs.size()==1&&!struct&&name(inputs.get(0)[0]).startsWith("Grimy "))group="clean";
        else if(name.endsWith("(unfinished)"))group="unfinished";
        else if(name.toLowerCase(Locale.ROOT).contains("bomb")&&!name.startsWith("Bomb"))group="bomb";
        else if(name.startsWith("Powerburst"))group="powerburst";
        else if(name.startsWith("Adrenaline renewal"))group="renewal";
        else if(out==EXTRACT)group="primal";
        else if(out==ADRENALINE_CRYSTAL)group="adrenaline";
        else if(name.startsWith("Powder of"))group="powder";
        else if(uses(inputs,CRYSTAL_FLASK)||dose(name)==6)group="combination";
        else if(inputs.size()==1&&!struct&&!vial(inputs.get(0)[0])&&dose(name)==0)group="grind";
        else group="standard";

        // Only "improved recipe/yield" records supersede another row; other 2989 records are alternate routes.
        boolean improvedRecord=recordName.contains("(improved ");
        int variantOf=improvedRecord?-1:0;
        int improved=!improvedRecord?0:recordName.contains("+2")?2:recordName.contains("+1")?1:0;
        int delay;
        if("clean".equals(group)||"grind".equals(group)||"powder".equals(group))delay=0;
        else if("bomb".equals(group)||"powerburst".equals(group)||"renewal".equals(group))delay=improved>0?1:2;
        else delay=1;
        int outCount=0;
        // Primal extract improved yields multiply the output; the cache record omits param2653.
        if("primal".equals(group)&&improved>0)outCount=improved+1;
        // Every vial-borne input that the product does not reuse as its own container comes back empty. The
        // bomb, powerburst and adrenaline-renewal families obey the same arithmetic as the potions: they pour
        // a primal extract (and sometimes a second vial potion) into a bomb or powerburst vial, neither of
        // which is a Vial, so those vials are left over (Poison bomb; Powerburst vial; Bomb vial;
        // Module:Skill calc/Herblore/data remaining_vial).
        int returns=0;
        if(RETURNS_VIALS.contains(group)){
            for(int[] input:inputs)if(vial(input[0]))returns+=input[1];
            if(vial(out))returns--;
            if(returns<0)returns=0;
        }
        int level=d.getCSOpcode(2645,0);
        double xp=d.getCSOpcode(2697,-1)/10.0;
        String note=out!=id?recordName:"";
        return new Native950HerbloreAssets.Row(id,group,delay,0,outCount,returns,variantOf,level,xp,note);
    }

    private static boolean uses(List<int[]> inputs,int id){for(int[] input:inputs)if(input[0]==id)return true;return false;}
    private static int dose(String name){Matcher m=DOSE.matcher(name);return m.matches()?Integer.parseInt(m.group(1)):0;}
    /** A four-dose-or-smaller vial container: it leaves an empty Vial behind. Flasks shatter instead. */
    private static boolean vial(int id){
        String name=name(id);
        if(name.toLowerCase(Locale.ROOT).contains("flask"))return false;
        // A powerburst potion is dosed like a vial potion but lives in a Powerburst vial, which its own recipe
        // names as an explicit ingredient, so it neither frees a Vial nor consumes one (Powerburst vial:
        // "decanting NPCs will provide powerburst vials ... when decanting powerburst potions"). The other
        // other distinct containers (juju, keg, ogre flask) are deliberately not listed here: their
        // recipes name no container ingredient, so this pass keeps the wiki's own remaining_vial of 0 for them.
        if(name.toLowerCase(Locale.ROOT).startsWith("powerburst of"))return false;
        // Primal extract and the two luck potions are vial-borne without carrying a dose suffix
        // (Module:Skill calc/Herblore/data remaining_vial for Weapon poison+++ and Spirit attraction potion).
        if(id==EXTRACT||id==LUCK||id==ENHANCED_LUCK)return true;
        int dose=dose(name);
        return dose>=1&&dose<=4;
    }
    private static String name(int id){
        try{ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);return d!=null&&d.loaded&&d.name!=null?d.name:"";}catch(Throwable t){return "";}
    }
    private static String trim(double value){
        return value==Math.rint(value)?String.valueOf((long)value):String.valueOf(value);
    }
    private static String sha256(int index,int id,int shift){
        try{
            byte[] bytes=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
            if(bytes==null)return null;
            StringBuilder hex=new StringBuilder();
            for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hex.append(String.format("%02x",b&255));
            return hex.toString();
        }catch(Exception missing){return null;}
    }
}
