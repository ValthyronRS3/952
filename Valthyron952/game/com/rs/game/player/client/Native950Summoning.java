package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;
/** Ordinary pouch/scroll infusion driven by the current obelisk menu enum. Familiars live in Native950Familiars. */
public final class Native950Summoning {
    public static final int EMPTY_POUCH=12155,SHARDS=12183,GOLD_CHARM=12158,GREEN_CHARM=12159,CRIMSON_CHARM=12160,
        BLUE_CHARM=12163,ELDER_CHARM=31334,ELDER_ENERGY=31312;
    /** Obelisk Make-X root: slots 0-4 are the charm colours, slot 5 the scroll conversions. */
    static final int MENU_ENUM=6932,ANIMATION=725;
    /** Deliberately refused menu records, revisited in reports/summoning.md. */
    static final int[] REFUSED={19621,49404,49407,49410,49416,49419,49422};
    /** Recipe rows the cache menu yields once the elder/Ancient subcategories are admitted. */
    static final int EXPECTED_RECIPES=184;
    private Native950Summoning(){}
    public static void verifyCacheBindings(){
        Native950SummoningAssets.verifyAll();Native950Familiars.verifyCacheBindings();Native950CraftingAssets.verifyAll();
        Native950SummoningCharms.verifyCacheBindings();
        if(recipes().size()!=EXPECTED_RECIPES)throw new IllegalStateException("Unexpected950 Summoning recipe count: "+recipes().size());
        // The eleven "Infuse-pouch" obelisks stay pinned in the shared Crafting/Summoning file; this pass adds
        // the two "Infuse pouch" spellings and the small obelisks, which are the ids this file owns.
        if(smallObelisks()<50||stationIds("Obelisk").isEmpty()||stationIds("Empowered obelisk").isEmpty())
            throw new IllegalStateException("Unexpected950 Summoning station count");
    }
    private static Object store;private static List<Native950Production.Recipe> cached;
    private static Map<Integer,String> groups;

