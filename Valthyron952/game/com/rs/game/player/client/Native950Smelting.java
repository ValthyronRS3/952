package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.smithing.defs.SmeltingBar;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Current950 furnace levels, XP and backpack materials on the original ActionManager. */
public final class Native950Smelting {
    private static final SmeltingBar[] BARS={SmeltingBar.BRONZE,SmeltingBar.IRON,SmeltingBar.STEEL,
            SmeltingBar.SILVER,SmeltingBar.MITHRIL,SmeltingBar.ADAMANT,SmeltingBar.GOLD,SmeltingBar.RUNE,
            SmeltingBar.ORIKALKUM,SmeltingBar.NECRONIUM,SmeltingBar.BANE,SmeltingBar.ELDER_RUNE};
    /** Ordinary ore smelting (2641=0) at a furnace (2646=0); the fourth-pass TSV names any other family it admits. */
    private static final int SMELT_CATEGORY=0,SMELT_STATION=0;
    private static final Properties PINS=readPins();
    private static final Map<Integer,Extra> EXTRA=readExtras();
    private static Object store;
    private static List<Native950Production.Recipe> cached;
    private static final Map<String,Boolean> checked=new HashMap<>();
    private Native950Smelting() { }
    /** One row of resources/native950/smelting-fourthpass-950.tsv. */
    private static final class Extra {
        final int id,ticks,station,tool,category;final boolean add;
        Extra(int id,int ticks,int station,int tool,int category,boolean add){
            this.id=id;this.ticks=ticks;this.station=station;this.tool=tool;this.category=category;this.add=add;}
    }

