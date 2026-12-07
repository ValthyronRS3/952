package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * SKILLS15 cooking hub (4 Oct 2026): the backpack options, item pairs, shared production recipes and multi-input station
 * recipes this pass adds. Gnome cooking lives in {@link Native950CookingGnome}, brewing in {@link Native950CookingBrewing};
 * this class owns the smaller rows (RS3 wiki pages named per row) and routes the hooks the older Cooking classes expose:
 *
 * <ul>
 *   <li>Raw bacon stacking - Raw bacon stack: "made by combining two raw bacon, requiring 24 Cooking" (1 XP, 2 ticks), and
 *       pile/heap/mound at 34/44/54 from two of the previous size; cache records 28636-28639 (input x2), Make-X category
 *       7552. The shared item-on-item router cannot pair an item with itself, so the pair is routed here.</li>
 *   <li>Cheesecakes - Biscuit dough (pot of flour + pat of butter, 32, 1 XP, 1 tick), six cheesecakes with a cake tin
 *       (Cheesecake/Bacon cheesecake: 32-57, 170-220 XP, 2 ticks); records 47383, 47387-47417 (Make-X 6787/6790). Gated on
 *       partial completion of Chef's Assistant ({@link Native950QChefsAssistant#partialUnlock}).</li>
 *   <li>Sushi - Great maki (seaweed + raw great white shark, 84, 150 XP) and Great gunkan (kelp, 91, 180 XP), 2 ticks;
 *       records 34734/34736, Make-X 9964 "Sushi". The Aquarium sushi perk gate is one predicate, open while the Aquarium is
 *       not native.</li>
 *   <li>Primal feast courses at a range (Primal starter/main course/dessert: 99, 800 XP, 5 ticks; Primal feast: 115, 1000 XP,
 *       7 ticks); records 48682-48688 are listed by the cooking categories 6811/6796.</li>
 * </ul>
 */
public final class Native950CookingSkills15 {
    private Native950CookingSkills15() { }

    static final int RAW_BACON = 28635;
    static final int[] BACON_STACKS = {28636, 28637, 28638, 28639};
    static final int[] CHEESECAKES = {47387, 47393, 47399, 47405, 47411, 47417};
    static final int BISCUIT_DOUGH = 47383, EMPTY_POT = 1931;
    static final int[] SUSHI = {34734, 34736};
    static final int[] PRIMAL = {48682, 48684, 48686, 48688};
    static final int COOK_ANIMATION = 897;

    /**
     * Cheesecake / biscuit dough: cache 2641=62 with 2646=195..198 - partial Chef's Assistant
     * (after returning cream cheese to the Head Chef, stage &gt;= 25).
     */
    static String cheesecakeRefusal(Player player) {
        Native950QChefsAssistant quest = Native950QChefsAssistant.module();
        if (quest == null) return null;
        if (quest.partialUnlock(player) || Native950QuestRegistry.status(player, Native950QChefsAssistant.KEY) == 2)
            return null;
        return "You need to progress further in Chef's Assistant before making this.";
    }

    /** Cream cheese dairy churn (record 47425): available once Phil's churn is repaired during the quest. */
    static String creamCheeseChurnRefusal(Player player) {
        Native950QChefsAssistant quest = Native950QChefsAssistant.module();
        if (quest == null) return null;
        if (quest.canChurnCreamCheese(player) || quest.partialUnlock(player)
                || Native950QuestRegistry.status(player, Native950QChefsAssistant.KEY) == 2)
            return null;
        return "You need to repair Phil and Delphie's dairy churn during Chef's Assistant first.";
    }

    /** Sushi: "one must first unlock the sushi perk in the Aquarium" (Great maki; the Aquarium is not native yet: open). */
    static String sushiRefusal(Player player) { return null; }

    // ------------------------------------------------------------------ shared production list

