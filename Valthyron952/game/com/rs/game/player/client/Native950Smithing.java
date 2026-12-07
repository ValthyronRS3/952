package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.game.player.Skills;
import com.rs.game.player.actions.smithing.defs.ForgingBar;import java.util.*;
/** Anvil, burial anvil and forge surfaces for the current950 canonical recipes. */
public final class Native950Smithing {
    private Native950Smithing(){}private static Object store;private static List<Native950Production.Recipe> recipes;
    private static final Map<Native950Production.Recipe,Native950SmithingAssets.Row> rows=new IdentityHashMap<>();
    private static final Map<Integer,Native950SmithingAssets.Row> byProduct=new HashMap<>();
    private static final Map<Integer,Native950Production.Recipe> recipeByProduct=new HashMap<>();
    /** Total admitted rows: the third-pass core roster plus the fourth-pass primal, armour-spike and burial rows. */
    public static final int ROW_COUNT=Native950SmithingAssets.CORE_ROWS+Native950SmithingAssets.FOURTH_PASS_ROWS+Native950SmithingAssets.SKILLS11_ROWS+Native950SmithingAssets.SKILLS11P2_ROWS+Native950SmithingAssets.MASTERWORK_BOW_ROWS+Native950SmithingAssets.MASTERWORK_ARMOUR_ROWS+Native950SmithingAssets.SKILLS15_ROWS;
    public static void verifyCacheBindings(){Native950SmithingAssets.verifyAll();if(recipes().size()!=ROW_COUNT)throw new IllegalStateException("Wrong950 Smithing recipe count");}
    public static synchronized List<Native950Production.Recipe> recipes(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return Collections.emptyList();if(store==Cache.STORE&&recipes!=null)return recipes;
        rows.clear();byProduct.clear();recipeByProduct.clear();List<Native950Production.Recipe> list=new ArrayList<>();
        for(Native950SmithingAssets.Row r:Native950SmithingAssets.rows()){
            // Bronze..elder rune keep the original family identity; primal exists only in the current cache metal table.
            ForgingBar bar=ForgingBar.forId(r.bar);Native950SmithingMetals.Metal metal=Native950SmithingMetals.forBar(r.bar);
            // SKILLS11P2: masterwork rows may name a masterwork material (glorious/primed glorious/alloy bar) with no core-metal heat bonuses.
            if(!r.masterwork&&(metal==null||bar!=null&&bar.getLevel()!=r.tier||bar==null&&metal.level!=r.tier))throw new IllegalStateException("Unknown metal family "+r.bar);
            Item[] inputs=new Item[r.inputs.length];for(int i=0;i<inputs.length;i++)inputs[i]=new Item(r.inputs[i].id,r.inputs[i].amount);
            int[] tools=r.tool>0?new int[]{r.tool}:new int[0];
            Native950Production.Recipe recipe=new Native950Production.Recipe((r.burial?"Burial: ":"Smith: ")+r.name,Skills.SMITHING,r.level,r.xp,22143,Native950SmithingMetals.STRIKE_TICKS,inputs,new Item[]{new Item(r.id,r.quantity)},tools).withMetalBank();
            if(r.masterwork){final Native950SmithingAssets.Row gated=r;recipe=recipe.withGate(pl->Native950SmithingMasterwork.refusal(pl,gated));} // SKILLS11P2: masterwork gates
            recipe=Native950SmithingSkills15.decorate(recipe,r); // SKILLS15: quest gates and revenant bane alternatives of the special rows
            rows.put(recipe,r);list.add(recipe);
            if(byProduct.put(r.id,r)!=null)throw new IllegalStateException("Duplicate950 Smithing product "+r.id);recipeByProduct.put(r.id,recipe);
        }store=Cache.STORE;recipes=Collections.unmodifiableList(list);return recipes;
    }
    /** SKILLS11: the roster row a product (and so an unfinished item) belongs to, or null. */
    static Native950SmithingAssets.Row row(int product){recipes();return byProduct.get(product);}
    /** SKILLS11: the recipe making {@code product}, or null. */
    public static Native950Production.Recipe recipeFor(int product){recipes();return recipeByProduct.get(product);}
    private static ObjectDefinitions pinned(WorldObject o){
        if(o==null||o.getType()<0||o.getType()>22||!(Native950SmithingWorkshopEffects.station(o)||Native950SmithingAssets.object(o.getId())))return null;
        ObjectDefinitions d=Native950SmithingWorkshopEffects.definition(o);
        return !d.loaded||d.transforms!=null||d.sizeX<1||d.sizeX>16||d.sizeY<1||d.sizeY>16?null:d;
    }
    private static boolean option(ObjectDefinitions d,String wanted){if(d==null||d.options==null)return false;for(String op:d.options)if(wanted.equalsIgnoreCase(op))return true;return false;}
    /** 2646=187 anvils and 2646=188 burial anvils; both carry a Smith option in the cache. */
    public static int stationKind(WorldObject o){
        ObjectDefinitions d=pinned(o);if(d==null||!option(d,"Smith"))return 0;
        int named=Native950SmithingSkills15.anvilKind(o.getId());if(named>0)return named; // SKILLS15: Fremennik Anvil, Tri-Anvil, Kethsian anvil, Barbarian anvil
        if("Anvil".equalsIgnoreCase(d.name))return Native950SmithingAssets.ANVIL;
        return "Burial Anvil".equalsIgnoreCase(d.name)?Native950SmithingAssets.BURIAL_ANVIL:0;
    }
    public static boolean isStation(WorldObject o){return stationKind(o)>0;}
    /** Forges open the same interface and reheat the current project; a Burial Forge serves the burial roster. */
    public static int forgeKind(WorldObject o){
        ObjectDefinitions d=pinned(o);if(d==null||!option(d,"Heat"))return 0;
        int named=Native950SmithingSkills15.forgeKind(o.getId());if(named>0)return named; // SKILLS15: Fremennik, Kethsian and Barbarian forges
        if("Forge".equalsIgnoreCase(d.name))return Native950SmithingAssets.ANVIL;
        return "Burial Forge".equalsIgnoreCase(d.name)?Native950SmithingAssets.BURIAL_ANVIL:0;
    }
    public static boolean isForge(WorldObject o){return forgeKind(o)>0;}
    private static String optionName(WorldObject o,int option){
        if(o==null||option<1||option>5)return null;String[] ops=Native950SmithingWorkshopEffects.definition(o).options;
        return ops==null||option>ops.length?null:ops[option-1];
    }
    public static boolean accepts(WorldObject o,int option){
        String name=optionName(o,option);if(name==null)return false;
        if(isStation(o))return "Smith".equalsIgnoreCase(name)||"Open smithing interface".equalsIgnoreCase(name);
        return isForge(o)&&("Heat".equalsIgnoreCase(name)||"Open smithing interface".equalsIgnoreCase(name));
    }
    public static boolean isHeatOption(WorldObject o,int option){return isForge(o)&&"Heat".equalsIgnoreCase(optionName(o,option));}
    public static boolean isSmithOption(WorldObject o,int option){return isStation(o)&&"Smith".equalsIgnoreCase(optionName(o,option));}
    public static boolean isInput(int id){
        if(Native950SmithingProtean.bar(id))return true;
        if(id==2347||id==Native950SmithingUnfinished.ID)return Native950SmithingAssets.item(id);
        if(id==Native950SmithingMasterwork.IMMACULATE||id==Native950SmithingMasterwork.PARTIALLY_FOLDED)return Native950SmithingAssets.item(id); // SKILLS11P2: folding
        for(Native950Production.Recipe recipe:recipes())for(Item input:recipe.consumed())if(input.getId()==id)return true;
        return false;
    }
    private static boolean adjacent(Player p,WorldObject o){return p!=null&&p.isNative950()&&p.getNextWalkDirection()==-1&&!p.hasWalkSteps()&&!p.hasTeleported()&&Native950Mining.current(o)&&Native950Mining.inReach(p,o);}
    public static boolean inReach(Player p,WorldObject o){return (isStation(o)||isForge(o))&&adjacent(p,o);}
    public static boolean forgeInReach(Player p,WorldObject o){return isForge(o)&&adjacent(p,o);}
    /** The roster this station serves: ordinary rows at an anvil/forge, burial rows at a burial anvil/forge. */
    public static int rosterKind(WorldObject o){int kind=stationKind(o);return kind>0?kind:forgeKind(o);}
    public static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();if(!inReach(p,o))return list;
        String closed=Native950SmithingSkills15.stationRefusal(p,o);if(closed!=null){p.sendMessage(closed);return list;} // SKILLS15: Fremennik Trials
        int kind=rosterKind(o);
        for(Native950Production.Recipe r:recipes()){
            Native950SmithingAssets.Row row=rows.get(r);if(row.station!=kind)continue;
            // Native forge menus show locked and unaffordable products with their requirements.
            // The original action validates level, materials, toolbelt and reach again on Start.
            list.add(new Native950ProductionMenu.Choice(row.name+" (level "+r.level+")",r,n->startStation(p,o,r,n)));
        }
        if(kind==Native950SmithingAssets.ANVIL&&isStation(o))list.addAll(Native950SmithingMasterwork.anvilChoices(p,o)); // SKILLS11P2: masterwork instant rows + folding
        if((kind==Native950SmithingAssets.ANVIL||kind==Native950SmithingSkills15.DRAGONKIN)&&isStation(o))list.addAll(Native950SmithingSkills15.anvilChoices(p,o)); // SKILLS15: godsword blade, dragon sq / dragonfire / spirit shields, malevolent
        return list;
    }
    public static boolean startStation(Player p,WorldObject o,Native950Production.Recipe r,int quantity){
        if(p==null||r==null||quantity<1||quantity>10000||!recipes().contains(r)||!inReach(p,o))return false;
        Native950SmithingAssets.Row row=rows.get(r);if(row.station!=rosterKind(o)||Native950SmithingSkills15.stationRefusal(p,o)!=null)return false;
        p.setNextFaceWorldTile(o);
        if(isForge(o)){
            // Begin Project at a forge: "Your unfinished item is at full heat: [Item]. Use the anvil." (Smithing "Forging items").
            if(beginProjects(p,r,quantity,true,()->forgeInReach(p,o))==0)return false;
            p.sendMessage("Your unfinished item is at full heat: "+row.name+". Use the anvil.");return true;
        }
        return work(p,o,r,quantity);
    }
    private static boolean work(Player p,WorldObject o,Native950Production.Recipe begin,int quantity){
        final WorldObject captured=new WorldObject(o);final int kind=stationKind(o);
        return p.getActionManager().setAction(new Native950SmithingAction(kind,begin,quantity){
            @Override protected WorldObject achievementStation(){return captured;}
            @Override protected boolean environment(Player player){return Native950Smithing.inReach(player,captured)&&Native950Smithing.stationKind(captured)==kind;}
        });
    }
    /**
     * SKILLS11 Begin Project: consumes one output's materials (backpack first, then the metal bank - Metal bank: "ores and
     * bars are taken directly from the metal bank") into one unfinished smithing item per output (Unfinished smithing item).
     * Returns how many were begun; the first refusal is reported when none could be.
     */
    static int beginProjects(Player p,Native950Production.Recipe r,int quantity,boolean forge){return beginProjects(p,r,quantity,forge,()->true);}
    static int beginProjects(Player p,Native950Production.Recipe r,int quantity,boolean forge,java.util.function.BooleanSupplier current){
        Native950SmithingAssets.Row row=rows.get(r);if(p==null||row==null||!Native950SmithingAssets.item(Native950SmithingUnfinished.ID))return 0;
        if(Native950SmithingArmour.owns(row.id))return Native950SmithingArmour.begin(p,r,row,quantity,forge,current);
        if(row.gate==4)return Native950SmithingBow.begin(p,r,row,quantity,forge,current);
        Native950Production.Recipe begin=r.withProduced(new Item[]{new Item(Native950SmithingUnfinished.ID,1)});int made=0;
        for(;made<quantity;made++){
            String refusal=begin.refusal(p);if(refusal!=null){if(made==0)p.sendMessage(refusal);break;}
            if(!Native950MetalBank.produce(p,begin.consumed(p),begin.produced()))break;
            int slot=-1;for(int i=0;i<28&&slot<0;i++){Item held=p.getInventory().getItem(i);if(held!=null&&held.getId()==Native950SmithingUnfinished.ID&&!Native950SmithingUnfinished.marked(held))slot=i;}
            if(slot<0)break;
            Native950SmithingUnfinished.stamp(p.getInventory().getItem(slot),row.id,Native950SmithingProject.initialHeat(p,row.bar,forge));p.getInventory().refresh(slot);
        }return made;
    }
    /** Clicking an anvil while carrying unfinished items works them instead of reopening the interface. */
    public static boolean resumeProject(Player p,WorldObject o){
        int kind=stationKind(o);
        if(Native950SmithingProject.of(p)==null&&Native950SmithingSkills15Swords.anvil(p,o))return true; // SKILLS15: ceremonial sword plans on a workshop anvil
        // SKILLS11P2: with no project, an anvil click continues folding a partially folded alloy bar (sets of 60).
        if(kind==Native950SmithingAssets.ANVIL&&Native950SmithingProject.of(p,kind)==null&&Native950SmithingMasterwork.slot(p,Native950SmithingMasterwork.PARTIALLY_FOLDED)>=0)return Native950SmithingMasterwork.fold(p,o);
        if(kind==Native950SmithingAssets.ANVIL&&Native950SmithingProject.of(p,kind)==null&&Native950SmithingProtean.carried(p,o))return true;
        if(kind<1||Native950SmithingProject.of(p,kind)==null||!inReach(p,o))return false;
        p.setNextFaceWorldTile(o);return work(p,o,null,1);
    }
    /**
     * SKILLS11: using an unfinished smithing item on an anvil works it and on a forge heats it (Unfinished smithing item
     * update history: "In-progress Smithing items can now be used on forges to heat them up"). False = not handled.
     */
    public static boolean useItem(Player p,WorldObject o,int itemId){
        if(Native950SmithingProtean.bar(itemId)){if(!Native950SmithingProtean.open(p,o,itemId))p.sendMessage("Use protean bars on an ordinary anvil.");return true;}
        if((itemId==Native950SmithingMasterwork.IMMACULATE||itemId==Native950SmithingMasterwork.PARTIALLY_FOLDED)&&isStation(o))return Native950SmithingMasterwork.fold(p,o)||true; // SKILLS11P2
        if(Native950SmithingSkills15Swords.design(itemId)&&isStation(o)){if(!Native950SmithingSkills15Swords.anvil(p,o))p.sendMessage("You can only work on ceremonial sword plans at an anvil in the Artisans' Workshop.");return true;} // SKILLS15 (APPROX text)
        if(itemId!=Native950SmithingUnfinished.ID)return false;
        if(isForge(o))return reheat(p,o);
        if(isStation(o)&&!resumeProject(p,o)){p.sendMessage("You have no unfinished item to work on at this anvil.");return true;}
        return isStation(o);
    }
    public static boolean reheat(Player p,WorldObject forge){
        if(!forgeInReach(p,forge))return false;
        if(Native950SmithingProject.of(p)==null){p.sendMessage("You have no unfinished smithing item to heat.");return false;}
        if(Native950SmithingProject.of(p,forgeKind(forge))==null){p.sendMessage("That forge cannot heat this project.");return false;}
        return p.getActionManager().setAction(new Native950SmithingReheat(new WorldObject(forge),forgeKind(forge)));
    }
    public static Native950ItemCatalog.Entry itemEntry(int id){
        if(!Native950SmithingAssets.item(id))return null;ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        return new Native950ItemCatalog.Entry(id,d.name,d.isStackable(),new String[5]);
    }
}
