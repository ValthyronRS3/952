package com.rs.game.player.client;

import com.rs.game.Hit;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * BOSSAUTH heart: the cited numbers of the Vindicta &amp; Gorvek, Helwyr and Twin Furies attack tables (attacks.tsv, each row
 * a wiki page + section + revid + verbatim quote) and the pure rules this pass added (no cache).
 */
public class Native950BHeartAuthenticityTest {
    static final String VG = "vindicta-gorvek", HW = "helwyr", TF = "twin-furies";

    static Native950BossAttack row(String key, String name) { return Native950BHeartGeneralData.attack(key, name); }
    static int constant(String key, String name) { return Native950BHeartGeneralData.constant(key, name); }
    static void attack(String key, String name, Native950BossAttack.Type type, int min, int max, Native950BossAttack.Accuracy accuracy, int cooldown) {
        Native950BossAttack a = row(key, name);
        assertEquals(key + " " + name + " type", type, a.type());
        assertEquals(key + " " + name + " min", min, a.minLifePoints());
        assertEquals(key + " " + name + " max", max, a.maxLifePoints());
        assertEquals(key + " " + name + " accuracy", accuracy, a.accuracy());
        assertEquals(key + " " + name + " cooldown", cooldown, Native950BHeartGeneralData.cooldown(key, name));
    }

    @Test public void vindictaAndGorvekRowsCarryTheWikiNumbers() {
        attack(VG, "Melee auto-attack", Native950BossAttack.Type.MELEE, 0, 3000, Native950BossAttack.Accuracy.ROLL, 5);
        attack(VG, "Melee auto-attack (hard)", Native950BossAttack.Type.MELEE, 0, 4500, Native950BossAttack.Accuracy.ROLL, 5);
        attack(VG, "Ranged hit", Native950BossAttack.Type.RANGED, 0, 1500, Native950BossAttack.Accuracy.ALWAYS, 5);    // "100% hit chance"
        attack(VG, "Ranged hit (hard)", Native950BossAttack.Type.RANGED, 0, 2500, Native950BossAttack.Accuracy.ALWAYS, 5);
        attack(VG, "Hurricane", Native950BossAttack.Type.MELEE, 0, 3000, Native950BossAttack.Accuracy.ALWAYS, 5);
        attack(VG, "Fire wall", Native950BossAttack.Type.MAGIC, 900, 1000, Native950BossAttack.Accuracy.ALWAYS, 1);       // "up to 1000 every tick"
        attack(VG, "Fire wall (hard)", Native950BossAttack.Type.MAGIC, 1350, 1500, Native950BossAttack.Accuracy.ALWAYS, 1);
        attack(VG, "Gorvek spines", Native950BossAttack.Type.RANGED, 0, 1500, Native950BossAttack.Accuracy.ALWAYS, 5);
        attack(VG, "Gorvek spines (hard)", Native950BossAttack.Type.RANGED, 0, 2000, Native950BossAttack.Accuracy.ALWAYS, 5);
        attack(VG, "Gorvek melee (hard)", Native950BossAttack.Type.MELEE, 0, 4500, Native950BossAttack.Accuracy.ROLL, 2); // "attack speed of 2 ticks"
        assertEquals("the spines hit the 3x3 around the target", 1, row(VG, "Gorvek spines").splashRadius());
        assertEquals(Native950BossAttack.Splash.SAME, row(VG, "Gorvek spines").splash());
        assertEquals("fire is standard magic (2019 update): protection halves it", 0.5, row(VG, "Fire wall").prayer(), 0.0);
        assertEquals(100000, constant(VG, "mountLp")); assertEquals(150000, constant(VG, "mountLpHard"));
        assertEquals(10, constant(VG, "phase3AttacksPerFlight")); assertEquals(3, constant(VG, "maxFireWalls"));
        assertEquals(8, constant(VG, "phase1Slots")); assertEquals(4, constant(VG, "phase2Slots"));
    }

