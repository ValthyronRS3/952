package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * Ordinary containers at the pinned water sources. RS3 Wiki: Water source, Bucket of water,
 * Jug of water, Bowl of water, Watering can and Waterskin (29 September 2026).
 * Item identities are pinned to OpenRS2 2721 / build 950.1. Filling pays no experience.
 * Bowls take three ticks; vials, buckets and jugs take one. The wiki does not specify a
 * can/skin cadence, so those retain the existing WaterFilling action's one-tick cadence.
 */
public final class Native950WaterFilling {
    private Native950WaterFilling() { }

    /** The canonical empty container comes first; only incomplete dose variants are alternatives. */
    static final class Vessel {
        final int output, skill, delay;
        final int[] inputs;
        Vessel(int output, int skill, int delay, int... inputs) {
            this.output = output; this.skill = skill; this.delay = delay; this.inputs = inputs;
        }
        boolean accepts(int item) { for (int input : inputs) if (item == input) return true; return false; }
    }
    static final Vessel[] VESSELS = {
        new Vessel(227, Skills.COOKING, 0, 229),
        new Vessel(1929, Skills.COOKING, 0, 1925),
        new Vessel(1937, Skills.COOKING, 0, 1935),
        new Vessel(1921, Skills.COOKING, 2, 1923),
        new Vessel(5340, Skills.FARMING, 0, 5331, 5333, 5334, 5335, 5336, 5337, 5338, 5339),
        new Vessel(1823, Skills.COOKING, 0, 1831, 1829, 1827, 1825)
    };
    private static Object verifiedStore;
    private static List<Native950Production.Recipe> recipes = Collections.emptyList();

    static Vessel vessel(int input) {
        for (Vessel vessel : VESSELS) if (vessel.accepts(input)) return vessel;
        return null;
    }

    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        if (verifiedStore == Cache.STORE) return;
        Properties pins = new Properties();
        try (InputStream in = Native950WaterFilling.class.getResourceAsStream("/native950/water-filling-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing water-container cache pins");
            pins.load(in);
            List<Native950Production.Recipe> loaded = new ArrayList<>();
            for (Vessel vessel : VESSELS) {
                verifyItem(pins, vessel.output);
                for (int input : vessel.inputs) verifyItem(pins, input);
                ItemDefinitions output = ItemDefinitions.getItemDefinitions(vessel.output);
                // Watering can's cache production uses synthetic material 6797. Its exact real dose
                // identities are instead pinned above; do not consume item 6797 from the backpack.
                int category = vessel.skill == Skills.FARMING ? 21 : 16;
                int input = vessel.skill == Skills.FARMING ? 6797 : vessel.inputs[0];
                if (output.getCSOpcode(2640, 0) != category || output.getCSOpcode(2655, 0) != input
                        || output.getCSOpcode(2665, 0) != 1 || output.getCSOpcode(2645, 0) != 1
                        || output.getCSOpcode(2697, 0) != 0)
                    throw new IllegalStateException("Changed water-container recipe " + vessel.output);
                Native950Production.Recipe recipe = new Native950Production.Recipe("Fill " + output.name,
                        vessel.skill, 1, 0, -1, vessel.delay,
                        new Item[]{new Item(vessel.inputs[0], 1)}, new Item[]{new Item(vessel.output, 1)});
                if (vessel.inputs.length > 1) recipe = recipe.withAlternatives(vessel.inputs[0], vessel.inputs);
                loaded.add(recipe);
            }
            recipes = Collections.unmodifiableList(loaded);
            verifiedStore = Cache.STORE;
        } catch (Exception failure) {
            throw new IllegalStateException("Water-container cache verification failed", failure);
        }
    }

    private static void verifyItem(Properties pins, int id) throws Exception {
        byte[] raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
        if (raw == null) throw new IllegalStateException("Missing water-container item " + id);
        StringBuilder digest = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) digest.append(String.format("%02x", b & 255));
        ItemDefinitions item = ItemDefinitions.getItemDefinitions(id);
        if (!digest.toString().equals(pins.getProperty("item." + id)) || !item.loaded || item.noted
                || item.certTemplateId >= 0 || item.lendTemplateId >= 0 || item.bindTemplateId >= 0 || item.shardTemplateId >= 0)
            throw new IllegalStateException("Changed water-container item " + id);
    }

    public static Native950Production.Recipe recipe(int input) {
        if (vessel(input) == null || Cache.STORE == null || !Cache.isFlatReadOnly()) return null;
        verifyCacheBindings();
        for (Native950Production.Recipe recipe : recipes) if (recipe.usesInput(input)) return recipe;
        return null;
    }

    /** Fill is an ordinary object option, including when no suitable container is carried. */
    public static boolean accepts(WorldObject object, int option) {
        if (option < 1 || option > 5 || !Native950HerbloreWater.isSource(object)) return false;
        String[] options = object.getDefinitions().options;
        return options != null && option <= options.length && "Fill".equalsIgnoreCase(options[option - 1]);
    }

    /** A negative input offers carried container families; an item use offers only that family. */
    public static List<Native950ProductionMenu.Choice> choices(Player player, WorldObject source, int input) {
        if (player == null || !Native950HerbloreWater.isSource(source)) return Collections.emptyList();
        verifyCacheBindings();
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        for (Native950Production.Recipe recipe : recipes) {
            if (input >= 0 ? !recipe.usesInput(input) : recipe.maximumByMaterials(player) == 0) continue;
            choices.add(new Native950ProductionMenu.Choice(recipe.label, recipe, amount -> start(player, source, recipe, amount)));
        }
        return choices;
    }

    /** Recheck the actual placement and adjacent approach both on Make-X submission and every batch. */
    static boolean available(Player player, WorldObject source) {
        return player != null && player.isNative950() && Native950Production.Recipe.ready(player)
                && Native950HerbloreWater.isSource(source) && Native950Mining.current(source)
                && Native950Mining.inReach(player, source);
    }

    public static boolean start(Player player, WorldObject source, int input, int amount) {
        Native950Production.Recipe recipe = recipe(input);
        return recipe != null && start(player, source, recipe, amount);
    }
    private static boolean start(Player player, WorldObject source, Native950Production.Recipe recipe, int amount) {
        if (amount < 1 || amount > 10000 || !recipes.contains(recipe) || !available(player, source)) return false;
        player.faceObject(source);
        return player.getActionManager().setAction(new Native950ProductionAction(recipe, amount) {
            @Override protected boolean environment(Player actor) { return available(actor, source); }
            @Override protected boolean complete(Player actor) {
                if(recipe==Native950WaterFilling.recipe(1925))return Native950AchievementWaterPump.fillBucket(actor,this,source,recipe);
                Native950AchievementWaterPump.Receipt receipt=Native950AchievementWaterPump.capture(actor,this,source,recipe);
                if(!super.complete(actor))return false;
                if(receipt!=null)receipt.completed();return true;
            }
            @Override public boolean start(Player actor) {
                if (!super.start(actor)) return false;
                // ActionManager spends each delayed tick decrementing, then completes on the next.
                // Apply the same one/three-tick cadence to the first and subsequent completions.
                setActionDelay(actor, recipe.delay);
                return true;
            }
        });
    }
}
