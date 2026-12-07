package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.ByteBuffer;

/**
 * SKILLS15 runecrafting: the runic attuner (item 57519, 80 Runecrafting skilling off-hand) and its Runic Attunement passive.
 *
 * RS3 wiki "Runic attuner" (Effects + trip table) and "Transcript:Runic attuner" (the in-game tooltip and messages):
 * <ul>
 *   <li>"While crafting runes, it will attune to a random runecrafting altar the player has the requirements to craft at, except
 *       for the Ourania Runecrafting Altar and altars in the Necromantic Rune Temple." "The off-hand is initially attuned to the
 *       air altar and has no energy absorbed."</li>
 *   <li>Tooltip: "Runecrafting at the attuned altar grants +50% Runecrafting XP and causes the attuner to absorb energy:
 *       Every 1 energy: Increases chance to attune to higher level altars ... Every 5 energy: +50% runes crafted. Every 7 energy:
 *       Attunes itself to all altars. Every 10 energy: Can teleport to an attuned altar. Every 25 energy: Guarantee 1-4 magical
 *       thread. Every 50 energy: Runecrafting XP bonus increases from +50% to +2,200% and absorbed energy is released."</li>
 *   <li>Trip table: the bonus of energy N applies to the craft that absorbs it (trip 5 = buff 4 -> 50% extra runes; trip 8 =
 *       buff 7 -> free choice, i.e. the craft that absorbs the 7th energy leaves the attuner on all altars); "Only one teleport
 *       charge can be stored at a time"; 50 resets to 0.</li>
 *   <li>29 Sep 2025: "now works for Armadyl runes and combo runes if attuned to the air altar / one of the elemental altars".
 *       "Other activities such as using protean or unstable essence, imbuing weapons, or charging the soul altar do not affect
 *       the attunement."</li>
 *   <li>XP stacks additively ("stacking additively with other experience boosts", Runic Attunement (status)): the bonus is
 *       added to the Savvy runecrafting multiplier.</li>
 * </ul>
 * Client state is the cache's own: varbit 55991 = the dbtable 293 "runecrafting_altars" row key of the attunement (Air 0,
 * Mind 1, Water 3, Earth 4, Fire 5, Body 6, Cosmic 8, Chaos 9, Astral 10, Nature 12, Law 13, Death 15, Blood 16, Soul 17,
 * Time 18, All altars 19), 55992 = absorbed energy, 55993 = teleport charged (all varp 11831); the item tooltip (script 19132)
 * and the buff tooltip (script 11088, "Absorbed energy: ... Current attunement: ...") read them; buff struct 50212 "Runic
 * attuner - Attunement" is the bar entry. CACHE-PROVEN (tools/skills15/RcDbScan, RcAbyssProbe, cs2scan 19131/19132/11088).
 *
 * APPROX (wiki silent): the reroll weight of altar i (sorted by level, index 0..n-1) is 50 + energy * i - uniform at 0 energy,
 * rising linearly towards the higher altars ("linearly boosts the chance to attune to higher-level altars with every charge");
 * one craft action (a click on the altar) absorbs at most one energy, exalted essence included.
 * Saved in feature tag {@value #TAG}: version, attunement, energy, charged, abyss-guide-pending.
 */
final class Native950RunecraftingSkills15Attuner {
    private Native950RunecraftingSkills15Attuner() { }

    static final int ITEM = 57519, LEVEL = 80, TAG = 380, VERSION = 1;
    static final int VARBIT_ATTUNEMENT = 55991, VARBIT_ENERGY = 55992, VARBIT_CHARGED = 55993, BUFF = 50212;
    static final int ALL = 19, MAX_ENERGY = 50;
    static final double XP_BONUS = 0.5, OVERLOAD_BONUS = 22.0;

    /** The attunable altars, by level: {dbtable 293 key, level, rune}. */
    static final int[][] ALTARS = {
        {0, 1, 556}, {1, 1, 558}, {3, 5, 555}, {4, 9, 557}, {5, 14, 554}, {6, 20, 559}, {8, 27, 564}, {9, 35, 562},
        {10, 40, 9075}, {12, 44, 561}, {13, 54, 563}, {15, 65, 560}, {16, 77, 565}, {17, 90, 566}, {18, 100, 58450}};

    static String name(int key) {
        switch (key) {
            case 0: return "Air"; case 1: return "Mind"; case 3: return "Water"; case 4: return "Earth"; case 5: return "Fire";
            case 6: return "Body"; case 8: return "Cosmic"; case 9: return "Chaos"; case 10: return "Astral"; case 12: return "Nature";
            case 13: return "Law"; case 15: return "Death"; case 16: return "Blood"; case 17: return "Soul"; case 18: return "Time";
            default: return "Air";
        }
    }

