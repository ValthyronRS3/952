package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * The fourth-pass Herblore table: herb cleaning, unfinished potions, every standard potion, grinding,
 * combination potions, primal fruit pulp/extract, bombs and powerbursts, read out of the950 cache.
 *
 * <p>Rows replace the910 {@code HerbCleaning.Herbs}/{@code Herblore.Ingredients}/{@code Herblore.RawIngredient}
 * rows inside {@link Native950Production#recipes()} whenever the paired cache is present, so the stale levels
 * and experience values of those enums never reach a player. The scheduler, the inventory transaction and the
 * experience pipeline are unchanged.</p>
 */
public final class Native950Herblore {
    private Native950Herblore(){}

    private static Object store;
    private static List<Native950Production.Recipe> cached;
    private static List<String> problems=Collections.emptyList();
    /** Improved-recipe families: base record id -> that recipe and its improved variants, lowest level first. */
    private static Map<Integer,List<Native950Production.Recipe>> variants=Collections.emptyMap();
    /** Every recipe that belongs to an improved-recipe family, mapped to that family's base record. */
    private static Map<Native950Production.Recipe,Integer> family=Collections.emptyMap();

    /** True when the950 cache is available, so the shared registry must drop the910 Herblore enum rows. */
    public static boolean active(){return Cache.STORE!=null&&Cache.isFlatReadOnly()&&!build().isEmpty();}

    /** Append every admitted Herblore row. Returns the number of rows added. */
    public static int appendTo(List<Native950Production.Recipe> rows){
        List<Native950Production.Recipe> built=build();
        rows.addAll(built);
        Native950HerbloreSkills11P2.appendExtras(rows); // SKILLS11P2 herblore: juju cooking (strange potato, juju gumbo)
        Native950HerbloreSkills15.appendExtras(rows); // SKILLS15 herblore: imp repellent, troll potion (no cache production record)
        return built.size();
    }

    /** Rows the cache refused, for the acceptance programs and the asset dump. */
    public static List<String> rejected(){build();return problems;}

    public static synchronized void verifyCacheBindings(){
        Native950HerbloreAssets.verifyAll();
        Native950HerbloreDoses.verifyCacheBindings();
        Native950HerbloreWater.verifyCacheBindings();
        Native950HerbloreSkills11.verifyCacheBindings(); // SKILLS11 herblore
        Native950HerbloreSkills11P2.verifyCacheBindings(); // SKILLS11P2 herblore
        Native950HerbloreSkills15.verifyCacheBindings(); // SKILLS15 herblore
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return;
        int expected=Native950HerbloreAssets.rows().size();
        if(build().size()!=expected)
            throw new IllegalStateException("Changed950 Herblore records: "+(expected-build().size())+" of "+expected+" rows rejected: "+problems);
    }

    private static synchronized List<Native950Production.Recipe> build(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return Collections.emptyList();
        if(store==Cache.STORE&&cached!=null)return cached;
        List<Native950Production.Recipe> rows=new ArrayList<>();
        List<String> refused=new ArrayList<>();
        Map<Integer,List<Native950Production.Recipe>> families=new LinkedHashMap<>();
        Map<Native950Production.Recipe,Integer> membership=new IdentityHashMap<>();
        for(Native950HerbloreAssets.Row row:Native950HerbloreAssets.rows()){
            Native950Production.Recipe recipe=Native950HerbloreAssets.build(row,true,refused);
            if(recipe==null)continue;
            rows.add(recipe);
            int base=row.variantOf!=0?row.variantOf:row.record;
            families.computeIfAbsent(base,id->new ArrayList<>()).add(recipe);
            membership.put(recipe,base);
        }
        for(Iterator<Map.Entry<Integer,List<Native950Production.Recipe>>> it=families.entrySet().iterator();it.hasNext();){
            Map.Entry<Integer,List<Native950Production.Recipe>> entry=it.next();
            if(entry.getValue().size()<2){
                for(Native950Production.Recipe lone:entry.getValue())membership.remove(lone);
                it.remove();continue;
            }
            Collections.sort(entry.getValue(),new Comparator<Native950Production.Recipe>(){
                @Override public int compare(Native950Production.Recipe a,Native950Production.Recipe b){return Integer.compare(a.level,b.level);}
            });
        }
        store=Cache.STORE;problems=Collections.unmodifiableList(refused);
        variants=Collections.unmodifiableMap(families);family=Collections.unmodifiableMap(membership);
        cached=Collections.unmodifiableList(rows);
        return cached;
    }

    /**
     * Reduce every improved-recipe family to the single variant the player actually uses in retail: the
     * highest-level record they qualify for, or the base record so the level refusal still explains itself.
     * Non-Herblore choices and rows outside a family are returned untouched and in order.
     */
    public static List<Native950Production.Recipe> preferred(Player player,List<Native950Production.Recipe> offered){
        if(player==null||offered==null||offered.isEmpty())return offered;
        build();
        Set<Native950Production.Recipe> drop=Collections.newSetFromMap(new IdentityHashMap<Native950Production.Recipe,Boolean>());
        int level=player.getSkills().getLevel(Skills.HERBLORE);
        for(Native950Production.Recipe recipe:offered){
            if(!Native950HerbloreSkills11P2.offered(player,recipe)){drop.add(recipe);continue;} // SKILLS11P2 herblore: batch rows need the master cape perk
            if(!Native950HerbloreSkills15.offered(player,recipe)){drop.add(recipe);continue;} // SKILLS15 herblore: workbench rows only at the Botanist's workbench
            Integer base=family.get(recipe);
            if(base==null)continue;
            Native950Production.Recipe best=null;
            for(Native950Production.Recipe candidate:variants.get(base)){
                if(!contains(offered,candidate))continue;
                if(best==null)best=candidate;
                if(level>=candidate.level)best=candidate;
            }
            if(best!=null&&best!=recipe)drop.add(recipe);
        }
        if(drop.isEmpty())return offered;
        List<Native950Production.Recipe> result=new ArrayList<>(offered.size());
        for(Native950Production.Recipe recipe:offered)if(!drop.contains(recipe))result.add(recipe);
        return result;
    }
    private static boolean contains(List<Native950Production.Recipe> list,Native950Production.Recipe recipe){
        for(Native950Production.Recipe item:list)if(item==recipe)return true;
        return false;
    }

    /** Diagnostic view used by the acceptance program: the row producing {@code product} at {@code level}. */
    public static Native950Production.Recipe recipe(int product,int level){
        for(Native950Production.Recipe recipe:build()){
            if(recipe.produced().length==0||recipe.produced()[0].getId()!=product)continue;
            if(level<=0||recipe.level==level)return recipe;
        }
        return null;
    }
    /** Every empty vial a completed batch hands back, for reporting and tests. */
    public static int returnedVials(Native950Production.Recipe recipe){
        int vials=0;
        for(Item item:recipe.produced())if(item.getId()==Native950HerbloreAssets.VIAL)vials+=item.getAmount();
        return vials;
    }
}
