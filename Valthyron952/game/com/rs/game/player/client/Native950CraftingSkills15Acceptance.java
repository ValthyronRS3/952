package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;

/**
 * SKILLS15 crafting acceptance: real encrypted client input through a real session and real ticks (Native950QuestTestFixture
 * transport), RNG pinned, every id checked against the 950 cache. Each scenario is isolated so the negative control (this
 * program against master's classes, Q_OUT=crafting-neg) reports which checks master fails; new-class seams are reached by
 * reflection so it compiles against master.
 * Scenarios: hand-item player sequences (gem cutting incl. crystal chisel, urn rune + urn teleport, snelm), the player
 * sequence + LOC_ANIM of the robust glass machine, Broodoo shield / Darkmeyer / Fremennik round shield / chima bowstring rows,
 * direct craft for products with no Make-X list, milestone cape + blurite keystone gates, Master Crafter cape sale, the
 * Crafting Guild Supplies route, and the Ithell harmonium harp (dust/XP/tune cadence, varbit 25951, LOC_ANIM 25034).
 */
public final class Native950CraftingSkills15Acceptance {
    private static int checks, failures;
    private static final List<String> failed = new ArrayList<>();
    private static final WorldTile START = new WorldTile(3217, 3258, 0);

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
        if (failures > 0) throw new AssertionError(failures + " SKILLS15 crafting scenario(s) failed: " + failed);
        System.out.println("PASS: SKILLS15 crafting " + checks + " checks");
    }

    private interface Body { void run(Native950QuestTestFixture f) throws Exception; }
    private static void scenario(String name, Body body) {
        int before = checks;
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("craft15", START)) {
            body.run(f);
            System.out.println("  ok   " + name + " (" + (checks - before) + " checks)");
        } catch (Throwable t) {
            failures++; failed.add(name);
            System.out.println("  FAIL " + name + ": " + t);
        }
    }
    private static void check(boolean value, String why) { checks++; if (!value) throw new AssertionError(why); }

    private static void run() throws Exception {
        Native950Crafting.verifyCacheBindings();
        scenario("gem cutting plays the sequence that holds that gem", Native950CraftingSkills15Acceptance::gems);
        scenario("crystal chisel gem sequence", Native950CraftingSkills15Acceptance::crystalChisel);
        scenario("urn rune adding sequence", Native950CraftingSkills15Acceptance::urnRune);
        scenario("urn teleport sequence", Native950CraftingSkills15Acceptance::urnTeleport);
        scenario("snelm chisel sequence", Native950CraftingSkills15Acceptance::snelm);
        scenario("broodoo shield Make-Shield", Native950CraftingSkills15Acceptance::broodoo);
        scenario("darkmeyer Fix", Native950CraftingSkills15Acceptance::darkmeyer);
        scenario("direct craft without a Make-X list", Native950CraftingSkills15Acceptance::direct);
        scenario("Fremennik round shield at the woodcutting stump", Native950CraftingSkills15Acceptance::roundShield);
        scenario("chima bowstring at the spinning wheel", Native950CraftingSkills15Acceptance::chima);
        scenario("robust glass machine player + loc sequences", Native950CraftingSkills15Acceptance::glassMachine);
        scenario("milestone cape gate", Native950CraftingSkills15Acceptance::milestone);
        scenario("blurite keystone true skill mastery", Native950CraftingSkills15Acceptance::keystone);
        scenario("Master Crafter cape sale", Native950CraftingSkills15Acceptance::cape);
        scenario("Crafting Guild Supplies route", Native950CraftingSkills15Acceptance::shop);
        scenario("Ithell harmonium harp", Native950CraftingSkills15Acceptance::harp);
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** Real ticks (fixture order) recording the player sequence each PLAYER_INFO frame carries (-2 = none). */
    private static List<Integer> ticks(Native950QuestTestFixture f, int n) {
        List<Integer> seqs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            f.input.beginTick(); f.player.processEntity(); f.player.processEntityUpdate(); f.input.afterMovement();
            WorldTasksManager.processTasks(); Native950QuestNpcs.worldTick();
            Animation a = f.player.getNextAnimation(); seqs.add(a == null ? -2 : a.getIds()[0]);
            f.channel.write(Native950Packets.tickEnd()); f.drain(); f.player.resetMasks();
        }
        return seqs;
    }
    private static List<Integer> locAnims(Native950QuestTestFixture f) {
        List<Integer> out = new ArrayList<>();
        for (Native950QuestTestFixture.Frame fr : f.frames) if (fr.kind == ServerPacket.LOC_ANIM)
            out.add(((fr.body[3] & 255) << 24) | ((fr.body[4] & 255) << 16) | ((fr.body[1] & 255) << 8) | (fr.body[2] & 255));
        return out;
    }
    private static Native950ProductionMenu menu(Native950QuestTestFixture f) throws Exception {
        java.lang.reflect.Field fl = Native950Interactions.class.getDeclaredField("productionMenu"); fl.setAccessible(true);
        return (Native950ProductionMenu) fl.get(f.input);
    }
    private static Native950Production.Recipe recipe(String prefix, int output) {
        for (Native950Production.Recipe r : Native950Crafting.recipes())
            if (r.label.startsWith(prefix) && r.produced().length > 0 && r.produced()[0].getId() == output) return r;
        throw new AssertionError("no Crafting row " + prefix + " -> " + output);
    }
    private static int option(int item, String name) {
        String[] ops = ItemDefinitions.getItemDefinitions(item).inventoryOptions;
        for (int i = 0; i < ops.length; i++) if (ops[i] != null && ops[i].equalsIgnoreCase(name)) return i + 1;
        throw new AssertionError("item " + item + " has no option " + name);
    }
    private static int optionStarting(int item, String prefix) {
        String[] ops = ItemDefinitions.getItemDefinitions(item).inventoryOptions;
        for (int i = 0; i < ops.length; i++) if (ops[i] != null && ops[i].startsWith(prefix)) return i + 1;
        throw new AssertionError("item " + item + " has no option " + prefix);
    }
    /** Open the Make-X window through real input, check it is the native one, press Make. */
    private static void make(Native950QuestTestFixture f) throws Exception {
        check(menu(f).isNativeOpen(), "the native 1370/1371 Make-X window opened (category " + menu(f).currentCategoryId() + ")");
        f.response(1370, 30);
    }
    /** A free spot near the start tile for a station id, the player standing in reach. */
    private static WorldObject station(Native950QuestTestFixture f, int id, int x0, int y0) {
        for (int y = y0; y < y0 + 30; y++) for (int x = x0; x < x0 + 30; x++) {
            WorldObject o = new WorldObject(id, 10, 0, x, y, 0); boolean clear = true;
            for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) if (!World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
            if (!clear) continue;
            World.spawnObject(o);
            for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                if (!World.isFloorFree(0, x + dx, y + dy, 1)) continue;
                f.move(x + dx, y + dy, 0);
                if (Native950Mining.current(o) && Native950Mining.inReach(f.player, o)) return o;
            }
        }
        throw new AssertionError("cannot place station " + id);
    }
    private static Object seam(String cls, String field, Object value) throws Exception {
        java.lang.reflect.Field fl = Class.forName("com.rs.game.player.client." + cls).getDeclaredField(field); fl.setAccessible(true);
        Object old = fl.get(null); fl.set(null, value); return old;
    }
    private static Object call(String cls, String method, Class<?>[] types, Object... args) throws Exception {
        java.lang.reflect.Method m = Class.forName("com.rs.game.player.client." + cls).getDeclaredMethod(method, types); m.setAccessible(true);
        return m.invoke(null, args);
    }

    // ------------------------------------------------------------------------------------------------ scenarios

    /** 22774 L=1607 sapphire, 22778 L=1609 opal, 24309 L=31855 hydrix (950 hand items). */
    private static void gems(Native950QuestTestFixture f) throws Exception {
        f.level(Skills.CRAFTING, 99);
        int[][] rows = {{1623, 1607, 22774}, {1625, 1609, 22778}, {31853, 31855, 24309}};
        for (int[] row : rows) {
            f.clearInventory(); f.give(1755, 1); f.give(row[0], 1); f.run(2);
            f.useItemOnItem(1755, row[0]); make(f);
            List<Integer> seqs = ticks(f, 4);
            check(f.amount(row[1]) == 1 || f.amount(1633) == 1, "the gem was cut");
            check(seqs.contains(row[2]), "cutting " + row[1] + " plays " + row[2] + " (hand item " + row[1] + "); saw " + seqs);
            check(ItemDefinitions.getItemDefinitions(row[1]).name != null, "gem id named");
        }
    }
    private static void crystalChisel(Native950QuestTestFixture f) throws Exception {
        f.level(Skills.CRAFTING, 99); f.clearInventory(); f.give(32642, 1); f.give(1623, 1); f.run(2);
        f.useItemOnItem(32642, 1623); make(f);
        List<Integer> seqs = ticks(f, 4);
        check(f.amount(1607) >= 1, "crystal chisel cut the sapphire");
        check(seqs.contains(25121), "crystal chisel plays 25121 (sapphire + crystal chisel 32642 in hand); saw " + seqs);
    }
    private static void urnRune(Native950QuestTestFixture f) throws Exception {
        f.level(Skills.CRAFTING, 99);
        Native950Production.Recipe r = recipe("Urn rune:", 20382); // cracked mining urn (empty)
        f.clearInventory(); for (Item i : r.consumed()) f.give(i.getId(), i.getAmount()); f.run(2);
        f.itemOption(f.slot(20380), optionStarting(20380, "Add ")); make(f);
        List<Integer> seqs = ticks(f, 4);
        check(f.amount(20382) == 1, "rune added to the cracked mining urn");
        check(seqs.contains(11420), "add-rune plays 11420 (hand: cracked mining urn (no rune) + rune 20427); saw " + seqs);
    }
    private static void urnTeleport(Native950QuestTestFixture f) throws Exception {
        f.clearInventory(); f.give(20384, 1); f.run(2);
        double xp = f.xp(Skills.MINING);
        f.itemOption(f.slot(20384), option(20384, "Teleport urn"));
        List<Integer> seqs = ticks(f, 2);
        check(f.amount(20384) == 0 && Math.abs(f.xp(Skills.MINING) - xp - 87.5) < 0.01, "full cracked mining urn teleported for 87.5 Mining XP");
        check(seqs.contains(10829), "urn teleport plays 10829 (hand: cracked mining urn (full)); saw " + seqs);
    }
    private static void snelm(Native950QuestTestFixture f) throws Exception {
        f.level(Skills.CRAFTING, 99); f.clearInventory(); f.give(1755, 1); f.give(3345, 1); f.run(2);
        f.useItemOnItem(1755, 3345);
        if (menu(f).isNativeOpen()) f.response(1370, 30);
        List<Integer> seqs = ticks(f, 5);
        check(f.amount(3327) == 1, "myre snelm made");
        check(seqs.contains(1280), "snelm plays 1280 (hand: blamish myre shell); saw " + seqs);
    }
    private static void broodoo(Native950QuestTestFixture f) throws Exception {
        f.level(Skills.CRAFTING, 35); f.clearInventory(); f.give(6339, 1); f.give(6289, 2); f.give(4820, 8); f.run(2);
        double xp = f.xp(Skills.CRAFTING);
        f.itemOption(f.slot(6339), option(6339, "Make-Shield"));
        check(!menu(f).isOpen(), "no chat menu for a product with no Make-X list");
        List<Integer> seqs = ticks(f, 4);
        check(f.amount(6259) == 1 && f.amount(6339) == 0 && f.amount(6289) == 0 && f.amount(4820) == 0, "blue broodoo shield (10) from mask + 2 snakeskin + 8 iron nails");
        check(Math.abs(f.xp(Skills.CRAFTING) - xp - 100) < 0.01, "100 Crafting XP (wiki: Broodoo shield)");
        check(seqs.contains(2409), "make-shield plays 2409 (hand: blue broodoo shield + hammer); saw " + seqs);
        f.clearInventory(); f.level(Skills.CRAFTING, 34); f.give(6335, 1); f.give(6289, 2); f.give(4819, 8); f.run(2);
        f.itemOption(f.slot(6335), option(6335, "Make-Shield")); ticks(f, 4);
        check(f.amount(6215) == 0 && f.amount(6335) == 1, "level 34 cannot make a broodoo shield");
    }
    private static void darkmeyer(Native950QuestTestFixture f) throws Exception {
        f.level(Skills.CRAFTING, 64); f.clearInventory(); f.give(21595, 1); f.give(1733, 1); f.give(1734, 2); f.run(2);
        double xp = f.xp(Skills.CRAFTING);
        f.itemOption(f.slot(21595), option(21595, "Fix"));
        List<Integer> seqs = ticks(f, 3);
        check(f.amount(21599) == 1 && f.amount(21595) == 0 && f.amount(1734) == 1 && f.amount(1733) == 1, "darkmeyer boots fixed: one thread used, needle kept");
        check(Math.abs(f.xp(Skills.CRAFTING) - xp) < 0.01, "no XP (wiki: 0)");
        check(seqs.contains(25594), "fix plays the sewing sequence 25594; saw " + seqs);
        f.clearInventory(); f.level(Skills.CRAFTING, 63); f.give(21592, 1); f.give(1733, 1); f.give(1734, 1); f.run(2);
        f.itemOption(f.slot(21592), option(21592, "Fix")); ticks(f, 3);
        check(f.amount(21596) == 0, "level 63 cannot fix");
    }
    private static void direct(Native950QuestTestFixture f) throws Exception {
        Native950Production.Recipe r = recipe("Craft:", 12210); // feather headdress (blue): no cache Make-X list
        check(Native950ProductionUiCatalog.forProduct(12210).isEmpty(), "feather headdress is in no Make-X category");
        f.level(Skills.CRAFTING, 99); f.clearInventory(); for (Item i : r.consumed()) f.give(i.getId(), i.getAmount()); f.run(2);
        Item[] in = r.consumed();
        f.useItemOnItem(in[0].getId(), in[1].getId());
        check(!menu(f).isOpen(), "no chat 'How many batches?' substitute");
        ticks(f, 5);
        check(f.amount(12210) == 1, "the headdress is made directly");
    }
    private static void roundShield(Native950QuestTestFixture f) throws Exception {
        f.level(Skills.WOODCUTTING, 54); f.level(Skills.CRAFTING, 1);
        WorldObject stump = station(f, 21305, 3205, 3255);
        f.clearInventory(); f.give(10810, 2); f.give(4819, 1); f.give(954, 1); f.give(2347, 1); f.run(2);
        double xp = f.xp(Skills.CRAFTING);
        f.objectClick(stump, 1, 21305); f.run(1);
        check(menu(f).isNativeOpen() && menu(f).currentCategoryId() == 7047, "Cut-wood opens the stump's cache Make-X list 7047");
        f.response(1370, 30);
        List<Integer> seqs = ticks(f, 6);
        check(f.amount(10826) == 1 && f.amount(10810) == 0 && f.amount(954) == 0 && f.amount(2347) == 1, "round shield made from 2 arctic pine, nails, rope; hammer kept");
        check(Math.abs(f.xp(Skills.CRAFTING) - xp - 34) < 0.01, "34 Crafting XP (wiki: Fremennik round shield)");
        check(seqs.contains(5754), "round shield plays 5754 (hammer); saw " + seqs);
        f.level(Skills.WOODCUTTING, 53); f.clearInventory(); f.give(10810, 2); f.give(4819, 1); f.give(954, 1); f.give(2347, 1); f.run(2);
        f.objectClick(stump, 1, 21305); f.run(1); if (menu(f).isNativeOpen()) f.response(1370, 30); ticks(f, 6);
        check(f.amount(10826) == 0, "Woodcutting 53 cannot make the shield");
    }
    private static void chima(Native950QuestTestFixture f) throws Exception {
        f.level(Skills.FLETCHING, 58); f.level(Skills.CRAFTING, 1);
        WorldObject wheel = station(f, 133389, 3205, 3255);
        f.clearInventory(); f.give(63892, 1); f.run(2);
        double fletching = f.xp(Skills.FLETCHING), crafting = f.xp(Skills.CRAFTING);
        f.objectClick(wheel, 2, 133389); f.run(1);
        check(menu(f).isNativeOpen() && menu(f).currentCategoryId() == 7046, "Spin opens the spinning wheel list 7046");
        f.response(1370, 30); ticks(f, 6);
        check(f.amount(63894) == 4 && f.amount(63892) == 0, "4 chima bowstrings from 1 chima moss");
        check(Math.abs(f.xp(Skills.FLETCHING) - fletching - 75) < 0.01 && Math.abs(f.xp(Skills.CRAFTING) - crafting) < 0.01, "75 Fletching XP, no Crafting XP (wiki: Chima bowstring)");
        f.level(Skills.FLETCHING, 57); f.clearInventory(); f.give(63892, 1); f.run(2);
        f.objectClick(wheel, 2, 133389); f.run(1); if (menu(f).isNativeOpen()) f.response(1370, 30); ticks(f, 6);
        check(f.amount(63894) == 0, "Fletching 57 cannot spin chima moss");
    }
    private static void glassMachine(Native950QuestTestFixture f) throws Exception {
        f.level(Skills.CRAFTING, 99);
        WorldObject machine = station(f, 67968, 3205, 3255);
        f.clearInventory(); f.give(23194, 2); f.run(2); f.frames.clear();
        f.objectClick(machine, 1, 67968); f.run(1);
        if (menu(f).isNativeOpen()) f.response(1370, 30);
        List<Integer> seqs = ticks(f, 2);
        check(seqs.contains(8528), "loading red sandstone plays 8528 (hand: red sandstone + robust glass); saw " + seqs);
        check(locAnims(f).contains(8527), "the Oo'glog machine plays LOC_ANIM 8527; saw " + locAnims(f));
        ticks(f, 12);
        check(f.amount(23193) == 2 && f.amount(23194) == 0, "the machine melts both sandstones together after 11 ticks");
    }
    private static void milestone(Native950QuestTestFixture f) throws Exception {
        Native950Production.Recipe r = recipe("Weave:", milestoneId(10));
        for (int s = 0; s < Skills.SKILL_COUNT; s++) f.level(s, s == Skills.INVENTION ? 1 : 10);
        f.clearInventory(); f.run(1);
        String ok = r.refusal(f.player);
        check(ok == null || !ok.contains("all your skills"), "every skill at 10 (Invention exempt) passes the cape gate: " + ok);
        f.level(Skills.FIREMAKING, 9);
        String no = r.refusal(f.player);
        check(no != null && no.contains("all your skills"), "a skill at 9 is refused: " + no);
    }
    private static int milestoneId(int tier) {
        for (Native950Production.Recipe r : Native950Crafting.recipes()) if (r.label.equals("Weave: Milestone cape (" + tier + ")")) return r.produced()[0].getId();
        throw new AssertionError("no milestone cape row");
    }
    private static void keystone(Native950QuestTestFixture f) throws Exception {
        Native950Production.Recipe r = recipe("Jewellery:", 53872);
        check(r.gated(), "keystone is gated");
        @SuppressWarnings("unchecked")
        java.util.function.Function<com.rs.game.player.Player, String> gate = (java.util.function.Function<com.rs.game.player.Player, String>)
                call("Native950CraftingSkills15", "keystoneGate", new Class<?>[] {java.util.function.Function.class}, (Object) null);
        for (int s = 0; s < Skills.SKILL_COUNT; s++) f.level(s, 99);
        check(gate.apply(f.player) != null, "99 in every skill is not true skill mastery");
        for (int s = 0; s < Skills.SKILL_COUNT; s++) f.player.getSkills().setXpWithoutRefresh(s, Skills.getXPForLevel(s, 120));
        check(gate.apply(f.player) == null, "virtual 120 in every skill passes");
        f.player.getSkills().setXpWithoutRefresh(Skills.INVENTION, Skills.getXPForLevel(Skills.INVENTION, 119));
        check(gate.apply(f.player) != null, "Invention 119 fails (all skills, elite curve)");
    }
    private static void cape(Native950QuestTestFixture f) throws Exception {
        f.move(3215, 3260, 0);
        WorldTile t = new WorldTile(3216, 3262, 0);
        NPC crafter = NPC.createNative950Diagnostic(805, t); Native950World.getInstance().addAuthoredNpc(crafter, null, 0);
        try {
            f.level(Skills.CRAFTING, 99); f.clearInventory(); f.give(995, 100000); f.run(2);
            f.approachNpc(crafter); f.npcClick(crafter, 1); f.run(3);
            check(f.dialogue() == 1188, "Talk to at 99 Crafting offers the cape sale, saw face " + f.dialogue());
            f.choose(1); f.run(2);
            check(f.amount(9780) == 1 && f.amount(9782) == 1 && f.amount(995) == 1000, "Crafting cape + hood for 99,000 coins");
            f.clearInventory(); f.give(995, 100000); f.player.getEquipment().getItems().set(Equipment.SLOT_RING, new Item(6465)); f.run(2);
            f.npcClick(crafter, 1); f.run(3); f.choose(1); f.run(2);
            check(f.amount(9780) == 1 && f.amount(995) == 8000, "92,000 coins with a ring of charos (a)");
            f.player.getEquipment().getItems().set(Equipment.SLOT_RING, null);
            f.level(Skills.CRAFTING, 98); f.clearInventory(); f.give(995, 100000); f.run(2);
            f.npcClick(crafter, 1); f.run(3);
            check(f.amount(995) == 100000 && f.amount(9780) == 0, "below 99 the sale is not offered");
        } finally { crafter.finish(); }
    }
    private static void shop(Native950QuestTestFixture f) throws Exception {
        Native950Shops.verifyCacheBindings();
        if (ShopsDataParser.viewerFor(2134) == null) ShopsDataParser.init();
        // RS3 wiki "Crafting Guild Supplies": infobox owner = Almost Master Crafter, "It is run by Almost Master Crafters", Stock: "This store
        // shares stock with Rommik's Crafty Supplies" (11 rows, Chisel x10 .. Bracelet mould x10, Thread x1000); wiki "Almost Master Crafter":
        // shop = Crafting Guild Supplies, ids 2732/2733. Store 2200 carries that name and Rommik's rows; both merchants route to it.
        check(Native950Shops.shopId(2732) == 2200 && Native950Shops.shopId(2733) == 2200, "both Almost Master Crafters route to Crafting Guild Supplies (store 2200)");
        check(ShopsDataParser.shopForNpc(2732) == 2200 && ShopsDataParser.shopForNpc(2733) == 2200, "Talk-to and Trade name the same store 2200");
        check(Native950Shops.option(2732) == 3 && Native950Shops.option(2733) == 3, "their cache Trade option is slot 3");
        ShopViewer guild = ShopsDataParser.viewerFor(2200), rommik = ShopsDataParser.viewerFor(2134);
        check(guild != null && rommik != null && "Crafting Guild Supplies".equals(guild.getName()) && "Rommik's Crafty Supplies".equals(rommik.getName()), "store 2200 is named Crafting Guild Supplies");
        check(guild.getStoreSize() == 11 && rommik.getStoreSize() == 11, "the wiki's 11 rows");
        for (int i = 0; i < 11; i++)
            check(guild.nativeStockItemId(f.player, i) == rommik.nativeStockItemId(f.player, i) && guild.nativeStock(f.player, i).getAmount() == rommik.nativeStock(f.player, i).getAmount(),
                    "row " + i + " carries Rommik's item and stock (wiki: shares stock with Rommik's Crafty Supplies)");
        check(guild.nativeStockItemId(f.player, 0) == 1755 && guild.nativeStock(f.player, 0).getAmount() == 10 && guild.nativeStockItemId(f.player, 5) == 1734 && guild.nativeStock(f.player, 5).getAmount() == 1000, "Chisel x10 first, Thread x1000 sixth (wiki stock table)");
        // A real encrypted Trade click on an Almost Master Crafter opens that store.
        f.player.getDialogueManager().finishDialogue(); f.player.closeInterfaces(); f.move(3215, 3260, 0); f.run(2);
        NPC crafter = NPC.createNative950Diagnostic(2732, new WorldTile(3216, 3262, 0)); Native950World.getInstance().addAuthoredNpc(crafter, null, 0);
        try {
            f.run(2); f.approachNpc(crafter); f.npcClick(crafter, 3); f.run(3);
            ShopViewer open = Native950ShopUi.viewing(f.player);
            check(open != null && ShopsDataParser.keyOf(open) == 2200, "Trade on an Almost Master Crafter opens Crafting Guild Supplies, got " + (open == null ? "nothing" : open.getName()));
        } finally { f.player.closeInterfaces(); crafter.finish(); }
    }
    /** Varbit 25951 read from the last VARP frame the client decoded for its base varp. */
    private static int harpBit(Native950QuestTestFixture f) {
        com.rs.cache.loaders.VarBitDefinitions d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(25951);
        Integer varp = f.varps.get(d.baseVar);
        if (varp == null) return f.varbits.getOrDefault(25951, -1);
        return (varp >>> d.startBit) & ((1 << (d.endBit - d.startBit + 1)) - 1);
    }
    private static void harp(Native950QuestTestFixture f) throws Exception {
        WorldTile at = new WorldTile(2129, 3335, 1);
        World.getRegion(at.getRegionId(), true);
        WorldObject harp = null;
        for (int slot = 0; slot <= 3 && harp == null; slot++) { WorldObject o = World.getObjectWithSlot(at, slot); if (o != null && o.getId() == 94058) harp = o; }
        check(harp != null, "map loc 94058 placed at 2129,3335,1 (wiki Object map)");
        Object notes = seam("Native950CraftingHarp", "noteRolls", (IntSupplier) () -> 0);
        Object tunes = seam("Native950CraftingHarp", "tuneRolls", (IntSupplier) () -> 99);
        try {
            Native950QuestProgress.set(f.player, 204, 400, 0); // Plague's End complete: the Ithell district's own gate
            f.level(Skills.CRAFTING, 99); f.level(Skills.CONSTRUCTION, 75); f.clearInventory(); f.move(2128, 3335, 1); f.frames.clear();
            double xp = f.xp(Skills.CRAFTING);
            f.objectClick(harp, 1, 94059);
            List<Integer> seqs = ticks(f, 7);
            check(seqs.contains(25022) && seqs.contains(25021) && seqs.indexOf(25021) - seqs.indexOf(25022) == 5, "sit 25022, first note 25021 five ticks later; saw " + seqs);
            check(locAnims(f).contains(25034), "the harp plays LOC_ANIM 25034; saw " + locAnims(f));
            check(f.amount(32622) == 1 && Math.abs(f.xp(Skills.CRAFTING) - xp - 80) < 0.01, "one note: 1 harmonic dust, 80 Crafting XP");
            ticks(f, 5);
            check(f.amount(32622) == 2, "the next note 5 ticks later");
            seam("Native950CraftingHarp", "noteRolls", (IntSupplier) () -> 2550000);
            seam("Native950CraftingHarp", "tuneRolls", (IntSupplier) () -> 0);
            ticks(f, 5 * 10 + 2);
            check(harpBit(f) == 1, "entirely out of tune: varbit 25951 = 1 in the decoded varp frame (94060 Tune)");
            check(f.said("completely out of tune"), "out-of-tune message");
            check(f.player.getActionManager().getAction() == null || !f.player.getActionManager().getAction().getClass().getSimpleName().equals("Play"), "playing stopped");
            double construction = f.xp(Skills.CONSTRUCTION);
            seam("Native950CraftingHarp", "noteRolls", (IntSupplier) () -> 0);
            f.objectClick(harp, 1, 94060); ticks(f, 6);
            check(Math.abs(f.xp(Skills.CONSTRUCTION) - construction - 500) < 0.01, "tuning from 100% out of tune pays 10 x 50 Construction XP");
            check(harpBit(f) == 0, "tuned: varbit 25951 = 0 in the decoded varp frame (94059 Play)");
        } finally { seam("Native950CraftingHarp", "noteRolls", notes); seam("Native950CraftingHarp", "tuneRolls", tunes); }
    }
}