    /** Every (menu slot, product id) row of enum 6932's five charm groups and its scroll group. */
    static List<int[]> menu(){
        List<int[]> rows=new ArrayList<>();
        if(Cache.STORE==null||!Cache.isFlatReadOnly()||!Native950SummoningAssets.enumFile(MENU_ENUM))return rows;
        ClientScriptMap top=ClientScriptMap.getMap(MENU_ENUM);
        if(top==null||top.getValues()==null)return rows;
        for(Map.Entry<Long,Object> slot:new TreeMap<>(top.getValues()).entrySet()){
            if(!(slot.getValue() instanceof Integer))continue;
            int sub=(Integer)slot.getValue();
            if(!Native950SummoningAssets.enumFile(sub))continue;
            ClientScriptMap group=ClientScriptMap.getMap(sub);
            if(group==null||group.getValues()==null)continue;
            for(Map.Entry<Long,Object> entry:new TreeMap<>(group.getValues()).entrySet())
                if(entry.getValue() instanceof Integer)rows.add(new int[]{slot.getKey().intValue(),(Integer)entry.getValue()});
        }
        return rows;
    }
    public static synchronized List<Native950Production.Recipe> recipes(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return Collections.emptyList();
        if(store==Cache.STORE&&cached!=null)return cached;store=Cache.STORE;
        List<int[]> rows=menu();List<Native950Production.Recipe> list=new ArrayList<>();
        Map<Integer,String> labels=new LinkedHashMap<>();Set<Integer> admitted=new LinkedHashSet<>(),seen=new HashSet<>();
        for(int[] row:rows){
            int id=row[1];if(!seen.add(id))continue;
            Native950Production.Recipe r=record("Infuse pouch",id);
            if(r==null||!ordinaryPouch(r))continue;
            list.add(r);admitted.add(id);labels.put(id,charmGroup(r));
        }
        seen.clear();
        for(int[] row:rows){
            int id=row[1];if(admitted.contains(id)||!seen.add(id))continue;
            Native950Production.Recipe r=record("Create scrolls",id);
            if(r==null)continue;
            Item[] in=r.consumed();int made=r.produced()[0].getAmount();
            // A scroll record converts exactly one already-infusable pouch into a fixed batch.
            if(in.length!=1||in[0].getAmount()!=1||(!admitted.contains(in[0].getId())&&in[0].getId()!=Native950Hellhound.POUCH)||(made!=10&&made!=20))continue;
            list.add(r);labels.put(id,"Scrolls");
        }
        groups=Collections.unmodifiableMap(labels);cached=Collections.unmodifiableList(list);return cached;
    }
    /**
     * A familiar's summon experience is its scroll record's base experience: "Summoning the spirit wolf gives
     * 0.1 experience" ([[Spirit wolf pouch]]), and item 12425's output stores 2697=1. Zero when a familiar has
     * no scroll record at all.
     */
    static double summonXp(int pouchId){
        for(Native950Production.Recipe r:recipes()){
            if(r.produced()[0].getAmount()<=1)continue;
            Item[] in=r.consumed();
            if(in.length==1&&in[0].getId()==pouchId)return r.xp;
        }
        return 0;
    }
    /** The scroll that pouch is turned into, or -1 when this pouch has no scroll recipe. */
    static int scrollFor(int pouchId){
        for(Native950Production.Recipe r:recipes()){
            if(r.produced().length==0||r.produced()[0].getAmount()<=1)continue;
            Item[] in=r.consumed();
            if(in.length==1&&in[0].getId()==pouchId)return r.produced()[0].getId();
        }
        return -1;
    }
    /** Reads one obelisk menu record, carrying its own subcategory and registering the cache's alternatives. */
    private static Native950Production.Recipe record(String group,int id){
        if(id<1||id>65534||(id>=17000&&id<19000))return null;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        if(d==null||!d.loaded)return null;
        int subCategory=d.getCSOpcode(2641,0);
        List<int[]> families=families(d);List<Item> preferred=new ArrayList<>();
        for(int[] family:families)for(int choice:family)preferred.add(new Item(choice,1));
        Native950Production.Recipe r=Native950CraftingAssets.product(group,id,Skills.SUMMONING,ANIMATION,2,subCategory,preferred.toArray(new Item[0]));
        if(r==null)return null;
        for(int[] family:families){
            if(family.length<2)continue;
            try{r=r.withAlternatives(family[0],family);}catch(IllegalArgumentException unusable){return r;}
        }
        return r;
    }
    /** Alternative-ingredient structs 2675..2684 in cache order; slot 0 is the canonical material. */
    private static List<int[]> families(ItemDefinitions d){
        List<int[]> families=new ArrayList<>();
        for(int i=0;i<10;i++){
            int struct=d.getCSOpcode(2675+i,0);
            if(struct==0||!Native950CraftingAssets.pin("struct",struct,Native950SummoningAssets.STRUCT_INDEX,Native950SummoningAssets.STRUCT_SHIFT))continue;
            RS3GeneralRequirementMap map=RS3GeneralRequirementMap.getMap(struct);List<Integer> ids=new ArrayList<>();
            for(int n=0;n<10;n++){int input=map.getIntValue(2655+n);if(input>0&&map.getIntValue(2665+n)==1&&!ids.contains(input))ids.add(input);}
            if(ids.isEmpty())continue;
            int[] family=new int[ids.size()];for(int n=0;n<family.length;n++)family[n]=ids.get(n);
            families.add(family);
        }
        return families;
    }
    /** An infusion consumes an empty pouch, one charm and the matching spirit currency, and yields one pouch. */
    private static boolean ordinaryPouch(Native950Production.Recipe r){
        boolean pouch=false,charm=false,spirit=false;
        for(Item i:r.consumed()){
            pouch|=i.getId()==EMPTY_POUCH;
            charm|=i.getId()==GOLD_CHARM||i.getId()==GREEN_CHARM||i.getId()==CRIMSON_CHARM||i.getId()==BLUE_CHARM||i.getId()==ELDER_CHARM;
            spirit|=i.getId()==SHARDS||i.getId()==ELDER_ENERGY;
        }
        return pouch&&charm&&spirit&&r.produced()[0].getAmount()==1;
    }
    private static String charmGroup(Native950Production.Recipe r){
        for(Item i:r.consumed()){
            if(i.getId()==GOLD_CHARM)return "Gold charm";
            if(i.getId()==GREEN_CHARM)return "Green charm";
            if(i.getId()==CRIMSON_CHARM)return "Crimson charm";
            if(i.getId()==BLUE_CHARM)return "Blue charm";
            if(i.getId()==ELDER_CHARM)return "Elder charm";
        }
        return "Other";
    }
    static String group(Native950Production.Recipe r){recipes();String label=groups==null?null:groups.get(r.produced()[0].getId());
        return label!=null?label:(r.produced()[0].getAmount()>1?"Scrolls":charmGroup(r));}
    /** The five charm groups plus scrolls, in the cache menu's own order. */
    static List<String> groupOrder(){recipes();List<String> order=new ArrayList<>();
        for(String name:new String[]{"Gold charm","Green charm","Crimson charm","Blue charm","Elder charm","Other","Scrolls"})
            for(Native950Production.Recipe r:recipes())if(name.equals(group(r))){order.add(name);break;}
        return order;}