    @Test public void helwyrRowsCarryTheWikiNumbers() {
        attack(HW, "Claw", Native950BossAttack.Type.MELEE, 0, 1224, Native950BossAttack.Accuracy.ROLL, 4);
        attack(HW, "Claw (hard)", Native950BossAttack.Type.MELEE, 0, 1296, Native950BossAttack.Accuracy.ROLL, 4);
        attack(HW, "Rake and rend", Native950BossAttack.Type.MELEE, 0, 3000, Native950BossAttack.Accuracy.ROLL, 7);
        attack(HW, "Rake and rend (hard)", Native950BossAttack.Type.MELEE, 6000, 7000, Native950BossAttack.Accuracy.ROLL, 7); // "does 6,000-7,000 damage"
        attack(HW, "Thrash", Native950BossAttack.Type.MELEE, 0, 1800, Native950BossAttack.Accuracy.ROLL, 2);
        attack(HW, "Thrash (hard)", Native950BossAttack.Type.MELEE, 0, 3600, Native950BossAttack.Accuracy.ROLL, 2);
        attack(HW, "Cywir alpha bite", Native950BossAttack.Type.MELEE, 0, 792, Native950BossAttack.Accuracy.ROLL, 4);
        attack(HW, "Cywir alpha bite (hard)", Native950BossAttack.Type.MELEE, 0, 864, Native950BossAttack.Accuracy.ROLL, 4);
        Native950BossAttack gas = row(HW, "Mushroom gas"), barrage = row(HW, "Mushroom barrage (hard)"), bleed = row(HW, "Bleed");
        assertEquals(Native950BossAttack.Hardness.HARD, gas.hardness()); assertEquals(250, gas.maxLifePoints());
        assertEquals(450, row(HW, "Mushroom gas (hard)").maxLifePoints());
        assertEquals(Native950BossAttack.Hardness.HARD, barrage.hardness()); assertEquals(5500, barrage.minLifePoints()); assertEquals(6000, barrage.maxLifePoints());
        assertEquals(Native950BossAttack.Hardness.SOFT, bleed.hardness()); assertEquals(50, bleed.maxLifePoints()); assertEquals(100, row(HW, "Bleed (hard)").maxLifePoints());
        assertEquals("every 1.2 seconds", 2, Native950BHeartGeneralData.cooldown(HW, "Bleed"));
        assertEquals("27 seconds", 45, constant(HW, "bleedTicks")); assertEquals("capping at 250 (500)", 5, constant(HW, "bleedMaxStacks"));
        assertEquals("more than 4.2 seconds", 7, constant(HW, "gasBindAfterTicks")); assertEquals("bound for 2.4 seconds", 4, constant(HW, "gasBindTicks"));
        assertEquals("PPD: Helwyr Rake 4.8 seconds", 8, constant(HW, "prayerDisableTicks"));
        assertEquals("around 3 seconds", 5, constant(HW, "alphaLingerTicks"));
        assertEquals(4, constant(HW, "alphaCap")); assertEquals(2, constant(HW, "alphasPerHowl")); assertEquals(2, constant(HW, "howlsBeforeRend"));
        assertEquals(3, constant(HW, "natureOrbs")); assertEquals(6, constant(HW, "natureOrbsBoosted")); assertEquals(6, constant(HW, "natureOrbsHard"));
        assertEquals(16, constant(HW, "rotationSlots"));
    }

    @Test public void twinFuriesRowsCarryTheWikiNumbers() {
        attack(TF, "Avaryss melee", Native950BossAttack.Type.MELEE, 0, 816, Native950BossAttack.Accuracy.ROLL, 3);
        attack(TF, "Avaryss melee (hard)", Native950BossAttack.Type.MELEE, 0, 864, Native950BossAttack.Accuracy.ROLL, 3);
        attack(TF, "Nymora ranged", Native950BossAttack.Type.RANGED, 0, 816, Native950BossAttack.Accuracy.ROLL, 3);
        attack(TF, "Nymora ranged (hard)", Native950BossAttack.Type.RANGED, 0, 864, Native950BossAttack.Accuracy.ROLL, 3);
        attack(TF, "Avaryss' surge", Native950BossAttack.Type.MELEE, 0, 2000, Native950BossAttack.Accuracy.ALWAYS, 4);
        attack(TF, "Avaryss' surge (hard)", Native950BossAttack.Type.MELEE, 0, 4000, Native950BossAttack.Accuracy.ALWAYS, 4);
        attack(TF, "Rain Death", Native950BossAttack.Type.RANGED, 0, 1000, Native950BossAttack.Accuracy.ALWAYS, 3);     // "every three ticks"
        attack(TF, "Burning firebolt", Native950BossAttack.Type.MAGIC, 0, 350, Native950BossAttack.Accuracy.ALWAYS, 1);
        attack(TF, "Burning firebolt (hard)", Native950BossAttack.Type.MAGIC, 0, 700, Native950BossAttack.Accuracy.ALWAYS, 1);
        assertEquals(2500, row(TF, "Burning ring").maxLifePoints()); assertEquals(5000, row(TF, "Burning ring (hard)").maxLifePoints());
        assertEquals("every few ticks, not every tick", 3, Native950BHeartGeneralData.cooldown(TF, "Burning ring"));
        assertEquals(Native950BossAttack.Hardness.SOFT, row(TF, "Burn phase explosion").hardness());
        assertEquals(4500, row(TF, "Burn phase explosion").maxLifePoints()); assertEquals(9000, row(TF, "Burn phase explosion (hard)").maxLifePoints());
        assertEquals(Native950BossAttack.Hardness.HARD, row(TF, "Lava bomb (hard)").hardness()); assertEquals(4000, row(TF, "Lava bomb (hard)").maxLifePoints());
        assertEquals(6000, row(TF, "Blue lava bomb (hard)").minLifePoints()); assertEquals(6500, row(TF, "Blue lava bomb (hard)").maxLifePoints());
        assertEquals(Native950BossAttack.Type.MAGIC, row(TF, "Blue lava bomb reflected (hard)").type());
        assertEquals(200000, constant(TF, "sharedPool")); assertEquals(300000, constant(TF, "sharedPoolHard"));
        assertEquals("PPD: Avaryss' Surge 4.8 seconds", 8, constant(TF, "prayerDisableTicks"));
        assertEquals(4, constant(TF, "surgeLegs")); assertEquals(2, constant(TF, "burnDamageMultiplier"));
        assertEquals(6, constant(TF, "lavaBounces")); assertEquals(3, constant(TF, "lavaSecondAfterBounces")); assertEquals(3, constant(TF, "blueBounces"));
        assertEquals("the ring disappears before the explosion", true, constant(TF, "burnRingEndTicks") < constant(TF, "burnExplosionTicks"));
    }

