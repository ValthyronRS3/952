package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.*;

/**
 * Paired-cache boundary for the Herblore production records of revision 950.
 *
 * <p>The admitted record list lives in {@code resources/native950/herblore-recipes-950.tsv}; every level,
 * experience value, ingredient and output quantity is read back out of the cache record at load time and
 * compared with the snapshot stored in that file, so a changed cache drops the row instead of silently
 * serving a stale number. Every cache identity a row depends on is SHA-256 pinned in
 * {@code resources/native950/herblore-fourthpass-950.properties}.</p>
 */
final class Native950HerbloreAssets {
    private Native950HerbloreAssets(){}

    /** Herb cleaning is one herb per click; the other cadences are the wiki production ticks minus one. */
    static final int MIX_ANIMATION=363,GRIND_ANIMATION=364,PESTLE=233,VIAL=229;
    /**
     * Params2640/2641/2696/2698 name a skill in the cache's own production-category numbering
     * (9 Herblore,11 Crafting,16 Cooking,19 Fletching,22 Construction,24 Summoning), not the engine's
     * {@link Skills} ordinal; Native950CraftingAssets uses the same table.
     */
    static final int HERBLORE_CATEGORY=9,COOKING_CATEGORY=16;

    /** One admitted production record plus the presentation facts the cache record does not carry. */
    static final class Row {
        final int record,pick,outCount,returns,variantOf,delay;
        final String group,note;
        final int level;
        final double xp;
        Row(int record,String group,int delay,int pick,int outCount,int returns,int variantOf,int level,double xp,String note){
            this.record=record;this.group=group;this.delay=delay;this.pick=pick;this.outCount=outCount;
            this.returns=returns;this.variantOf=variantOf;this.level=level;this.xp=xp;this.note=note;
        }
        boolean cleaning(){return "clean".equals(group);}
        boolean grinding(){return "grind".equals(group)||"cgrind".equals(group)||"powder".equals(group)||"pulp".equals(group);}
        int animation(){return cleaning()?-1:grinding()?GRIND_ANIMATION:MIX_ANIMATION;}
        String prefix(){return cleaning()?"Clean ":grinding()?"Grind ":"Mix ";}
    }

    private static final Set<String> GROUPS=new LinkedHashSet<>(Arrays.asList(
        "clean","unfinished","standard","combination","grind","cgrind","powder","pulp","primal","adrenaline","renewal","bomb","powerburst",
        "mix", // SKILLS11 herblore: barbarian mixes (wiki Barbarian mix)
        "bench")); // SKILLS15 herblore: Botanist's workbench finishing of Granny Rowan's unfinished overloads (records 55959-55967)

