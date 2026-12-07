package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Incense sticks: the Firemaking production chain the 950 cache stores under production category 17.
 *
 * <p>Three stages (wiki: <i>Incense sticks</i> - "Incense sticks are created in three steps"):
 * <ol>
 *   <li>two logs into one wooden incense stick, from the log's "Craft" menu;</li>
 *   <li>two demonic ashes onto one wooden stick ("Coat"), which also grants Prayer experience;</li>
 *   <li>one clean herb onto one coated stick ("Add herb").</li>
 * </ol>
 *
 * <p>Every level, experience value, input item and input quantity is read straight out of the paired
 * cache (params 2640/2696 category, 2645 level, 2697 experience x10, 2655+n/2665+n inputs, 2653 output
 * count, 2698/2699 the secondary category and its experience x10), so nothing here is transcribed by
 * hand; the identities are pinned in resources/native950/firemaking-fourthpass-950.properties.
 */
public final class Native950FiremakingProduction {
    /** Production category 17 is Firemaking; the secondary category 7 on the coating rows is Prayer. */
    public static final int CATEGORY=17;
    public static final int PRAYER_CATEGORY=7;
    /**
     * Ticks per stage, from each Infobox Recipe: {@code ticks = 5} for the cut and coated sticks (<i>Wooden incense
     * sticks</i>, <i>Impious incense sticks</i>, <i>Magic incense sticks</i>) and {@code ticks = 6} for every herbed
     * stick (<i>Guam incense sticks</i> ... <i>Fellstalk incense sticks</i>; the recipe Bucket agrees). 26 Sep 2026
     * wiki pass: the fourth pass used 5 for all three stages and handed it to the production action verbatim, which
     * the measured engine convention turns into a 6-tick gap; the action now gets {@link Native950Skilling#cadence}
     * of the wiki value, so the measured gaps are 5, 5 and 6. The Quick-cense upgrade from Sydekix's Shop of Balance
     * (ticks2 = 2 or 3) is applied only after it is purchased from the Garden of Kharid.
     */
    public static final int STAGE_TICKS=5, HERB_STAGE_TICKS=6;
    private static final int[] CUT={47685,47686,47687,47688,47689,47690,47691};
    private static final int[] COAT={47692,47693,47694,47695,47696,47697,47698};
    private static final int[] HERB={47699,47700,47701,47702,47703,47704,47705,47706,47707,47708,
        47709,47710,47711,47712,47713,47714,47715,47716};
    private static Object store;
    private static List<Row> cached;

    private Native950FiremakingProduction() { }

    /** One cache production record plus the Prayer experience the coating stage adds. */
    public static final class Row {
        public final int itemId,stage;
        public final double prayerXp;
        public final Native950Production.Recipe recipe;
        Row(int itemId,int stage,double prayerXp,Native950Production.Recipe recipe) {
            this.itemId=itemId;this.stage=stage;this.prayerXp=prayerXp;this.recipe=recipe;
        }
    }

    /** A coating batch also pays the ashes' Prayer experience, exactly as scattering them would. */
    static final class CoatAction extends Native950ProductionAction {
        private final double prayerXp;
        CoatAction(Native950Production.Recipe recipe,int repetitions,double prayerXp) {
            super(recipe,repetitions);this.prayerXp=prayerXp;
        }
        @Override public int processWithDelay(Player player) {
            double before=player.getSkills().getXp(Skills.FIREMAKING);
            int delay=super.processWithDelay(player);
            if (delay>=0&&prayerXp>0&&player.getSkills().getXp(Skills.FIREMAKING)>before)
                player.getSkills().addXp(Skills.PRAYER,prayerXp);
            return delay;
        }
    }

    public static synchronized List<Row> rows() {
        if (Cache.STORE==null||!Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store==Cache.STORE&&cached!=null) return cached;
        List<Row> rows=new ArrayList<Row>();
        for (int stage=1;stage<=3;stage++)
            for (int id:stage==1?CUT:stage==2?COAT:HERB) {
                Row row=read(id,stage);
                if (row!=null) rows.add(row);
            }
        store=Cache.STORE;cached=Collections.unmodifiableList(rows);
        return cached;
    }