    /** The dbtable key for an Abyss rift (Native950RunecraftingAbyss.Rift enum name), or -1. */
    static int keyForRiftName(String rift) {
        for (int[] row : ALTARS) if (name(row[0]).equalsIgnoreCase(rift)) return row[0];
        return -1;
    }

    /** The dbtable key of the altar that crafts this rune (Armadyl -> air), or -1 for Ourania/necrotic/unknown. */
    static int keyForRune(int rune) {
        if (rune == 21773) return 0;
        for (int[] row : ALTARS) if (row[2] == rune) return row[0];
        return -1;
    }

    // ------------------------------------------------------------------ state

    static final class State {
        int attunement, energy; boolean charged, abyssGuide;
        State(int attunement, int energy, boolean charged, boolean abyssGuide) {
            this.attunement = attunement; this.energy = energy; this.charged = charged; this.abyssGuide = abyssGuide;
        }
    }

    static boolean validKey(int key) {
        if (key == ALL) return true;
        for (int[] row : ALTARS) if (row[0] == key) return true;
        return false;
    }

    static State read(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (raw == null || raw.length != 5 || raw[0] != VERSION) return new State(0, 0, false, true);
        int key = raw[1], energy = raw[2];
        if (!validKey(key) || energy < 0 || energy >= MAX_ENERGY || (raw[3] & ~1) != 0 || (raw[4] & ~1) != 0) return new State(0, 0, false, true);
        return new State(key, energy, raw[3] == 1, raw[4] == 1);
    }

    static void write(Player p, State s) {
        Native950FeatureState.put(p, TAG, ByteBuffer.allocate(5).put((byte) VERSION).put((byte) s.attunement).put((byte) s.energy)
            .put((byte) (s.charged ? 1 : 0)).put((byte) (s.abyssGuide ? 1 : 0)).array());
        publish(p, s);
    }

    static boolean worn(Player p) {
        if (p == null) return false;
        Item shield = p.getEquipment().getItem(Equipment.SLOT_SHIELD);
        return shield != null && shield.getId() == ITEM && p.getSkills().getLevelForXp(Skills.RUNECRAFTING) >= LEVEL;
    }

    private static final Object SHOWN = new Object();

    /** Sends the three varbits and the buff entry (shown only while the attuner is worn). */
    static void publish(Player p, State s) {
        if (p == null || !p.isNative950()) return;
        Native950RunecraftingSkills15.varbit(p, VARBIT_ATTUNEMENT, s.attunement);
        Native950RunecraftingSkills15.varbit(p, VARBIT_ENERGY, s.energy);
        Native950RunecraftingSkills15.varbit(p, VARBIT_CHARGED, s.charged ? 1 : 0);
        boolean wear = worn(p);
        if (wear) Native950BuffBar.show(p, BUFF, 0); else Native950BuffBar.clear(p, BUFF);
        p.getTemporaryAttributtes().put(SHOWN, wear);
    }

    /** Per-tick: keep the buff entry in step with wearing the attuner (Native950Runespan.tick runs this). */
    static void tick(Player p) {
        if (p == null || !p.isNative950()) return;
        boolean wear = worn(p);
        Object shown = p.getTemporaryAttributtes().get(SHOWN);
        if (shown instanceof Boolean && (Boolean) shown == wear) return;
        if (!wear && shown == null) { p.getTemporaryAttributtes().put(SHOWN, Boolean.FALSE); return; }
        publish(p, read(p));
    }

    // ------------------------------------------------------------------ crafting

    /** What one craft at an altar earns from the attuner; {@link #completed} applies it after the exchange. */
    static final class Plan {
        final boolean active; final int key; final int energyAfter; final double xpBonus, runeFactor; final int threads;
        Plan(boolean active, int key, int energyAfter, double xpBonus, double runeFactor, int threads) {
            this.active = active; this.key = key; this.energyAfter = energyAfter; this.xpBonus = xpBonus; this.runeFactor = runeFactor; this.threads = threads;
        }
        int runes(int amount, Native950BossRandom random) {
            if (!active || runeFactor == 1.0 || amount <= 0) return amount;
            double scaled = amount * runeFactor; int whole = (int) scaled;
            return whole + (random.chance(scaled - whole) ? 1 : 0);
        }
    }
    static final Plan NONE = new Plan(false, -1, 0, 0, 1.0, 0);

    /** The plan for crafting at the altar with this dbtable key (-1 = not attunable). */
    static Plan plan(Player p, int key, Native950BossRandom random) {
        if (key < 0 || !worn(p)) return NONE;
        State s = read(p);
        if (s.attunement != ALL && s.attunement != key) return NONE;
        int after = s.energy + 1;
        double xp = after >= MAX_ENERGY ? OVERLOAD_BONUS : XP_BONUS;
        double runes = after % 5 == 0 ? 1.5 : 1.0;
        int threads = after % 25 == 0 ? random.between(1, 4) : 0;
        return new Plan(true, key, after, xp, runes, threads);
    }

