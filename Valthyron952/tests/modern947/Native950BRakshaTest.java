package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/** Pure Raksha mechanics against the wiki numbers (Raksha, the Shadow Colossus/Strategies revid 37179725). */
public class Native950BRakshaTest {
    static final Native950BossAttacks A = Native950BossAttacks.load("raksha");

    @Test public void autoAttacksUseTheInfoboxMaximaAndSpeed() {
        for (String name : new String[]{"Melee", "Ranged", "Magic"}) {
            assertEquals(name, 2570, A.attack(name).maxLifePoints());
            assertEquals(name, 5, A.cooldownTicks(name));
            assertEquals(name, 0.5, A.attack(name).prayer(), 1e-9);
        }
        assertEquals(Native950BossAttack.Type.MELEE, A.attack("Melee").type());
        assertEquals(Native950BossAttack.Type.RANGED, A.attack("Ranged").type());
        assertEquals(Native950BossAttack.Type.MAGIC, A.attack("Magic").type());
    }

    @Test public void specialNumbersMatchTheStrategiesPage() {
        assertEquals(5000, A.attack("Tail sweep").maxLifePoints());
        assertEquals(5000, A.attack("Trampling charge").maxLifePoints());
        assertEquals(Native950BossAttack.Hardness.SOFT, A.attack("Trampling charge").hardness());
        assertEquals(6000, A.attack("Shadow bomb").maxLifePoints());
        assertEquals(Native950BossAttack.Type.MAGIC, A.attack("Shadow bomb").type());
        assertEquals(3000, A.attack("Energy wave").maxLifePoints());
        assertEquals(1500, A.attack("Shadow anima pool").maxLifePoints());
        assertEquals(600, A.attack("Mind flay").maxLifePoints());
        assertEquals(3000, A.attack("Mind flay explosion").maxLifePoints());
        assertEquals(768, A.attack("Shadow manifestation").maxLifePoints());
        assertEquals(Native950BossAttack.Hardness.HARD, A.attack("Shadow anima cloud").hardness());
        assertEquals(5, A.constant("stunBind"));   // 3 seconds
        assertEquals(10, A.constant("bombStun"));  // 6 seconds
        assertEquals(13, A.constant("mindFlayTicks")); // 8 seconds
        assertEquals(50, A.constant("cloudTicks"));    // about 30 seconds
        assertEquals(50, A.constant("innerPowerTicks")); // 30 seconds
    }

    @Test public void cloudStartsAt800AndGrows400PerTickTo2000() {
        assertEquals(800, Native950BRakshaFight.cloudDamage(1));
        assertEquals(1200, Native950BRakshaFight.cloudDamage(2));
        assertEquals(1600, Native950BRakshaFight.cloudDamage(3));
        assertEquals(2000, Native950BRakshaFight.cloudDamage(4));
        assertEquals(2000, Native950BRakshaFight.cloudDamage(40));
    }

    @Test public void bombardmentStartsAtThreeAndAddsOnePer25PercentUpToSeven() {
        assertEquals(3, Native950BRakshaFight.bombardCount(0));
        assertEquals(3, Native950BRakshaFight.bombardCount(24));
        assertEquals(4, Native950BRakshaFight.bombardCount(25));
        assertEquals(6, Native950BRakshaFight.bombardCount(75));
        assertEquals(7, Native950BRakshaFight.bombardCount(100));
    }

    @Test public void mindFlayOrbsTwoToFive() {
        assertEquals(2, Native950BRakshaFight.orbCount(0));
        assertEquals(3, Native950BRakshaFight.orbCount(25));
        assertEquals(5, Native950BRakshaFight.orbCount(75));
        assertEquals(5, Native950BRakshaFight.orbCount(100));
    }

