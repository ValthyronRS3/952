package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 Firemaking acceptance (encrypted client input through the real router, real ticks, read-only 950 cache):
 * incense burning (Light / Overload, potency, timer, limit + override, the >50 minute confirm, the max-potency refusal,
 * the 15 s reminder and expiry), its buff-bar entries (RUNCLIENTSCRIPT 10624 / 4252 on structs 6938-6955 and the potency
 * varbits read by CS11077), checkpoint / relog / real death persistence, Tarromin's banked ashes on a new fire, and the
 * corrected "You can't light a fire here." message.
 */
public final class Native950FiremakingSkills15Acceptance {
    private static int checks;
    private static final int GUAM = 47699, TARROMIN = 47700, FELLSTALK = 47716;

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950FiremakingSkills15Acceptance <950-flat-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            Native950FiremakingIncense.verifyCacheBindings();
            check(Native950FiremakingIncense.available(), "incense identities pinned and verified");
            try (Native950QuestTestFixture f = new Native950QuestTestFixture("fm15", new WorldTile(3217, 3258, 0))) {
                mount(f);
                lightAndPotency(f);
                limitAndOverride(f);
                overload(f);
                fullBurner(f);
                levels(f);
                tarromin(f);
                blockedMessage(f);
                effectHooks(f);
                fireUse(f);
                lightingAndExtras(f);
                bowFires(f);
                beacons(f);
                expiry(f);
                persistence(f);
                death(f);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        if (CoresManager.getNative950Scheduler().failed() != 0) throw new AssertionError("Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " SKILLS15 Firemaking checks (incense burning, buff bar, persistence, Tarromin, messages)");
    }

    private static void mount(Native950QuestTestFixture f) {
        Native950BuffBar.attach(f.player); Native950BuffBar.bootstrap(f.player); f.run(1);
        check(Native950BuffBar.mounted(f.player), "buff bar mounted");
        f.level(Skills.FIREMAKING, 99);
        f.clearInventory(); f.frames.clear();
    }

    /** Light: one stick, 10 minutes, potency 1; +1 potency every 10 minutes; a second stick adds 10 minutes. */
    private static void lightAndPotency(Native950QuestTestFixture f) {
        f.give(GUAM, 20);
        f.itemOption(f.slot(GUAM), 1); f.run(1);
        check(f.amount(GUAM) == 19, "Light consumes exactly one stick");
        check(Native950FiremakingIncense.potency(f.player, Native950FiremakingIncense.Herb.GUAM) == 1, "a new incense starts at potency 1");
        int left = Native950FiremakingIncense.remainingTicks(f.player, Native950FiremakingIncense.Herb.GUAM);
        check(left >= 998 && left <= 1000, "base timer ten minutes (1,000 ticks), got " + left);
        check(script(f, 10624, 6938, 1), "RUNCLIENTSCRIPT 10624(6938, 1): Guam Incense joins the buff bar");
        check(script(f, 4252, 6938, 1000), "RUNCLIENTSCRIPT 4252(6938, 1000): ten-minute countdown into varc 6543");
        check(Integer.valueOf(1).equals(f.varbits.get(43703)), "VARBIT 43703 = 1: CS11077 potency stack for Guam");
        f.frames.clear();
        f.itemOption(f.slot(GUAM), 1); f.run(1);
        left = Native950FiremakingIncense.remainingTicks(f.player, Native950FiremakingIncense.Herb.GUAM);
        check(f.amount(GUAM) == 18 && left >= 1996 && left <= 1999, "a second stick adds ten minutes, got " + left);
        check(!script(f, 10624, 6938, 1) && scriptStruct(f, 4252, 6938), "re-lighting republishes only the countdown");
        f.run(1000);
        check(Native950FiremakingIncense.potency(f.player, Native950FiremakingIncense.Herb.GUAM) == 2
                && Integer.valueOf(2).equals(f.varbits.get(43703)), "potency rises to 2 after ten minutes of burning");
        check(Native950FiremakingIncense.chanceBasisPoints(f.player, Native950FiremakingIncense.Herb.GUAM) == 2000,
                "potency 2 Guam = 20 % extra-log chance (Template: 10 % per level)");
        f.frames.clear();
    }

    /** Level 70 allows one effect: a second herb asks which effect to override; Cancel keeps both sticks and the effect. */
    private static void limitAndOverride(Native950QuestTestFixture f) {
        f.level(Skills.FIREMAKING, 70);
        check(Native950FiremakingIncense.limit(f.player) == 1, "one effect below 71 Firemaking");
        f.give(TARROMIN, 10);
        f.itemOption(f.slot(TARROMIN), 1); f.run(1);
        check(f.dialogue() == 1188, "lighting past the limit opens the override choice");
        f.choose(2); f.run(1); // Cancel
        check(f.amount(TARROMIN) == 10 && Native950FiremakingIncense.active(f.player, Native950FiremakingIncense.Herb.GUAM)
                && !Native950FiremakingIncense.active(f.player, Native950FiremakingIncense.Herb.TARROMIN), "Cancel changes nothing");
        f.itemOption(f.slot(TARROMIN), 1); f.run(1);
        f.frames.clear();
        f.choose(1); f.run(1); // Override guam incense
        check(f.amount(TARROMIN) == 9, "override consumes the new stick");
        check(!Native950FiremakingIncense.active(f.player, Native950FiremakingIncense.Herb.GUAM)
                && Native950FiremakingIncense.potency(f.player, Native950FiremakingIncense.Herb.TARROMIN) == 1, "Guam replaced by Tarromin");
        check(script(f, 10624, 6938, 0) && script(f, 10624, 6939, 1) && Integer.valueOf(0).equals(f.varbits.get(43703)),
                "the overridden entry leaves the bar (10624(6938,0)), the new one joins (10624(6939,1))");
        f.level(Skills.FIREMAKING, 71);
        check(Native950FiremakingIncense.limit(f.player) == 2, "two effects from 71");
        f.level(Skills.FIREMAKING, 95);
        check(Native950FiremakingIncense.limit(f.player) == 3, "three effects from 95");
        f.itemOption(f.slot(GUAM), 1); f.run(1);
        check(f.dialogue() != 1188 && Native950FiremakingIncense.active(f.player, Native950FiremakingIncense.Herb.GUAM)
                && Native950FiremakingIncense.active(f.player, Native950FiremakingIncense.Herb.TARROMIN), "within the limit both burn");
        f.frames.clear();
    }

    /** Overload: six sticks, potency 4; at potency 4 it is refused with the transcript line and consumes nothing. */
    private static void overload(Native950QuestTestFixture f) {
        int before = f.amount(TARROMIN);
        int left = Native950FiremakingIncense.remainingTicks(f.player, Native950FiremakingIncense.Herb.TARROMIN);
        f.itemOption(f.slot(TARROMIN), 2); f.run(1);
        check(f.amount(TARROMIN) == before - 6, "Overload consumes six sticks");
        check(Native950FiremakingIncense.potency(f.player, Native950FiremakingIncense.Herb.TARROMIN) == 4
                && Integer.valueOf(4).equals(f.varbits.get(43704)), "Overload: potency 4 at once (VARBIT 43704 = 4)");
        int now = Native950FiremakingIncense.remainingTicks(f.player, Native950FiremakingIncense.Herb.TARROMIN);
        check(now >= left + 997 && now <= left + 1000, "Overload provides ten minutes");
        f.itemOption(f.slot(TARROMIN), 2); f.run(1);
        check(f.said("Your burner is already at max potency.") && f.amount(TARROMIN) == before - 6,
                "Transcript: overloading at max potency is refused and consumes nothing");
        f.clearInventory(); f.give(GUAM, 3);
        f.itemOption(f.slot(GUAM), 2); f.run(1);
        check(f.amount(GUAM) == 3 && Native950FiremakingIncense.potency(f.player, Native950FiremakingIncense.Herb.GUAM) == 1,
                "Overload needs six sticks");
        f.frames.clear();
    }

    /** Transcript: over 50 minutes left asks to confirm; Yes sets the timer to 60 minutes; No keeps the stick. */
    private static void fullBurner(Native950QuestTestFixture f) {
        f.give(GUAM, 10);
        for (int i = 0; i < 5; i++) { f.itemOption(f.slot(GUAM), 1); f.run(1); }
        int left = Native950FiremakingIncense.remainingTicks(f.player, Native950FiremakingIncense.Herb.GUAM);
        check(left > Native950FiremakingIncense.CONFIRM_ABOVE_TICKS && left <= Native950FiremakingIncense.MAX_TICKS, "burner above 50 minutes: " + left);
        int sticks = f.amount(GUAM);
        f.itemOption(f.slot(GUAM), 1); f.run(1);
        check(f.dialogue() == 1189, "item chat box for the almost-full burner");
        f.cont(); f.run(1);
        check(f.dialogue() == 1188, "then 'Use the incense sticks anyway?'");
        f.choose(2); f.run(1);
        check(f.amount(GUAM) == sticks, "No keeps the stick");
        f.itemOption(f.slot(GUAM), 1); f.run(1); f.cont(); f.run(1); f.choose(1); f.run(1);
        check(f.amount(GUAM) == sticks - 1 && Native950FiremakingIncense.remainingTicks(f.player, Native950FiremakingIncense.Herb.GUAM)
                >= Native950FiremakingIncense.MAX_TICKS - 1, "Yes sets the timer to 60 minutes");
        f.frames.clear();
    }

    private static void levels(Native950QuestTestFixture f) {
        f.level(Skills.FIREMAKING, 90);
        f.give(FELLSTALK, 2);
        f.itemOption(f.slot(FELLSTALK), 1); f.run(1);
        check(f.amount(FELLSTALK) == 2 && !Native950FiremakingIncense.active(f.player, Native950FiremakingIncense.Herb.FELLSTALK),
                "Fellstalk (cache level 91) refused at 90");
        f.level(Skills.FIREMAKING, 99);
        f.frames.clear();
    }

    /** Tarromin at potency 4 (100 %): the new fire's ashes go to the bank and none are left on the ground. */
    private static void tarromin(Native950QuestTestFixture f) {
        WorldTile tile = clearLine();
        f.move(tile.getX(), tile.getY(), 0);
        f.clearInventory(); f.give(1511, 1); f.give(590, 1);
        int banked = bankAmount(f, 592);
        f.itemOption(f.slot(1511), 2); f.run(6);
        WorldObject fire = World.getObjectWithSlot(tile, Region.OBJECT_SLOT_FLOOR);
        check(fire != null && fire.getId() == 70755, "the log fire is lit");
        check(bankAmount(f, 592) == banked + 1, "Tarromin incense banked the ashes as the fire was lit");
        f.run(205);
        check(World.getObjectWithSlot(tile, Region.OBJECT_SLOT_FLOOR) == null, "the fire burnt out");
        boolean ashes = false;
        for (com.rs.game.item.floor.FloorItem item : World.getRegion(tile.getRegionId()).getGroundItemsSafe())
            if (item.getId() == 592 && item.getTile().matches(tile)) ashes = true;
        check(!ashes, "no ashes are left behind when the fire burns out");
        f.frames.clear();
    }

    private static void blockedMessage(Native950QuestTestFixture f) {
        WorldTile tile = clearLine();
        f.move(tile.getX(), tile.getY(), 0);
        WorldObject blocker = new WorldObject(70755, 10, 0, tile.getX(), tile.getY(), 0);
        World.spawnObject(blocker);
        f.clearInventory(); f.give(1511, 1);
        f.itemOption(f.slot(1511), 2); f.run(2);
        check(f.said("You can't light a fire here.") && f.amount(1511) == 1, "wiki message 'You can't light a fire here.'");
        World.removeObject(blocker); f.run(1);
        f.frames.clear();
    }

    /**
     * The incense effects wired into shared systems, each through its real path: Torstol on an XP drop from a real
     * lighting action (Skills.addXp), Marrentill on a real poison hit (Poison.processPoison), Ranarr on the prayer-drain
     * bonus (Prayer.drainEquipmentBonus) and Lantadyme on potion timers (Native950PotionEffects.duration).
     */
    private static void effectHooks(Native950QuestTestFixture f) throws Exception {
        Native950FiremakingIncense.forget(f.player);
        f.level(Skills.FIREMAKING, 99);
        WorldTile tile = clearLine();
        f.move(tile.getX(), tile.getY(), 0);
        f.clearInventory(); f.give(1511, 1); f.give(590, 1);
        double before = f.xp(Skills.FIREMAKING);
        f.itemOption(f.slot(1511), 2); f.run(6);
        double plain = f.xp(Skills.FIREMAKING) - before;
        check(Math.abs(plain - 40) < 1e-6, "Logs light for 40 XP without incense, got " + plain);
        tile = clearLine(); f.move(tile.getX(), tile.getY(), 0);
        f.clearInventory(); f.give(47715, 6); f.give(1511, 1); f.give(590, 1);
        f.itemOption(f.slot(47715), 2); f.run(1);
        check(Native950FiremakingIncense.potency(f.player, Native950FiremakingIncense.Herb.TORSTOL) == 4, "Torstol overloaded");
        before = f.xp(Skills.FIREMAKING);
        f.itemOption(f.slot(1511), 2); f.run(6);
        double torstol = f.xp(Skills.FIREMAKING) - before;
        check(Math.abs(torstol - 40.8) < 1e-6, "potency 4 Torstol: 40 x 1.02 = 40.8 XP, got " + torstol);

        f.level(Skills.HITPOINTS, 99); f.player.refreshHitPoints();
        int hp = f.player.getMaxHitpoints();
        f.player.heal(hp); f.player.getPoison().makePoisoned(20); f.run(3);
        int plainHit = hp - f.player.getHitpoints();
        f.player.getPoison().reset(); f.player.heal(hp);
        f.give(47701, 6); f.itemOption(f.slot(47701), 2); f.run(1);
        if (f.dialogue() == 1188) { f.choose(1); f.run(1); } // limit 3 at 99: no prompt expected, tolerated for clarity
        check(Native950FiremakingIncense.potency(f.player, Native950FiremakingIncense.Herb.MARRENTILL) == 4, "Marrentill overloaded");
        f.player.getPoison().makePoisoned(20); f.run(3);
        int reduced = hp - f.player.getHitpoints();
        check(plainHit == 20 && reduced == 10, "potency 4 Marrentill halves a 20 poison hit (got " + plainHit + " then " + reduced + ")");
        f.player.getPoison().reset(); f.player.heal(hp);

        java.lang.reflect.Method bonus = com.rs.game.player.Prayer.class.getDeclaredMethod("drainEquipmentBonus");
        bonus.setAccessible(true);
        int base = (Integer) bonus.invoke(f.player.getPrayer());
        f.level(Skills.FIREMAKING, 99);
        Native950FiremakingIncense.forget(f.player);
        f.give(47703, 6); f.itemOption(f.slot(47703), 2); f.run(1);
        check((Integer) bonus.invoke(f.player.getPrayer()) == base + 4, "potency 4 Ranarr adds +4 to the prayer-drain bonus");
        f.give(47713, 6); f.itemOption(f.slot(47713), 2); f.run(1);
        check(Native950PotionEffects.duration(f.player, 360000L) == 480000L && Native950PotionEffects.duration(f.player, 300000L) == 300000L,
                "potency 4 Lantadyme: +2 minutes on a 6-minute potion, nothing on a 5-minute one");
        Native950FiremakingIncense.forget(f.player);
        f.frames.clear();
    }

    /**
     * Fire "Use" with raw food and logs opens the retail tool chooser 1179 (cards 25637 Cook / 24291 Add to bonfire), not a
     * chat menu; "Add to bonfire" burns every usable log in the backpack, continuing from one type to the next (wiki Fire).
     */
    private static void fireUse(Native950QuestTestFixture f) {
        Native950FiremakingIncense.forget(f.player);
        Native950FireSpirit.spawnRolls = n -> 1; // no fire spirits in this stage
        f.level(Skills.COOKING, 99); f.level(Skills.FIREMAKING, 99);
        WorldTile tile = clearLine();
        WorldObject fire = new WorldObject(70755, 10, 0, tile.getX(), tile.getY(), 0);
        World.spawnObject(fire);
        f.move(tile.getX() - 1, tile.getY(), 0);
        f.clearInventory(); f.give(317, 1); f.give(1511, 2); f.give(1521, 2);
        f.frames.clear();
        f.objectClick(fire, 5, fire.getId()); f.run(1);
        check(f.opened(1477, 736, 1179), "fire Use with food and logs opens the 'Choose a tool' interface 1179 (1477:736)");
        check(varc(f, 1703) == Native950FiremakingFireUse.COOK_CARD && varc(f, 1704) == Native950FiremakingFireUse.BONFIRE_CARD,
                "cards: 25637 Cook and 24291 Add to bonfire");
        check(f.dialogue() != 1188, "no 'Use fire' chat menu");
        double xp = f.xp(Skills.FIREMAKING);
        f.response(1179, 17); f.run(1);
        check(f.player.getActionManager().getAction() instanceof com.rs.game.player.actions.firemaking.Bonfire, "'Add to bonfire' starts tending the fire");
        f.run(60);
        check(f.amount(1511) == 0 && f.amount(1521) == 0 && f.amount(317) == 1, "both log types burnt in one run, the food untouched");
        check(Math.abs(f.xp(Skills.FIREMAKING) - xp - (2 * 50 + 2 * 85) * 1.0) < 1e-6, "bonfire XP for 2 logs + 2 oak (50, 85 each)");
        // Fire Use with two log types and no food: no chooser and no chat menu, the run starts at once.
        f.clearInventory(); f.give(1521, 1); f.give(1511, 1); f.frames.clear();
        Native950FiremakingFireUse.close(f.player);
        f.objectClick(fire, 5, fire.getId()); f.run(1);
        check(!f.opened(1477, 736, 1179) && f.dialogue() != 1188
                && f.player.getActionManager().getAction() instanceof com.rs.game.player.actions.firemaking.Bonfire, "logs only: tending starts without a menu");
        f.run(30);
        check(f.amount(1511) == 0 && f.amount(1521) == 0, "oak first (backpack order), then the normal log");
        f.player.getActionManager().forceStop();
        World.removeObject(fire); f.run(1);
        f.frames.clear();
    }
    /**
     * All Fired Up beacons through encrypted object clicks on the map's own multilocs: Add-logs (20 same-type logs,
     * Transcript:Beacon refusals), Light (tinderbox, per-beacon + network XP), the dying / out timeline from the burn table,
     * the five-log restore, the sixth-beacon jingle 12223 and the saved loaded logs.
     */
    private static void beacons(Native950QuestTestFixture f) throws Exception {
        Native950FiremakingIncense.forget(f.player);
        f.level(Skills.FIREMAKING, 99);
        check(Native950FiremakingBeacons.verified(), "14 beacon multilocs with their varbits and transforms verified");
        if (System.getProperty("fm.beaconscan") != null) { for (int i = 0; i < 14; i++) try { beacon(f, i); System.out.println("REACH beacon " + i + " at " + f.player); } catch (AssertionError e) { System.out.println("NOREACH " + e.getMessage().substring(0, Math.min(200, e.getMessage().length()))); } }
        WorldObject salve = beacon(f, 1); // Rag and Bone Man (the River Salve beacon has no reachable tile in this map: LIMIT)
        f.clearInventory(); f.give(1512, 20); f.give(590, 1); f.frames.clear();
        f.objectClick(salve, 1, ObjectDefinitionsTransform(salve, 0)); f.run(2);
        check(f.said("Banknotes may be paper, but you can't burn them on the beacon."), "Transcript:Beacon noted-logs refusal");
        f.clearInventory(); f.give(1511, 19); f.give(590, 1); f.frames.clear();
        f.objectClick(salve, 1, ObjectDefinitionsTransform(salve, 0)); f.run(2);
        check(f.said("You must have 20 of the same type of log which you have the Firemaking level to burn.") && f.amount(1511) == 19, "Transcript:Beacon 20-logs refusal");
        f.give(1511, 1); f.frames.clear();
        f.objectClick(salve, 1, ObjectDefinitionsTransform(salve, 0)); f.run(2);
        check(f.amount(1511) == 0 && Integer.valueOf(1).equals(f.varbits.get(13532)), "Add-logs loads 20 logs (VARBIT 13532 = 1, 'Light')");
        byte[] saved = Native950FeatureState.stored(f.player).get(Native950FiremakingBeacons.TAG);
        check(saved != null && saved[2] == 1, "loaded logs saved in feature tag 340");
        double xp = f.xp(Skills.FIREMAKING);
        f.objectClick(salve, 1, ObjectDefinitionsTransform(salve, 1)); f.run(2);
        check(Integer.valueOf(2).equals(f.varbits.get(13532)), "Light: VARBIT 13532 = 2 (burning beacon)");
        check(Math.abs(f.xp(Skills.FIREMAKING) - xp - (235.8 + 608.4) / 1.05) < 1e-6, "lighting XP 235.8 + network 608.4 published with ring+gloves (/1.05)");
        f.run(560 - 2);
        check(Integer.valueOf(3).equals(f.varbits.get(13532)), "logs: dying after 5 min 36 s (VARBIT 13532 = 3)");
        f.give(1511, 5); f.objectClick(salve, 1, ObjectDefinitionsTransform(salve, 3)); f.run(2);
        check(f.amount(1511) == 0 && Integer.valueOf(2).equals(f.varbits.get(13532)), "five logs restore the dying beacon");
        f.run(1272);
        check(Integer.valueOf(0).equals(f.varbits.get(13532)) && Native950FiremakingBeacons.stage(f.player, 1) == Native950FiremakingBeacons.EMPTY,
                "after 12 min 42 s the beacon is out (VARBIT 13532 = 0)");
        // Six beacons at once: the sixth plays the Ring of Fire jingle.
        f.frames.clear();
        for (int i = 1; i <= 6; i++) {
            WorldObject b = beacon(f, i);
            f.clearInventory(); f.give(1511, 20); f.give(590, 1);
            f.objectClick(b, 1, ObjectDefinitionsTransform(b, 0)); f.run(1);
            f.objectClick(b, 1, ObjectDefinitionsTransform(b, 1)); f.run(1);
        }
        check(Native950FiremakingBeacons.litCount(f.player) == 6, "six beacons lit at once");
        check(f.audio().contains(Native950FiremakingBeacons.RING_JINGLE), "jingle 12223 'Ring of Fire (All Fired Up)' on the sixth beacon");
        int[] due = Native950FiremakingBeacons.rewardsDue(f.player);
        check(due.length == 1 && due[0] == 13659, "six lit beacons earn the ring of fire from King Roald III");
        f.clearInventory();
        int[] given = Native950FiremakingBeacons.claim(f.player);
        check(given.length == 1 && given[0] == 13659 && f.amount(13659) == 1, "claim hands over the ring of fire");
        check(Native950FiremakingBeacons.claim(f.player).length == 0, "no second ring while one is owned");
        f.clearInventory();
        Native950FiremakingBeacons.forget(f.player);
        check(Native950FiremakingBeacons.claim(f.player).length == 1 && f.amount(13659) == 1, "a lost ring is reclaimable (earned flag saved in tag 340)");
        Native950FiremakingBeacons.forget(f.player);
        f.frames.clear();
    }
    static WorldObject beacon(Native950QuestTestFixture f, int index) {
        int[] row = Native950FiremakingBeacons.BEACONS[index];
        WorldTile at = new WorldTile(row[2], row[3], 0);
        f.move(row[2] - 1, row[3] - 1, 0);
        WorldObject o = World.getObjectWithType(at, 10);
        if (o == null || o.getId() != row[0]) throw new AssertionError("beacon " + index + " not in the map at " + at + ": " + o);
        // A free tile on the 3x3 border, from which the object strategy needs no steps (the router's own reach).
        for (int dx = -3; dx <= 5; dx++) for (int dy = -3; dy <= 5; dy++) {
            if (dx >= 0 && dx <= 2 && dy >= 0 && dy <= 2) continue;
            int x = row[2] + dx, y = row[3] + dy;
            if (!World.isFloorFree(0, x, y, 1)) continue;
            f.move(x, y, 0);
            if (com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, x, y, 0, 1,
                    new com.rs.game.route.strategy.ObjectStrategy(o), false) == 0) return o;
        }
        StringBuilder why = new StringBuilder();
        for (int dx = -1; dx <= 3; dx++) for (int dy = -1; dy <= 3; dy++) {
            int x = row[2] + dx, y = row[3] + dy;
            why.append(" ").append(dx).append(",").append(dy).append(":").append(World.isFloorFree(0, x, y, 1) ? "free" : "blocked");
            if (World.isFloorFree(0, x, y, 1)) why.append("/").append(com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, x, y, 0, 1,
                    new com.rs.game.route.strategy.ObjectStrategy(o), false));
        }
        throw new AssertionError("no reach tile for beacon " + index + why);
    }
    static int ObjectDefinitionsTransform(WorldObject o, int state) { return com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(o.getId()).transforms[state]; }

    /** Barbarian bow fires: encrypted item-on-item bow on log, bow levels, verbatim refusals, sequence 6713. */
    private static void bowFires(Native950QuestTestFixture f) {
        Native950FiremakingIncense.forget(f.player);
        Native950FireSpirit.spawnRolls = n -> 1;
        WorldTile tile = clearLine(); f.move(tile.getX(), tile.getY(), 0);
        f.level(Skills.FIREMAKING, 20);
        f.clearInventory(); f.give(1511, 1); f.give(841, 1);
        f.useItemOnItem(841, 1511); f.run(4);
        check(f.amount(1511) == 1 && f.said("You need level 21 Firemaking to light these logs with a bow."), "bow fires need level 21 for normal logs");
        f.level(Skills.FIREMAKING, 99);
        f.frames.clear(); spyOn(f); f.player.getTemporaryAttributtes().remove("Fire");
        double xp = f.xp(Skills.FIREMAKING);
        f.useItemOnItem(841, 1511); f.run(6);
        WorldObject fire = World.getObjectWithSlot(tile, Region.OBJECT_SLOT_FLOOR);
        check(fire != null && fire.getId() == 70755 && f.amount(841) == 1 && f.amount(590) == 0, "a shortbow lights the log without a tinderbox and is kept");
        check(Math.abs(f.xp(Skills.FIREMAKING) - xp - 40) < 1e-6, "no extra experience: 40 XP as with a tinderbox");
        check(sequenceIn(f, Native950FiremakingBowFires.SEQUENCE), "bow-fire sequence 6713 (ignition frame sounds 27608/30083)");
        spy.stop(); spy = null;
        String[][] refusals = {{"11235", "The innate darkness of the bow sucks all the heat from your firemaking attempt. You realise that this type of bow is useless for firelighting."},
                {"2883", "This bow is vast, clumsy, and most of a tree. You realise that this type of bow is useless for firelighting."},
                {"4212", "The bow resists all attempts to light the fire."}, {"10280", "Nothing interesting happens."}};
        for (String[] row : refusals) {
            int bow = Integer.parseInt(row[0]);
            f.clearInventory(); f.give(1521, 1); f.give(bow, 1); f.frames.clear();
            f.useItemOnItem(bow, 1521); f.run(2);
            check(f.amount(1521) == 1 && f.said(row[1]), "bow " + bow + ": '" + row[1] + "'");
        }
        f.clearInventory(); f.run(200); f.frames.clear();
    }

    /** Lighting sequences on the wire, the Prifddinas bonfire's saved logs (with XP) and light-source Extinguish. */
    private static void lightingAndExtras(Native950QuestTestFixture f) {
        Native950FiremakingIncense.forget(f.player);
        f.level(Skills.FIREMAKING, 99);
        WorldTile tile = clearLine(); f.move(tile.getX(), tile.getY(), 0);
        f.clearInventory(); f.give(1511, 1); f.give(590, 1); f.frames.clear(); spyOn(f);
        f.player.getTemporaryAttributtes().remove("Fire"); // the wall-clock line-firemaking window of the previous stage's fire
        f.itemOption(f.slot(1511), 2); f.run(1);
        check(sequenceIn(f, 16700), "tinderbox lighting sequence 16700 in the PLAYER_INFO animation mask (its frame sounds 9763 play client-side)");
        f.run(6);
        tile = clearLine(); f.move(tile.getX(), tile.getY(), 0);
        f.clearInventory(); f.give(1511, 1);
        f.player.getEquipment().getItems().set(3, new Item(39649, 1)); f.player.getEquipment().refresh(3);
        f.frames.clear(); spyOn(f); f.player.getTemporaryAttributtes().remove("Fire");
        f.itemOption(f.slot(1511), 2); f.run(1);
        check(sequenceIn(f, 30200) && !sequenceIn(f, 16700), "a wielded pyro-matic lights with sequence 30200 (its held model 39651)");
        f.run(6);
        f.player.getEquipment().getItems().set(3, null); f.player.getEquipment().refresh(3);
        spy.stop(); spy = null;

        // Prifddinas (Tower of Voices) bonfire: saves a log on a winning roll and still pays the XP.
        WorldObject prif = new WorldObject(110269, 10, 0, f.player.getX() + 1, f.player.getY(), 0);
        World.spawnObject(prif);
        check(Native950FiremakingSkills15.prifddinasBonfire(prif), "110269 is a pinned Prifddinas permanent bonfire");
        java.util.function.IntUnaryOperator old = Native950Firemaking.rolls;
        try {
            Native950FireSpirit.spawnRolls = n -> 1;
            Native950Firemaking.rolls = n -> 0;
            f.clearInventory(); f.give(1511, 3);
            double xp = f.xp(Skills.FIREMAKING);
            check(Native950Bonfire.start(f.player, com.rs.game.player.actions.firemaking.defs.Log.NORMAL, prif), "bonfire started on the Prifddinas bonfire");
            f.run(1);
            check(f.amount(1511) == 3 && Math.abs(f.xp(Skills.FIREMAKING) - xp - 52) < 1e-6,
                    "a saved log keeps the log and still pays the five-player bonfire XP (50 x 1.04)");
            Native950Firemaking.rolls = n -> 50;
            f.run(11);
            check(f.amount(1511) == 2, "a losing roll burns the log");
            f.player.getActionManager().forceStop();
        } finally { Native950Firemaking.rolls = old; }
        World.removeObject(prif); f.run(1);

        // Extinguish: the oil lantern back to "Oil lantern (oil)" with Transcript:Oil lantern's line.
        f.clearInventory(); f.give(4539, 1);
        int option = 0; String[] ops = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(4539).inventoryOptions;
        for (int i = 0; i < ops.length; i++) if ("Extinguish".equals(ops[i])) option = i + 1;
        check(option > 0, "the lit oil lantern carries the cached Extinguish option");
        f.itemOption(f.slot(4539), option); f.run(1);
        check(f.amount(4539) == 0 && f.amount(4537) == 1 && f.said("You extinguish the lantern."), "Extinguish returns the unlit lantern");
        f.give(590, 1);
        f.itemOption(f.slot(4537), 1); f.run(1);
        check(f.amount(4539) == 1, "and it lights again");
        f.clearInventory(); f.frames.clear();
    }
    /**
     * The fixture resets masks at the end of each tick and sends no PLAYER_INFO (Native950QWolfWhistleAcceptance), so a
     * world task processed after the tick's input and before the reset records the player's animation mask; the native
     * session encodes exactly that mask (Native950PlayerMasks.writeAnimation, bit 0x8).
     */
    private static final java.util.List<Integer> SEQUENCES = new java.util.ArrayList<Integer>();
    private static com.rs.game.tasks.WorldTask spy;
    static void spyOn(final Native950QuestTestFixture f) {
        SEQUENCES.clear();
        if (spy != null) spy.stop();
        spy = new com.rs.game.tasks.WorldTask() {
            @Override public void run() {
                com.rs.game.Animation a = f.player.getNextAnimation();
                if (a != null && a.getIds() != null && a.getIds().length > 0) SEQUENCES.add(a.getIds()[0]);
            }
        };
        com.rs.game.tasks.WorldTasksManager.schedule(spy, 0, 0);
    }
    static boolean sequenceIn(Native950QuestTestFixture f, int sequence) { return SEQUENCES.contains(sequence); }
    static int varc(Native950QuestTestFixture f, int id) {
        int value = Integer.MIN_VALUE;
        for (Native950QuestTestFixture.Frame frame : f.frames) {
            byte[] b = frame.body;
            if (frame.kind == ServerPacket.CLIENT_SETVARC_LARGE && b.length == 6
                    && (((b[0] & 255) << 8) | ((b[1] - 128) & 255)) == id)
                value = ((b[3] & 255) << 24) | ((b[2] & 255) << 16) | ((b[5] & 255) << 8) | (b[4] & 255);
            if (frame.kind == ServerPacket.CLIENT_SETVARC_SMALL && b.length == 3 && ((b[0] & 255) | ((b[1] & 255) << 8)) == id)
                value = (byte) (128 - (b[2] & 255));
        }
        return value;
    }

    /** The 15 s reminder and expiry: the entry leaves the bar and the potency varbit clears. */
    private static void expiry(Native950QuestTestFixture f) {
        Native950FiremakingIncense.forget(f.player);
        f.clearInventory(); f.give(GUAM, 1);
        f.itemOption(f.slot(GUAM), 1); f.run(1);
        f.frames.clear();
        f.run(1000 - 2 - Native950FiremakingIncense.REMINDER_TICKS);
        check(!f.said("about to burn out"), "no reminder before the last 15 seconds");
        f.run(2);
        check(f.said("Your guam incense is about to burn out."), "15 s reminder (22 January 2024 patch)");
        f.run(Native950FiremakingIncense.REMINDER_TICKS + 1);
        check(!Native950FiremakingIncense.active(f.player, Native950FiremakingIncense.Herb.GUAM)
                && script(f, 10624, 6938, 0) && Integer.valueOf(0).equals(f.varbits.get(43703)), "expired incense leaves the buff bar");
        f.frames.clear();
    }

    /** Checkpoint + relog through the real save codec: remaining time and potency survive and replay on the bar. */
    private static void persistence(Native950QuestTestFixture f) throws Exception {
        Native950FiremakingIncense.forget(f.player);
        f.clearInventory(); f.give(TARROMIN, 6); f.give(GUAM, 1);
        f.itemOption(f.slot(TARROMIN), 2); f.run(1);
        f.itemOption(f.slot(GUAM), 1); f.run(10);
        int tarLeft = Native950FiremakingIncense.remainingTicks(f.player, Native950FiremakingIncense.Herb.TARROMIN);
        byte[] saved = Native950FiremakingState.capture(f.player);
        check(saved != null && saved[0] == 2 && Native950FiremakingState.validSaved(saved), "tag 181 version 2 carries the burning incense");
        Native950QuestTestFixture g = f.relog("fm15b");
        try {
            check(Native950FiremakingIncense.remainingTicks(g.player, Native950FiremakingIncense.Herb.TARROMIN) == tarLeft
                    && Native950FiremakingIncense.potency(g.player, Native950FiremakingIncense.Herb.TARROMIN) == 4
                    && Native950FiremakingIncense.potency(g.player, Native950FiremakingIncense.Herb.GUAM) == 1,
                    "relog keeps remaining time and potency (the timer does not run while logged out)");
            Native950BuffBar.attach(g.player); Native950BuffBar.bootstrap(g.player);
            Native950FiremakingBoosts.pushRestoredFirelighter(g.player); g.run(1);
            check(script(g, 10624, 6939, 1) && script(g, 4252, 6939, tarLeft) && Integer.valueOf(4).equals(g.varbits.get(43704)),
                    "restored Tarromin republished on the mounted bar with its remaining time and potency");
            g.run(3);
            check(Native950FiremakingIncense.remainingTicks(g.player, Native950FiremakingIncense.Herb.TARROMIN) == tarLeft - 3, "countdown resumes after login");
            Native950FiremakingIncense.forget(g.player);
        } finally { g.close(); }
    }

    /** "The effects from incense sticks are not cleared upon death." - the real Player.reset(true) seam. */
    private static void death(Native950QuestTestFixture f) throws Exception {
        try (Native950QuestTestFixture d = new Native950QuestTestFixture("fm15death", new WorldTile(3217, 3258, 0), 2)) {
            Native950BuffBar.attach(d.player); Native950BuffBar.bootstrap(d.player); d.run(1);
            d.level(Skills.FIREMAKING, 99);
            d.give(GUAM, 1); d.itemOption(d.slot(GUAM), 1); d.run(5);
            int left = Native950FiremakingIncense.remainingTicks(d.player, Native950FiremakingIncense.Herb.GUAM);
            d.player.reset(true);
            Native950BuffBar.attach(d.player); Native950BuffBar.bootstrap(d.player); d.frames.clear(); d.run(1);
            check(Native950FiremakingIncense.potency(d.player, Native950FiremakingIncense.Herb.GUAM) == 1
                    && Math.abs(Native950FiremakingIncense.remainingTicks(d.player, Native950FiremakingIncense.Herb.GUAM) - left) <= 2,
                    "death keeps the burning incense");
            check(script(d, 10624, 6938, 1), "the kept incense returns to the buff bar after death");
            Native950FiremakingIncense.forget(d.player);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static WorldTile clearLine() {
        for (int dy = -6; dy <= 6; dy++) for (int dx = -6; dx <= 6; dx++) {
            int x = 3217 + dx, y = 3258 + dy; boolean ok = true;
            for (int step = 0; step >= -2 && ok; step--)
                ok = World.canMoveNPC(0, x + step, y, 1) && World.getObjectWithSlot(new WorldTile(x + step, y, 0), Region.OBJECT_SLOT_FLOOR) == null;
            if (ok) return new WorldTile(x, y, 0);
        }
        throw new AssertionError("no clear lighting line near 3217,3258");
    }
    private static int bankAmount(Native950QuestTestFixture f, int id) {
        Item item = f.player.getBank().getItem(id);
        return item == null ? 0 : item.getAmount();
    }
    /** RUNCLIENTSCRIPT with two int args: body 'i','i',0, arg1, arg0, script. */
    static boolean script(Native950QuestTestFixture f, int script, int arg0, int arg1) {
        for (Native950QuestTestFixture.Frame frame : f.frames) {
            byte[] b = frame.body;
            if (frame.kind != ServerPacket.RUNCLIENTSCRIPT || b.length != 15 || b[0] != 'i' || b[1] != 'i' || b[2] != 0) continue;
            if (Native950QuestTestFixture.be(b, 11) == script && Native950QuestTestFixture.be(b, 7) == arg0 && Native950QuestTestFixture.be(b, 3) == arg1) return true;
        }
        return false;
    }
    static boolean scriptStruct(Native950QuestTestFixture f, int script, int arg0) {
        for (Native950QuestTestFixture.Frame frame : f.frames) {
            byte[] b = frame.body;
            if (frame.kind == ServerPacket.RUNCLIENTSCRIPT && b.length == 15 && Native950QuestTestFixture.be(b, 11) == script
                    && Native950QuestTestFixture.be(b, 7) == arg0) return true;
        }
        return false;
    }
    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError("FAIL: " + what);
        checks++;
    }
}