    /** Absorbs the energy, rerolls the attunement and pays the thread/teleport rewards. */
    static void completed(Player p, Plan plan, Native950BossRandom random) {
        if (plan == null || !plan.active) return;
        State s = read(p);
        boolean overload = plan.energyAfter >= MAX_ENERGY;
        int stored = overload ? 0 : plan.energyAfter;
        if (plan.threads > 0) {
            if (!Native950Skilling.giveItem(p, Native950RunecraftingProgress.MAGICAL_THREAD, plan.threads))
                World.addGroundItem(new Item(Native950RunecraftingProgress.MAGICAL_THREAD, plan.threads), new WorldTile(p), p, true, 60);
            p.sendMessage("Your Runic Attuner allows you to find additional magical thread.");
        }
        if (plan.energyAfter % 10 == 0) { s.charged = true; p.sendMessage("Your Runic Attuner's teleport is recharged."); }
        if (overload) p.sendMessage("Your Runic Attuner overloads! Discharging its accumulated energy, granting you signifcantly increased runecrafting xp.");
        int previous = s.attunement;
        s.energy = stored; s.abyssGuide = true;
        if (stored > 0 && stored % 7 == 0) {
            s.attunement = ALL;
            String text = "Your Runic Attuner attunes itself to all altars, excluding Necromancy altars, allowing you to choose your preferred one.";
            p.sendMessage("<col=00ff00>" + text + "</col>"); Native950GatheringPopups.centre(p, "<col=00ff00>" + text + "</col>");
        } else {
            s.attunement = reroll(p, stored, random);
            String text = s.attunement == previous && previous != ALL
                ? "Your Runic Attuner remains attuned to the " + name(s.attunement) + " altar."
                : "Your Runic Attuner attunes itself to the " + name(s.attunement) + " altar.";
            p.sendMessage("<col=00ff00>" + text + "</col>"); Native950GatheringPopups.centre(p, "<col=00ff00>" + text + "</col>");
        }
        write(p, s);
    }

    /** APPROX weighted reroll over the altars the player can craft at (level only; quests stay ungated here). */
    static int reroll(Player p, int energy, Native950BossRandom random) {
        int level = p.getSkills().getLevelForXp(Skills.RUNECRAFTING);
        int n = 0; for (int[] row : ALTARS) if (row[1] <= level) n++;
        if (n == 0) return 0;
        double[] weights = new double[n]; int k = 0;
        for (int[] row : ALTARS) if (row[1] <= level) { weights[k] = 50 + (double) energy * k; k++; }
        double total = 0; for (double w : weights) total += w;
        double target = random.unit() * total, cumulative = 0;
        k = 0;
        for (int[] row : ALTARS) {
            if (row[1] > level) continue;
            cumulative += weights[k++];
            if (target < cumulative) return row[0];
        }
        return ALTARS[n - 1][0];
    }

    // ------------------------------------------------------------------ teleport

    static WorldTile destination(int key) {
        switch (key) {
            case 10: return new WorldTile(2156, 3863, 0);  // walk-in astral altar (Native950RunecraftingTeleports "astral")
            case 18: return new WorldTile(3614, 4904, 0);  // time altar (Native950RunecraftingTeleports "time")
            default:
                for (Native950RunecraftingTravel.Gateway g : Native950RunecraftingTravel.Gateway.values())
                    if (g.name().equalsIgnoreCase(name(key))) return g.inside();
                return null;
        }
    }

    /** The attuner's Teleport option (backpack or worn). */
    static boolean teleport(Player p) {
        if (p == null || !p.isNative950()) return false;
        State s = read(p);
        if (!s.charged) {
            String text = "Your attuner must absorb more runecrafting energy before it can be used to teleport.";
            p.sendMessage("<col=eb2f2f>" + text + "</col>"); Native950GatheringPopups.centre(p, text, true); return true;
        }
        if (s.attunement == ALL) {
            String text = "You cannot teleport to this altar.";
            p.sendMessage("<col=eb2f2f>" + text + "</col>"); Native950GatheringPopups.centre(p, text, true); return true;
        }
        WorldTile to = destination(s.attunement);
        if (to == null || !Native950RunecraftingSkills15Travel.teleport(p, to)) return true;
        s.charged = false; write(p, s);
        Native950RunecraftingProgress.enteredViaAbyss(p, false);
        return true;
    }

    static boolean handlesItem(int itemId, String option) {
        return itemId == ITEM && "Teleport".equalsIgnoreCase(option);
    }
}
