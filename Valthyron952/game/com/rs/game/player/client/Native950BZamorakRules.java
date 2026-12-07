package com.rs.game.player.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * BOSSES10 zamorak: the pure rules of Zamorak, Lord of Chaos (no world state), so JUnit can pin every formula.
 * Every number comes from {@code R/bosses/zamorak/attacks.tsv} ({@code const:} rows, each with its wiki citation or an
 * APPROXIMATED flag) or {@code rewards.tsv} / {@code loot.tsv}.
 *
 * <p>Wiki sources: {@code Module:Zamorak LP} rev 36749778 (life points), {@code The Zamorakian Undercity/Strategies}
 * rev 37163315 (rotation, timing, pads, enrage table), {@code Zamorak, Lord of Chaos} rev 37188711 (rewards, bad luck
 * mitigation), {@code Choking} rev 36476161.
 */
final class Native950BZamorakRules {
    static final String KEY = "zamorak";

    /** Encounter modes (wiki "Zamorak, Lord of Chaos" infobox versions: Normal mode, Story mode, Hard mode). */
    enum Mode { NORMAL, STORY, HARD }

    /** The five special attacks in the wiki's fixed cyclic order ("Attack rotation"). */
    enum Special { FLAMES, TOMB, CAGE, DECIMATE, DESTRUCTION }

    /** Availability by phase 1..6 (Strategies "Attack rotation" table, F T C B D columns). */
    private static final boolean[][] AVAILABLE = {
        {true, true, false, false, true},   // 1: Flames, Tomb, -, -, Destruction
        {true, true, true, false, false},   // 2: Flames, Tomb, Cage
        {false, true, true, true, false},   // 3: Tomb, Cage, Chaos Blast (Decimate)
        {false, false, true, true, true},   // 4: Cage, Chaos Blast, Destruction
        {true, false, false, true, true},   // 5: Flames, Chaos Blast, Destruction
        {true, true, false, false, true},   // 6: Flames, Tomb, Destruction
    };

    private Native950BZamorakRules() { }

    static Native950BossAttacks table() { return Native950BossAttacks.load(KEY); }
    static int c(String name) { return table().constant(name); }

    // ------------------------------------------------------------------ life points (Module:Zamorak LP)

    /** {@code floor(teamsize*min(300000+750*enrage, 1600000))}; story mode 150,000 per player. */
    static int phaseOneLp(Mode mode, int enrage, int team) {
        checkTeam(team);
        if (mode == Mode.STORY) return c("storyLp") * team;
        long perPlayer = Math.min((long) c("lpBase") + (long) c("lpPerEnrage") * Math.max(0, enrage), c("lpCapPerPlayer"));
        return (int) Math.min(Integer.MAX_VALUE, perPlayer * team);
    }

    /** The actual-health floor of phase 1..6 (84/68/52/36/20 % of phase one; phase 6 ends at 0). */
    static int phaseFloor(int phaseOneLp, int phase) {
        if (phase < 1 || phase > 6) throw new IllegalArgumentException("phase 1..6: " + phase);
        if (phase == 6) return 0;
        return (int) ((long) phaseOneLp * c("phase" + (phase + 1) + "Percent") / 100L);
    }

    /** The life points phase {@code phase} starts at (phase 1 = the full pool). */
    static int phaseStart(int phaseOneLp, int phase) {
        if (phase == 1) return phaseOneLp;
        return phaseFloor(phaseOneLp, phase - 1);
    }

    /** {@code floor(teamsize*(75000+min(enrage,750)*100))}. */
    static int greyLp(int enrage, int team) {
        checkTeam(team);
        return (int) ((long) team * (c("greyBase") + (long) Math.min(Math.max(0, enrage), c("greyEnrageCap")) * c("greyPerEnrage")));
    }

    /** {@code floor(33000+enrage*13.2)}. */
    static int witchLp(int enrage) { return (int) (c("witchBase") + (long) Math.max(0, enrage) * c("witchPerEnrageTenths") / 10L); }

    /** {@code min(floor(15000+37.5*enrage),70000)}. */
    static int demonLp(int enrage) {
        return (int) Math.min((long) c("demonCap"), c("demonBase") + (long) Math.max(0, enrage) * c("demonPerEnrageTenths") / 10L);
    }

    /** {@code floor(1000*teamsize*(100+(min(enrage,1000)-100)/6))}; -1 below 100 % (no phase 7). */
    static int phaseSevenLp(int enrage, int team) {
        checkTeam(team);
        if (enrage < c("enragePhase7")) return -1;
        double lp = (double) c("phase7Unit") * team * (c("phase7Base") + (Math.min(enrage, c("phase7EnrageCap")) - c("phase7Base")) / (double) c("phase7Divisor"));
        return (int) Math.floor(lp);
    }

    /** Pre-fight channellers: 7,500 in solo, +7,500 per extra player; not scaled by enrage. */
    static int channellerLp(int team) { checkTeam(team); return c("channellerLp") * team; }

    /** Phase-7 rune life points: 12,500 solo, 25,000 group. */
    static int runeLp(int team) { return team <= 1 ? c("phase7RuneSolo") : c("phase7RuneGroup"); }

    /** Life points a disrupted rune revives with (+step per disruption, capped at 30,000 from 3,500 % enrage). */
    static int runeReviveLp(int team, int disruptions, int enrage) {
        long lp = (long) runeLp(team) + (long) c("phase7RuneReviveStep") * Math.max(0, disruptions);
        if (enrage >= c("enrageRuneReviveCap")) lp = Math.min(lp, c("phase7RuneReviveCap"));
        return (int) Math.min(Integer.MAX_VALUE, lp);
    }

