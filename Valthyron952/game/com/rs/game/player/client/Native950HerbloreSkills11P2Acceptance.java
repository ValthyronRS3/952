package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11P2 herblore acceptance (real 950 cache, encrypted client input, real ticks, pinned rolls). Every section fails on
 * master f15ca7d: the admitted wiki recipes (antisanguines, Relicym's balm, Sanfew chain) and the master cape batch rows do
 * not exist there, Guthix balance pays 25 XP from any dose, the weapon poison timer is lost on relog, cinderbane gloves do
 * nothing, tar loses swamp tar to Wasteless Herblore and the 1-in-8 speed-up is missing.
 */
public final class Native950HerbloreSkills11P2Acceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
        System.out.println("PASS: Herblore skills11 pass 2 - " + checks + " checks: wiki recipe completeness (antisanguines, Relicym's balm, Sanfew chain,"
                + " Guthix balance 3-dose/25+25 XP, renewal 1243 XP), Herblore master cape batches, Wasteless Herblore speed-up + tar exclusion,"
                + " weapon poison relog/death/cinderbane gloves" + Native950HerbloreSkills11P2AcceptanceMore.summary() + ".");
        System.exit(0);
    }

    static double xp(Player p) { return p.getSkills().getXp(Skills.HERBLORE); }

    private static void run() throws Exception {
        Native950Herblore.verifyCacheBindings();
        try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
            recipes(f);
            batches(f);
            cleansing(f);
            poison(f);
            Native950HerbloreSkills11P2AcceptanceMore.run(f, Native950HerbloreSkills11P2Acceptance::check);
        }
        Native950HerbloreSkills11P2Dnd.acceptance(Native950HerbloreSkills11P2Acceptance::check);
    }

    /** Make one potion from two backpack items through the encrypted item-on-item route and return the XP gained. */
    static double make(Native950ProductionUiAcceptance.Fixture f, int a, int b) {
        double before = xp(f.player);
        f.use(a, b); f.choose(0); f.choose(0); f.run(6);
        return xp(f.player) - before;
    }

    // ------------------------------------------------------------------ recipe completeness

    private static void recipes(Native950ProductionUiAcceptance.Fixture f) {
        check(Native950Herblore.rejected().isEmpty(), "Cache refused Herblore rows: " + Native950Herblore.rejected());
        Object[][] wiki = { // record/output, level, XP (wiki pages Antisanguine, Super antisanguine, Extreme antisanguine, Relicym's balm, Mixture - step 1/2, Sanfew serum)
            {60689, 15, 55.0}, {64021, 55, 125.0}, {64029, 85, 210.0}, {4844, 8, 40.0}, {10911, 65, 47.5}, {10919, 65, 52.5}, {10927, 65, 60.0}};
        for (Object[] w : wiki) {
            Native950Production.Recipe r = Native950Herblore.recipe((Integer) w[0], (Integer) w[1]);
            check(r != null && r.xp == (Double) w[2], "Admitted wiki row " + w[0] + " level " + w[1] + " XP " + w[2]);
            check(r.gated(), "Quest predicate coded for " + w[0]);
        }
        // Three new potions made through the real route with exact wiki XP.
        f.clear(); f.level(Skills.HERBLORE, 14); f.give(93, 1); f.give(60327, 1); f.run(2);
        check(Native950Herblore.recipe(60689, 15).refusal(f.player) != null, "Antisanguine needs level 15");
        f.level(Skills.HERBLORE, 15);
        double gained = make(f, 93, 60327);
        check(f.amount(60689) == 1 && f.amount(93) == 0 && f.amount(60327) == 0 && Math.abs(gained - 55) < 1e-9, "Antisanguine (3): 55 XP, got " + gained);
        f.clear(); f.level(Skills.HERBLORE, 55); f.give(105, 1); f.give(63938, 1); f.run(2);
        gained = make(f, 105, 63938);
        check(f.amount(64021) == 1 && Math.abs(gained - 125) < 1e-9, "Super antisanguine (3): 125 XP, got " + gained);
        f.clear(); f.level(Skills.HERBLORE, 8); f.give(4840, 1); f.give(1526, 1); f.run(2);
        gained = make(f, 4840, 1526);
        check(f.amount(4844) == 1 && Math.abs(gained - 40) < 1e-9, "Relicym's balm (3): 40 XP, got " + gained);
        // Sanfew chain keeps its dose: only Mixture - step 1 (3) makes Mixture - step 2 (3) (no (1)-dose -> (3)-dose upgrade).
        f.clear(); f.level(Skills.HERBLORE, 65); f.give(10915, 1); f.give(1526, 1); f.run(2);
        f.use(10915, 1526); f.run(4);
        check(f.amount(10919) == 0 && f.amount(10915) == 1, "Mixture - step 1 (1) is not upgraded to a 3-dose step 2");
        f.clear(); f.give(10911, 1); f.give(1526, 1); f.run(2);
        gained = make(f, 10911, 1526);
        check(f.amount(10919) == 1 && Math.abs(gained - 52.5) < 1e-9, "Mixture - step 2 (3): 52.5 XP, got " + gained);
        // Guthix balance: "Only a 3 dose restore potion may be used"; each step pays 25 XP (wiki Guthix balance body text:
        // "adding silver dust gives another 25"; the Creation infobox's 50 contradicts it and the cache).
        check(Native950Herblore.recipe(7652, 0) == null && Native950Herblore.recipe(7660, 0) == null, "4-dose Guthix balance records are no longer admitted");
        f.clear(); f.level(Skills.HERBLORE, 22); f.give(2430, 1); f.give(1550, 1); f.run(2);
        check(Native950Production.pair(2430, 1550).isEmpty(), "Restore potion (4) + garlic is not a recipe");
        f.clear(); f.give(127, 1); f.give(1550, 1); f.give(7650, 1); f.run(2);
        gained = make(f, 127, 1550);
        check(f.amount(7654) == 1 && Math.abs(gained - 25) < 1e-9, "Guthix balance (unfinished) from Restore potion (3): 25 XP");
        gained = make(f, 7654, 7650);
        check(f.amount(7662) == 1 && Math.abs(gained - 25) < 1e-9, "Guthix balance (3): 25 XP (wiki text), got " + gained);
        // Adrenaline renewal from an enhanced replenishment potion: 1,243 XP (Template:Adrenaline renewal potion/creation).
        int renewals = 0, replenishment = findReplenishment();
        check(replenishment > 0, "Enhanced replenishment potion (6) is a renewal input");
        for (Native950Production.Recipe r : Native950Production.recipes())
            if (r.skill == Skills.HERBLORE && r.produced().length > 0 && r.produced()[0].getId() == 49079 && r.usesInput(replenishment)) { renewals++; check(r.xp == 1243.0, "Renewal from replenishment pays 1243 XP, got " + r.xp); }
        check(renewals == 3, "Three enhanced-replenishment renewal rows (115/117/119), got " + renewals);
    }
    private static int findReplenishment() {
        for (Native950Production.Recipe r : Native950Production.recipes())
            if (r.skill == Skills.HERBLORE && r.produced().length > 0 && r.produced()[0].getId() == 49079)
                for (Item i : r.consumed()) if ("Enhanced replenishment potion (6)".equals(Native950Production.name(i.getId()))) return i.getId();
        return -1;
    }

    // ------------------------------------------------------------------ master cape batches

    private static void batches(Native950ProductionUiAcceptance.Fixture f) {
        Player p = f.player;
        int[] extremes = {15309, 15313, 15317, 15321, 15325, 55326};
        f.clear(); f.level(Skills.HERBLORE, 120);
        for (int e : extremes) f.give(e, 4);
        f.give(269, 4); f.run(2);
        List<Native950Production.Recipe> pair = Native950Production.pair(15309, 269);
        check(pair.size() == 2, "Overload and its batch row are both paired, got " + pair.size());
        check(Native950Herblore.preferred(p, pair).size() == 1 && !Native950HerbloreSkills11P2.batch(Native950Herblore.preferred(p, pair).get(0)),
                "Without the Herblore master cape only the ordinary overload is offered");
        Native950Production.Recipe batch = null;
        for (Native950Production.Recipe r : pair) if (Native950HerbloreSkills11P2.batch(r)) batch = r;
        check(batch != null && batch.xp == 4000 && batch.produced()[0].getId() == 15333 && batch.produced()[0].getAmount() == 5, "Batch of overload: 5 x Overload (3) for 4,000 XP");
        check(batch.delay == 7, "Batch time = 4 x the single potion (8 ticks)");
        check("You need to wear the Herblore master cape to make potions in batches.".equals(batch.refusal(p)), "Batch refused without the cape: " + batch.refusal(p));
        p.getEquipment().getItems().set(Equipment.SLOT_CAPE, new Item(Native950HerbloreSkills11P2.HERBLORE_MASTER_CAPE));
        try {
            check(Native950Herblore.preferred(p, pair).size() == 2, "With the master cape worn the batch recipe is offered");
            double before = xp(p);
            p.getActionManager().setAction(new Native950ProductionAction(batch, 1));
            f.run(12);
            check(f.amount(15333) == 5, "5 overloads from 4 sets, got " + f.amount(15333));
            for (int e : extremes) check(f.amount(e) == 0, "All 4 of " + e + " used");
            check(f.amount(269) == 0 && f.amount(229) == 19, "4 torstol used; 24 vials in, 5 overloads out -> 19 vials back, got " + f.amount(229));
            check(Math.abs(xp(p) - before - 4000) < 1e-9, "Batch pays 4 x 1,000 XP, got " + (xp(p) - before));
            // Supreme and elder batches.
            Native950Production.Recipe supreme = null, elder = null;
            for (Native950Production.Recipe r : Native950Production.recipes()) if (Native950HerbloreSkills11P2.batch(r) && !Native950HerbloreSkills15.bench(r)) { // SKILLS15 herblore: not the workbench batches
                if (r.produced()[0].getId() == 33210) supreme = r; else if (r.produced()[0].getId() == 49039) elder = r;
            }
            check(supreme != null && supreme.produced()[0].getAmount() == 4 && supreme.xp == 1800 && supreme.delay == 5, "Supreme overload batch: 4 from 3 sets, 1,800 XP, 3 x time");
            check(elder != null && elder.produced()[0].getAmount() == 5 && elder.xp == 3400 && elder.delay == 7, "Elder overload batch: 5 from 4 sets, 3,400 XP, 4 x time");
            f.clear(); f.give(33210, 4); f.give(48962, 4); f.give(21624, 4); f.run(2);
            before = xp(p);
            p.getActionManager().setAction(new Native950ProductionAction(elder, 1)); f.run(12);
            check(f.amount(49039) == 5 && f.amount(33210) == 0 && Math.abs(xp(p) - before - 3400) < 1e-9, "5 elder overloads from 4 sets for 3,400 XP");
            // The native make-X display "Batch of overload (3)" maps only to the batch row.
            check(Native950HerbloreSkills11P2.displayMismatch(pair.get(0) == batch ? pair.get(1) : pair.get(0), 48967) && !Native950HerbloreSkills11P2.displayMismatch(batch, 48967)
                    && Native950HerbloreSkills11P2.displayMismatch(batch, 15333), "Batch display 48967 maps to the batch row only");
            f.level(Skills.HERBLORE, 119);
            check("You need level 120 Herblore to make potions in batches.".equals(batch.refusal(p)), "Batch needs 120 Herblore");
        } finally { p.getEquipment().getItems().set(Equipment.SLOT_CAPE, null); }
    }

    // ------------------------------------------------------------------ Wasteless Herblore

    private static void cleansing(Native950ProductionUiAcceptance.Fixture f) {
        Player p = f.player;
        java.util.function.DoubleSupplier liveBoost = Native950HerbloreBoosts.rolls, liveSpeed = Native950HerbloreSkills11P2.rolls;
        try {
            Native950FeatureState.put(p, Native950HerbloreBoosts.TAG, new byte[]{1});
            check(Native950HerbloreBoosts.wasteless(p), "Wasteless Herblore unlocked for the test");
            Native950HerbloreBoosts.rolls = () -> 0.99; Native950HerbloreSkills11P2.rolls = () -> 0.0;
            f.clear(); f.level(Skills.HERBLORE, 99); f.give(91, 2); f.give(221, 2); f.run(2);
            Native950Production.Recipe attack = Native950Herblore.recipe(121, 0);
            Native950ProductionAction action = new Native950ProductionAction(attack, 2);
            check(action.start(p), "Attack potion action starts");
            int delay = action.processWithDelay(p);
            check(f.amount(121) == 1 && delay == attack.delay - 1, "1-in-8 roll: the next potion is mixed one tick faster (delay " + delay + ")");
            Native950HerbloreSkills11P2.rolls = () -> 0.125;
            delay = action.processWithDelay(p);
            check(f.amount(121) == 2 && delay == attack.delay, "No speed-up at a 1/8 roll");
            // Tar: "The following are not affected by the scroll: ... tar" - no speed-up, no saved swamp tar.
            Native950HerbloreBoosts.rolls = () -> 0.0; Native950HerbloreSkills11P2.rolls = () -> 0.0;
            f.clear(); f.give(1939, 15); f.give(249, 1); f.give(233, 1); f.run(2);
            Native950Production.Recipe tar = null;
            for (Native950Production.Recipe r : Native950Production.pair(1939, 249)) if (r.produced()[0].getId() == 10142) tar = r;
            check(tar != null && !Native950HerbloreSkills11P2.cleansingApplies(tar), "Guam tar recipe is outside the scroll");
            Native950ProductionAction tarAction = new Native950ProductionAction(tar, 1);
            check(tarAction.start(p), "Tar action starts");
            delay = tarAction.processWithDelay(p);
            check(f.amount(10142) == 15 && f.amount(1939) == 0, "Tar keeps no swamp tar back (pass-1 Wasteless Herblore saved it), tar=" + f.amount(10142) + " swamp=" + f.amount(1939));
        } finally {
            Native950HerbloreBoosts.rolls = liveBoost; Native950HerbloreSkills11P2.rolls = liveSpeed;
            Native950FeatureState.put(p, Native950HerbloreBoosts.TAG, null);
        }
    }

    // ------------------------------------------------------------------ weapon poison lifecycle

    /** Poison proc rolls: the first {@code procs} 1/8 chance rolls succeed, later ones fail; everything else hits. */
    static final class CountingRolls implements Native950MeleeCombat.Rolls {
        int procs;
        CountingRolls(int procs) { this.procs = procs; }
        public boolean accurate(long a, long d) { if (a == 125000L && d == 1000000L) return procs-- > 0; return true; }
        public int damage(int m) { return m; }
        public double unit() { return .5; }
    }

    private static void poison(Native950ProductionUiAcceptance.Fixture f) throws RuntimeException {
        Player p = f.player;
        // Relog: "The buff timer for weapon poison will now persist through logouts."
        f.clear(); f.give(49121, 1); f.run(2);
        f.button(49121, 1); f.run(1);
        check(Native950WeaponPoison.tierActive(p) == 4, "Weapon poison+++ applied");
        for (int t = 0; t < 100; t++) Native950WeaponPoison.tick(p);
        int left = Native950WeaponPoison.ticksLeft(p);
        check(left == 1100, "1,100 ticks left after 100, got " + left);
        relog(p);
        check(Native950WeaponPoison.ticksLeft(p) == 0, "Relog cleared the temporary buff state");
        Native950WeaponPoison.tick(p);
        check(Native950WeaponPoison.tierActive(p) == 4 && Native950WeaponPoison.ticksLeft(p) == 1099, "Relog restores tier 4 and the remaining timer, got " + Native950WeaponPoison.ticksLeft(p));
        check(!Native950WeaponPoison.validSaved(new byte[]{1, 5, 0, 0, 0, 10}) && !Native950WeaponPoison.validSaved(new byte[]{1, 1, 0, 0, 9, 0}), "Tag 151 validation");
        // Death clears the buff and its saved timer.
        java.util.Map<Object, Object> kept = new java.util.HashMap<Object, Object>(p.getTemporaryAttributtes());
        p.reset();
        putBackFixture(p, kept);
        Native950WeaponPoison.tick(p);
        check(Native950WeaponPoison.tierActive(p) == 0 && Native950FeatureState.stored(p).get(Native950WeaponPoison.TAG) == null, "Death clears Poisonous");
        // Cinderbane gloves: tier 2 on their own, weapon poison tier + 1 (tier 5 with +++).
        p.getEquipment().getItems().set(Equipment.SLOT_HANDS, new Item(41106));
        check(Native950WeaponPoison.effectiveTier(p) == 2, "Cinderbane gloves alone apply tier 2 poison");
        f.clear(); f.give(49121, 1); f.run(2); f.button(49121, 1); f.run(1);
        check(Native950WeaponPoison.effectiveTier(p) == 5, "Weapon poison+++ with cinderbane gloves = tier 5");
        check(Math.abs(Native950WeaponPoison.lifePoints(1000, 5, 0, 1) - 520) < 1e-9, "Tier 5 = 40% x 130% max");
        Native950WeaponPoison.reset(p);
        int id = -1;
        for (int candidate : new int[]{12353, 1, 2, 3}) if (Native950Conjures.poisonSusceptible(candidate)) { id = candidate; break; }
        check(id > 0, "No poison-susceptible diagnostic creature");
        f.clear(); f.level(Skills.ATTACK, 99); f.level(Skills.STRENGTH, 99); f.level(Skills.HITPOINTS, 99); f.level(Skills.DEFENCE, 99);
        CountingRolls rolls = new CountingRolls(2); // the proc, then one refresh-and-extra-hit, then the chain stops
        Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), rolls);
        NPC npc = NPC.createNative950(id, new WorldTile(p.getX() + 1, p.getY(), p.getPlane()), 1);
        World.addNative950Npc(npc); World.updateEntityRegion(npc);
        try {
            p.getEquipment().getItems().set(3, new Item(1205));
            combat.attach(p); combat.register(npc); npc.setHitpoints(50000);
            check(combat.attack(p, npc) == null, "Encounter with creature " + id);
            for (int t = 0; t < 20 && Native950WeaponPoison.poisonOn(p, npc) == null; t++) step(f, combat, npc);
            int[] state = Native950WeaponPoison.poisonOn(p, npc);
            check(state != null && state[0] == 2, "Cinderbane gloves with no weapon poison poison the creature at tier 2");
            check(state[1] == Native950WeaponPoison.HITS - 1 && state[3] == 1 && rolls.procs < 0, "Gloves: the poison hit refreshed and dealt one extra hit (state " + java.util.Arrays.toString(state) + ")");
        } finally {
            combat.detach(p); World.removeNative950Npc(npc); p.getEquipment().getItems().set(3, null);
            p.getEquipment().getItems().set(Equipment.SLOT_HANDS, null); Native950WeaponPoison.reset(p);
        }
    }

    private static void step(Native950ProductionUiAcceptance.Fixture f, Native950MeleeCombat c, NPC n) {
        f.player.resetMasks(); n.resetMasks(); Native950Abilities.tick(f.player); c.beforeMovement(); c.afterMovement(); Native950WeaponPoison.tick(f.player); f.drain();
    }

    /**
     * The headless fixture keeps its container/session wiring in the temporary attributes too; put those back (never the
     * weapon poison state, never an entry the restore already rebuilt) so only the profile decides what came back.
     */
    static void putBackFixture(Player p, java.util.Map<Object, Object> kept) {
        for (java.util.Map.Entry<Object, Object> e : kept.entrySet())
            if (!"skills11.weaponPoison".equals(e.getKey()) && !p.getTemporaryAttributtes().containsKey(e.getKey())) p.getTemporaryAttributtes().put(e.getKey(), e.getValue());
    }
    /** Save round trip: capture the feature state, encode, decode, drop every temporary attribute, then the login restore. */
    static void relog(Player p) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            Native950FeatureState.capture(p).encode(new DataOutputStream(bytes));
            Native950FeatureState loaded = Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
            java.util.Map<Object, Object> kept = new java.util.HashMap<Object, Object>(p.getTemporaryAttributtes());
            p.getTemporaryAttributtes().clear();
            loaded.restore(p);
            putBackFixture(p, kept);
        } catch (java.io.IOException e) { throw new AssertionError(e); }
    }
}