    private static Row read(int id,int stage) {
        if (!item(id)) return null;
        ItemDefinitions record=ItemDefinitions.getItemDefinitions(id);
        if (record.getCSOpcode(2640,0)!=CATEGORY||record.getCSOpcode(2696,0)!=CATEGORY) return null;
        int level=record.getCSOpcode(2645,0),quantity=record.getCSOpcode(2653,1),xp=record.getCSOpcode(2697,-1);
        if (level<1||level>Native950FiremakingCatalog.LEVEL_CAP||quantity<1||quantity>100||xp<0) return null;
        List<Item> inputs=new ArrayList<Item>();
        for (int index=0;index<10;index++) {
            int input=record.getCSOpcode(2655+index,0),amount=record.getCSOpcode(2665+index,0);
            if (input==0) continue;
            if (!item(input)||amount<1||amount>100) return null;
            inputs.add(new Item(input,amount));
        }
        if (inputs.isEmpty()) return null;
        List<Integer> tools=new ArrayList<Integer>();
        for (int index=0;index<3;index++) {
            int tool=record.getCSOpcode(2650+index,0);
            if (tool>0) { if (!item(tool)) return null; tools.add(tool); }
        }
        int[] toolIds=new int[tools.size()];
        for (int index=0;index<toolIds.length;index++) toolIds[index]=tools.get(index);
        int secondary=record.getCSOpcode(2698,-1),secondaryXp=record.getCSOpcode(2699,0);
        if (secondary!=-1&&secondary!=PRAYER_CATEGORY) return null;
        Native950Production.Recipe recipe=new Native950Production.Recipe(record.getName(),Skills.FIREMAKING,level,
                xp/10.0,-1,Native950Skilling.cadence(stage==3?HERB_STAGE_TICKS:STAGE_TICKS),
                inputs.toArray(new Item[0]),new Item[]{new Item(id,quantity)},toolIds);
        return new Row(id,stage,secondary==PRAYER_CATEGORY?secondaryXp/10.0:0,recipe);
    }

    /** Every identity this chain consumes or makes is pinned, either in this skill's file or in the log table. */
    private static boolean item(int id) {
        if (id<1||id>65534) return false;
        if (!Native950FiremakingCatalog.hasPin("item",id)) return Native950Firemaking.isSupportedLog(id);
        if (!Native950FiremakingCatalog.pinned("item",id)) return false;
        ItemDefinitions definition=ItemDefinitions.getItemDefinitions(id);
        return definition.loaded&&definition.name!=null&&!definition.isNoted()&&!definition.isLended();
    }

    /** Rows whose first stage consumes this log, for the log's "Craft" menu. */
    public static List<Native950Production.Recipe> craftRecipes(int logId,String option) {
        List<Native950Production.Recipe> result=new ArrayList<Native950Production.Recipe>();
        if (!"Craft".equalsIgnoreCase(option)) return result;
        for (Row row:rows())
            if (row.stage==1&&row.recipe.usesInput(logId)) result.add(row.recipe);
        return result;
    }

    /** Appends the incense entry to a log's existing Craft list without disturbing it (router hook). */
    public static List<Native950Production.Recipe> appendCraft(List<Native950Production.Recipe> existing,int itemId,String option) {
        List<Native950Production.Recipe> incense=craftRecipes(itemId,option);
        if (incense.isEmpty()) return existing;
        List<Native950Production.Recipe> combined=new ArrayList<Native950Production.Recipe>(existing);
        combined.addAll(incense);
        return combined;
    }