    /** Damage multiplier of Zamorak's (and his adds') attacks for an enrage (APX-zamorak-18); story mode deals 10 %. */
    static double damageScale(Mode mode, int enrage) {
        if (mode == Mode.STORY) return c("storyDamagePercent") / 100.0;
        return 1.0 + Math.max(0, enrage) / 100.0 * c("enrageDamagePercentPer100") / 100.0;
    }

    // ------------------------------------------------------------------ special rotation (Strategies)

    static boolean available(int phase, Special s) {
        if (phase < 1 || phase > 6) return false;
        return AVAILABLE[phase - 1][s.ordinal()];
    }

    /** The next special after {@code last} (null = none used yet) in the wiki's cyclic order, skipping unavailable ones. */
    static Special next(Special last, int phase) {
        int start = last == null ? 0 : last.ordinal() + 1;
        for (int i = 0; i < 5; i++) {
            Special s = Special.values()[(start + i) % 5];
            if (available(phase, s)) return s;
        }
        throw new IllegalStateException("No special available in phase " + phase);
    }

    /** Autos before the first red-bar special: 5 in phase 1; 5 minus the autos done since the last special when the green bar turned grey (1..5) later. */
    static int firstRedSpecialAfter(int phase, int autosSinceSpecialAtGrey) {
        if (phase <= 1) return c("redFirstSpecialPhase1");
        return Math.max(1, Math.min(c("redFirstSpecialPhase1"), c("redFirstSpecialPhase1") - Math.max(0, autosSinceSpecialAtGrey)));
    }

    // ------------------------------------------------------------------ pads, hexes, edicts (calculator: stacks = j-i+1)

    /**
     * Stacks of the pad activated in phase {@code activatedPhase} during phase {@code phase} (0 = not active).
     * BOSSAUTH zamorak: phase 7 reverses them - Undercity/Strategies rev 37163315 "Phase 7": "Channeling the power of the
     * corrupted runes, the order in which they were activated becomes reversed."; Module:Rune pads calculator rev 36010899
     * ("each entry is a phase (1-7)"): {@code pad[j] = j-i+1} for phases 1-6 and {@code pad[7] = i}, the pad's activation
     * index - the first rune charged has one stack in phase 7, the sixth has six.
     */
    static int stacks(int activatedPhase, int phase) {
        if (activatedPhase < 1 || phase < activatedPhase) return 0;
        if (phase >= 7) return activatedPhase;
        return phase - activatedPhase + 1;
    }

    /** Choking tick damage range for {@code stacks}: minimum 300 + 45 per stack, maximum 110 % of the minimum. */
    static int[] chokingRange(int stacks) {
        int min = c("chokingMinimum") + c("chokingPerStack") * Math.max(0, stacks);
        return new int[]{min, (int) ((long) min * c("chokingMaxPercent") / 100L)};
    }

    // ------------------------------------------------------------------ rewards (wiki "Drop mechanics")

    /** One rewards.tsv row: a mode/enrage band. minEnrage -2 = story mode, -1 = normal mode. */
    static final class Band {
        final int minEnrage, points, denominator, decrement, cap, bowPermille, codexPermille;
        Band(int minEnrage, int points, int denominator, int decrement, int cap, int bowPermille, int codexPermille) {
            this.minEnrage = minEnrage; this.points = points; this.denominator = denominator; this.decrement = decrement;
            this.cap = cap; this.bowPermille = bowPermille; this.codexPermille = codexPermille;
        }
    }

    private static List<Band> bands;
    static synchronized List<Band> bands() {
        if (bands == null) {
            List<Band> out = new ArrayList<Band>();
            for (Map<String, String> row : Native950BossDataTable.load(KEY, "rewards.tsv"))
                out.add(new Band(Native950BossDataTable.integer(row, "minEnrage"), Native950BossDataTable.integer(row, "points"),
                    Native950BossDataTable.integer(row, "denominator"), Native950BossDataTable.integer(row, "decrement"),
                    Native950BossDataTable.integer(row, "capDenominator"), Native950BossDataTable.integer(row, "bowPermille"),
                    Native950BossDataTable.integer(row, "codexPermille")));
            bands = Collections.unmodifiableList(out);
        }
        return bands;
    }

    static Band band(Mode mode, int enrage) {
        int key = mode == Mode.STORY ? -2 : mode == Mode.NORMAL ? -1 : Math.max(0, enrage);
        Band found = null;
        for (Band b : bands()) if (b.minEnrage <= key && (found == null || b.minEnrage > found.minEnrage)) found = b;
        if (found == null) throw new IllegalStateException("No Zamorak reward band for " + mode + " " + enrage);
        return found;
    }

    /**
     * Signature denominator on this kill: base, reduced after nine dry kills by the accumulated mitigation
     * (wiki "Bad luck mitigation": calibrated so the published average drop rates are reproduced), never below the cap.
     */
    static int signatureDenominator(Band band, int mitigation) {
        if (band.decrement <= 0) return band.denominator;
        return Math.max(band.cap, band.denominator - Math.max(0, mitigation));
    }

    /** Mitigation after one more dry kill: the first nine dry kills add nothing, every later one adds the band's decrement. */
    static int mitigationAfterDry(Band band, int dryKillsBefore, int mitigation) {
        if (band.decrement <= 0) return mitigation;
        return dryKillsBefore + 1 > 9 ? mitigation + band.decrement : mitigation;
    }

    /** Selectable enrage ceiling from the best completed hard-mode enrage: 4,000 %, then +100 % per kill at the best above it. */
    static int selectableMax(int best) {
        if (best < c("enrageSelectableMax")) return c("enrageSelectableMax");
        return Math.min(c("enrageCap"), best + c("enrageStep"));
    }

    private static void checkTeam(int team) { if (team < 1 || team > 5) throw new IllegalArgumentException("team size 1..5: " + team); }
}