    // ---- stations ---------------------------------------------------------------------------------
    private static boolean station(WorldObject o,String name){
        if(o==null||o.getType()<0||o.getType()>22)return false;
        if(!Native950CraftingAssets.pin("object",o.getId(),Native950SummoningAssets.OBJECT_INDEX,Native950SummoningAssets.OBJECT_SHIFT))return false;
        ObjectDefinitions d=o.getDefinitions();
        return d.loaded&&d.transforms==null&&name.equalsIgnoreCase(d.name)&&d.sizeX>=1&&d.sizeX<=16&&d.sizeY>=1&&d.sizeY<=16;
    }
    private static boolean option(WorldObject o,String... wanted){
        String[] ops=o.getDefinitions().options;if(ops==null)return false;
        for(String op:ops)if(op!=null)for(String want:wanted)if(want.equalsIgnoreCase(op))return true;
        return false;
    }
    /** The 950 cache spells the option both "Infuse-pouch" and "Infuse pouch"; Prifddinas adds "Empowered obelisk". */
    public static boolean isObelisk(WorldObject o){
        if(!station(o,"Obelisk")&&!station(o,"Empowered obelisk"))return false;
        return option(o,"Infuse-pouch","Infuse pouch");
    }
    /** Small obelisks renew points and heal the active familiar; they never infuse. */
    public static boolean isSmallObelisk(WorldObject o){return station(o,"Small obelisk")&&option(o,"Renew-points","Renew points");}
    public static boolean accepts(WorldObject o,int option){
        if(option<1||option>5)return false;
        if(isSmallObelisk(o))return named(o,option,"Renew-points","Renew points");
        if(!isObelisk(o))return false;
        return named(o,option,"Infuse-pouch","Infuse pouch","Renew-points","Renew points");
    }
    private static boolean named(WorldObject o,int option,String... wanted){
        String[] ops=o.getDefinitions().options;
        if(ops==null||option>ops.length||ops[option-1]==null)return false;
        for(String want:wanted)if(want.equalsIgnoreCase(ops[option-1]))return true;
        return false;
    }
    public static boolean isRenewOption(WorldObject o,int option){return accepts(o,option)&&named(o,option,"Renew-points","Renew points");}
    public static boolean renewPoints(Player p,WorldObject o){
        if(!inReach(p,o)||!Native950Production.Recipe.ready(p))return false;
        p.getActionManager().forceStop();p.setNextFaceWorldTile(o);
        boolean small=isSmallObelisk(o);
        int max=p.getSkills().getLevelForXp(Skills.SUMMONING);
        boolean healed=small&&Native950Familiars.restoreHealth(p);
        if(p.getSkills().getLevel(Skills.SUMMONING)>=max){
            p.sendMessage(healed?"The obelisk heals your familiar. You already have full Summoning points.":"You already have full Summoning points.");
            Native950AchievementRegionalActions.obeliskUsed(p,o);
            return true;
        }
        p.getSkills().restoreSummoning();
        p.sendMessage(healed?"The obelisk restores your Summoning points and heals your familiar.":"The obelisk restores your Summoning points.");
        Native950AchievementRegionalActions.obeliskUsed(p,o);
        return true;
    }
    public static boolean inReach(Player p,WorldObject o){
        return p!=null&&(isObelisk(o)||isSmallObelisk(o))&&p.getNextWalkDirection()==-1&&!p.hasTeleported()
            &&Native950Mining.current(o)&&Native950Mining.inReach(p,o);
    }
    /** Pinned scenery ids whose definition still carries the wanted station name. */
    static List<Integer> stationIds(String name){
        List<Integer> ids=new ArrayList<>();
        for(String key:Native950SummoningAssets.pins().stringPropertyNames()){
            if(!key.startsWith("object."))continue;
            int id;try{id=Integer.parseInt(key.substring(7));}catch(NumberFormatException malformed){continue;}
            ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
            if(d!=null&&d.loaded&&name.equalsIgnoreCase(d.name))ids.add(id);
        }
        Collections.sort(ids);return ids;
    }
    static int obelisks(){return stationIds("Obelisk").size()+stationIds("Empowered obelisk").size();}
    static int smallObelisks(){return stationIds("Small obelisk").size();}

