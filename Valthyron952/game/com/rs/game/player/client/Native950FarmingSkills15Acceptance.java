package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS15 Farming acceptance (4 Oct 2026): every behaviour the pass changed, driven through real encrypted client input
 * (object options, item-on-object) on a real session with real ticks against the read-only 950 cache. The checks are
 * soft (every failure is listed) so the negative control against master shows each missing behaviour; the program
 * fails when any check fails. Reflection reaches the pass's RNG pins, so the class also compiles against master.
 *
 * Sources: [[Weeds]] (raking chance, floor weed), [[Vine frame]], [[Nightshade patch]], [[Farming]] 6 May 2025 (Guide,
 * frames kept), 18 Jul 2016 / 16 Sep 2019 (no check-health delay), [[Bogwart spore]], [[Mourning lily seed]],
 * [[Mushroom patch]] (achievement protections), cache sequences 2283 (bucket), 2272 (trowel), 3683 (hammer).
 */
public final class Native950FarmingSkills15Acceptance {
    private static int checks;
    private static final List<String> failures = new ArrayList<>();
    private static final String S15 = "com.rs.game.player.client.Native950FarmingSkills15";

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950FarmingSkills15Acceptance <950-flat-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950Farming.verifyCacheBindings();
            final Native950QuestTestFixture f = new Native950QuestTestFixture("s15farm", new WorldTile(3052, 3305, 0));
            Native950QuestTestFixture last = f;
            try {
                f.level(Skills.FARMING, 99);
                section("raking", () -> raking(f));
                section("gather branches", () -> gatherBranches(f));
                section("guide", () -> guide(f));
                section("animations", () -> animations(f));
                section("check health", () -> checkHealth(f));
                section("nightshade", () -> nightshade(f));
                section("vine frame", () -> vineFrame(f));
                section("havenhythe", () -> havenhythe(f));
                section("protections", () -> protections(f));
                section("urn teleports", () -> urns(f));
                section("seedlings", () -> seedlings(f));
                section("gardeners", () -> gardeners(f));
                Native950QuestTestFixture after = section2("relog codec", () -> relog(f));
                if (after != null) last = after;
            } finally {
                pin("rakeRolls", b -> java.util.concurrent.ThreadLocalRandom.current().nextInt(b), true);
                try { last.close(); } catch (RuntimeException closed) { }
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler healthy");
        if (!failures.isEmpty()) {
            System.out.println("FAIL: " + failures.size() + " of " + checks + " SKILLS15 farming checks failed:");
            for (String s : failures) System.out.println("  - " + s);
            System.exit(1);
        }
        System.out.println("PASS: " + checks + " SKILLS15 farming checks: raking chance + floor weed, Gather-Branches, Guide -> Farming skill guide (Herbs filter), "
                + "compost/sapling/pot sequences, instant fruit-tree check, nightshade gloves, vine frames, Havenhythe patches + bogwart/mourning lily, "
                + "achievement-reward protections and doubled mushrooms, farming urn teleport sequences, seedlings as backpack actions, gardener Pay/Talk to transcripts "
                + "(directional Pay, weeding service, tree removal), Plant Power + frame flags through the real save codec.");
    }

    // ------------------------------------------------------------------ harness

    interface Body { void run() throws Exception; }
    interface Body2 { Native950QuestTestFixture run() throws Exception; }
    static void section(String name, Body b) {
        try { b.run(); } catch (Throwable t) { failures.add(name + ": aborted - " + t); checks++; }
    }
    static Native950QuestTestFixture section2(String name, Body2 b) {
        try { return b.run(); } catch (Throwable t) { failures.add(name + ": aborted - " + t); checks++; return null; }
    }
    static void check(boolean ok, String what) { checks++; if (!ok) failures.add(what); }

    /** Sets a static IntUnaryOperator of the SKILLS15 class; on master the class is absent and the check fails. */
    static boolean pin(String field, IntUnaryOperator op, boolean quiet) {
        try {
            java.lang.reflect.Field fl = Class.forName(S15).getDeclaredField(field); fl.setAccessible(true); fl.set(null, op); return true;
        } catch (ReflectiveOperationException e) { if (!quiet) check(false, "SKILLS15 hook " + field + " present"); return false; }
    }