    /** Instance (37158127): "Standard: 72 seconds / Fast: 50 seconds / Fastest: 27 seconds", from the death to the respawn. */
    @Test public void respawnFollowsTheInstanceSpawnSpeed() {
        for (String key : new String[]{VG, HW, TF}) {
            assertEquals(key, Native950BossClock.ticks(72), Native950BHeartGeneralData.respawnTicks(key, 0));
            assertEquals(key, Native950BossClock.ticks(50), Native950BHeartGeneralData.respawnTicks(key, 1));
            assertEquals(key, Native950BossClock.ticks(27), Native950BHeartGeneralData.respawnTicks(key, 2));
        }
        assertEquals(120, Native950BHeartGeneralData.respawnTicks(VG, 0)); assertEquals(83, Native950BHeartGeneralData.respawnTicks(VG, 1)); assertEquals(45, Native950BHeartGeneralData.respawnTicks(VG, 2));
        assertEquals("a battle without a session respawns at the Standard speed", 120, Native950BHeartGeneralData.respawnTicks(null, VG));
    }

    /** Avaryss/Nymora trivia: "poison hitsplats and typeless damage do not damage the shared health pool". */
    @Test public void onlyTypedDamageReachesTheFuriesSharedPool() {
        for (Hit.HitLook typed : new Hit.HitLook[]{Hit.HitLook.MELEE_DAMAGE, Hit.HitLook.RANGE_DAMAGE, Hit.HitLook.MAGIC_DAMAGE, Hit.HitLook.UNBLOCKABLE_MAGIC_DAMAGE})
            assertTrue(typed.name(), Native950BTwinFuries.poolDamage(typed));
        for (Hit.HitLook other : new Hit.HitLook[]{Hit.HitLook.REGULAR_DAMAGE, Hit.HitLook.REFLECTED_DAMAGE, Hit.HitLook.POISON_DAMAGE, Hit.HitLook.UNBLOCKABLE_REGULAR_DAMAGE, Hit.HitLook.CRITICAL_DAMAGE})
            assertFalse(other.name(), Native950BTwinFuries.poolDamage(other));
    }

    /** The builder copies a row under another display name (the achievement tracker keys on the names). */
    @Test public void displayNamesKeepTheRowNumbers() {
        Native950BossAttack spines = Native950BHeartGeneralData.attack(VG, "Gorvek spines (hard)", "Ranged spines");
        assertEquals("Ranged spines", spines.name());
        assertEquals(2000, spines.maxLifePoints()); assertEquals(Native950BossAttack.Accuracy.ALWAYS, spines.accuracy()); assertEquals(1, spines.splashRadius());
        Native950BossAttack gas = Native950BHeartGeneralData.attack(HW, "Mushroom gas (hard)", "Mushroom gas");
        assertEquals("Mushroom gas", gas.name()); assertEquals(Native950BossAttack.Hardness.HARD, gas.hardness()); assertEquals(0.0, gas.prayer(), 0.0);
    }

    /** Every APPROXIMATED row names its approval id; every row cites a revision and a quote (the loader refuses otherwise). */
    @Test public void approximationsAreFlagged() {
        int approximated = 0;
        for (String key : new String[]{VG, HW, TF})
            for (Map<String, String> r : Native950BossDataTable.load(key, "attacks.tsv")) {
                assertTrue(key + " " + r.get("attack") + " revid", Long.parseLong(r.get("revid")) > 0);
                assertFalse(key + " " + r.get("attack") + " quote", r.get("quote").trim().isEmpty());
                String approx = r.get("approx");
                if (!"-".equals(approx)) { approximated++; assertTrue(key + " " + approx, approx.startsWith("APX-" + key + "-")); }
            }
        assertTrue("the unpublished numbers are listed as approximations: " + approximated, approximated >= 30);
    }

    /** The Vindicta & Gorvek kill jingle is the wiki's own id (File:Vindicta.ogg, jingle 21488) and an allow-listed JINGLE row. */
    @Test public void theKillJingleIsTheWikiNamedArchive() {
        Native950BHeartVisuals.Role jingle = Native950BHeartVisuals.roles(VG).get("kill.jingle");
        assertNotNull(jingle); assertEquals("JINGLE", jingle.kind); assertEquals(21488, jingle.id);
        boolean row = false;
        for (Map<String, String> r : Native950BossDataTable.load(VG, "presentation.tsv")) if ("JINGLE".equals(r.get("kind")) && "21488".equals(r.get("id"))) row = true;
        assertTrue("presentation.tsv JINGLE:21488", row);
    }
}