    // ---- menu -------------------------------------------------------------------------------------
    /** Retail groups the obelisk menu by charm colour; the first page picks the group, the second the product. */
    public static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o,Native950ProductionMenu menu){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();
        if(!inReach(p,o)||!isObelisk(o))return list;
        for(String name:groupOrder()){
            final String group=name;
            int available=products(p,o,group).size();
            if(available==0)continue;
            list.add(new Native950ProductionMenu.Choice(group+" ("+available+")",()->{
                List<Native950ProductionMenu.Choice> inner=products(p,o,group);
                if(inner.isEmpty())p.sendMessage("You have no materials for that group.");
                else menu.openChoices(group,inner);
            }));
        }
        if(list.isEmpty())p.sendMessage("Bring charms, spirit shards and an empty pouch to infuse a familiar.");
        return list;
    }
    /** Kept for callers that have no menu handle; opens the flat, materials-filtered list. */
    public static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();
        if(!inReach(p,o)||!isObelisk(o))return list;
        for(String group:groupOrder())list.addAll(products(p,o,group));
        return list;
    }
    private static List<Native950ProductionMenu.Choice> products(Player p,WorldObject o,String group){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();
        for(Native950Production.Recipe r:recipes()){
            if(!group.equals(group(r))||!relevant(p,r))continue;
            list.add(new Native950ProductionMenu.Choice(Native950Production.name(r.produced()[0].getId())+" (level "+r.level+")",r,n->start(p,o,r,n)));
        }
        return list;
    }
    /** A row is offered when its charm, its secondary (or any cache alternative of it), or its pouch is carried. */
    static boolean relevant(Player p,Native950Production.Recipe r){
        boolean scroll=r.produced()[0].getAmount()>1;
        for(Item i:r.consumed()){
            int id=i.getId();
            if(scroll)return p.getInventory().containsItem(id,1);
            if(id==SHARDS||id==EMPTY_POUCH||id==ELDER_ENERGY)continue;
            if(p.getInventory().containsItem(id,1))return true;
        }
        for(int slot=0;slot<28;slot++){
            Item held=p.getInventory().getItem(slot);
            if(held==null)continue;
            int id=held.getId();
            if(id==SHARDS||id==EMPTY_POUCH||id==ELDER_ENERGY)continue;
            if(r.usesInput(id))return true;
        }
        return false;
    }
    public static boolean start(Player p,WorldObject o,Native950Production.Recipe r,int quantity){
        if(p==null||r==null||quantity<1||quantity>10000||!recipes().contains(r)||!inReach(p,o)||!isObelisk(o))return false;
        p.setNextFaceWorldTile(o);
        return p.getActionManager().setAction(new Native950ProductionAction(r,quantity){@Override protected boolean environment(Player p){return inReach(p,o)&&isObelisk(o);}
            @Override protected boolean complete(Player p){boolean done=super.complete(p);if(done){Native950SummoningCape.afterInfusion(p,r);Native950AchievementCrafting.station(p,o,r);Native950LeagueRelics.pouchCrafted(p,r);}return done;}}); // SKILLS11 summoning: cape perk
    }
    public static Native950ItemCatalog.Entry itemEntry(int id){Native950ItemCatalog.Entry pig=Native950PigSummoning.itemEntry(id);if(pig!=null)return pig;for(Native950Production.Recipe r:recipes())if(Native950CraftingAssets.includes(r,id)||r.usesInput(id))return Native950CraftingAssets.entry(id,new String[5]);return null;}
}
