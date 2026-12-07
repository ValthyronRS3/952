package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The eleven earned masterwork-bow shavings, using the authored Shavings Make-X category 7929. */
public final class Native950FletchingWoodShavings {
    static final int FIRST=58130, LAST=58140, CATEGORY=7929, KNIFE=946, TICKS=3;
    static final int[] LOGS={1511,1521,1519,6333,1517,40285,6332,1515,1513,29556,58250};
    // Existing paired-cache knife-carving sequences for each log family. The retail shaving-specific
    // animation call site has not been established; do not substitute an invented sequence/sound.
    static final int[] ANIMATIONS={24938,24943,24943,24943,24943,24943,24943,24943,24943,24943,24939};
    private static Object store;
    private static List<Native950Production.Recipe> cached=Collections.emptyList();
    private Native950FletchingWoodShavings() { }

    public static synchronized List<Native950Production.Recipe> rows() {
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return Collections.emptyList();
        if(store==Cache.STORE&&!cached.isEmpty())return cached;
        Native950QuestPinFile.verify("/native950/fletching-wood-shavings-950.properties");
        Native950ProductionUiCatalog.Category category=Native950ProductionUiCatalog.byId(CATEGORY);
        if(category==null||category.rootId!=6939||category.displayIds.length!=LOGS.length)
            throw new IllegalStateException("Changed native Shavings category");
        List<Native950Production.Recipe> built=new ArrayList<>();
        for(int n=0;n<LOGS.length;n++) {
            int id=FIRST+n;ItemDefinitions item=Native950CacheItems.definition(id);
            if(category.displayIds[n]!=id||!item.isStackable()||item.getCSOpcode(2640,0)!=19
                    ||item.getCSOpcode(2641,0)!=62||item.getCSOpcode(2646,0)!=321
                    ||item.getCSOpcode(2645,0)!=110||item.getCSOpcode(2697,0)!=10
                    ||item.getCSOpcode(2655,0)!=LOGS[n]||item.getCSOpcode(2665,0)!=1
                    ||item.getCSOpcode(2656,0)!=0||item.getCSOpcode(2675,0)!=0)
                throw new IllegalStateException("Changed wood-shaving recipe "+id);
            built.add(new Native950Production.Recipe("Fletch: "+item.name,Skills.FLETCHING,110,1,
                    ANIMATIONS[n],TICKS-1,new Item[]{new Item(LOGS[n])},new Item[]{new Item(id)},KNIFE)
                    .withGate(Native950FletchingMasterwork::refusal));
        }
        cached=Collections.unmodifiableList(built);store=Cache.STORE;return cached;
    }

    /** Exact immutable registry ownership; unrelated/cacheless actions never trigger a cache load. */
    public static boolean owns(Native950Production.Recipe recipe) {
        if(recipe==null||recipe.skill!=Skills.FLETCHING||store!=Cache.STORE)return false;
        for(Native950Production.Recipe own:cached)if(recipe==own)return true;
        return false;
    }
    public static boolean verifiedRecipe(Native950Production.Recipe recipe) {return owns(recipe);}

    /** The learned gate and the exact log/tool remain current across the controller's decisions. */
    static boolean complete(Player player,Native950Production.Recipe recipe,Item[] inputs,Item[] outputs) {
        if(!owns(recipe)||recipe.refusal(player)!=null||inputs.length!=1||outputs.length!=1)return false;
        Native950WoodcuttingMasterwork.Knife knife;
        try{knife=Native950WoodcuttingMasterwork.knife(player);}catch(IllegalArgumentException bad){return false;}
        if(knife==null)return false;
        int slot=player.getInventory().items.lookupSlot(inputs[0].getId());if(slot<0)return false;
        Native950Containers containers=Native950Skilling.containers(player);if(containers==null)return false;
        Native950Containers.EquipmentChange change=containers.prepareItemExchange(new int[]{slot},
                new int[]{inputs[0].getId()},new int[]{1},outputs);
        if(change.result.moved==0)return false;
        Object controller=player.getControlerManager().getControler(),channel=player.getRealChannel(),action=player.getActionManager().getAction();
        WorldTile origin=new WorldTile(player);WorldObject portable=Native950PortableFletcher.attuned(player);
        if(!player.getControlerManager().canDeleteInventoryItem(inputs[0].getId(),1)
                ||!player.getControlerManager().canAddInventoryItem(outputs[0].getId(),outputs[0].getAmount()))return false;
        try{
            if(controller!=player.getControlerManager().getControler()||channel!=player.getRealChannel()
                    ||action!=player.getActionManager().getAction()||!origin.matches(player)
                    ||portable!=Native950PortableFletcher.attuned(player)||!knife.current()
                    ||recipe.refusal(player)!=null||change.commit().moved==0)return false;
        }catch(IllegalArgumentException bad){return false;}
        player.getSkills().addXp(Skills.FLETCHING,recipe.xp*(1+Native950FletchingSkills15.passiveBonus(player))); // SKILLS15 fletching: outfit + Amulet of Offerings
        Native950SkillingPets.experience(player,Skills.FLETCHING,recipe.xp);
        Native950PortableFletcher.extraExperience(player,recipe,recipe.xp);
        Native950Tutorial.produced(player,Skills.FLETCHING,inputs,outputs);
        return true;
    }
}
