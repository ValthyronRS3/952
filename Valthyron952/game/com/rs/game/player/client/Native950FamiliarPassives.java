package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.*;

/**
 * SKILLS11 summoning: passive familiar effects while summoned, from the "Boost" and "Other ability" columns of
 * [[Summoning familiars]] and each familiar page. One central table queried by the skill code through marked hooks.
 *
 * <p>Already applied elsewhere (not duplicated here; listed in {@link #ROWS} for the audit test only): beaver +2 invisible
 * Woodcutting ({@code Native950WoodcuttingBoosts}), granite crab / ibis / granite lobster Fishing levels and catch rates
 * ({@code Native950FishingBoosts}), magpie +3% Thieving ({@code Native950ThievingBoosts}), giant ent / wolpertinger
 * harvest yields ({@code Native950FarmingBoosts}), pyrelord / forge regent tinderbox and +10 XP per log and reborn
 * phoenix double burn ({@code Native950FiremakingCatalog/Boosts}), bunyip 2% heal ({@code Native950Familiars}).
 */
public final class Native950FamiliarPassives {
    private Native950FamiliarPassives() { }

    public enum Kind { INVISIBLE_LEVEL, MINING_DAMAGE, PRAYER_DRAIN_PERCENT, HEAL_LP_PER_15S, TELEPORT_BELOW_10_PERCENT }

    /** One passive: pouch, kind, skill (or -1), amount, whether this class applies it, and the wiki wording. */
    public static final class Row {
        public final int pouch, skill, amount; public final Kind kind; public final boolean appliedHere; public final String wiki;
        Row(int pouch, Kind kind, int skill, int amount, boolean appliedHere, String wiki) {
            this.pouch = pouch; this.kind = kind; this.skill = skill; this.amount = amount; this.appliedHere = appliedHere; this.wiki = wiki;
        }
    }

    public static final List<Row> ROWS = rows();
    private static List<Row> rows() {
        List<Row> r = new ArrayList<Row>();
        // ---- invisible Hunter levels (applied here: Native950Hunter / Native950HunterTraps catch chance) ----
        r.add(new Row(12810, Kind.INVISIBLE_LEVEL, Skills.HUNTER, 5, true, "Spirit graahk: +5 Hunter"));
        r.add(new Row(12812, Kind.INVISIBLE_LEVEL, Skills.HUNTER, 5, true, "Spirit kyatt: +5 Hunter"));
        r.add(new Row(12784, Kind.INVISIBLE_LEVEL, Skills.HUNTER, 5, true, "Spirit larupia: +5 Hunter"));
        r.add(new Row(12057, Kind.INVISIBLE_LEVEL, Skills.HUNTER, 7, true, "Arctic bear: +7 Hunter"));
        r.add(new Row(12089, Kind.INVISIBLE_LEVEL, Skills.HUNTER, 5, true, "Wolpertinger: +5 Hunter"));
        // ---- Mining damage per swing (applied here: Native950MiningBoosts.swingDamage) ----
        r.add(new Row(12049, Kind.MINING_DAMAGE, Skills.MINING, 1, true, "Desert wyrm: +1 Mining damage"));
        r.add(new Row(12818, Kind.MINING_DAMAGE, Skills.MINING, 3, true, "Void ravager: +3 Mining damage +1 Mining level"));
        r.add(new Row(12792, Kind.MINING_DAMAGE, Skills.MINING, 7, true, "Obsidian golem: +7 Mining damage"));
        r.add(new Row(12788, Kind.MINING_DAMAGE, Skills.MINING, 10, true, "Lava titan: +10 Mining damage +10 Firemaking"));
        // The Mining level enters the damage formula once (Mining#Damage: Mining + floor(Strength/10) + roll ...).
        r.add(new Row(12818, Kind.INVISIBLE_LEVEL, Skills.MINING, 1, true, "Void ravager: +1 Mining level"));
        // ---- other passives applied here ----
        r.add(new Row(52825, Kind.PRAYER_DRAIN_PERCENT, Skills.PRAYER, 50, true, "Holy scarab: Slows Prayer drain by 50%"));
        r.add(new Row(12780, Kind.HEAL_LP_PER_15S, Skills.HITPOINTS, 10, true, "Void spinner: Heals 10 life points of player every 15 seconds"));
        r.add(new Row(12814, Kind.TELEPORT_BELOW_10_PERCENT, Skills.HITPOINTS, 10, true, "Void shifter: Teleports player to Void Knight outpost if player's life points drop below 10%"));
        // ---- invisible levels with no consumer in this port (Firemaking lighting never rolls a success chance) ----
        r.add(new Row(12816, Kind.INVISIBLE_LEVEL, Skills.FIREMAKING, 3, false, "Pyrelord: +3 Firemaking"));
        r.add(new Row(12782, Kind.INVISIBLE_LEVEL, Skills.FIREMAKING, 4, false, "Forge regent: +4 Firemaking"));
        r.add(new Row(14623, Kind.INVISIBLE_LEVEL, Skills.FIREMAKING, 6, false, "Phoenix: +6 Firemaking"));
        r.add(new Row(12788, Kind.INVISIBLE_LEVEL, Skills.FIREMAKING, 10, false, "Lava titan: +10 Firemaking"));
        r.add(new Row(34852, Kind.INVISIBLE_LEVEL, Skills.FIREMAKING, 12, false, "Reborn phoenix: +12 Firemaking"));
                r.add(new Row(12043, Kind.INVISIBLE_LEVEL, Skills.FARMING, 1, false, "Dreadfowl: +1 Farming"));
        // ---- applied by the owning skill classes (kept for the audit) ----
        r.add(new Row(12021, Kind.INVISIBLE_LEVEL, Skills.WOODCUTTING, 2, false, "Beaver: +2 Woodcutting (Native950WoodcuttingBoosts)"));
        r.add(new Row(12009, Kind.INVISIBLE_LEVEL, Skills.FISHING, 1, false, "Granite crab: +1 Fishing +1% success (Native950FishingBoosts)"));
        r.add(new Row(12531, Kind.INVISIBLE_LEVEL, Skills.FISHING, 3, false, "Ibis: +3 Fishing +2% catch rate (Native950FishingBoosts)"));
        r.add(new Row(12069, Kind.INVISIBLE_LEVEL, Skills.FISHING, 4, false, "Granite lobster: +4 Fishing +3% success (Native950FishingBoosts)"));
        return Collections.unmodifiableList(r);
    }