    @Test public void shadowInfusedPowerAndHide() {
        assertEquals(1.0, Native950BRakshaFight.powerAt(0), 1e-9);
        assertEquals(1.5, Native950BRakshaFight.powerAt(50), 1e-9);
        assertEquals(2.0, Native950BRakshaFight.powerAt(100), 1e-9); // "100% increased damage at 100% energy"
        assertEquals(1.0, Native950BRakshaFight.hideAt(0), 1e-9);
        assertEquals(0.9875, Native950BRakshaFight.hideAt(5), 1e-9); // one pool: 1.25 %
        assertEquals(0.75, Native950BRakshaFight.hideAt(100), 1e-9); // 25 % at 100 %
        assertEquals(5, A.constant("animaPerPool"));
    }

    @Test public void phaseFloorsAndDuoDoubling() {
        assertEquals(600000, Native950BRakshaFight.floor(1, false));
        assertEquals(400000, Native950BRakshaFight.floor(2, false));
        assertEquals(200000, Native950BRakshaFight.floor(3, false));
        assertEquals(1200000, Native950BRakshaFight.floor(1, true));
        assertEquals(400000, Native950BRakshaFight.floor(3, true));
        assertEquals(0, Native950BRakshaFight.floor(4, false));
        assertEquals(800000, A.constant("soloLifePoints"));
        assertEquals(1600000, A.constant("duoLifePoints"));
        assertEquals(400000, A.constant("phase4Health"));
        assertEquals(50, A.constant("phase4Delay")); // walk time from the east platform to the antechamber
    }

    @Test public void domeHealthAndFragments() {
        assertEquals(10000, Native950BRakshaFight.shieldHealth(0, false));
        assertEquals(60000, Native950BRakshaFight.shieldHealth(100, false));
        assertEquals(20000, Native950BRakshaFight.shieldHealth(0, true));
        assertEquals(15, A.constant("fragmentsSolo"));
        assertEquals(30, A.constant("fragmentsDuo"));
        assertEquals(15, A.constant("innerPowerMax"));
    }

    @Test public void rotationsFollowTheWikiTables() {
        Native950BRakshaFight.Token[][] r = Native950BRakshaFight.ROTATIONS;
        assertEquals("[AUTO, SWEEP, AUTO, BOMB, AUTO, SWEEP, AUTO, BOMB, AUTO, WAVES]", java.util.Arrays.toString(r[0]));
        assertEquals("[AUTO, FLAY, AUTO, SWEEP, AUTO, BOMBARD, AUTO, SWEEP, AUTO, WAVES]", java.util.Arrays.toString(r[1]));
        assertEquals("[AUTO, FLAY, AUTO, BOMBARD, AUTO, SWEEP]", java.util.Arrays.toString(r[2]));
        int detonations = 0, sweeps = 0;
        for (Native950BRakshaFight.Token t : r[3]) { if (t == Native950BRakshaFight.Token.DETONATION) detonations++; if (t == Native950BRakshaFight.Token.SWEEP_OR_BOMB) sweeps++; }
        assertEquals(2, detonations);
        assertEquals(6, sweeps);
        assertEquals(4, A.constant("autosPerBlock"));
        assertEquals(2, A.constant("autosPhase4"));
    }

    /** W: out of melee range the ranged/magic pool is even; the in-melee pool alternates in the encounter. */
    @Test public void outOfMeleePoolIsEven() {
        Native950BossRandom random = Native950BossRandom.seeded(149);
        int ranged = 0, n = 20000;
        for (int i = 0; i < n; i++) if ("Ranged".equals(A.pick(random, "outOfMelee"))) ranged++;
        assertEquals(0.5, ranged / (double) n, 0.02);
    }