    public static boolean isFurnace(WorldObject object) {
        if(object==null||Cache.STORE==null||!Cache.isFlatReadOnly()||object.getType()<0||object.getType()>22)return false;
        ObjectDefinitions d=Native950SmithingWorkshopEffects.definition(object);
        if(!d.loaded||d.transforms!=null||!"Furnace".equalsIgnoreCase(d.name)||d.sizeX<1||d.sizeY<1||d.sizeX>16||d.sizeY>16)return false;
        if(d.options!=null)for(String option:d.options)if("Smelt".equalsIgnoreCase(option))return true;
        return false;
    }
    public static boolean inReach(Player player,WorldObject furnace) {
        return isFurnace(furnace)&&Native950Mining.current(furnace)&&Native950Mining.inReach(player,furnace);
    }
    public static List<Native950Production.Recipe> recipes(Player player,WorldObject furnace) {
        return player!=null&&player.isNative950()&&inReach(player,furnace)?recipes():Collections.emptyList();
    }
    /** Stable immutable rows so a stale/replaced menu cannot substitute an arbitrary recipe. */
    public static synchronized List<Native950Production.Recipe> recipes() {
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return Collections.emptyList();
        if(store!=Cache.STORE){store=Cache.STORE;cached=null;checked.clear();}
        if(cached!=null)return cached;
        List<Native950Production.Recipe> result=new ArrayList<>();
        if(!pin("sequence",32626,20,7))return Collections.emptyList();
        for(SmeltingBar old:BARS)add(result,old.getProducedBar().getId(),null);
        for(Extra extra:EXTRA.values())if(extra.add)add(result,extra.id,extra);
        result.addAll(Native950SmithingMasterwork.furnaceRecipes()); // SKILLS11P2 smithing: alloy bars and primed glorious bars
        result.addAll(Native950SmithingSkills15.furnaceRecipes()); // SKILLS15 smithing: blurite and obsidian bars
        cached=Collections.unmodifiableList(result);return cached;
    }
    /**
     * Reads one furnace product straight out of the cache: level 2645, base XP 2697/10, output count 2653 and
     * the ten possible ingredient structs 2675..2684 (each repeating the backpack identity in 2656 and 7763).
     */
    private static void add(List<Native950Production.Recipe> result,int id,Extra extra) {
        int category=extra==null?SMELT_CATEGORY:extra.category,station=extra==null?SMELT_STATION:extra.station;
        int tool=extra==null?0:extra.tool;
        if(!item(id,extra!=null))return;
        ItemDefinitions product=ItemDefinitions.getItemDefinitions(id);
        int level=product.getCSOpcode(2645,0),xp=product.getCSOpcode(2697,-1),quantity=product.getCSOpcode(2653,1);
        if(product.getCSOpcode(2640,0)!=14||product.getCSOpcode(2641,0)!=category||product.getCSOpcode(2696,0)!=14
                ||product.getCSOpcode(2646,0)!=station||product.getCSOpcode(2650,0)!=tool
                ||level<1||level>120||xp<0||quantity<1||quantity>1000)return;
        if(tool>0&&!item(tool,true))return;
        List<Item> inputs=new ArrayList<>();
        for(int parameter=2675;parameter<=2684;parameter++) {
            int struct=product.getCSOpcode(parameter,-1);if(struct<0)continue;
            if(!pin("struct",struct,22,5))return;
            RS3GeneralRequirementMap requirements=RS3GeneralRequirementMap.getMap(struct);
            int ingredient=requirements.getIntValue(2656),amount=requirements.getIntValue(2666);
            // These paired records independently repeat backpack identity and quantity.
            if(ingredient<1||amount<1||amount>28||requirements.getIntValue(7763)!=ingredient||!item(ingredient,true))return;
            inputs.add(new Item(ingredient,amount));
        }
        if(inputs.isEmpty())return;
        int[] tools=tool>0?new int[]{tool}:new int[0];
        result.add(new Native950Production.Recipe(product.getName(),Skills.SMITHING,level,
                xp/10.0,32626,smeltingTicks(id,level),inputs.toArray(new Item[0]),new Item[]{new Item(id,quantity)},tools).withMetalBank());
    }
    public static boolean start(Player player,final WorldObject furnace,final Native950Production.Recipe recipe,int quantity) {
        if(player==null||quantity<1||quantity>10000||!recipes(player,furnace).contains(recipe))return false;
        quantity=Math.min(quantity,Native950LeagueRelics.smeltCap(player));
        player.setNextFaceWorldTile(furnace);
        final int batches=quantity;
        return player.getActionManager().setAction(new Native950ProductionAction(recipe,quantity) {
            private int done; // SKILLS11 smithing: own batch count, because a ring of forging changes the per-bar recipe
            @Override protected boolean environment(Player p) {return Native950Smelting.inReach(p,furnace);}
            // Smithing urns take the bar's base experience ("Bars up to and including level 10").
            // SKILLS11: ring of forging (1 iron ore), double bar chance, smelting gauntlets and the blacksmith's outfit.
            @Override protected boolean complete(Player p){Native950Production.Recipe used=Native950SmithingBoosts.smeltRecipe(p,recipe);
                Native950AchievementLumbridgeProduction.Receipt receipt=Native950AchievementLumbridgeProduction.capture(p,this,furnace,used);
                if(!(used!=recipe?Native950SmithingForgingRing.smelt(p,used):used.complete(p)))return false;done++;Native950AchievementCrafting.station(p,furnace,used,receipt);Native950Urns.fill(p,Skills.SMITHING,recipe.level,recipe.xp);Native950SmithingBoosts.smelted(p,used,recipe);return true;}
            @Override public boolean process(Player p){
                if(done>=batches||!environment(p))return false;String reason=Native950SmithingBoosts.smeltRecipe(p,recipe).refusal(p);
                if(reason!=null&&!reported&&Native950Production.Recipe.ready(p)){p.sendMessage(reason);reported=true;}return reason==null;}
            @Override public boolean start(Player p){String refusal=Native950SmithingBoosts.smeltRecipe(p,recipe).refusal(p);if(refusal!=null){p.sendMessage(refusal);return false;}
                if(!environment(p))return false;setActionDelay(p,smeltingTicks(p,recipe.produced()[0].getId(),p.getSkills().getLevel(Skills.SMITHING))-1);return true;}
            @Override public int processWithDelay(Player p) {
                int delay=super.processWithDelay(p);
                // ActionManager waits the returned count and completes on the following tick.
                return delay<0?delay:smeltingTicks(p,recipe.produced()[0].getId(),p.getSkills().getLevel(Skills.SMITHING))-1;
            }
        });
    }
    /**
     * Smelting speed. Core bars follow the wiki's 5/4/3-tick milestone table; silver, gold, platinum, the two
     * ingots and cannonballs have fixed durations recorded with their sources in smelting-fourthpass-950.tsv.
     */
    static int smeltingTicks(int bar,int level){
        Extra extra=EXTRA.get(bar);
        if(extra!=null&&extra.ticks>0)return extra.ticks;
        if(Native950SmithingMasterwork.alloy(bar))return Native950SmithingMasterwork.ALLOY_TICKS; // SKILLS11P2 smithing: 4 ticks (alloy bar pages)
        if(Native950SmithingSkills15.smeltingTicks(bar)>0)return Native950SmithingSkills15.smeltingTicks(bar); // SKILLS15 smithing: blurite 4, obsidian 2
        return Native950SmithingMetals.smeltingTicks(bar,level);
    }
    /** As above, one tick faster while the player's Superheat Form curse is active. */
    static int smeltingTicks(Player player,int bar,int level){
        return Native950PrayerForms.smeltingTicks(player,smeltingTicks(bar,level));
    }
    private static boolean item(int id,boolean allowStackable) {
        if(!pin("item",id,19,8))return false;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        return d.loaded&&d.getName()!=null&&!"null".equalsIgnoreCase(d.getName())&&(allowStackable||!d.isStackable())
                &&d.certTemplateId<0&&d.lendTemplateId<0&&d.bindTemplateId<0&&d.shardTemplateId<0;
    }
    private static boolean pin(String kind,int id,int index,int shift) {
        String key=kind+"."+id;
        if(!checked.containsKey(key)) {
            String expected=PINS.getProperty(key);boolean match=false;
            if(expected!=null)try {
                byte[] bytes=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
                if(bytes!=null){StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format("%02x",b&255));match=expected.equals(hash.toString());}
            }catch(Exception invalid){match=false;}
            checked.put(key,match);
        }
        return checked.get(key);
    }
    private static Properties readPins() {
        Properties result=new Properties();
        for(String resource:new String[]{"/native950/smelting-assets-950.properties","/native950/smithing-fourthpass-950.properties"})
            try(InputStream in=Native950Smelting.class.getResourceAsStream(resource)) {
                if(in==null)throw new IllegalStateException("Missing paired950 smelting bindings "+resource);
                Properties loaded=new Properties();loaded.load(in);
                for(String key:loaded.stringPropertyNames()){String existing=result.getProperty(key);
                    if(existing!=null&&!existing.equals(loaded.getProperty(key)))throw new IllegalStateException("Conflicting paired950 smelting pin "+key);
                    result.setProperty(key,loaded.getProperty(key));}
            }catch(java.io.IOException invalid){throw new IllegalStateException(invalid);}
        return result;
    }
    private static Map<Integer,Extra> readExtras() {
        Map<Integer,Extra> result=new LinkedHashMap<>();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(
                Native950Smelting.class.getResourceAsStream("/native950/smelting-fourthpass-950.tsv"),StandardCharsets.UTF_8))) {
            String line;
            while((line=in.readLine())!=null) {
                line=line.trim();if(line.isEmpty()||line.charAt(0)=='#')continue;
                String[] parts=line.split("\t");
                if(parts.length!=6)throw new IllegalStateException("Malformed950 smelting row: "+line);
                int id=Integer.parseInt(parts[0].trim());
                int ticks="metal".equals(parts[1].trim())?-1:Integer.parseInt(parts[1].trim());
                if(id<1||ticks==0||ticks>20)throw new IllegalStateException("Invalid950 smelting row: "+line);
                if(result.put(id,new Extra(id,ticks,Integer.parseInt(parts[2].trim()),Integer.parseInt(parts[3].trim()),
                        Integer.parseInt(parts[4].trim()),"yes".equals(parts[5].trim())))!=null)
                    throw new IllegalStateException("Duplicate950 smelting row "+id);
            }
        }catch(java.io.IOException|NullPointerException invalid){throw new IllegalStateException("Missing950 smelting table");}
        return result;
    }
}
