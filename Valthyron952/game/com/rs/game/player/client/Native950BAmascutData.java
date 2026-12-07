package com.rs.game.player.client;

import java.util.*;

/**
 * BOSSES10 amascut: every number of the fight, read from {@code R/bosses/amascut/attacks.tsv} (attacks and constants, each
 * row with its wiki page, revision and quote, APPROXIMATED rows carry an {@code APX-amascut-*} tag) and
 * {@code R/bosses/amascut/enrage.tsv} (the per-enrage life point, cap, minion and reward tables of the main page and the
 * Strategies (Enrage Mode) page). Enrage 0 is normal mode.
 */
final class Native950BAmascutData {
    private Native950BAmascutData() { }

    static final Native950BossAttacks A = Native950BossAttacks.load(Native950BAmascut.KEY);
    private static final Map<String, int[]> ENRAGE = load();
    /** Column order of {@code enrage.tsv}: normal, 100, 500, 750, 1000, 2000, 4000. */
    static final int[] COLUMNS = {0, 100, 500, 750, 1000, 2000, 4000};

    private static Map<String, int[]> load() {
        Map<String, int[]> rows = new LinkedHashMap<>();
        for (Map<String, String> m : Native950BossDataTable.load(Native950BAmascut.KEY, "enrage.tsv")) {
            String name = Native950BossDataTable.required(m, "row");
            if (Long.parseLong(Native950BossDataTable.required(m, "revid")) <= 0 || "-".equals(Native950BossDataTable.required(m, "quote")))
                throw new IllegalStateException("Amascut enrage row needs a wiki revision and quote: " + name);
            String[] cols = {"normal", "e100", "e500", "e750", "e1000", "e2000", "e4000"};
            int[] values = new int[cols.length];
            for (int i = 0; i < cols.length; i++) values[i] = Native950BossDataTable.integer(m, cols[i]);
            if (rows.put(name, values) != null) throw new IllegalStateException("Duplicate Amascut enrage row " + name);
        }
        return Collections.unmodifiableMap(rows);
    }

    /** The column of an enrage: normal mode, else the highest listed enrage not above it ("2000%+"). */
    static int column(int enrage) {
        if (enrage <= 0) return 0;
        int at = 1;
        for (int i = 1; i < COLUMNS.length; i++) if (enrage >= COLUMNS[i]) at = i;
        return at;
    }

    static int value(String row, int enrage) {
        int[] values = ENRAGE.get(row);
        if (values == null) throw new IllegalArgumentException("Unknown Amascut enrage row " + row);
        return values[column(enrage)];
    }

    static boolean hasRow(String row) { return ENRAGE.containsKey(row); }

    static int constant(String name) { return A.constant(name); }

    /** Enrage damage multiplier for Amascut's autos, tri-colour and swipes and the P2-P6 floor mechanics (APX-amascut-enrage-damage). */
    static double enrageDamage(int enrage) { return enrage <= 0 ? 1D : 1D + enrage / (double) constant("enrageDamagePer1000"); }

    /** The table attack, unchanged. */
    static Native950BossAttack attack(String name) { return A.attack(name); }

    /** The table attack with its damage range scaled (enrage, God of Destruction stacks, Corruption, splits). */
    static Native950BossAttack attack(String name, double scale) { return builder(name, scale).build(); }

    static Native950BossAttack.Builder builder(String name, double scale) {
        Native950BossAttack base = A.attack(name);
        if (!(scale >= 0) || Double.isInfinite(scale)) throw new IllegalArgumentException("Invalid Amascut damage scale " + scale);
        int min = (int) Math.round(base.minLifePoints() * scale), max = (int) Math.round(base.maxLifePoints() * scale);
        Native950BossAttack.Builder b = Native950BossAttack.of(base.type()).name(name).range(min, Math.max(min, max)).accuracy(base.accuracy());
        final int lo = min, hi = Math.max(min, max);   // BOSSAUTH zamorak: Recently Resurrected "Immunity to damage" (rev 36795594), also for tile hazards
        b.lifePoints((landing, r) -> Native950BAmascutStatus.spared(landing.target()) ? 0 : r.between(lo, hi));
        if (base.typeless()) b.hardness(base.hardness());
        else b.prayer(base.prayer());
        if (max > Native950BossAttack.DISPLAY_MAX) b.oversized();
        return b;
    }

    /** "full instant kill" (wiki "Hitsplat#Instant kills"): hard typeless, bypasses life-saving effects. */
    static Native950BossAttack instakill(String name) {
        return Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name(name).hardness(Native950BossAttack.Hardness.HARD).instakill()
            .bypass(Native950BossAttack.Bypass.LIFE_SIGNS, Native950BossAttack.Bypass.IMMORTALITY)
            .interactions(Native950PlayerDefensives.Interaction.RESONANCE_NONE).build();
    }
}
