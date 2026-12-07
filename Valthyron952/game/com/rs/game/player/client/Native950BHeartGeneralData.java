package com.rs.game.player.client;

import java.util.function.Consumer;

/**
 * BOSSAUTH heart: every number of the Heart generals' fights (Vindicta &amp; Gorvek, Helwyr, the Twin Furies) is a cited row of
 * {@code R/bosses/<key>/attacks.tsv} (page, section, revid, verbatim quote; APPROXIMATED rows carry an {@code APX-} id).
 * Hard-mode variants are the same row name with the suffix {@code " (hard)"}; a constant is a {@code const:<name>} row.
 *
 * <p>{@link #builder} copies a row into a fresh attack builder under a display name, so an attack keeps the name other
 * systems key on (the achievement tracker's "Ranged spines", "Thrash", "Mushroom gas", ...) while its numbers stay in data.
 *
 * <p>Respawn: wiki "Instance" (revid 37158127): "the instance owner can configure the spawn speed (the approximate time
 * measured from the death of a boss to its respawn) for most bosses: Standard: 72 seconds, Fast: 50 seconds, Fastest: 27
 * seconds" - the Heart generals' row carries no "Spawn speed selection not available" note and their instance structs set
 * p3042 = 1 (speed adjustable), so {@link #respawnTicks} reads the session's selected speed.
 */
final class Native950BHeartGeneralData {
    private Native950BHeartGeneralData() { }

    static final String HARD = " (hard)";

    static Native950BossAttacks table(String key) { return Native950BossAttacks.load(key); }

    /** {@code base}, or its hard-mode row {@code base + " (hard)"}. */
    static String row(String base, boolean hard) { return hard ? base + HARD : base; }

    static Native950BossAttack attack(String key, String row) { return table(key).attack(row); }

    static int constant(String key, String name) { return table(key).constant(name); }

    static int cooldown(String key, String row) { return table(key).cooldownTicks(row); }

    /** The row's numbers, type, accuracy, prayer, splash, telegraph and typed effects under {@code name}. */
    static Native950BossAttack.Builder builder(String key, String row, String name) {
        Native950BossAttack a = attack(key, row);
        Native950BossAttack.Builder b = Native950BossAttack.of(a.type()).name(name).range(a.minLifePoints(), a.maxLifePoints())
            .accuracy(a.accuracy()).resolveAt(a.resolve()).telegraphTicks(a.telegraphTicks()).landsAfterDeath(a.landsAfterDeath());
        if (a.typeless()) b.hardness(a.hardness()); else b.prayer(a.prayer());
        if (a.splash() != Native950BossAttack.Splash.NONE) b.splash(a.splashRadius(), a.splash(), a.falloffPerTile());
        if (a.oversized()) b.oversized();
        for (Consumer<Native950BossFight.Landing> c : a.onLand()) b.onLand(c);
        return b;
    }

    static Native950BossAttack attack(String key, String row, String name) { return builder(key, row, name).build(); }

    /** Instance spawn speed (Settings.spawnSpeed 0/1/2) -> ticks from the death to the respawn (120 / 83 / 45). */
    static int respawnTicks(String key, int spawnSpeed) {
        return constant(key, spawnSpeed == 2 ? "respawnFastest" : spawnSpeed == 1 ? "respawnFast" : "respawnStandard");
    }

    /** The battle's instance speed; a battle without a session (tests) respawns at the Standard speed. */
    static int respawnTicks(Native950BossBattle b, String key) {
        Native950BossInstances.Session s = b == null ? null : b.session();
        int ticks = respawnTicks(key, s == null || s.settings() == null ? 0 : s.settings().spawnSpeed);
        com.rs.game.player.Player host = b == null || b.session() == null ? null : b.session().ownerPlayer();
        return Native950LeagueRelics.bossRespawnTicks(host, ticks);
    }

    /**
     * MODULE respawn at the instance's spawn speed. A home footprint that is blocked at that moment is retried every tick (the
     * engine's own respawn does the same); an expired instance never respawns its boss (wiki "Instance": "If the player is in
     * the middle of a fight, the boss will not respawn after it is killed").
     */
    static void respawnAfter(Native950BossBattle b, String key, String name, Runnable respawn, java.util.function.BooleanSupplier dead) {
        b.after(respawnTicks(b, key), name, x -> retry(b, name, respawn, dead));
    }
    private static void retry(Native950BossBattle b, String name, Runnable respawn, java.util.function.BooleanSupplier dead) {
        if (b.closed() || b.session() != null && b.session().expired()) return;
        respawn.run();
        if (dead.getAsBoolean()) b.after(1, name, x -> retry(b, name, respawn, dead));
    }

    /**
     * Wiki status "Protection prayers and deflection curses disabled" (revid 36991144, buff id 37423): "Disables protection
     * prayers and deflect curses and prevents them from being reactivated" ("You are unable to use overhead protection prayers
     * and deflection curses"). Only Protect from Melee/Missiles/Magic/Necromancy and Deflect Melee/Missiles/Magic/Necromancy
     * close ({@code Prayer.closeDamageProtectionPrayers}); the shared {@code Native950BossPlayer.disablePrayers} goes through
     * {@code Player.setPrayerDelay}, which closes EVERY prayer (Soul Split, Turmoil, Sorrow, ...). The lock is the same
     * {@code PrayerBlocked} timer {@code Prayer.usePrayer} (and quick prayers through it) refuses protection prayers on.
     */
    static void disableProtection(com.rs.game.player.Player p, int ticks) {
        if (p == null || ticks <= 0) return;
        p.getTemporaryAttributtes().put("PrayerBlocked", com.rs.utils.Utils.currentTimeMillis() + ticks * 600L);
        p.getPrayer().closeDamageProtectionPrayers();
    }

    /**
     * Loads and parses the table at startup (verifyCacheBindings), so a malformed table or a missing respawn constant fails
     * there; the row names the encounters read are pinned by {@code Native950BHeartAuthenticityTest}.
     */
    static void verify(String key) {
        table(key);
        for (String c : new String[]{"respawnStandard", "respawnFast", "respawnFastest"}) constant(key, c);
    }
}