    static void appendRecipes(List<Native950Production.Recipe> rows) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        Native950CookingGnome.appendTo(rows);
        for (int id : BACON_STACKS) add(rows, record(id, 2, null));
        Native950Production.Recipe dough = record(BISCUIT_DOUGH, 1, Native950CookingSkills15::cheesecakeRefusal);
        // APPROX (wiki silent): the empty pot comes back like every other pot-of-flour dough in the cooking table.
        if (dough != null && Native950CookingAssets.item(EMPTY_POT))
            dough = dough.withProduced(new Item[]{new Item(BISCUIT_DOUGH, 1), new Item(EMPTY_POT, 1)});
        add(rows, dough);
        for (int id : CHEESECAKES) add(rows, record(id, 2, Native950CookingSkills15::cheesecakeRefusal));
        for (int id : SUSHI) add(rows, record(id, 2, Native950CookingSkills15::sushiRefusal));
    }

    private static void add(List<Native950Production.Recipe> rows, Native950Production.Recipe r) { if (r != null) rows.add(r); }

    /**
     * A preparation recipe straight from its 950 production record: level 2645, experience 2697, ingredients 2655/2665, tools
     * 2650-2652; the wiki {@code ticks} becomes the T-1 action delay.
     */
    static Native950Production.Recipe record(int id, int ticks, java.util.function.Function<Player, String> gate) {
        if (!Native950CookingAssets.item(id)) return null;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!d.loaded || d.getCSOpcode(2640, 0) != 16) return null;
        int level = d.getCSOpcode(2645, 0), xp10 = d.getCSOpcode(2697, -1);
        if (level < 1 || level > 120 || xp10 < 0) return null;
        List<Item> inputs = new ArrayList<Item>();
        for (int i = 0; i < 10; i++) {
            int input = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
            if (input <= 0) continue;
            if (!Native950CookingAssets.item(input) || amount < 1 || amount > 28) return null;
            inputs.add(new Item(input, amount));
        }
        List<Integer> tools = new ArrayList<Integer>();
        for (int i = 0; i < 3; i++) {
            int tool = d.getCSOpcode(2650 + i, 0);
            if (tool <= 0) continue;
            if (!Native950CookingAssets.item(tool)) return null;
            tools.add(tool);
        }
        if (inputs.isEmpty()) return null;
        int[] t = new int[tools.size()];
        for (int i = 0; i < t.length; i++) t[i] = tools.get(i);
        Native950Production.Recipe r = new Native950Production.Recipe("Prepare: " + d.name, Skills.COOKING, level, xp10 / 10.0, -1,
                Math.max(0, ticks - 1), inputs.toArray(new Item[0]), new Item[]{new Item(id, 1)}, t);
        return gate == null ? r : r.withGate(gate);
    }

    static List<Native950Production.Recipe> recipes(int[] products) {
        List<Native950Production.Recipe> found = new ArrayList<Native950Production.Recipe>();
        for (int p : products) for (Native950Production.Recipe r : Native950Production.recipes())
            if (r.skill == Skills.COOKING && r.produced().length >= 1 && r.produced()[0].getId() == p) { found.add(r); break; }
        return found;
    }

    // ------------------------------------------------------------------ backpack options and item pairs

    public static boolean handlesItem(int itemId, String option) {
        return Native950CookingGnome.handlesItem(itemId, option) || Native950CookingBrewing.handlesItem(itemId, option);
    }

    public static boolean item(Player player, int slot, int itemId, String option) {
        if (Native950CookingGnome.handlesItem(itemId, option)) return Native950CookingGnome.item(player, slot, itemId, option);
        if (Native950CookingBrewing.handlesItem(itemId, option)) return Native950CookingBrewing.item(player, slot, itemId, option);
        return false;
    }

    /** Pairs the shared router cannot express: gnome one-step combinations and two of the same raw bacon. */
    public static boolean pair(int a, int b) {
        if (a == b) return baconInput(a);
        return Native950CookingGnome.pair(a, b) || direct(a, b) != null;
    }

    /**
     * Preparations whose product has no Make-X category in the 950 cache (skewered rabbit/bird/beast/chompy, spider on stick):
     * the client has no production screen for them, so a use makes one at once instead of the chat quantity menu
     * (APPROX (wiki silent): one per use).
     * Chocolatey milk (1977) is deliberately NOT here: the Plague City quest module owns chocolate dust + bucket of milk
     * (Native950QPlagueCity.combine, reached through Native950QuestHooks.handlesPair after this hook) and already makes one
     * per use atomically with its level line "You need a Cooking level of 4 to make that." - the deployed wording that
     * Native950QPlagueCityAcceptance pins. The wiki (Chocolatey milk, Transcript:Plague City) publishes the level (4) but no
     * refusal text, so the older line is kept. // SKILLS15 coordinator-triage
     */
    static final int[] DIRECT = {7224, 9984, 9992, 7230, 6293};

    static Native950Production.Recipe direct(int a, int b) {
        for (Native950Production.Recipe r : Native950Production.pair(a, b)) {
            if (r.skill != Skills.COOKING || r.produced().length == 0) continue;
            for (int id : DIRECT) if (r.produced()[0].getId() == id) return r;
        }
        return null;
    }

    public static boolean use(Player player, int aSlot, int bSlot) {
        Item a = player == null ? null : player.getInventory().getItem(aSlot), b = player == null ? null : player.getInventory().getItem(bSlot);
        if (a == null || b == null) return false;
        if (a.getId() == b.getId() && baconInput(a.getId())) {
            Native950ProductionMenu menu = player.getInterfaceManager().getNative950ProductionMenu();
            List<Native950Production.Recipe> stacks = recipes(BACON_STACKS);
            if (menu == null || stacks.isEmpty()) return false;
            menu.open("Choose what to make", stacks);
            return true;
        }
        Native950Production.Recipe single = direct(a.getId(), b.getId());
        if (single != null) {
            String refusal = single.refusal(player);
            if (refusal != null) { player.sendMessage(refusal); return false; }
            return single.complete(player);
        }
        return Native950CookingGnome.use(player, aSlot, bSlot);
    }

    static boolean baconInput(int id) { return id == RAW_BACON || id == 28636 || id == 28637 || id == 28638; }

    // ------------------------------------------------------------------ multi-input station recipes (primal feast)

    private static volatile List<Native950Production.Recipe> station;

    /** Primal courses and the feast: range only (each infobox "facility = Range"), no burnt form. */
    static synchronized List<Native950Production.Recipe> stationRecipes() {
        if (station != null) return station;
        List<Native950Production.Recipe> list = new ArrayList<Native950Production.Recipe>();
        for (int id : PRIMAL) {
            Native950Production.Recipe r = record(id, id == 48688 ? 7 : 5, null);
            if (r != null) list.add(new Native950Production.Recipe("Cook " + Native950Production.name(id), Skills.COOKING, r.level, r.xp,
                    COOK_ANIMATION, r.delay, r.consumed(), r.produced()));
        }
        if (Cache.STORE != null && Cache.isFlatReadOnly()) station = Collections.unmodifiableList(list);
        return list;
    }

    static boolean supportsRaw(int rawId) {
        for (Native950Production.Recipe r : stationRecipes()) for (Item i : r.consumed()) if (i.getId() == rawId) return true;
        return false;
    }

    static List<Native950ProductionMenu.Choice> choices(Player p, WorldObject object, int rawId) {
        List<Native950ProductionMenu.Choice> out = new ArrayList<Native950ProductionMenu.Choice>();
        if (p == null || object == null || Native950CookingTable.isFire(object)) return out;
        for (Native950Production.Recipe r : stationRecipes()) {
            if (rawId > 0 && !Arrays.asList(ids(r.consumed())).contains(rawId)) continue;
            if (r.maximumByMaterials(p) < 1) continue;
            out.add(new Native950ProductionMenu.Choice(r, n -> start(p, object, r, n)));
        }
        return out;
    }

    private static Integer[] ids(Item[] items) { Integer[] out = new Integer[items.length]; for (int i = 0; i < items.length; i++) out[i] = items[i].getId(); return out; }

    static boolean start(Player p, WorldObject object, Native950Production.Recipe r, int batches) {
        String refusal = r.refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        return p.getActionManager().setAction(new StationBatch(r, Math.max(1, Math.min(batches, 10000)), object));
    }

    static final class StationBatch extends Action {
        final Native950Production.Recipe recipe; final WorldObject station; int remaining;
        StationBatch(Native950Production.Recipe recipe, int count, WorldObject station) { this.recipe = recipe; this.remaining = count; this.station = station; }
        @Override public boolean start(Player p) { if (!process(p)) return false; p.setNextAnimation(new Animation(COOK_ANIMATION)); p.faceObject(station); setActionDelay(p, recipe.delay); return true; }
        @Override public boolean process(Player p) {
            return remaining > 0 && Native950Woodcutting.current(station) && Native950Woodcutting.inReach(p, station) && recipe.maximumByMaterials(p) > 0;
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p) || !recipe.complete(p)) return -1;
            if (--remaining <= 0) return -1;
            p.setNextAnimation(new Animation(COOK_ANIMATION));
            return Math.max(0, recipe.delay);
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); }
    }
}
