package com.rs.game.player.client;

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
 * Arc cooking (RS3 wiki <i>Fish oil</i>, <i>Wobbegong oil</i>, <i>Uncooked arc gumbo</i>, <i>Arc gumbo</i>,
 * <i>Uncooked shark soup</i>, <i>Shark soup</i>): recipes whose inputs are batches (9 tarpon, 6 seerfish or 3 sillago
 * make one fish oil), which the one-raw-one-product cooking table cannot express. They are offered on every cooking
 * station through three one-line delegations in {@code Native950Cooking} (the station menu, item-on-station, and the
 * raw-item test), and the gumbo/soup preparation is the bowls' "Mix" option (1 tick, 10 XP).
 *
 * <p>APPROXIMATION: the wiki gives these products burnt forms but no burn-stop level ("noburnlevel = Unknown"); here
 * they never burn. Station ticks: gumbo and soup 4 (wiki), the oils 4 (the wiki leaves them blank).
 */
final class Native950ArcCooking {
    static final int RAW_TARPON = 37762, RAW_SEERFISH = 37764, RAW_SILLAGO = 37766, RAW_WOBBEGONG = 37768,
            FISH_OIL = 37734, WOBBEGONG_OIL = 37739, UNCOOKED_GUMBO = 37747, GUMBO = 37749, UNCOOKED_SOUP = 37750, SOUP = 37752,
            BOWL = 37745, SHINY_BOWL = 37746, BUNDLE = 37744, RUMBERRY = 38627, SEA_SALT = 37772, ALAEA_SALT = 37773, SLICED = 37760;
    static final int COOK_ANIM = 897;

    static final List<Native950Production.Recipe> STATION = Collections.unmodifiableList(Arrays.asList(
            recipe("Fish oil (9 raw tarpon)", 91, 120, 4, new Item[]{new Item(RAW_TARPON, 9)}, FISH_OIL),
            recipe("Fish oil (6 raw seerfish)", 91, 120, 4, new Item[]{new Item(RAW_SEERFISH, 6)}, FISH_OIL),
            recipe("Fish oil (3 raw sillago)", 91, 120, 4, new Item[]{new Item(RAW_SILLAGO, 3)}, FISH_OIL),
            recipe("Wobbegong oil", 96, 240, 4, new Item[]{new Item(RAW_WOBBEGONG, 2)}, WOBBEGONG_OIL),
            recipe("Arc gumbo", 94, 130, 4, new Item[]{new Item(UNCOOKED_GUMBO, 1)}, GUMBO),
            recipe("Shark soup", 96, 240, 4, new Item[]{new Item(UNCOOKED_SOUP, 1)}, SOUP)));
    static final Native950Production.Recipe MIX_GUMBO = recipe("Uncooked arc gumbo", 94, 10, 1,
            new Item[]{new Item(BUNDLE, 1), new Item(BOWL, 1), new Item(RUMBERRY, 1), new Item(FISH_OIL, 1), new Item(SEA_SALT, 1)}, UNCOOKED_GUMBO);
    static final Native950Production.Recipe MIX_SOUP = recipe("Uncooked shark soup", 96, 10, 1,
            new Item[]{new Item(BUNDLE, 1), new Item(SHINY_BOWL, 1), new Item(SLICED, 1), new Item(WOBBEGONG_OIL, 1), new Item(ALAEA_SALT, 1)}, UNCOOKED_SOUP);

    private Native950ArcCooking() { }

    /**
     * "Slice" on an Arc mushroom (wiki Sliced mushrooms (The Arc): Cooking 86 and Farming 90, 85 Cooking and 15 Herblore XP
     * per slice): the number of mushrooms per slice is the wiki's - five of the common kinds, two of blushroom, inky cap,
     * sporcini, honeyfungus and Arc puffball, one of buttercap, toastool, russula and summertwirl.
     */
    static final int[][] SLICE = {{38723, 5}, {38724, 5}, {38725, 5}, {38726, 5}, {38727, 5}, {38728, 1}, {38729, 2}, {38730, 5}, {38731, 5},
            {38732, 2}, {38733, 2}, {38734, 1}, {38735, 2}, {38736, 2}, {38737, 1}, {38738, 1}};

    static Native950Production.Recipe sliceRecipe(int mushroom) {
        for (int[] s : SLICE) if (s[0] == mushroom)
            return new Native950Production.Recipe("Sliced mushrooms", Skills.COOKING, 86, 85, -1, 1, new Item[]{new Item(mushroom, s[1])}, new Item[]{new Item(SLICED, 1)})
                    .withSecondary(Skills.HERBLORE, 1, 15).withRequirement(Skills.FARMING, 90);
        return null;
    }