    private static List<Row> rows;
    /** Parse the admitted-record table. The file is a fixed resource, so a malformed line is a hard fault. */
    static synchronized List<Row> rows(){
        if(rows!=null)return rows;
        List<Row> parsed=new ArrayList<>();
        try(InputStream in=Native950HerbloreAssets.class.getResourceAsStream("/native950/herblore-recipes-950.tsv")){
            if(in==null)throw new IllegalStateException("Missing950 Herblore recipe table");
            BufferedReader reader=new BufferedReader(new InputStreamReader(in,"ISO-8859-1"));
            for(String line;(line=reader.readLine())!=null;){
                // The trailing note column may be empty, so only the line ending is stripped.
                while(line.endsWith("\r")||line.endsWith("\n"))line=line.substring(0,line.length()-1);
                if(line.trim().isEmpty()||line.charAt(0)=='#')continue;
                String[] parts=line.split("\t",-1);
                if(parts.length<10)throw new IllegalStateException("Malformed Herblore recipe row: "+line);
                Row row=new Row(Integer.parseInt(parts[0].trim()),parts[1].trim(),Integer.parseInt(parts[2].trim()),
                    Integer.parseInt(parts[3].trim()),Integer.parseInt(parts[4].trim()),Integer.parseInt(parts[5].trim()),
                    Integer.parseInt(parts[6].trim()),Integer.parseInt(parts[7].trim()),Double.parseDouble(parts[8].trim()),parts[9].trim());
                if(!GROUPS.contains(row.group))throw new IllegalStateException("Unknown Herblore group: "+row.group);
                if(row.delay<0||row.delay>4||row.level<1||row.level>120||row.xp<0||row.returns<0||row.returns>30/* SKILLS11P2 herblore: master cape batches hand back up to 21 vials */
                        ||row.outCount<0||row.outCount>1000)throw new IllegalStateException("Herblore row out of range: "+line);
                parsed.add(row);
            }
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
        rows=Collections.unmodifiableList(parsed);return rows;
    }

    // ---------------------------------------------------------------- pins

    private static Properties pins;
    private static Object store;
    private static final Map<String,Boolean> verified=new HashMap<>();
    static synchronized boolean pin(String kind,int id,int index,int shift){
        if(Cache.STORE==null||!Cache.isFlatReadOnly()||id<0)return false;
        if(pins==null){pins=new Properties();
            try(InputStream in=Native950HerbloreAssets.class.getResourceAsStream("/native950/herblore-fourthpass-950.properties")){
                if(in==null)throw new IllegalStateException("Missing950 Herblore asset bindings");pins.load(in);
            }catch(java.io.IOException e){throw new IllegalStateException(e);}}
        if(store!=Cache.STORE){store=Cache.STORE;verified.clear();}
        String key=kind+"."+id;
        if(!verified.containsKey(key)){
            boolean valid=false;String expected=pins.getProperty(key);
            if(expected!=null)try{
                byte[] bytes=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
                if(bytes!=null){StringBuilder hex=new StringBuilder();
                    for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hex.append(String.format("%02x",b&255));
                    valid=expected.equals(hex.toString());}
            }catch(Exception absent){valid=false;}
            verified.put(key,valid);
        }
        return verified.get(key);
    }
    static int index(String kind){return kind.equals("item")?19:kind.equals("sequence")?20:kind.equals("struct")?22:kind.equals("npc")?18:16;}
    static int shift(String kind){return kind.equals("sequence")?7:kind.equals("struct")?5:kind.equals("npc")?7:8;}
    /** True when a key is pinned in this skill's own file, so the shared registry can admit Herblore ids. */
    static boolean pinned(String kind,int id){return pin(kind,id,index(kind),shift(kind));}
    static synchronized void verifyAll(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return;
        pin("item",VIAL,19,8);
        for(String key:pins.stringPropertyNames()){
            int dot=key.indexOf('.');String kind=key.substring(0,dot);int id=Integer.parseInt(key.substring(dot+1));
            if(!pin(kind,id,index(kind),shift(kind)))throw new IllegalStateException("Changed950 Herblore asset: "+key);
        }
    }
    static boolean item(int id){
        if(id<1||id>65534||!pin("item",id,19,8))return false;
        return usable(id);
    }
    private static boolean usable(int id){
        if(id<1||id>65534)return false;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        return d.loaded&&d.name!=null&&!"null".equalsIgnoreCase(d.name)&&d.certTemplateId<0&&d.lendTemplateId<0
            &&d.bindTemplateId<0&&d.shardTemplateId<0;
    }

    // ---------------------------------------------------------------- decoding

    /** The record's real backpack output; improved-recipe records name it through param2989. */
    static int output(int record){
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(record);
        return d.getCSOpcode(2989,record);
    }

    /** Every cache identity one row depends on, as {@code kind.id} keys, for pin generation and auditing. */
    static List<String> identities(Row row){
        List<String> keys=new ArrayList<>();
        keys.add("item."+row.record);
        int out=output(row.record);
        keys.add("item."+out);
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(row.record);
        for(int i=0;i<10;i++){int input=d.getCSOpcode(2655+i,0);if(input>0)keys.add("item."+input);}
        for(int i=0;i<10;i++){
            int struct=d.getCSOpcode(2675+i,0);if(struct<=0)continue;
            keys.add("struct."+struct);
            RS3GeneralRequirementMap map=RS3GeneralRequirementMap.getMap(struct);
            for(int n=0;n<10;n++){int member=map.getIntValue(2655+n);if(member>0)keys.add("item."+member);}
        }
        for(int i=0;i<3;i++){int tool=d.getCSOpcode(2650+i,0);if(tool>0)keys.add("item."+tool);}
        if("grind".equals(row.group)||"cgrind".equals(row.group))keys.add("item."+PESTLE);
        if(row.returns>0)keys.add("item."+VIAL);
        if(row.animation()>=0)keys.add("sequence."+row.animation());
        return keys;
    }

    /**
     * Build one recipe from its cache record. {@code strict} is only relaxed by the asset dump, which has to
     * read the records before their pins exist; the running server always decodes with pin enforcement on.
     */
    static Native950Production.Recipe build(Row row,boolean strict,List<String> problems){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return null;
        if(!ok(row.record,strict))return reject(problems,row,"record identity not pinned");
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(row.record);
        int out=output(row.record);
        if(!ok(out,strict))return reject(problems,row,"output identity not pinned");
        ItemDefinitions reward=ItemDefinitions.getItemDefinitions(out);
        boolean pulp="pulp".equals(row.group);
        // Chocolate grinding stays on the Herblore grinding route (wiki Module:Skill calc/Herblore/data
        // p.grinding) but950 files the record under Cooking, so the experience goes where the record says.
        boolean cookingGrind="cgrind".equals(row.group);
        int category=d.getCSOpcode(2640,0);
        if(category!=(pulp||cookingGrind?COOKING_CATEGORY:HERBLORE_CATEGORY))return reject(problems,row,"production category "+category);
        int skill=cookingGrind?Skills.COOKING:Skills.HERBLORE;
        int level,secondarySkill=-1,secondaryLevel=0,xp10;
        double secondaryXp=0;
        if(pulp){
            // The cache stores the crush as a Cooking record with a Herblore requirement and a second XP award.
            if(d.getCSOpcode(2641,0)!=HERBLORE_CATEGORY)return reject(problems,row,"pulp record lost its Herblore requirement");
            level=d.getCSOpcode(2646,0);xp10=d.getCSOpcode(2699,-1);
            if(d.getCSOpcode(2698,0)!=HERBLORE_CATEGORY)return reject(problems,row,"pulp record lost its Herblore experience");
            secondarySkill=Skills.COOKING;secondaryLevel=d.getCSOpcode(2645,0);secondaryXp=d.getCSOpcode(2697,-1)/10.0;
            if(secondaryLevel<1||secondaryLevel>120||secondaryXp<0)return reject(problems,row,"pulp Cooking requirement out of range");
        }else{
            // Experience lives on the production record itself, so every alternate recipe keeps its own value.
            if(d.getCSOpcode(2696,0)!=(cookingGrind?COOKING_CATEGORY:HERBLORE_CATEGORY))return reject(problems,row,"record is not a "+(cookingGrind?"Cooking":"Herblore")+" experience record");
            level=d.getCSOpcode(2645,0);xp10=d.getCSOpcode(2697,-1);
        }
        if(level<1||level>120||xp10<0)return reject(problems,row,"level/experience out of range");
        if(level!=row.level)return reject(problems,row,"cache level "+level+" differs from the recorded "+row.level);
        if(Math.abs(xp10/10.0-row.xp)>0.0001)return reject(problems,row,"cache experience "+(xp10/10.0)+" differs from the recorded "+row.xp);
        int quantity=row.outCount>0?row.outCount:d.getCSOpcode(2653,1);
        if(quantity<1||quantity>1000)return reject(problems,row,"output quantity out of range");

        List<Item> ingredients=new ArrayList<>();
        List<int[]> families=new ArrayList<>();
        for(int i=0;i<10;i++){
            int input=d.getCSOpcode(2655+i,0),amount=d.getCSOpcode(2665+i,0);
            if(input==0)continue;
            if(!ok(input,strict)||amount<1||amount>100000)return reject(problems,row,"input "+input+" unusable");
            ingredients.add(new Item(input,amount));
        }
        for(int i=0;i<10;i++){
            int struct=d.getCSOpcode(2675+i,0);if(struct<=0)continue;
            if(strict&&!pin("struct",struct,22,5))return reject(problems,row,"struct "+struct+" not pinned");
            RS3GeneralRequirementMap map=RS3GeneralRequirementMap.getMap(struct);
            List<Integer> members=new ArrayList<>();int amount=0;
            for(int n=0;n<10;n++){
                int member=map.getIntValue(2655+n),count=map.getIntValue(2665+n);
                if(member<=0)continue;
                if(!ok(member,strict))continue;
                if(count<1||count>100000)count=1;
                if(amount==0)amount=count;
                if(count!=amount)continue;
                members.add(member);
            }
            if(members.isEmpty())return reject(problems,row,"struct "+struct+" has no usable member");
            if(row.pick>0){
                if(!members.contains(row.pick))return reject(problems,row,"struct "+struct+" no longer offers "+row.pick);
                ingredients.add(new Item(row.pick,amount));
            }else{
                int[] family=new int[members.size()];
                for(int n=0;n<family.length;n++)family[n]=members.get(n);
                ingredients.add(new Item(family[0],amount));
                if(family.length>1)families.add(family);
            }
        }
        if(ingredients.isEmpty())return reject(problems,row,"no ingredients");

        Set<Integer> tools=new LinkedHashSet<>();
        for(int i=0;i<3;i++){int tool=d.getCSOpcode(2650+i,0);if(tool>0)tools.add(tool);}
        // Retail grinding needs a pestle and mortar; the cache record does not carry the tool.
        if("grind".equals(row.group)||cookingGrind)tools.add(PESTLE);
        for(int tool:tools)if(!ok(tool,strict))return reject(problems,row,"tool "+tool+" unusable");
        int[] toolIds=new int[tools.size()];int t=0;for(int tool:tools)toolIds[t++]=tool;

        List<Item> produced=new ArrayList<>();
        produced.add(new Item(out,quantity));
        if(row.returns>0){
            if(!ok(VIAL,strict))return reject(problems,row,"empty vial unusable");
            produced.add(new Item(VIAL,row.returns));
        }
        if(row.animation()>=0&&strict&&!pin("sequence",row.animation(),20,7))return reject(problems,row,"animation not pinned");

        Native950Production.Recipe recipe;
        try{
            // Cleaning outputs are already called "Clean <herb>"; keep the router's prefix without doubling it.
            String name=reward.name==null?("item "+out):reward.name;
            String label=row.cleaning()&&name.startsWith("Clean ")?name:row.prefix()+name;
            recipe=new Native950Production.Recipe(label,skill,level,xp10/10.0,
                row.animation(),row.delay,ingredients.toArray(new Item[0]),produced.toArray(new Item[0]),toolIds);
            for(int[] family:families)recipe=recipe.withAlternatives(family[0],family);
            if(secondarySkill>=0)recipe=recipe.withSecondary(secondarySkill,secondaryLevel,secondaryXp);
            recipe=Native950HerbloreSkills11P2.adjust(row,recipe); // SKILLS11P2 herblore: wiki XP, quest gates, master cape batches
            recipe=Native950HerbloreSkills15.adjust(row,recipe); // SKILLS15 herblore: Botanist's workbench finishing rows
        }catch(RuntimeException invalid){return reject(problems,row,"rejected by the recipe contract: "+invalid.getMessage());}
        return recipe;
    }
    private static boolean ok(int id,boolean strict){return strict?item(id):usable(id);}
    private static Native950Production.Recipe reject(List<String> problems,Row row,String reason){
        if(problems!=null)problems.add("record "+row.record+" ("+row.group+"): "+reason);
        return null;
    }
}
