package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * SKILLS15 fishing (4 Oct 2026): the RS3-wiki corrections and additions to the ordinary catch, kept out of the dense
 * {@link Native950Fishing.Journey} so each rule cites its page once. Everything here is called from that journey.
 *
 * <ul>
 *   <li><b>Sequences.</b> The spot's own sequence, except where the cache binds a different one to the tool in hand:
 *       sequence 10009 holds the crayfish cage 13431 (the TSV row now names it), 27446 holds the crystal fishing rod
 *       35719, 28292 the augmented crystal rod 36959, 31417 the Tavia's rod model 42281 (CACHE-PROVEN by the held item,
 *       INFERRED as the rod's fishing loop). The full shark outfit plays 26017 (wiki Fishing#Animations: "With a full
 *       shark outfit worn, a fishing animation is used where the player bends down to the water to grab the fish in
 *       their teeth"; INFERRED id, the 910 server's choice) and a skillchompa throw 23793 (INFERRED, 910 choice).
 *       Every one of them carries its own frame sounds (FishSeqScan), so no explicit sound is sent.</li>
 *   <li><b>Chat.</b> "You catch a bass." / "You catch an enormous bass!" (Big bass: 'prompts the message "You catch
 *       an enormous bass!" instead of the usual "You catch a bass."').</li>
 *   <li><b>Big fish</b> (Big bass/swordfish/shark, Mod Ash: "Bass = 1/1000. Swordfish = 1/2500. Shark = 1/5000.").</li>
 *   <li><b>Skillchompas</b> (Skillchompa; Cobalt/Crystal skillchompa): consumed on every attempt, +10% base XP on a
 *       catch, 5% of a catch's XP on a miss, and the Fishing#Buffs highchance multiplier 1.01..1.05.</li>
 *   <li><b>Deep Sea Fishing boosts</b> (Deep Sea Fishing catch rate / additional catch / XP boost, buff structs
 *       39437/39438/39439, CACHE-PROVEN: CS4252 and CS11073 share a varc per struct): x1.1 highchance, a 10% extra
 *       catch, +5% base XP; shown on the native buff bar.</li>
 *   <li><b>Tavia's fishing rod</b>: "On a successful catch, Tavia's fishing rod has a 1/500 chance of granting all three
 *       Deep Sea Fishing boosts ... for 10 minutes ... while also giving a single random buff to all surrounding
 *       players for 2 minutes."</li>
 *   <li><b>Quest gates</b>: one predicate; the ghostly sole spot needs Necromancy! (native, so enforced).</li>
 * </ul>
 */
public final class Native950FishingSkills15 {
    private Native950FishingSkills15() { }

    /** Every random decision in this class; tests pin it. */
    static DoubleSupplier rolls = () -> ThreadLocalRandom.current().nextDouble();

    // ------------------------------------------------------------------ sequences

    static final int SEQ_CRYSTAL = 27446, SEQ_CRYSTAL_AUGMENTED = 28292, SEQ_TAVIA = 31417, SEQ_SHARK_OUTFIT = 26017,
            SEQ_SKILLCHOMPA = 23793;
    static final int CRYSTAL_ROD = 35719, CRYSTAL_ROD_ALT = 35720, CRYSTAL_ROD_AUGMENTED = 36959,
            TAVIA = 42276, TAVIA_AUGMENTED = 42278;

    /** The sequence one attempt shows: tool-bound loops first, then the spot's own (see the class notes). */
    static int animation(Player p, Native950FishingTables.Spot spot) {
        if (p == null || spot == null) return -1;
        if (skillchompa(p) > 0 && Native950FishingTables.pinnedSequence(SEQ_SKILLCHOMPA)) return SEQ_SKILLCHOMPA;
        if (Native950FishingBoosts.sharkSet(p) > 0 && Native950FishingTables.pinnedSequence(SEQ_SHARK_OUTFIT)) return SEQ_SHARK_OUTFIT;
        boolean rod = "ROD".equals(spot.role) || "FLYROD".equals(spot.role) || "BARBROD".equals(spot.role);
        if (rod) {
            int tool = Native950FishingTables.usableTool(p, spot);
            int seq = tool == CRYSTAL_ROD || tool == CRYSTAL_ROD_ALT ? SEQ_CRYSTAL : tool == CRYSTAL_ROD_AUGMENTED ? SEQ_CRYSTAL_AUGMENTED
                    : tool == TAVIA || tool == TAVIA_AUGMENTED ? SEQ_TAVIA : -1;
            if (seq > 0 && Native950FishingTables.pinnedSequence(seq)) return seq;
        }
        return spot.animation;
    }

    // ------------------------------------------------------------------ chat

    /** "You catch a bass." - the wiki's form (Big bass, Big swordfish, Big shark, Spam filter: "You catch a tuna."). */
    static String catchMessage(int itemId) {
        String name = name(itemId);
        // APPROX (wiki silent): plural or mass-noun catches read "some", vowels take "an".
        boolean some = name.endsWith("s") && !name.endsWith("ss") || name.equals("seaweed") || name.equals("frog spawn") || name.equals("swamp weed");
        String article = some ? "some" : "aeiou".indexOf(name.charAt(0)) >= 0 ? "an" : "a";
        return "You catch " + article + " " + name + ".";
    }

    static String name(int itemId) {
        String name;
        try { name = ItemDefinitions.getItemDefinitions(itemId).getName(); } catch (RuntimeException unavailable) { name = null; }
        if (name == null || name.isEmpty() || "null".equals(name)) name = "fish";
        name = name.toLowerCase(Locale.ROOT);
        return name.startsWith("raw ") ? name.substring(4) : name;
    }

    // ------------------------------------------------------------------ big fish

    static final int BASS = 363, SWORDFISH = 371, SHARK = 383, BIG_BASS = 7989, BIG_SWORDFISH = 7991, BIG_SHARK = 7993;

    /** The item actually landed: a big fish replaces the ordinary one at the wiki's rate. */
    static int bigFish(int caughtId, double roll) {
        int big = caughtId == BASS ? BIG_BASS : caughtId == SWORDFISH ? BIG_SWORDFISH : caughtId == SHARK ? BIG_SHARK : -1;
        double chance = caughtId == BASS ? 1 / 1000.0 : caughtId == SWORDFISH ? 1 / 2500.0 : caughtId == SHARK ? 1 / 5000.0 : 0;
        return big > 0 && roll < chance && Native950FishingTables.pinnedItem(big) ? big : caughtId;
    }

    static boolean big(int id) { return id == BIG_BASS || id == BIG_SWORDFISH || id == BIG_SHARK; }

    /** "You catch an enormous bass!" */
    static String bigMessage(int bigId) {
        return "You catch an enormous " + (bigId == BIG_BASS ? "bass" : bigId == BIG_SWORDFISH ? "swordfish" : "shark") + "!";
    }

    // ------------------------------------------------------------------ skillchompas

    /** id, Fishing level to use (param 771 / wiki "They require level N in the relevant skill"), highchance x1000. */
    static final int[][] SKILLCHOMPAS = {{31595, 31, 1010}, {31596, 41, 1020}, {31597, 51, 1030}, {31598, 61, 1040}, {40995, 71, 1050}};

    static int[] chompaRow(int id) { for (int[] row : SKILLCHOMPAS) if (row[0] == id) return row; return null; }

    /**
     * The skillchompa this attempt uses, or -1: "they are automatically used when in backpack, although those that are
     * wielded take priority. If multiple types are in the backpack, the type that is placed first in the backpack" is used.
     */
    static int skillchompa(Player p) {
        if (p == null || p.getEquipment() == null || p.getInventory() == null) return -1;
        int level = p.getSkills().getLevel(Skills.FISHING);
        Item weapon = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if (weapon != null) { int[] row = chompaRow(weapon.getId()); if (row != null && level >= row[1] && Native950FishingTables.pinnedItem(row[0])) return row[0]; }
        for (int slot = 0; slot < 28; slot++) {
            Item held = p.getInventory().getItem(slot);
            int[] row = held == null ? null : chompaRow(held.getId());
            if (row != null && level >= row[1] && Native950FishingTables.pinnedItem(row[0])) return row[0];
        }
        return -1;
    }

    /** highchance multiplier in 1/1000 for the chompa in use, or 0. */
    static int chompaMultiplier(Player p) { int id = skillchompa(p); int[] row = id < 0 ? null : chompaRow(id); return row == null ? 0 : row[2]; }

    /** One chompa is spent on every attempt, wielded stack first ("consumed regardless of whether the action performed was successful"). */
    static boolean spendChompa(Player p, int id) {
        if (id < 0) return false;
        Item weapon = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if (weapon != null && weapon.getId() == id) {
            if (weapon.getAmount() > 1) weapon.setAmount(weapon.getAmount() - 1); else p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
            p.getEquipment().refresh(Equipment.SLOT_WEAPON); p.getAppearence().generateAppearenceData(); Native950BankHooks.observeEquipment(p);
            return true;
        }
        int slot = p.getInventory().items.lookupSlot(id);
        if (slot < 0) return false;
        p.getInventory().deleteItem(slot, new Item(id, 1));
        return true;
    }

    // ------------------------------------------------------------------ Deep Sea Fishing boosts

    /** Buff structs (wiki Infobox Buff id), bar side 0, timer 1, sort 9/50 - read from the cache by Native950BuffBar.driveBoss. */
    static final int BOOST_CATCH_RATE = 39437, BOOST_EXTRA_CATCH = 39438, BOOST_XP = 39439;
    static final int[] BOOSTS = {BOOST_CATCH_RATE, BOOST_EXTRA_CATCH, BOOST_XP};
    /** Feature tag 330 (this skill's reserved range 330-334): the boosts' remaining ticks. */
    static final int TAG = 330;
    private static final Object BOOST_KEY = new Object();
    private static volatile boolean driven;

    /** Remaining ticks per boost, in {@link #BOOSTS} order. */
    static int[] boosts(Player p) {
        Object saved = p == null ? null : p.getTemporaryAttributtes().get(BOOST_KEY);
        if (saved instanceof int[]) return (int[]) saved;
        int[] fresh = decode(p == null ? null : Native950FeatureState.stored(p).get(TAG));
        if (p != null) p.getTemporaryAttributtes().put(BOOST_KEY, fresh);
        return fresh;
    }

    static int[] decode(byte[] data) {
        int[] out = new int[3];
        if (data == null || data.length != 13 || data[0] != 1) return out;
        for (int i = 0; i < 3; i++) {
            int v = ((data[1 + i * 4] & 255) << 24) | ((data[2 + i * 4] & 255) << 16) | ((data[3 + i * 4] & 255) << 8) | (data[4 + i * 4] & 255);
            out[i] = v < 0 || v > 6000 ? 0 : v; // at most 60 minutes; a corrupt value grants nothing
        }
        return out;
    }

    static byte[] encode(int[] remaining) {
        boolean any = false; for (int v : remaining) any |= v > 0;
        if (!any) return null;
        byte[] out = new byte[13]; out[0] = 1;
        for (int i = 0; i < 3; i++) { int v = Math.max(0, remaining[i]); out[1 + i * 4] = (byte) (v >>> 24); out[2 + i * 4] = (byte) (v >>> 16); out[3 + i * 4] = (byte) (v >>> 8); out[4 + i * 4] = (byte) v; }
        return out;
    }

    static void save(Player p) { if (p != null) Native950FeatureState.put(p, TAG, encode(boosts(p))); }

    static boolean active(Player p, int boost) {
        for (int i = 0; i < 3; i++) if (BOOSTS[i] == boost) return boosts(p)[i] > 0;
        return false;
    }

    /**
     * Grants a boost for {@code ticks}. {@code stack}: the boost items' "The duration stacks for multiple uses"; the
     * timed sources (Tavia's rod, events, the bottle) set the longer of the current and the new duration.
     */
    static void grant(Player p, int boost, int ticks, boolean stack) {
        if (p == null || ticks <= 0) return;
        int[] b = boosts(p);
        for (int i = 0; i < 3; i++) if (BOOSTS[i] == boost) b[i] = Math.min(6000, stack ? b[i] + ticks : Math.max(b[i], ticks));
        save(p); publish(p);
    }

    /** Buff bar: the three entries with their countdowns (CS4252 writes clock()+ticks*30 into the struct's varc). */
    static void publish(Player p) {
        if (p == null || !p.isNative950()) return;
        try {
            if (!driven) { for (int s : BOOSTS) Native950BuffBar.driveBoss(s); driven = true; }
            int[] b = boosts(p);
            for (int i = 0; i < 3; i++) if (b[i] > 0) Native950BuffBar.show(p, BOOSTS[i], b[i]); else if (Native950BuffBar.shown(p, BOOSTS[i]) >= 0) Native950BuffBar.clear(p, BOOSTS[i]);
        } catch (RuntimeException headless) { if (Boolean.getBoolean("skills15.fishing.debug")) headless.printStackTrace(); /* no cache bar in a cache-free unit test; the boost itself still applies */ }
    }

    /** One game tick of the boosts (module playerTick). */
    static void tick(Player p) {
        int[] b = boosts(p); boolean changed = false;
        for (int i = 0; i < 3; i++) if (b[i] > 0) { b[i]--; if (b[i] == 0) { changed = true; try { Native950BuffBar.clear(p, BOOSTS[i]); } catch (RuntimeException ignored) { } } }
        if (changed) save(p);
    }

    /** Extra base XP percent from the Deep Sea Fishing XP boost ("Increases base Fishing experience gained by 5%"). */
    static double baseXpFactor(Player p, boolean chompa) {
        return (active(p, BOOST_XP) ? 1.05 : 1.0) * (chompa ? 1.10 : 1.0);
    }

    /** highchance multipliers in 1/1000 from this class: skillchompa, DSF catch rate, the swift sailfish spot. */
    static int[] multipliers(Player p, Native950FishingTables.Spot spot) {
        int chompa = chompaMultiplier(p);
        int[] out = new int[3]; int n = 0;
        if (chompa > 0) out[n++] = chompa;
        if (active(p, BOOST_CATCH_RATE)) out[n++] = 1100; // Fishing#Buffs: "Deep Sea Fishing hub catch chance boost ... 1.1"
        // Swift/calm sailfish: "an additional 5% higher catch rate"; calm "similar catch rate as Swift sailfish".
        // APPROX (wiki silent on the form): applied as a x1.05 highchance multiplier like every other catch-rate buff.
        if (spot != null && (spot.npcId == 25222 || spot.npcId == 25247)) out[n++] = 1050;
        return java.util.Arrays.copyOf(out, n);
    }

    /** "Grants a 10% chance to catch an additional fish when Fishing". */
    static boolean extraCatch(Player p, double roll) { return active(p, BOOST_EXTRA_CATCH) && roll < 0.10; }

    // ------------------------------------------------------------------ Tavia's fishing rod

    static final String TAVIA_SELF = "The fin of Arkaneo shines, tugging hard at the water resulting in a splash that grants all deep sea boosts!";
    static final String TAVIA_NEARBY = "You're hit by a nearby splash and gain a deep sea boost for the next 2 minutes.";

    static boolean taviaEquipped(Player p) {
        Item weapon = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        return weapon != null && (weapon.getId() == TAVIA || weapon.getId() == TAVIA_AUGMENTED);
    }

    /** "1/500 on successful catch"; all three for 10 minutes to the user, one random for 2 minutes to everyone nearby. */
    static boolean taviaProc(Player p, double roll) {
        if (!taviaEquipped(p) || roll >= 1 / 500.0) return false;
        for (int boost : BOOSTS) grant(p, boost, 1000, false);
        p.sendMessage(TAVIA_SELF);
        for (Player other : World.getPlayers()) {
            if (other == null || other == p || !other.isNative950() || !other.isActive() || other.hasFinished() || other.getRealChannel() == null || !other.getRealChannel().isActive() || !other.withinDistance(p, 15)) continue;
            grant(other, BOOSTS[(int) Math.min(2, rolls.getAsDouble() * 3)], 200, false);
            other.sendMessage(TAVIA_NEARBY);
        }
        return true;
    }

    // ------------------------------------------------------------------ journey hooks

    /** The one refusal predicate the journey asks before bait: quest gates, then the hub's own rules. */
    static String refusal(Player p, Native950FishingTables.Spot spot) {
        String quest = questRefusal(p, spot);
        return quest != null ? quest : Native950FishingDeepSea.refusal(p, spot);
    }

    /**
     * After every attempt (caught or not): the skillchompa is spent and a miss pays 5% of a catch ("grant experience
     * equivalent to 5% of having successfully completed an action each time an action is attempted unsuccessfully");
     * then the hub's per-attempt rules. True stops the action.
     */
    static boolean afterAttempt(Player p, Native950FishingTables.Spot spot, int chompa, Native950FishingTables.Catch firstTry, boolean caught) {
        if (chompa > 0 && spendChompa(p, chompa) && !caught && firstTry != null && firstTry.xp > 0)
            p.getSkills().addXp(Skills.FISHING, firstTry.xp * 0.05);
        return Native950FishingDeepSea.afterAttempt(p, spot, caught);
    }

    // ------------------------------------------------------------------ quest gates

    static final int NECROMANCY_QUEST = 332, GHOSTLY_SOLE_SPOT = 30285;

    /**
     * The one quest predicate per spot (brief: non-native quests stay ungated, native quests are enforced). The ghostly
     * sole spot: "requirements = [[Necromancy!]]" (Ghostly sole spot location table); Necromancy! is native.
     */
    static String questRefusal(Player p, Native950FishingTables.Spot spot) {
        if (spot == null || spot.npcId != GHOSTLY_SOLE_SPOT) return null;
        // The quest module's own predicate: completed natively, or a Necromancy veteran (Native950QNecromancy.unlocked).
        Native950QNecromancy necromancy = Native950QNecromancy.module();
        if (necromancy == null || necromancy.unlocked(p)) return null;
        return "You need to complete Necromancy! to fish here."; // APPROX (wiki silent on the refusal line)
    }
}