    static boolean isSliceable(int id) { return sliceRecipe(id) != null; }

    /** Slices every batch of this mushroom kind in the backpack. */
    static boolean slice(Player p, int mushroom) {
        Native950Production.Recipe r = sliceRecipe(mushroom);
        if (r == null) return false;
        String refusal = r.refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        return p.getActionManager().setAction(new Batch(r, r.maximumByMaterials(p), null));
    }

    private static Native950Production.Recipe recipe(String label, int level, double xp, int ticks, Item[] in, int product) {
        return new Native950Production.Recipe(label, Skills.COOKING, level, xp, COOK_ANIM, ticks, in, new Item[]{new Item(product, 1)});
    }

    /** Raw inputs the station recipes take (Native950Cooking's item-on-station test). */
    static boolean supportsRaw(int rawId) {
        for (Native950Production.Recipe r : STATION) if (r.consumed()[0].getId() == rawId) return true;
        return false;
    }

    /** The station menu entries this player has materials for. */
    static List<Native950ProductionMenu.Choice> choices(Player p, WorldObject station) { return choices(p, station, -1); }

    static List<Native950ProductionMenu.Choice> choices(Player p, WorldObject station, int rawId) {
        List<Native950ProductionMenu.Choice> out = new ArrayList<>();
        if (p == null) return out;
        for (Native950Production.Recipe r : STATION) {
            if (rawId > 0 && r.consumed()[0].getId() != rawId) continue;
            if (r.maximumByMaterials(p) < 1) continue;
            out.add(new Native950ProductionMenu.Choice(r, n -> start(p, station, r, n)));
        }
        return out;
    }

    static boolean start(Player p, WorldObject station, Native950Production.Recipe r, int batches) {
        String refusal = r.refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        return p.getActionManager().setAction(new Batch(r, Math.max(1, Math.min(batches, 10000)), station));
    }

    /** "Mix" on a (shiny) tortle shell bowl: prepares as many uncooked gumbos (soups) as the backpack allows. */
    static boolean mix(Player p, boolean shiny) {
        Native950Production.Recipe r = shiny ? MIX_SOUP : MIX_GUMBO;
        String refusal = r.refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        return p.getActionManager().setAction(new Batch(r, r.maximumByMaterials(p), null));
    }

    static boolean handlesPair(int a, int b) {
        return ingredient(MIX_GUMBO, a) && ingredient(MIX_GUMBO, b) || ingredient(MIX_SOUP, a) && ingredient(MIX_SOUP, b);
    }

    static boolean combine(Player p, int a, int b) {
        if (ingredient(MIX_SOUP, a) && ingredient(MIX_SOUP, b)) return mix(p, true);
        return mix(p, false);
    }

    private static boolean ingredient(Native950Production.Recipe r, int id) {
        for (Item i : r.consumed()) if (i.getId() == id) return true;
        return false;
    }

    static final class Batch extends Action {
        final Native950Production.Recipe recipe; final WorldObject station; int remaining;
        Batch(Native950Production.Recipe recipe, int count, WorldObject station) { this.recipe = recipe; this.remaining = count; this.station = station; }
        @Override public boolean start(Player p) { if (!process(p)) return false; anim(p); setActionDelay(p, recipe.delay); return true; }
        @Override public boolean process(Player p) {
            if (remaining <= 0) return false;
            if (station != null && (!p.withinDistance(station, 2) || p.getPlane() != station.getPlane())) return false;
            return recipe.maximumByMaterials(p) > 0;
        }
        void anim(Player p) { if (station != null) { p.setNextAnimation(new Animation(COOK_ANIM)); p.setNextFaceWorldTile(station); } }
        @Override public int processWithDelay(Player p) {
            if (!process(p) || !recipe.complete(p)) return -1;
            Native950ArcContracts.gathered(p, recipe.produced()[0].getId(), 1);
            int made = recipe.produced()[0].getId(); // PASS 2: the Azure Parrot
            if (made == GUMBO || made == SOUP) Native950ArcBirds.skill(p, made == GUMBO ? Native950ArcBirds.Trigger.GUMBO : Native950ArcBirds.Trigger.SOUP);
            if (--remaining <= 0) return -1;

            anim(p);
            return Native950Skilling.cadence(Math.max(1, recipe.delay));
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); }
    }
}