    static WorldObject patch(int id, int x, int y) {
        for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) {
            WorldTile t = new WorldTile(x + dx, y + dy, 0); World.getRegion(t.getRegionId(), true);
            for (int slot = 0; slot < 4; slot++) { WorldObject o = World.getObjectWithSlot(t, slot); if (o != null && o.getId() == id) return o; }
        }
        throw new AssertionError("No map object " + id + " near " + x + "," + y);
    }
    static void reset(Native950QuestTestFixture f) {
        f.input.walking(); f.player.getActionManager().forceStop(); f.player.unlock(); f.clearInventory();
        for (int s = 0; s < 19; s++) f.player.getEquipment().getItems().set(s, null);
        f.player.getEquipment().refresh(); f.player.getBank().bankTabs = new Item[][]{new Item[0]};
        Native950Farming.restore(f.player, Collections.<Native950Farming.Plot>emptyList());
        f.player.setHitpoints(f.player.getMaxHitpoints()); f.run(1); f.frames.clear();
    }
    static void put(Native950QuestTestFixture f, Native950Farming.Plot... rows) {
        Native950Farming.restore(f.player, Arrays.asList(rows)); Native950Farming.refresh(f.player); f.drain(); f.frames.clear();
    }
    static Native950Farming.Plot empty(WorldObject o) { return new Native950Farming.Plot(o.getId(), o.getX(), o.getY(), o.getPlane(), 0, 0, true, 0, 0, 0, System.currentTimeMillis()); }
    static Native950Farming.Plot grown(WorldObject o, int seed, int extraFlags, int picks, int lives) {
        Native950Farming.Crop c = Native950Farming.crop(seed); long now = System.currentTimeMillis();
        int flags = extraFlags | (c.cycles << 13) | (picks << 6) | (c.usesHarvestLives() ? Native950Farming.LIVES : 0);
        return new Native950Farming.Plot(o.getId(), o.getX(), o.getY(), o.getPlane(), seed, now - c.growMillis - 60000, true, 0, c.usesHarvestLives() ? lives : 1, flags, now);
    }
    static Native950Farming.Plot plot(Native950QuestTestFixture f, WorldObject o) { return Native950Farming.plot(f.player, o); }
    static int drawn(Native950QuestTestFixture f, WorldObject o) { return Native950Farming.definition(f.player, o).id; }
    /** The value the client renders for the patch varbit, decoded from the parent varp the session sent. */
    static int shown(Native950QuestTestFixture f, WorldObject o) {
        VarBitDefinitions v = VarBitDefinitions.getClientVarpBitDefinitions(o.getDefinitions().configFileId);
        Integer varp = f.varps.get(v.baseVar); if (varp == null) return -1;
        return (varp >>> v.startBit) & ((1 << (v.endBit - v.startBit + 1)) - 1);
    }
    /** One {@link Native950QuestTestFixture#run} tick per entry, recording the player sequence the update mask carries. */
    static List<Integer> ticks(Native950QuestTestFixture f, int n) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            f.input.beginTick(); f.player.processEntity(); f.player.processEntityUpdate(); f.input.afterMovement();
            WorldTasksManager.processTasks(); Native950QuestNpcs.worldTick();
            Animation a = f.player.getNextAnimation(); out.add(a == null ? Integer.MIN_VALUE : a.getIds()[0]);
            f.channel.write(Native950Packets.tickEnd()); f.drain(); f.player.resetMasks();
        }
        return out;
    }
    static int weedsOnFloor(Native950QuestTestFixture f) {
        int n = 0; List<FloorItem> items = World.getRegion(f.player.getRegionId()).getGroundItemsSafe();
        if (items != null) for (FloorItem i : items) if (i.getId() == Native950Farming.WEEDS && i.getTile().matches(f.player)) n += i.getAmount();
        return n;
    }
    static boolean varc(Native950QuestTestFixture f, int id, int value) {
        for (Native950QuestTestFixture.Frame fr : f.frames) {
            byte[] b = fr.body;
            if (fr.kind == ServerPacket.CLIENT_SETVARC_SMALL && b.length == 3 && ((b[0] & 255) | ((b[1] & 255) << 8)) == id && ((128 - (b[2] & 255)) & 255) == (value & 255)) return true;
            if (fr.kind == ServerPacket.CLIENT_SETVARC_LARGE && b.length == 6 && ((((b[0] & 255) << 8) | ((b[1] - 128) & 255)) == id)
                    && (((b[3] & 255) << 24) | ((b[2] & 255) << 16) | ((b[5] & 255) << 8) | (b[4] & 255)) == value) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ raking ([[Weeds]])

    static void raking(Native950QuestTestFixture f) {
        reset(f); f.level(Skills.FARMING, 1);
        WorldObject o = patch(8550, 3050, 3307); f.approach(o); f.frames.clear();
        f.give(Native950Farming.RAKE, 1);
        boolean hook = pin("rakeRolls", b -> b - 1, false); // every attempt misses
        f.objectClick(o, 1, drawn(f, o)); List<Integer> seq = ticks(f, 9);
        check(hook && f.amount(Native950Farming.WEEDS) == 0 && !plot(f, o).cleared, "Failed rake attempts pull no weed (low 180 / high 255 roll)");
        check(Collections.frequency(seq, 2273) >= 3, "Every rake attempt plays rake sequence 2273 (holds 5341, frame sound 6521): " + seq);
        pin("rakeRolls", b -> 0, true); // every attempt hits
        f.player.getActionManager().forceStop(); f.objectClick(o, 1, drawn(f, o)); f.run(10);
        check(f.amount(Native950Farming.WEEDS) == 3 && plot(f, o).cleared, "Successful attempts pull the three weeds into the backpack");
        check(Native950FarmingSkills15Acceptance.chance(1) > 0.70 && chance(1) < 0.71 && chance(99) > 0.999, "Rake chance 180/255 at level 1, certain at 99");
        // Full backpack: "succeeding will give 1 weed (to your inventory or the floor)".
        reset(f); f.level(Skills.FARMING, 99); f.approach(o); f.give(Native950Farming.RAKE, 1);
        for (int i = 0; i < 27; i++) f.give(1511, 1);
        pin("rakeRolls", b -> 0, true); f.frames.clear();
        f.objectClick(o, 1, drawn(f, o)); f.run(10);
        check(plot(f, o).cleared && weedsOnFloor(f) == 3, "A full backpack drops each raked weed on the floor and the patch is cleared (floor=" + weedsOnFloor(f) + ")");
        pin("rakeRolls", b -> java.util.concurrent.ThreadLocalRandom.current().nextInt(b), true);
    }
    /** [[Module:Skilling success chart]]: stat_random(180,255,level) * 10000 / 2550001. */
    static double chance(int level) { return Native950Farming.statRandom(180, 255, level) * 10000.0 / 2550001; }

    // ------------------------------------------------------------------ willow Gather-Branches

    static void gatherBranches(Native950QuestTestFixture f) {
        reset(f); WorldObject o = patch(8389, 3003, 3372); f.approach(o);
        put(f, grown(o, 5313, Native950Farming.CHECKED, 3, 1));
        f.give(Native950Farming.SECATEURS, 1); f.run(1);
        String[] ops = Native950Farming.definition(f.player, o).options;
        check(ops != null && "Gather-Branches".equals(ops[4]), "Grown willow morph carries op5 Gather-Branches (cache)");
        f.objectClick(o, 5, drawn(f, o)); f.run(5);
        check(f.amount(5933) == 3 && plot(f, o).picks() == 0, "Gather-Branches cuts the three grown willow branches (" + f.amount(5933) + ")");
    }

    // ------------------------------------------------------------------ Guide

    static void guide(Native950QuestTestFixture f) {
        reset(f); WorldObject o = patch(8150, 3058, 3311); f.approach(o); f.frames.clear();
        String[] ops = Native950Farming.definition(f.player, o).options;
        check(ops != null && "Guide".equals(ops[3]), "Herb patch morph carries op4 Guide (cache)");
        f.objectClick(o, 4, drawn(f, o)); f.run(2);
        check(varc(f, 6483, 21) && varc(f, 6484, 8), "Guide presets the Farming guide (varc 6483=21) with the Herbs category (varc 6484=8, enum 5438)");
        check(f.opened(1477, 716, 1448), "Guide opens the Hero shell 1448 on 1477:716 (Skills page)");
        check(!f.said("This herb patch is ready"), "Guide no longer prints the Inspect text");
        f.player.getInterfaceManager().closeNative950SkillGuide(); f.run(1);
    }

    // ------------------------------------------------------------------ sequences

    static void animations(Native950QuestTestFixture f) {
        reset(f); WorldObject allotment = patch(8550, 3050, 3307); f.approach(allotment);
        put(f, empty(allotment)); f.give(6032, 1); f.run(2);
        f.useItemOnObject(6032, allotment); List<Integer> seq = ticks(f, 4);
        check(seq.contains(2283) && !seq.contains(830), "Compost pours from the bucket: sequence 2283 (holds 1925), not the spade 830: " + seq);
        check(plot(f, allotment).compost == 1, "Compost applied " + f.messages());
        reset(f); f.approach(allotment); f.give(Native950Farming.PLANT_POT, 1); f.give(Native950Farming.TROWEL, 1); f.run(2);
        f.useItemOnObject(Native950Farming.PLANT_POT, allotment); f.run(8);
        check(f.amount(Native950Farming.POT_OF_SOIL) == 0 && f.amount(Native950Farming.PLANT_POT) == 1, "A patch that needs weeding gives no soil ([[Plant pot]])");
        put(f, empty(allotment)); f.run(1);
        f.useItemOnObject(Native950Farming.PLANT_POT, allotment); seq = new ArrayList<>(); int filled = -1;
        for (int t = 1; t <= 10 && filled < 0; t++) { seq.addAll(ticks(f, 1)); if (f.amount(Native950Farming.POT_OF_SOIL) == 1) filled = t; }
        check(seq.contains(2272) && filled >= 6 && filled <= 7, "Filling a plant pot uses the trowel sequence 2272 and takes the recipe's 6 ticks (filled on tick " + filled + "): " + seq);
        reset(f); WorldObject tree = patch(8389, 3003, 3372); f.approach(tree); put(f, empty(tree));
        f.give(5370, 1); f.give(Native950Farming.TROWEL, 1); f.run(2);
        f.useItemOnObject(5370, tree); seq = ticks(f, 4);
        check(seq.contains(2272) && !seq.contains(2291) && plot(f, tree).seedId == 5312, "An oak sapling is planted with the trowel sequence 2272 (holds 5325), not the dibber 2291: " + seq);
    }

    // ------------------------------------------------------------------ check health

    static void checkHealth(Native950QuestTestFixture f) {
        reset(f); WorldObject o = patch(7962, 2475, 3445); f.approach(o);
        put(f, grown(o, 5283, 0, 0, 1)); double before = f.xp(Skills.FARMING);
        String[] ops = Native950Farming.definition(f.player, o).options;
        f.objectClick(o, 1, drawn(f, o)); int first = -1;
        for (int t = 1; t <= 6 && first < 0; t++) { f.run(1); if (f.xp(Skills.FARMING) > before) first = t; }
        // Two ticks are the router's object route plus the action's first process; the retired delay added two more (master: 4).
        check(ops != null && ops[0] != null && ops[0].startsWith("Check") && first > 0 && first <= 2 && Math.abs(f.xp(Skills.FARMING) - before - 1199.5) < 0.01,
                "Fruit tree check-health has no delay (18 Jul 2016): 1,199.5 XP by tick 2 (tick " + first + ", " + (f.xp(Skills.FARMING) - before) + " XP)");
    }

    // ------------------------------------------------------------------ nightshade gloves

    static void nightshade(Native950QuestTestFixture f) {
        reset(f); WorldObject o = patch(7572, 3085, 3354); f.approach(o);
        put(f, grown(o, 5281, 0, 0, 3)); f.give(Native950Farming.SPADE, 1); f.run(1);
        int hp = f.player.getHitpoints(); int produce = Native950Farming.crop(5281).produce;
        f.objectClick(o, 1, drawn(f, o)); f.run(4);
        check(f.amount(produce) == 0 && f.player.getHitpoints() == hp - 2 && plot(f, o).harvestRemaining == 3,
                "Bare hands: 20 poison damage (2 engine hit points) instead of harvesting (hp " + hp + "->" + f.player.getHitpoints() + ", produce " + f.amount(produce) + ")");
        f.player.getEquipment().getItems().set(Equipment.SLOT_HANDS, new Item(1059)); f.player.getEquipment().refresh(Equipment.SLOT_HANDS);
        f.objectClick(o, 1, drawn(f, o)); f.run(4);
        check(f.amount(produce) >= 1, "Leather gloves: cave nightshade is picked");
        f.player.getActionManager().forceStop();
        f.player.getEquipment().getItems().set(Equipment.SLOT_HANDS, new Item(3060)); f.player.getEquipment().refresh(Equipment.SLOT_HANDS);
        int had = f.amount(produce); put(f, grown(o, 5281, 0, 0, 3)); hp = f.player.getHitpoints();
        f.objectClick(o, 1, drawn(f, o)); f.run(4);
        check(f.amount(produce) == had && f.player.getHitpoints() < hp, "Mime gloves are not safe ([[Nightshade patch]] list)");
    }

    // ------------------------------------------------------------------ vine frames

    static void vineFrame(Native950QuestTestFixture f) {
        reset(f); f.level(Skills.CONSTRUCTION, 60); WorldObject o = patch(8175, 3228, 3317); f.approach(o);
        put(f, empty(o)); f.give(960, 5); f.give(2347, 1); f.run(2); double con = f.xp(Skills.CONSTRUCTION);
        f.useItemOnObject(960, o); List<Integer> seq = ticks(f, 5);
        check(f.amount(960) == 0 && Math.abs(f.xp(Skills.CONSTRUCTION) - con - 75) < 0.01, "Five planks build the vine frame for 75 Construction XP");
        check(seq.contains(3683), "Frame build plays the hammer sequence 3683 (holds 2347, frame sound 3642): " + seq);
        check(shown(f, o) == 64 && drawn(f, o) == 84372, "Client renders hops morph 64 = 84372 Vine frame (shown " + shown(f, o) + ")");
        f.give(58882, 4); f.give(Native950Farming.DIBBER, 1); f.run(2);
        f.useItemOnObject(58882, o); f.run(4);
        check(plot(f, o).seedId == 58882 && (plot(f, o).flags & (1 << 26)) != 0 && shown(f, o) == 67, "Grapevine seeds grow on the frame (morph 67), frame kept in the plot");
        // 6 May 2025: clearing grapevines keeps the frame; Clear on the frame removes it.
        f.give(Native950Farming.SPADE, 1); f.run(1);
        put(f, new Native950Farming.Plot(plot(f, o).objectId, o.getX(), o.getY(), 0, 58882, System.currentTimeMillis() - 10 * 60000, true, 0, 3,
                (1 << 26) | Native950Farming.LIVES | (Native950Farming.crop(58882).cycles << 13), System.currentTimeMillis()));
        f.objectClick(o, 3, drawn(f, o)); f.run(4);
        check(plot(f, o).seedId == 0 && shown(f, o) == 64, "Clearing grown grapevines leaves the vine frame (morph 64)");
        f.objectClick(o, 3, drawn(f, o)); f.run(4);
        check(plot(f, o).seedId == 0 && (plot(f, o).flags & (1 << 26)) == 0 && shown(f, o) == 3, "Clear on the frame removes it (raked patch, morph 3)");
        // No frame: grapevines are refused and the seeds stay.
        f.give(58882, 4); f.run(2); int seeds = f.amount(58882);
        f.useItemOnObject(58882, o); f.run(3);
        check(plot(f, o).seedId == 0 && f.amount(58882) == seeds, "Grapevines need a vine frame");
    }

    // ------------------------------------------------------------------ Havenhythe

    static void havenhythe(Native950QuestTestFixture f) {
        reset(f); WorldObject nightshade = patch(141112, 3959, 1380); f.approach(nightshade);
        put(f, empty(nightshade)); f.give(64002, 1); f.give(Native950Farming.DIBBER, 1); f.run(2);
        f.useItemOnObject(64002, nightshade); f.run(4);
        check(plot(f, nightshade).seedId == 64002 && shown(f, nightshade) == 17, "Mourning lily planted in the Globin Village nightshade patch renders morph 17 (141113), shown " + shown(f, nightshade));
        reset(f); WorldObject mushrooms = patch(141143, 3875, 1480); f.approach(mushrooms);
        put(f, empty(mushrooms)); f.give(64003, 1); f.give(Native950Farming.DIBBER, 1); f.run(2);
        f.useItemOnObject(64003, mushrooms); f.run(4);
        check(plot(f, mushrooms).seedId == 64003 && shown(f, mushrooms) == 85, "Bogwart planted in the Linbog Village mushroom patch renders morph 85 (141127)");
        Native950Farming.Crop bogwart = Native950Farming.crop(64003), lily = Native950Farming.crop(64002);
        check(bogwart != null && bogwart.level == 69 && bogwart.cycles == 6 && bogwart.cycleMinutes == 40 && bogwart.maxPicks == 5,
                "Bogwart: level 69, 6 x 40 minutes, 5 bogwart ([[Bogwart (Farming)]])");
        check(lily != null && lily.level == 96 && lily.cycles == 7 && lily.cycleMinutes == 80 && lily.usesHarvestLives(),
                "Mourning lily: level 96, 7 x 80 minutes, harvest lives ([[Mourning lily seed]])");
    }

    // ------------------------------------------------------------------ achievement-reward protections

    static void protections(Native950QuestTestFixture f) {
        reset(f); WorldObject canifis = patch(8337, 3451, 3472);
        Native950Farming.Plot growing = new Native950Farming.Plot(canifis.getId(), canifis.getX(), canifis.getY(), 0, 5282, System.currentTimeMillis(), true, 0, 1, 0, System.currentTimeMillis());
        check(!Native950Farming.flowered(f.player, growing), "Canifis mushrooms can be diseased without the Morytania reward");
        f.player.getBank().bankTabs = new Item[][]{new Item[]{new Item(24135, 1)}};
        check(Native950Farming.flowered(f.player, growing), "Morytania legs 2 (banked) protects the Canifis mushroom patch");
        f.player.getBank().bankTabs = new Item[][]{new Item[0]};
        WorldObject cactus = patch(7771, 3315, 3202);
        Native950Farming.Plot cactusPlot = new Native950Farming.Plot(cactus.getId(), cactus.getX(), cactus.getY(), 0, 5280, System.currentTimeMillis(), true, 0, 1, 0, System.currentTimeMillis());
        f.give(27095, 1);
        check(Native950Farming.flowered(f.player, cactusPlot), "Desert amulet 3 protects the Al Kharid cactus patch");
        // Elite Morytania: the mushroom harvest is doubled.
        reset(f); f.approach(canifis); put(f, grown(canifis, 5282, 0, 6, 1));
        f.player.getEquipment().getItems().set(Equipment.SLOT_LEGS, new Item(24137)); f.player.getEquipment().refresh(Equipment.SLOT_LEGS); f.run(1);
        f.objectClick(canifis, 1, drawn(f, canifis)); f.run(3);
        check(f.amount(Native950Farming.crop(5282).produce) == 2, "Morytania legs 4: one pick of bittercap gives two mushrooms (" + f.amount(Native950Farming.crop(5282).produce) + ")");
    }

    // ------------------------------------------------------------------ gardeners ([[Transcript:Elstan]], [[Transcript:Heskel]])

    static boolean options(Native950QuestTestFixture f, String title, String... labels) {
        Object[] a = new Object[]{labels.length, title, "", "", "", "", ""};
        for (int i = 0; i < labels.length; i++) a[i + 2] = labels[i];
        return f.dialogue() == 1188 && Native950FarmingBinUiAcceptance.script(f, 5589, a);
    }
    static final String GARDENERS = "com.rs.game.player.client.Native950FarmingGardeners";
    /** Reflection keeps this class compilable against master (negative control). */
    static Object invoke(String cls, String method, Class<?>[] types, Object... args) {
        try { java.lang.reflect.Method m = Class.forName(cls).getDeclaredMethod(method, types); m.setAccessible(true); return m.invoke(null, args); }
        catch (ReflectiveOperationException e) { throw new AssertionError("SKILLS15 method " + cls + "." + method + " missing: " + e); }
    }
    static boolean npcSays(Native950QuestTestFixture f, String text) { return f.dialogue() == 1184 && text.equals(f.text(1184, 10)); }

    static void gardeners(Native950QuestTestFixture f) {
        reset(f); WorldObject a = patch(8550, 3050, 3307); f.approach(a);
        com.rs.game.npc.NPC elstan = com.rs.game.npc.NPC.createNative950Diagnostic(2323, f.player.transform(1, 0, 0));
        Native950World.getInstance().addAuthoredNpc(elstan, null, 0);
        try {
            f.sync();
            WorldObject nw = (WorldObject) invoke(GARDENERS, "patch", new Class<?>[]{com.rs.game.npc.NPC.class, String.class}, elstan, "North-West"),
                    se = (WorldObject) invoke(GARDENERS, "patch", new Class<?>[]{com.rs.game.npc.NPC.class, String.class}, elstan, "South-East");
            check(nw != null && se != null && nw.getId() != se.getId(), "Elstan's two allotments resolve to the north-western and south-eastern patches");
            Native950Farming.Crop potato = Native950Farming.crop(5318); long now = System.currentTimeMillis();
            put(f, new Native950Farming.Plot(nw.getId(), nw.getX(), nw.getY(), 0, 5318, now, true, 0, 3, Native950Farming.LIVES | (1 << 13), now));
            f.give(6032, 2); f.run(2); f.frames.clear();
            f.npcClick(elstan, 1); f.run(2);
            check(options(f, "Pay 2 compost?", "Yes.", "Yes, and don't ask again.", "No."), "Pay (North-West) asks 'Pay 2 compost?' with Yes / Yes, and don't ask again / No (cache op1, transcript)");
            f.choose(1); f.run(1);
            check(npcSays(f, "That'll do nicely, " + (f.player.getAppearence().isMale() ? "sir" : "madam") + ". Leave it with me - I'll make sure it grows for you.")
                    && f.said("The gardener is now looking after the patch for you.") && plot(f, nw).guarded() && f.amount(6032) == 0, "Paying Elstan protects the north-western allotment with the transcript lines");
            f.cont(); f.run(1); f.frames.clear();
            f.npcClick(elstan, 1); f.run(2);
            check(npcSays(f, "I don't know what you're talking about - I'm already looking after that patch for you."), "Already protected: transcript line");
            f.cont(); f.run(1); f.cont(); f.run(1); f.frames.clear();
            f.npcClick(elstan, 4); f.run(2);
            check(npcSays(f, "You don't have anything planted in that patch. Plant something and I might agree to look after it for you."), "Pay (South-East) on an empty patch: transcript line");
            f.cont(); f.run(1); f.frames.clear();
            // Talk to: the A Fairy Tale III weeding service (quest not native: offered).
            f.npcClick(elstan, 3); f.run(2);
            check(options(f, "Choose an option:", "Would you look after my crops for me?", "Can you give me any Farming advice?", "Can you keep my farming patches weeded please?", "Can you sell me something?", "That's all, thanks."),
                    "Talk to offers the transcript's five options");
            f.choose(3); f.run(1); f.cont(); f.run(1);
            check(npcSays(f, "That shouldn't be a problem, Martin said I should give you special attention for your help with the fairies! Be sure to clear your allotment though as I don't want to interupt their growth!"),
                    "Weeding service accepted with the transcript line");
            f.cont(); f.run(1);
            check(Boolean.TRUE.equals(invoke(GARDENERS, "weedFree", new Class<?>[]{com.rs.game.player.Player.class}, f.player)) && plot(f, se).cleared && plot(f, se).weeds() == 0, "Weeded: the empty south-eastern allotment is clear of weeds");
            Native950Farming.refresh(f.player); f.drain();
            check(shown(f, se) == 3, "The client renders the weeded patch as raked soil (morph 3), shown " + shown(f, se));
        } finally { elstan.finish(); }
        // A tree gardener chops a checked, fully grown tree down for 200 coins.
        reset(f); invoke(GARDENERS, "setFlag", new Class<?>[]{com.rs.game.player.Player.class, int.class, boolean.class}, f.player, 7, false);
        WorldObject tree = patch(8389, 3003, 3372); f.approach(tree);
        com.rs.game.npc.NPC heskel = com.rs.game.npc.NPC.createNative950Diagnostic(2340, f.player.transform(1, 0, 0));
        Native950World.getInstance().addAuthoredNpc(heskel, null, 0);
        try {
            f.sync(); put(f, grown(tree, 5312, Native950Farming.CHECKED, 0, 1)); f.give(995, 200); f.run(2); f.frames.clear();
            f.npcClick(heskel, 1); f.run(2);
            check(options(f, "Pay 200 gp to have the tree chopped down?", "Yes, get rid of the tree.", "Yes, and don't ask again.", "No thanks."), "Heskel's Pay on a checked oak offers the 200 gp removal");
            f.choose(1); f.run(2);
            check(plot(f, tree).seedId == 0 && f.amount(995) == 0 && f.said("The gardener obligingly removes your tree."), "200 coins: the gardener obligingly removes the tree");
        } finally { heskel.finish(); }
    }

    // ------------------------------------------------------------------ seedlings ([[Plant pot]], [[Oak seedling]])

    static void seedlings(Native950QuestTestFixture f) {
        reset(f); f.give(5312, 1); f.give(Native950Farming.POT_OF_SOIL, 1); f.give(Native950Farming.TROWEL, 1); f.run(2);
        double before = f.xp(Skills.FARMING);
        f.useItemOnItem(5312, Native950Farming.POT_OF_SOIL); f.run(1);
        check(f.amount(5358) == 1 && f.amount(5312) == 0 && f.amount(Native950Farming.POT_OF_SOIL) == 0 && Math.abs(f.xp(Skills.FARMING) - before - 1.2) < 0.001,
                "An acorn used on a filled plant pot (trowel carried) becomes an oak seedling for 1.2 XP, away from any patch");
        f.give(5340, 1); f.run(2); before = f.xp(Skills.FARMING);
        f.itemOption(f.slot(5358), 1); f.run(2);
        check(f.amount(5364) == 1 && f.amount(5358) == 0 && f.amount(5339) == 1 && Math.abs(f.xp(Skills.FARMING) - before - 1.0) < 0.001,
                "The seedling's Water option uses one watering-can charge for 1.0 XP (oak seedling (w))");
        reset(f); f.give(5370, 2); f.run(2);
        boolean hook = pin("salvageRolls", b -> 0, false); before = f.xp(Skills.FARMING);
        f.itemOption(f.slot(5370), 7); f.run(1);
        check(hook && f.amount(5312) == 1 && f.amount(Native950Farming.POT_OF_SOIL) == 1 && f.amount(5370) == 1 && Math.abs(f.xp(Skills.FARMING) - before - 1.2) < 0.001,
                "Salvage seed (success, low 64 / high 191): the acorn, a filled plant pot and 1.2 XP");
        pin("salvageRolls", b -> b - 1, true); before = f.xp(Skills.FARMING);
        f.itemOption(f.slot(5370), 7); f.run(1);
        check(f.amount(5312) == 1 && f.amount(Native950Farming.POT_OF_SOIL) == 2 && f.amount(5370) == 0 && f.xp(Skills.FARMING) == before,
                "Salvage seed (failure): the filled plant pot only, no XP");
        pin("salvageRolls", b -> java.util.concurrent.ThreadLocalRandom.current().nextInt(b), true);
    }

    // ------------------------------------------------------------------ farming urn teleport sequences

    /** Full farming urn "Teleport urn" (op1): the urn's own sequence, CACHE-PROVEN by its left-hand item; XP per [[Farming#Urns]]. */
    static void urns(Native950QuestTestFixture f) {
        int[] full = {40810, 40818, 40826, 40834, 40842, 59147}, seq = {30959, 30960, 30961, 30962, 30963, 36818};
        double[] xp = {220, 500, 900, 1100, 1400, 2825};
        for (int t = 0; t < full.length; t++) {
            reset(f); f.give(full[t], 1); f.run(2); double before = f.xp(Skills.FARMING);
            f.itemOption(f.slot(full[t]), 1); List<Integer> seen = ticks(f, 2);
            check(seen.contains(seq[t]) && f.amount(full[t]) == 0 && Math.abs(f.xp(Skills.FARMING) - before - xp[t]) < 0.01,
                    "Teleport urn " + full[t] + " plays " + seq[t] + " and pays " + xp[t] + " XP: " + seen + " / " + (f.xp(Skills.FARMING) - before));
        }
    }

    // ------------------------------------------------------------------ save codec

    static Native950QuestTestFixture relog(Native950QuestTestFixture f) throws Exception {
        reset(f); WorldObject herb = patch(8150, 3058, 3311), hops = patch(8175, 3228, 3317); f.approach(herb);
        long now = System.currentTimeMillis();
        Native950Farming.Plot power = new Native950Farming.Plot(herb.getId(), herb.getX(), herb.getY(), 0, 5291, now, true, 0, 15,
                Native950Farming.LIVES | (4 << 23) | (2 << 13) | Native950Farming.PROTECTED, now);
        Native950Farming.Plot frame = new Native950Farming.Plot(hops.getId(), hops.getX(), hops.getY(), 0, 0, 0, true, 0, 0, 1 << 26, now);
        put(f, power, frame);
        Native950QuestTestFixture next = f.relog("s15farm");
        Map<Integer, Native950Farming.Plot> rows = new HashMap<>();
        for (Native950Farming.Plot p : Native950Farming.snapshot(next.player)) rows.put(p.objectId, p);
        Native950Farming.Plot a = rows.get(herb.getId()), b = rows.get(hops.getId());
        check(a != null && a.plantPower() == 4 && a.lives() && a.stage() == 2 && a.guarded(), "Plant Power tier, lives, stage and protection survive the real save codec");
        check(b != null && (b.flags & (1 << 26)) != 0, "A vine frame survives the real save codec");
        return next;
    }
}
