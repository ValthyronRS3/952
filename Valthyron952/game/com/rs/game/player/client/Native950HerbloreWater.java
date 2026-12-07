package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;

/**
 * Filling a vial at a water source.
 *
 * <p>An empty {@code Vial} carries no backpack option in revision 950, so the only surface retail offers is
 * using it on a water source (RuneScape Wiki "Vial of water": facility "Water source", Cooking 1, no
 * experience, one vial per tick; "Water source" lists fountains, sinks, wells, pumps, troughs and barrels).
 * The 950 cache stores the conversion as a Cooking production record on {@code Vial of water} whose single
 * input is the empty vial, so the level and the (zero) experience are read from the cache, not invented.</p>
 *
 * <p>The admitted scenery comes from {@code resources/native950/herblore-water-950.tsv}, a scene census of
 * the paired map taken by {@link Native950HerbloreAssetDump}; every object id is SHA-256 pinned in the
 * Herblore pin file and re-checked at run time against its name and its {@code Fill} option.</p>
 */
public final class Native950HerbloreWater {
    private Native950HerbloreWater(){}

    public static final int VIAL=229,VIAL_OF_WATER=227;
    /** The object option every water source on the paired map carries. */
    static final String FILL="Fill";

    /** One admitted water source: the object id and an example tile, for the report and dev teleports. */
    public static final class Source {
        public final int id,x,y;
        public final String name;
        Source(int id,String name,int x,int y){this.id=id;this.name=name;this.x=x;this.y=y;}
    }

    private static List<Source> sources;
    private static Map<Integer,Source> byId;

