package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Prayer;

/**
 * The two Seren curses whose host systems exist in this tree: Superheat Form (curse 29) and
 * Chronicle Attraction (curse 25). Both were allowed by name and refused in {@code usePrayer}
 * before this pass; the refusal is now lifted for exactly these two, and each effect is applied
 * where the native skill already does the corresponding work.
 *
 * <p>Superheat Form (RS3 wiki "Superheat Form", struct 32278, Prayer 91, drain 100 points a
 * minute): "It automatically burns logs for Firemaking experience while Woodcutting, makes
 * smelting ores ... 1 game tick faster, and makes smithing a low or medium heat item act as a
 * medium or high heat item." The three effects are applied by
 * {@code Woodcutting.processNative}, {@code Native950Smelting.start} and
 * {@code Native950SmithingMetals.progressPerStrike} respectively.
 *
 * <p>Chronicle Attraction (RS3 wiki "Chronicle Attraction", struct 29241, Prayer 87, drain 100 a
 * minute): "Instead of absorbing the Chronicle fragment, the prayer now automatically picks up
 * the Chronicle and provides an Enriched Chronicle", with the chat line "Your chronicle
 * attraction curse allows you to try and catch the chronicle as it spawns." It is applied in
 * {@code Native950Divination.spawnChronicle}, whose six-second enhanced window makes an immediate
 * capture yield the enhanced fragment exactly as retail does.
 *
 * <p><b>SKILLS11P2: Light Form (curse 20) and Dark Form (curse 21) are now activatable</b> (RS3 wiki "Light Form",
 * "Dark Form", fetched 29 Sep 2026): Prayer 80 (catalogue requirement), drain 300 points a minute (0.2 s a point, the
 * engine curse table), "like all other Seren prayers and spells it requires completion of The Light Within" (coded,
 * enforced once that quest is native), mutually exclusive through the engine's forms group. Their state is exposed as
 * {@link #lightForm(Player)} / {@link #darkForm(Player)}: Dark Form "doubles the chance of ancient spell effects activating
 * when using abilities" and the Magic skill reads it for the Ancient 10% -> 20% chance; Light Form doubles the Seren
 * aurora effects and the skilling-spell bonuses (Crystallise, Crystal Mask, Prism of Dowsing, Rapid Growth), which Magic
 * reads when it hosts those spells. "With a grace of the elves equipped, Light Form's prayer drain is halved to 150
 * points per minute" is applied by {@link #drainInterval}. Grace also halves Superheat Form and Chronicle Attraction; the saved Dark Facet enchantment removes all three drains while worn. <b>Soul Link</b> and <b>Teamwork Protection</b> still need a second player and stay refused in
 * {@code Prayer.usePrayer}.
 *
 * <p><b>Fortitude is no longer one of them.</b> Round 2 refused it for having "no published
 * magnitudes"; the wiki publishes all of them, and {@link Native950Fortitude} now hosts the two
 * this tree has sinks for (+15% Defence and +3% damage reduction) and states the rest.
 *
 * <p>The three curses that are allowed to activate but still claim no PvM effect are refused by the
 * <b>wiki</b>, not by this engine, and their pages say so in as many words: <b>Leech Run Energy</b>
 * - "This prayer does not work against NPCs and therefore only works in PvP situations to prevent a
 * player from running"; <b>Sap Adrenaline</b> - "This curse does not work on monsters, as they have
 * no adrenaline to drain"; <b>Leech Adrenaline</b> - "it does not work on monsters (even ones that
 * <i>can</i> use abilities, such as Cadarn rangers)". The potions round's persisted run-energy
 * timer and the abilities round's adrenaline bar do not change that: the resource all three move is
 * the target's, and PvP (#30) is not implemented. <b>Smite</b> drains a player's prayer points and
 * is PvP-only for the same reason. Nothing is invented for any of them.
 */
public final class Native950PrayerForms {