    static int activePouch(Player p) {
        if (p == null || !p.isNative950()) return 0;
        Native950Familiars.Profile f = Native950Familiars.active(p);
        return f == null || Native950Familiars.activeNpc(p) == null ? 0 : f.pouchId;
    }
    private static int sum(Player p, Kind kind, int skill) {
        int pouch = activePouch(p), total = 0;
        if (pouch == 0) return 0;
        for (Row row : ROWS) if (row.appliedHere && row.pouch == pouch && row.kind == kind && row.skill == skill) total += row.amount;
        return total;
    }

    /** Invisible levels this class applies (Hunter); they count toward success chances, never toward requirements. */
    public static int invisibleLevels(Player p, int skill) {
        int levels = sum(p, Kind.INVISIBLE_LEVEL, skill);
        return Native950LeagueRelics.divineDruid(p) ? levels * 3 : levels;
    }
    /** Extra Mining damage per swing from the summoned familiar. */
    public static int miningDamage(Player p) {
        int extra = sum(p, Kind.MINING_DAMAGE, Skills.MINING);
        if (Native950LeagueRelics.divineDruid(p)) extra *= 3;
        return extra + invisibleLevels(p, Skills.MINING);
    }
    /**
     * Prayer drain interval with the holy scarab: "Slows Prayer drain by 50%" ([[Holy scarab]]) - half the drain means
     * twice the interval between drained points.
     */
    public static int prayerDrainInterval(Player p, int interval) {
        int slow = sum(p, Kind.PRAYER_DRAIN_PERCENT, Skills.PRAYER);
        return slow <= 0 || slow >= 100 ? interval : (int) Math.min(Integer.MAX_VALUE, (long) interval * 100 / (100 - slow));
    }

    /** Heal cadence: 15 seconds = 25 ticks, the same clock the bunyip uses. */
    static final int HEAL_TICKS = 25;
    private static final Object KEY = new Object();
    static final class State { int heal; boolean shifted; }
    private static State state(Player p) {
        Object found = p.getTemporaryAttributtes().get(KEY);
        if (found instanceof State) return (State) found;
        State made = new State(); p.getTemporaryAttributtes().put(KEY, made); return made;
    }

    /** One tick while the familiar is out and following (called from Native950Familiars.tick). */
    static void tick(Player p, Native950Familiars.Profile f) {
        if (p == null || f == null) return;
        State s = state(p);
        for (Row row : ROWS) {
            if (!row.appliedHere || row.pouch != f.pouchId) continue;
            if (row.kind == Kind.HEAL_LP_PER_15S) {
                if (++s.heal >= HEAL_TICKS) { s.heal = 0; if (p.getHitpoints() < p.getMaxHitpoints()) p.heal(Math.max(1, row.amount / 10)); }
            } else if (row.kind == Kind.TELEPORT_BELOW_10_PERCENT) {
                boolean low = !p.isDead() && p.getHitpoints() > 0 && p.getHitpoints() * 100 < p.getMaxHitpoints() * row.amount;
                if (low && !s.shifted && Native950MagicTeleports.refusal(p) == null) {
                    s.shifted = Native950DndTeleport.start(p, new WorldTile(Native950FamiliarSpecialMoves.CallToArms.OUTPOST));
                    if (s.shifted) p.sendMessage("Your void shifter teleports you to safety.");
                } else if (!low) s.shifted = false;
            }
        }
    }
    static void reset(Player p) { if (p != null) p.getTemporaryAttributtes().remove(KEY); }
}