    @Test public void dropTableRates() throws Exception {
        java.util.List<String> lines = java.nio.file.Files.readAllLines(java.nio.file.Paths.get("resources/native950/bosses/raksha/drops.tsv"), java.nio.charset.StandardCharsets.UTF_8);
        double main = 0, uniques = 0; double boots = 0;
        for (String line : lines) {
            String[] f = line.split("\t", -1);
            if (!"R".equals(f[0])) continue;
            String[] nd = f[8].split("/"); double chance = Double.parseDouble(nd[0]) / Double.parseDouble(nd[1]);
            if ("raksha-main".equals(f[1])) main += chance;
            if ("raksha-uniques".equals(f[1])) { uniques += chance; if ("51082".equals(f[4])) boots = chance; }
        }
        assertEquals(1.0, main, 1e-9);            // the main drop always hits (light animica rides with dark)
        assertEquals(1.0 / 50, uniques, 1e-9);    // "There is a 1/50 chance of rolling the unique table"
        assertEquals(1.0 / 50 * 5 / 13, boots, 1e-9);
    }
    /** T (visuals): a projectile sent on the attack tick ends exactly on the damage tick, with the presentation's own duration formula. */
    @Test public void projectilesLandOnTheDamageTick() {
        com.rs.game.WorldTile from = new com.rs.game.WorldTile(5780, 2847, 1);
        for (int ticks = 1; ticks <= 3; ticks++) for (int dx = -12; dx <= 12; dx++) for (int dy = -12; dy <= 12; dy++) {
            com.rs.game.WorldTile to = new com.rs.game.WorldTile(from.getX() + dx, from.getY() + dy, 1);
            Native950BossPresentation.Geometry g = Native950BRakshaFight.landing(from, to, ticks, 31);
            int distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
            int end = g.launchDelay + distance * 30 / Math.max(1, g.speed / 10); // Native950BossPresentation.projectile
            assertEquals("ticks " + ticks + " delta " + dx + "," + dy, ticks * 30, end);
            assertTrue(g.startHeight <= 127 && g.endHeight <= 127); // MAP_PROJANIM heights are signed bytes
        }
    }

    /** The ability-guide (CACHE-PROVEN) roles and the timing/skeleton (INFERRED) roles stay bound to their ids. */
    @Test public void presentationRolesMatchTheEvidence() {
        String[][] proven = {{"tailSweep", "33706"}, {"tailSweepGfx", "7393"}, {"charge", "33708"}, {"bomb", "33720"}, {"bombLaunch", "7405"},
            {"bombardment", "33718"}, {"bombardmentLaunch", "7404"}, {"stomp", "33709"}, {"stompGfx", "7395"}, {"mindFlay", "33711"},
            {"detonation", "33712"}, {"domeGfx", "7413"}};
        for (String[] r : proven) assertEquals(r[0], Integer.parseInt(r[1]), Native950BRakshaFight.fx(r[0]));
        String[][] inferred = {{"melee", "33702"}, {"ranged", "33705"}, {"magic", "33703"}, {"magicLaunch", "8"}, {"magicProjectile", "7390"},
            {"magicImpact", "7391"}, {"rangedProjectile", "7392"}, {"death", "33700"}, {"breakFree", "33723"}, {"bombProjectile", "7406"},
            {"bombImpact", "7400"}, {"bombCloud", "7407"}, {"bombTarget", "7410"}, {"bombStun", "7408"}, {"waveGfx", "7403"}};
        for (String[] r : inferred) assertEquals(r[0], Integer.parseInt(r[1]), Native950BRakshaFight.fx(r[0]));
        // every role kind is known to the presentation verifier
        for (String role : Native950BRakshaFight.FX.stringPropertyNames()) {
            boolean known = Native950BRakshaFight.NPC_SEQ.contains(role) || Native950BRakshaFight.ADD_SEQ.contains(role) || Native950BRakshaFight.PROJECTILES.contains(role)
                || Native950BRakshaFight.LOC_SEQ.contains(role) || Native950BRakshaFight.SELF_GFX.contains(role) || Native950BRakshaFight.PLAYER_GFX.contains(role)
                || Native950BRakshaFight.TILE_GFX.contains(role) || Native950BRakshaFight.GEOMETRY.contains(role);
            assertTrue(role, known);
        }
        assertEquals(6, A.constant("waveDelay")); // the 180-cycle siphon sequence before the first wave (APX-raksha-20)
    }
}