    public static synchronized List<Source> sources(){
        if(sources!=null)return sources;
        List<Source> parsed=new ArrayList<>();
        Map<Integer,Source> index=new LinkedHashMap<>();
        try(InputStream in=Native950HerbloreWater.class.getResourceAsStream("/native950/herblore-water-950.tsv")){
            if(in==null)throw new IllegalStateException("Missing 950 water source table");
            BufferedReader reader=new BufferedReader(new InputStreamReader(in,"ISO-8859-1"));
            for(String line;(line=reader.readLine())!=null;){
                while(line.endsWith("\r")||line.endsWith("\n"))line=line.substring(0,line.length()-1);
                if(line.trim().isEmpty()||line.charAt(0)=='#')continue;
                String[] parts=line.split("\t",-1);
                if(parts.length!=4)throw new IllegalStateException("Malformed water source row: "+line);
                Source source=new Source(Integer.parseInt(parts[0].trim()),parts[1].trim(),
                    Integer.parseInt(parts[2].trim()),Integer.parseInt(parts[3].trim()));
                if(source.id<1||source.x<1||source.y<1)throw new IllegalStateException("Water source out of range: "+line);
                if(index.put(source.id,source)!=null)throw new IllegalStateException("Duplicate water source "+source.id);
                parsed.add(source);
            }
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
        sources=Collections.unmodifiableList(parsed);byId=Collections.unmodifiableMap(index);
        return sources;
    }

    /** Every cache identity this table depends on, for pin generation. */
    public static List<String> identities(){
        List<String> keys=new ArrayList<>();
        for(Source source:sources())keys.add("object."+source.id);
        keys.add("item."+VIAL);keys.add("item."+VIAL_OF_WATER);
        return keys;
    }

    public static synchronized void verifyCacheBindings(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return;
        for(Source source:sources()){
            if(!Native950HerbloreAssets.pinned("object",source.id))
                throw new IllegalStateException("Changed 950 water source: "+source.id);
            if(!fills(ObjectDefinitions.getObjectDefinitions(source.id)))
                throw new IllegalStateException("950 object "+source.id+" is no longer a water source");
        }
        if(recipe()==null)throw new IllegalStateException("950 lost the Vial of water production record");
        Native950WaterFilling.verifyCacheBindings();
    }

    /**
     * A pinned census source that still offers Fill, or any other sink, well, fountain, pump,
     * barrel or trough. The census is only the sources that were standing in the scanned map;
     * clay and containers are used on the rest by name, which is how the older item-on-object path worked.
     */
    public static boolean isSource(WorldObject object){
        if(object==null||Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        sources();
        try{
            ObjectDefinitions definitions=object.getDefinitions();
            if(byId.containsKey(object.getId())&&Native950HerbloreAssets.pinned("object",object.getId()))
                return fills(definitions);
            return namedSource(definitions);
        }catch(RuntimeException missing){return false;}
    }
    /** Exact scenery names that hold water. "Oil well" and the dry quest well are different names or claimed elsewhere. */
    private static boolean namedSource(ObjectDefinitions definitions){
        if(definitions==null||!definitions.loaded||definitions.name==null)return false;
        switch(definitions.name.trim().toLowerCase(java.util.Locale.ROOT).replace(" ","")){
            case "sink":
            case "well":
            case "fountain":
            case "pump":
            case "waterpump":
            case "waterbarrel":
            case "watertrough":
                return true;
            default:
                return false;
        }
    }
    public static boolean acceptsItem(WorldObject object,int itemId){
        // Bowls already have an automatic, quest-independent route in Native950QImpCatcherWater.
        // Keep that established use-item flow; the source's new Fill menu also offers bowls.
        return itemId!=1923&&isSource(object)&&Native950WaterFilling.recipe(itemId)!=null;
    }
    private static boolean fills(ObjectDefinitions d){
        if(d==null||!d.loaded||d.name==null||d.options==null)return false;
        for(String option:d.options)if(FILL.equalsIgnoreCase(option))return true;
        return false;
    }

    private static Native950Production.Recipe recipe;
    private static Object store;
    /**
     * The cache's own conversion record: {@code Vial of water} is a Cooking-category production whose one
     * input is the empty vial. One vial per tick and no experience, exactly as the wiki documents.
     */
    public static synchronized Native950Production.Recipe recipe(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return null;
        if(store==Cache.STORE&&recipe!=null)return recipe;
        store=Cache.STORE;recipe=null;
        if(!Native950HerbloreAssets.item(VIAL)||!Native950HerbloreAssets.item(VIAL_OF_WATER))return null;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(VIAL_OF_WATER);
        if(d.getCSOpcode(2640,0)!=Native950HerbloreAssets.COOKING_CATEGORY||d.getCSOpcode(2655,0)!=VIAL)return null;
        int level=d.getCSOpcode(2645,0),xp10=d.getCSOpcode(2697,0);
        if(level<1||level>120||xp10!=0)return null;
        recipe=new Native950Production.Recipe("Fill "+(d.name==null?"Vial of water":d.name),Skills.COOKING,level,0,
            -1,0,new Item[]{new Item(VIAL,1)},new Item[]{new Item(VIAL_OF_WATER,1)});
        return recipe;
    }

    /** The Make-X entry the router opens when an empty vial is used on a water source. */
    public static List<Native950ProductionMenu.Choice> choices(final Player player,final WorldObject object){
        final Native950Production.Recipe row=recipe();
        if(row==null||!isSource(object))return Collections.emptyList();
        return Collections.singletonList(new Native950ProductionMenu.Choice("Fill vials with water",row,
            new java.util.function.IntConsumer(){
                @Override public void accept(int amount){start(player,object,amount);}
            }));
    }

    /** General container use: preserve the selected family when buckets, jugs and vials are mixed. */
    public static List<Native950ProductionMenu.Choice> choices(Player player,WorldObject object,int itemId){
        return Native950WaterFilling.choices(player,object,itemId);
    }

    /**
     * A free tile beside the water source the scene census found nearest the shared development landing
     * tile (3217,3258), for {@code ;;nxt herblore}. Null when this cache has no reachable source.
     */
    public static com.rs.game.WorldTile devTile(){
        Source best=null;long closest=Long.MAX_VALUE;
        for(Source source:sources()){
            long dx=source.x-3217,dy=source.y-3258,distance=dx*dx+dy*dy;
            if(distance<closest){closest=distance;best=source;}
        }
        if(best==null)return null;
        for(int[] step:new int[][]{{1,0},{-1,0},{0,1},{0,-1},{1,1},{-1,-1},{1,-1},{-1,1}}){
            com.rs.game.WorldTile tile=new com.rs.game.WorldTile(best.x+step[0],best.y+step[1],0);
            if(com.rs.game.World.canMoveNPC(tile,1))return tile;
        }
        return null;
    }

    /** Re-check the scenery and the player's reach before the first vial, as every other station does. */
    public static boolean start(Player player,WorldObject object,int amount){
        return Native950WaterFilling.start(player,object,VIAL,amount);
    }
}
