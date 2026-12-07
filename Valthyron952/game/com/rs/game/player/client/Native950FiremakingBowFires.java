package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.defs.Log;

/**
 * SKILLS15 firemaking: Barbarian Firemaking bow fires (wiki <i>Barbarian Firemaking#Bow fires</i>). "Barbarian firemaking
 * works by using most types of Bows in the Inventory on a log"; it "requires higher Firemaking than normal in order to light
 * the same type of log as with a tinderbox, yet gives no additional Firemaking experience". The bow levels are each log
 * page's {@code {{Firemaking info|bowlevel}}} and the page's table: Logs / Achey 21, Oak 35, Willow 50, Teak 55, Arctic pine
 * 62, Maple 65, Mahogany 70, Eucalyptus 78, Yew 80, Magic 95, Elder 99. Logs without a published bow level are not bow-lit.
 *
 * <p>Bows: "Any standard wooden bow (up to elder, except acadia)" - the plain, oak, willow, maple, yew, magic and elder
 * shortbows and longbows (by cache name). Refusals, verbatim from the page: dark bow - "The innate darkness of the bow sucks
 * all the heat from your firemaking attempt. You realise that this type of bow is useless for firelighting."; ogre bow -
 * "This bow is vast, clumsy, and most of a tree. You realise that this type of bow is useless for firelighting."; crystal
 * bow - "The bow resists all attempts to light the fire."; every other bow - "Nothing interesting happens.".
 *
 * <p>Gate: the bow-fire step of Barbarian Training (Otto Godblessed) is not native, so {@link #trained} is the single,
 * ungated predicate (AGENT-BRIEF: non-native quests stay ungated).
 *
 * <p>Presentation: sequences 6713-6720 are the eight bow-lighting sequences (65 frames, 1,950 ms, frame sounds 27608 and
 * 30083 on frames 35 / 41 - the ignition), each holding one of the recoloured bow models 11306-11312 / 11319 (model 2562);
 * 10990 holds the sacred clay bow's model 43229. Which recolour belongs to which bow is not provable by name, so every
 * wooden bow plays 6713 (INFERRED; preview {@code ;;anim 6713} .. {@code 6720}); the per-bow recolour is UNBOUND.
 */
public final class Native950FiremakingBowFires {
    public static final String REQUEST = "native950.firemaking.bowFire";
    public static final int SEQUENCE = 6713;
    /** {log, bow level} from Barbarian Firemaking#Bow fires. */
    static final int[][] LEVELS = {{1511, 21}, {2862, 21}, {1521, 35}, {1519, 50}, {6333, 55}, {10810, 62}, {1517, 65},
            {6332, 70}, {12581, 78}, {1515, 80}, {1513, 95}, {29556, 99}};
    /** Standard wooden shortbows and longbows, normal to elder (cache names verified in {@link #woodenBow}). */
    static final int[] BOWS = {839, 841, 843, 845, 847, 849, 851, 853, 855, 857, 859, 861, 29611, 29614};
    private static final String[] BOW_NAMES = {"Longbow", "Shortbow", "Oak shortbow", "Oak longbow", "Willow longbow",
            "Willow shortbow", "Maple longbow", "Maple shortbow", "Yew longbow", "Yew shortbow", "Magic longbow",
            "Magic shortbow", "Elder longbow", "Elder shortbow"};

    private Native950FiremakingBowFires() { }

    /** Barbarian Training's bow-fire step: not native, so ungated. */
    public static boolean trained(Player p) { return true; }

    public static int level(Log log) {
        if (log == null) return -1;
        for (int[] row : LEVELS) if (row[0] == log.getLogId()) return row[1];
        return -1;
    }
    static boolean woodenBow(int id) {
        for (int i = 0; i < BOWS.length; i++)
            if (BOWS[i] == id) {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                return d != null && BOW_NAMES[i].equals(d.getName()) && !d.isNoted();
            }
        return false;
    }
    /** Any item the cache calls a bow (" bow", "bow" suffix, "shortbow", "longbow"), used for the refusal lines. */
    static boolean anyBow(int id) {
        if (woodenBow(id)) return true;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        String name = d == null || d.getName() == null ? "" : d.getName().toLowerCase();
        return name.endsWith("bow") || name.contains("shortbow") || name.contains("longbow") || name.contains(" bow (");
    }
    /**
     * A bow used on a log (either order) is this route's; plain bows on a non-log are not, and a pair any production or
     * crafting recipe claims is left to that recipe.
     */
    public static boolean handles(int first, int second) {
        if (!(Log.forId(first) != null && anyBow(second) || Log.forId(second) != null && anyBow(first))) return false;
        try { return Native950Production.pair(first, second).isEmpty() && Native950Crafting.pair(first, second).isEmpty(); }
        catch (RuntimeException unavailable) { return false; }
    }

    /** Use bow on log: refusals verbatim, else the original lighting action with the bow in place of a tinderbox. */
    public static void use(Player p, int first, int second) {
        int log = Log.forId(first) != null && anyBow(second) ? first : second, bow = log == first ? second : first;
        String name = ItemDefinitions.getItemDefinitions(bow).getName();
        String lower = name == null ? "" : name.toLowerCase();
        if (lower.startsWith("dark bow")) {
            p.getPackets().sendGameMessage("The innate darkness of the bow sucks all the heat from your firemaking attempt. You realise that this type of bow is useless for firelighting.");
            return;
        }
        if (lower.startsWith("ogre bow")) {
            p.getPackets().sendGameMessage("This bow is vast, clumsy, and most of a tree. You realise that this type of bow is useless for firelighting.");
            return;
        }
        if (lower.startsWith("crystal bow")) { p.getPackets().sendGameMessage("The bow resists all attempts to light the fire."); return; }
        if (!woodenBow(bow) || level(Log.forId(log)) < 0 || !trained(p)) { p.getPackets().sendGameMessage("Nothing interesting happens."); return; }
        p.getTemporaryAttributtes().put(REQUEST, bow);
        com.rs.game.player.actions.firemaking.Firemaking.isFiremaking(p, log);
        p.getTemporaryAttributtes().remove(REQUEST);
    }

    /** Called by the lighting attempt instead of the tinderbox check. */
    static boolean requirements(Player p, Log log, int bow) {
        if (!p.getInventory().containsItem(bow, 1) || !woodenBow(bow)) return false;
        int level = level(log);
        if (level < 0) return false;
        if (p.getSkills().getLevel(Skills.FIREMAKING) < level) {
            // APPROX (wiki silent): the bow-fire level refusal is not transcribed; same shape as the tinderbox refusal.
            p.getPackets().sendGameMessage("You need level " + level + " Firemaking to light these logs with a bow.");
            return false;
        }
        return true;
    }
}