    /** The cache's own "Coat" and "Add herb" backpack options on the stick items. */
    public static List<Native950ProductionMenu.Choice> choices(final Player player,int itemId,String option) {
        List<Native950ProductionMenu.Choice> choices=new ArrayList<Native950ProductionMenu.Choice>();
        if (player==null||option==null) return choices;
        boolean coat="Coat".equalsIgnoreCase(option),herb="Add herb".equalsIgnoreCase(option);
        if (!coat&&!herb) return choices;
        for (Row row:rows()) {
            if (row.stage!=(coat?2:3)||!row.recipe.usesInput(itemId)) continue;
            final Row selected=row;
            choices.add(new Native950ProductionMenu.Choice(row.recipe,new java.util.function.IntConsumer() {
                public void accept(int batches) {
                    player.getActionManager().setAction(selected.prayerXp>0
                            ? new CoatAction(selected.recipe,batches,selected.prayerXp)
                            : new Native950ProductionAction(selected.recipe,batches));
                }
            }));
        }
        return choices;
    }

    /** True for a stick item whose cached backpack option this chain owns. */
    public static boolean handles(int itemId,String option) {
        return !choicesEmptyCheck(itemId,option);
    }
    private static boolean choicesEmptyCheck(int itemId,String option) {
        if (option==null) return true;
        boolean coat="Coat".equalsIgnoreCase(option),herb="Add herb".equalsIgnoreCase(option);
        if (!coat&&!herb) return true;
        for (Row row:rows()) if (row.stage==(coat?2:3)&&row.recipe.usesInput(itemId)) return false;
        return true;
    }

    /** Backpack identity for a stick, exposing only the cached option this chain implements. */
    public static Native950ItemCatalog.Entry itemEntry(int id) {
        if (!item(id)) return null;
        ItemDefinitions definition=ItemDefinitions.getItemDefinitions(id);
        String[] menu=new String[5];boolean supported=false;
        for (int index=0;definition.inventoryOptions!=null&&index<Math.min(5,definition.inventoryOptions.length);index++)
            if (handles(id,definition.inventoryOptions[index])) { menu[index]=definition.inventoryOptions[index];supported=true; }
        return supported?new Native950ItemCatalog.Entry(id,definition.getName(),definition.isStackable(),menu):null;
    }

    /** Earned Quick-cense changes the measured stage cadence, including the ordinary log Craft route. */
    public static int adjustDelay(Player p,Native950Production.Recipe recipe,int fallback) {
        Row row=productionRow(recipe);return row!=null&&Native950FarmingGarden.unlocked(p,Native950FarmingGarden.QUICK_CENSE)
                ?Native950Skilling.cadence(row.stage==3?3:2):fallback;
    }
    static Row productionRow(Native950Production.Recipe recipe) {
        if(recipe==null||recipe.skill!=Skills.FIREMAKING)return null;Item[] output=recipe.produced();if(output.length!=1||output[0].getAmount()!=1)return null;
        for(Row row:rows())if(row.itemId==output[0].getId())return row;return null;
    }
    /** Makes-cense duplicates the finished stick only; the published reward specifies no additional XP. */
    public static void produced(Player p,Native950Production.Recipe recipe) {
        Row row=productionRow(recipe);if(row==null||row.stage!=3||!Native950FarmingGarden.unlocked(p,Native950FarmingGarden.MAKES_CENSE)||Native950FarmingGarden.rolls.applyAsInt(100)>=10)return;
        if(!Native950Skilling.giveItem(p,row.itemId,1))Native950CookingBoosts.bankOrDrop(p,row.itemId);
        p.sendFilteredMessage("Makes-cense: you make an additional incense stick.");
    }

    /** Every stage must read back from the cache, or the chain is not offered at all. */
    public static void verifyCacheBindings() {
        List<Row> rows=rows();
        if (rows.size()!=CUT.length+COAT.length+HERB.length)
            throw new IllegalStateException("Incense stick chain incomplete in this cache: "+rows.size());
        for (Row row:rows) {
            if (row.stage==2&&row.prayerXp<=0) throw new IllegalStateException("Coating row without Prayer experience: "+row.itemId);
            if (row.stage!=2&&row.prayerXp!=0) throw new IllegalStateException("Unexpected secondary experience: "+row.itemId);
            if (itemEntry(row.itemId)==null&&row.stage!=3)
                throw new IllegalStateException("Incense stick without its cached backpack option: "+row.itemId);
        }
    }
}