    /** Engine curse numbers, as {@code Native950PrayerSlots.CURSES} maps the catalogue rows. */
    public static final int CHRONICLE_ATTRACTION = 25, SUPERHEAT_FORM = 29;
    /** SKILLS11P2 prayer: engine curse numbers of the two Seren forms (catalogue ids 32273 / 32274). */
    public static final int LIGHT_FORM = 20, DARK_FORM = 21;
    /** Grace of the elves (both 950 definitions carry the name, dumps/items.txt 2721). */
    static final int[] GRACE_OF_THE_ELVES = { 44548, 44550 };
    /** "makes smelting ores (including corrupted ore) and making meteorite cannonballs 1 game tick faster". */
    public static final int SMELT_TICKS_SAVED = 1;

    private Native950PrayerForms() { }

    /** True when {@code player} is a native player with {@code curse} active and prayer points left. */
    private static boolean curse(Player player, int curse) {
        if (player == null || !player.isNative950()) return false;
        Prayer prayer = player.getPrayer();
        return prayer != null && prayer.isAncientCurses() && prayer.getPrayerpoints() > 0
                && prayer.hasPrayersOn() && prayer.usingPrayer(1, curse);
    }

    /** Superheat Form burns every log a chop produces instead of handing it over. */
    public static boolean burnsLogs(Player player) { return curse(player, SUPERHEAT_FORM); }

    /** Superheat Form takes one tick off a smelt; never below a single tick. */
    public static int smeltingTicks(Player player, int ticks) {
        return burnsLogs(player) ? Math.max(1, ticks - SMELT_TICKS_SAVED) : ticks;
    }

    /** Superheat Form promotes a low-heat strike to medium and a medium-heat strike to high. */
    public static boolean superheatsSmithing(Player player) { return curse(player, SUPERHEAT_FORM); }

    /** Chronicle Attraction catches an escaping chronicle the moment it spawns. */
    public static boolean attractsChronicles(Player player) { return curse(player, CHRONICLE_ATTRACTION); }

    /** SKILLS11P2 prayer: Dark Form active (Magic: Ancient spell effect chance doubled on abilities). */
    public static boolean darkForm(Player player) { return curse(player, DARK_FORM); }

    /** SKILLS11P2 prayer: Light Form active (Magic: Seren aurora effects and skilling-spell bonuses doubled). */
    public static boolean lightForm(Player player) { return curse(player, LIGHT_FORM); }

    /**
     * SKILLS11P2 prayer: activation gate for the two forms (other curses always pass). Switching one OFF is always
     * allowed; switching one on needs The Light Within once that quest is native (standing quest rule).
     */
    public static boolean formAllowed(Player player, int curse) {
        if (curse != LIGHT_FORM && curse != DARK_FORM) return true;
        if (player == null || player.getPrayer() == null) return false;
        if (player.getPrayer().usingPrayer(1, curse)) return true;
        String gate = Native950HousingPortals.questRefusal(player, "The Light Within");
        if (gate != null) { player.sendMessage(gate); return false; }
        return true;
    }

    /** Grace halves Light Form, Superheat Form and Chronicle Attraction drain while worn. */
    public static int drainInterval(Player player, int book, int curse, int interval) {
        if (!gracePrayer(book,curse) || player == null || player.getEquipment() == null) return interval;
        for (int id : GRACE_OF_THE_ELVES)
            if (player.getEquipment().getItems().containsOne(new com.rs.game.item.Item(id, 1))) return interval * 2;
        return interval;
    }

    private static boolean gracePrayer(int book,int curse) {return book==1&&(curse==LIGHT_FORM||curse==25||curse==29);}
    public static boolean freeDrain(Player player,int book,int curse) {
        if(book==1&&curse==SUPERHEAT_FORM&&Native950SmithingSkills15Core.worn(player))return true; // SKILLS15 smithing: Orthen furnace core - Superheat Form drains no prayer
        return gracePrayer(book,curse)&&Native950GraceOfTheElves.worn(player)!=null&&Native950GraceOfTheElves.imbued(player);
    }

    /** The retail chat line, quoted from the Chronicle Attraction page. */
    public static final String CHRONICLE_MESSAGE =
            "Your chronicle attraction curse allows you to try and catch the chronicle as it spawns.";
}
