package com.rs.game.player.client;
import com.google.gson.Gson;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import java.io.*;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.util.*;
/** Raw paired-cache pins and the reviewed current anvil recipe roster (third-pass core plus the fourth-pass primal/burial rows). */
final class Native950SmithingAssets {
    /** Cache production station param 2646: 187 is an anvil, 188 a burial anvil. */
    static final int ANVIL=187,BURIAL_ANVIL=188;
    /** Cache item 47066 "Metal bank object": the bar-count placeholder of the +4/+5 rows. */
    static final int METAL_BANK_OBJECT=47066;
    static final class Ingredient {int id,amount;}
    static final class Row {int id,bar,tier,level,progress,upgrade,quantity,station,tool;String name;double xp;boolean burial,set,metalBank;Ingredient[] inputs;
        /** SKILLS11P2: masterwork rows (Native950SmithingMasterwork): gate 0 none, 1 aetherium, 2 aetherium + WGS, 3 still aetherium; single = one masterwork piece at a time. */
        boolean masterwork,single;int gate;}
    static final class Roster {Row[] rows;}
    private static final Properties PINS=new Properties();private static final Row[] ROWS;
    private static Object store;private static final Map<String,Boolean> checked=new HashMap<>();private static boolean allVerified;
    /** Third-pass roster size; the fourth pass appends its own rows after it. */
    static final int CORE_ROWS=702,FOURTH_PASS_ROWS=170;
    /**
     * SKILLS11: the +4/+5 rows whose cache inputs are 47066 "Metal bank object" x N (N bars of the item's own metal).
     * RS3 wiki Smithing "Upgrading smithed equipment": the previous version is upgraded "along with the needed bars in the
     * inventory or metal bank"; 32/40/48/64/80 bars exceed a backpack, so these rows draw on the metal bank.
     */
    static final int SKILLS11_ROWS=24;
    /** SKILLS11P2: the masterwork project rows (smithing-recipes-skills11p2-950.json, tools/Native950SmithingSkills11P2AssetDump.java). */
    static final int SKILLS11P2_ROWS=23, MASTERWORK_BOW_ROWS=7, MASTERWORK_ARMOUR_ROWS=2;
    /** SKILLS15: dart tips, blurite, obsidian, tuned bane, spears and hastae (smithing-recipes-skills15-950.json, gate 7). */
    static final int SKILLS15_ROWS=43;
    static {
        Row[] core=roster("/native950/smithing-recipes-950.json"),fourth=roster("/native950/smithing-recipes-fourthpass-950.json");
        Row[] bank=roster("/native950/smithing-recipes-skills11-950.json"),masterwork=roster("/native950/smithing-recipes-skills11p2-950.json");
        Row[] bow=roster("/native950/smithing-recipes-masterwork-bow-950.json");
        Row[] armour=roster("/native950/smithing-recipes-masterwork-armour-950.json");
        Row[] skills15=roster("/native950/smithing-recipes-skills15-950.json"); // SKILLS15 smithing: special rows
        if(skills15.length!=SKILLS15_ROWS)throw new ExceptionInInitializerError("Wrong SKILLS15 smithing roster size");
        for(Row row:skills15)if(row.gate!=Native950SmithingSkills15.GATE)throw new ExceptionInInitializerError("SKILLS15 row without gate 7 "+row.id);
        if(armour.length!=MASTERWORK_ARMOUR_ROWS)throw new ExceptionInInitializerError("Wrong masterwork armour roster size");
        if(bow.length!=MASTERWORK_BOW_ROWS)throw new ExceptionInInitializerError("Wrong masterwork bow roster size");
        if(core.length!=CORE_ROWS||fourth.length!=FOURTH_PASS_ROWS||bank.length!=SKILLS11_ROWS||masterwork.length!=SKILLS11P2_ROWS)throw new ExceptionInInitializerError("Wrong950 Smithing roster size");
        for(Row row:masterwork)if(!row.masterwork)throw new ExceptionInInitializerError("SKILLS11P2 row without the masterwork flag "+row.id);
        for(Row row:bank)if(!row.metalBank)throw new ExceptionInInitializerError("SKILLS11 row without the metal bank flag "+row.id);
        // The third-pass roster predates the station/tool columns: every one of its rows is an ordinary hammer anvil row.
        for(Row row:core){row.station=ANVIL;row.tool=2347;}
        ROWS=new Row[core.length+fourth.length+bank.length+masterwork.length+bow.length+armour.length+skills15.length];System.arraycopy(core,0,ROWS,0,core.length);System.arraycopy(fourth,0,ROWS,core.length,fourth.length);
        System.arraycopy(bank,0,ROWS,core.length+fourth.length,bank.length);System.arraycopy(masterwork,0,ROWS,core.length+fourth.length+bank.length,masterwork.length);
        System.arraycopy(bow,0,ROWS,core.length+fourth.length+bank.length+masterwork.length,bow.length);
        System.arraycopy(armour,0,ROWS,core.length+fourth.length+bank.length+masterwork.length+bow.length,armour.length);
        System.arraycopy(skills15,0,ROWS,core.length+fourth.length+bank.length+masterwork.length+bow.length+armour.length,skills15.length);
        pins("/native950/smithing-skills15-950.properties"); // SKILLS15 smithing
        pins("/native950/smithing-masterwork-armour-950.properties");
        pins("/native950/smithing-masterwork-bow-950.properties");
        pins("/native950/smithing-assets-950.properties");pins("/native950/smithing-fourthpass-950.properties");pins("/native950/smithing-skills11-950.properties");
        pins("/native950/smithing-skills11p2-950.properties");pins("/native950/smithing-hammers-950.properties");
    }
    private static Row[] roster(String resource){
        try(InputStream in=Native950SmithingAssets.class.getResourceAsStream(resource)){
            if(in==null)throw new IllegalStateException("Missing950 Smithing roster "+resource);
            Row[] rows=new Gson().fromJson(new InputStreamReader(in,StandardCharsets.UTF_8),Roster.class).rows;
            if(rows==null)throw new IllegalStateException("Empty950 Smithing roster "+resource);return rows;
        }catch(IOException e){throw new ExceptionInInitializerError(e.toString());}
    }
    private static void pins(String resource){
        Properties loaded=new Properties();
        try(InputStream in=Native950SmithingAssets.class.getResourceAsStream(resource)){
            if(in==null)throw new IllegalStateException("Missing950 Smithing assets "+resource);loaded.load(in);
        }catch(IOException e){throw new ExceptionInInitializerError(e.toString());}
        // Overlapping ids must hash identically; a disagreement means one of the two files is stale.
        for(String key:loaded.stringPropertyNames()){String existing=PINS.getProperty(key);
            if(existing!=null&&!existing.equals(loaded.getProperty(key)))throw new ExceptionInInitializerError("Conflicting950 Smithing pin "+key);
            PINS.setProperty(key,loaded.getProperty(key));}
    }
    static synchronized boolean pin(String key){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        if(store!=Cache.STORE){store=Cache.STORE;checked.clear();allVerified=false;}
        if(!checked.containsKey(key)){
            String expected=PINS.getProperty(key),actual="missing";String[] parts=key.split("\\.");int id=Integer.parseInt(parts[1]);
            int index=parts[0].equals("item")?19:parts[0].equals("struct")?22:parts[0].equals("object")?16:parts[0].equals("sequence")?20:parts[0].equals("hitbar")?2:8;
            int shift=index==22?5:index==20?7:8;int group=index==2?72:index==8?id:id>>>shift,file=index==2?id:index==8?0:id&((1<<shift)-1);
            try{byte[] raw=Cache.STORE.getIndexes()[index].getFile(group,file);if(raw!=null){StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format("%02x",b&255));actual=h.toString();}}
            catch(Exception invalid){actual="unreadable";}
            checked.put(key,expected!=null&&expected.equals(actual));
        }return checked.get(key);
    }
    static synchronized void verifyAll(){
        if(!pin("sequence.22143")||!pin("sequence.24976"))throw new IllegalStateException("Changed950 Smithing animation");
        if(allVerified)return;
        for(String key:PINS.stringPropertyNames())if(!pin(key))throw new IllegalStateException("Changed950 Smithing asset "+key);
        if(ROWS==null||ROWS.length!=CORE_ROWS+FOURTH_PASS_ROWS+SKILLS11_ROWS+SKILLS11P2_ROWS+MASTERWORK_BOW_ROWS+MASTERWORK_ARMOUR_ROWS+SKILLS15_ROWS)throw new IllegalStateException("Wrong950 Smithing recipe roster");
        for(Row row:ROWS)if(!(row.gate==Native950SmithingSkills15.GATE?Native950SmithingSkills15.validRow(row):row.masterwork?Native950SmithingMasterwork.validRow(row):valid(row)))throw new IllegalStateException("Invalid950 Smithing recipe "+row.id);
        Native950SmithingHammer.verifyCacheBindings();allVerified=true;
    }
    static boolean item(int id){
        if(id<1||id>65534||!pin("item."+id))return false;ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        return d.loaded&&d.name!=null&&!"null".equalsIgnoreCase(d.name)&&d.certTemplateId<0&&d.lendTemplateId<0&&d.bindTemplateId<0&&d.shardTemplateId<0;
    }
    static boolean object(int id){return id>0&&pin("object."+id);}
    static Row[] rows(){verifyAll();return ROWS.clone();}
    static boolean valid(Row r){
        if(!item(r.id)||!item(r.bar)||r.quantity<1||r.quantity>1000||r.progress<1||r.progress>100000)return false;
        if(r.station!=ANVIL&&r.station!=BURIAL_ANVIL)return false;
        if(r.tool!=0&&r.tool!=2347||r.tool!=0&&!item(r.tool))return false;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(r.id);
        if(d.getCSOpcode(2640,0)!=14||d.getCSOpcode(2641,0)!=62||d.getCSOpcode(2646,0)!=r.station||d.getCSOpcode(2642,0)>0||d.getCSOpcode(2698,0)>0
            ||d.getCSOpcode(2650,0)!=r.tool||d.getCSOpcode(2645,0)!=r.level||d.getCSOpcode(7801,0)!=r.progress
            ||d.getCSOpcode(2653,1)!=r.quantity||d.getCSOpcode(2697,-1)/10.0!=r.xp||!d.name.equals(r.name))return false;
        // Burial rows consume a maximally upgraded item and are only offered at a burial anvil.
        if((d.getCSOpcode(7803,0)==1)!=r.burial||r.burial!=(r.station==BURIAL_ANVIL))return false;
        if(r.set&&(!r.burial||r.inputs.length!=5))return false;
        Map<Integer,Integer> actual=new TreeMap<>(),expected=new TreeMap<>();
        // 47066 "Metal bank object" x N is N bars of the row's own metal (SKILLS11 metal-bank rows only).
        for(int i=0;i<10;i++){int id=d.getCSOpcode(2655+i,0),n=d.getCSOpcode(2665+i,0);if(id>0){if(n<1||id==METAL_BANK_OBJECT&&!r.metalBank)return false;actual.merge(id==METAL_BANK_OBJECT?r.bar:id,n,Integer::sum);}}
        for(int i=0;i<10;i++){int id=d.getCSOpcode(2675+i,0);if(id<=0)continue;if(!pin("struct."+id))return false;
            RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(id);int n=m.getIntValue(2666);
            if(m.getIntValue(2656)!=r.bar||m.getIntValue(7763)!=r.bar||n<1)return false;actual.merge(r.bar,n,Integer::sum);}
        int total=0;for(Ingredient i:r.inputs){if(!item(i.id)||i.amount<1)return false;expected.merge(i.id,i.amount,Integer::sum);total+=i.amount;}
        return (r.metalBank?total<=161:total<=27)&&actual.equals(expected);
    }
}
