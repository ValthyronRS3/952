package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.io.ByteArrayOutputStream;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 fishing: real encrypted client input through a real session and real ticks (Native950QuestTestFixture) for
 * every behaviour this pass changed - sequences on the wire, chat lines, big fish, skillchompas, the Deep Sea Fishing
 * boosts on the buff bar, Tavia's rod, the ghostly sole's Necromancy! gate, and the Deep Sea Fishing hub (travel, spots,
 * minnows, jellyfish debuff, magical spots, swarm, frenzy HUD, objects, items, people, music). RNG is pinned where a
 * check depends on it. Run: q_run fishing com.rs.game.player.client.Native950FishingSkills15Acceptance
 */
public final class Native950FishingSkills15Acceptance {
    private static int checks;
    private static void check(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS: " + checks + " SKILLS15 Fishing checks (sequences, chat, big fish, skillchompas, Deep Sea Fishing boosts and hub, ghostly sole)");
    }

    static double rate;
    static java.util.function.DoubleSupplier prior;

    static void run() throws Exception {
        prior = Native950FishingSkills15.rolls;
        Native950FishingTables.verifyCacheBindings();
        Native950FishingDeepSea.verifyCacheBindings();
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("skills15fish", new WorldTile(3217, 3258, 0))) {
            double before = f.xp(Skills.FISHING); f.player.getSkills().addXp(Skills.FISHING, 100); rate = (f.xp(Skills.FISHING) - before) / 100;
            core(f);
            boosts(f);
            ghostlySole(f);
            hub(f);
            events(f);
            movement(f);
        } finally { Native950FishingSkills15.rolls = prior; Native950FishingDeepSea.rolls = prior; }
    }

    // ------------------------------------------------------------------ wire helpers

    static void smart(ByteArrayOutputStream o, int v) { if (v == -1 || v < 0x7FFF) { int x = v == -1 ? 0x7FFF : v; o.write(x >>> 8 & 255); o.write(x & 255); return; } int x = v | 0x80000000; o.write(x >>> 24 & 255); o.write(x >>> 16 & 255); o.write(x >>> 8 & 255); o.write(x & 255); }
    /** PLAYER_INFO / NPC_INFO sequence block: four smart2or4null ids then delay 0 (as Native950BRakshaVisualsAcceptance). */
    static byte[] seqBlock(int seq) { ByteArrayOutputStream o = new ByteArrayOutputStream(); for (int i = 0; i < 4; i++) smart(o, seq); o.write(0); return o.toByteArray(); }
    static boolean contains(byte[] hay, byte[] needle) { outer: for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; } return false; }
    static boolean playerSeq(Native950QuestTestFixture f, int from, int seq) {
        for (int i = from; i < f.frames.size(); i++) { Native950QuestTestFixture.Frame fr = f.frames.get(i); if (fr.kind == ServerPacket.PLAYER_INFO && contains(fr.body, seqBlock(seq))) return true; }
        return false;
    }
    static boolean script(Native950QuestTestFixture f, int from, int id, int arg) {
        byte[] a = {(byte) (arg >>> 24), (byte) (arg >>> 16), (byte) (arg >>> 8), (byte) arg};
        for (int i = from; i < f.frames.size(); i++) {
            Native950QuestTestFixture.Frame fr = f.frames.get(i);
            if (fr.kind != ServerPacket.RUNCLIENTSCRIPT || fr.body.length < 4) continue;
            int n = fr.body.length, s = (fr.body[n - 4] & 255) << 24 | (fr.body[n - 3] & 255) << 16 | (fr.body[n - 2] & 255) << 8 | (fr.body[n - 1] & 255);
            if (s == id && contains(fr.body, a)) return true;
        }
        return false;
    }
    static boolean saidSince(Native950QuestTestFixture f, int from, String text) {
        List<Native950QuestTestFixture.Frame> keep = new ArrayList<>(f.frames.subList(from, f.frames.size()));
        List<Native950QuestTestFixture.Frame> all = new ArrayList<>(f.frames);
        f.frames.clear(); f.frames.addAll(keep);
        try { return f.said(text); } finally { f.frames.clear(); f.frames.addAll(all); }
    }

    static NPC spot(Native950QuestTestFixture f, int id, WorldTile at) {
        NPC n = NPC.createNative950(id, at, com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id).size);
        World.addNative950Npc(n); World.updateEntityRegion(n); f.sync();
        return n;
    }
    static void drop(NPC n) { if (n != null) World.removeNative950Npc(n); }

    /** Sequences the player's update state carried at the end of each watched tick (what PLAYER_INFO encodes; the wire itself is Native950FishingSkills15WireAcceptance). */
    static final java.util.Set<Integer> SEEN = new java.util.HashSet<>();
    /** One fixture tick (Native950QuestTestFixture.run's order) that records the update-mask sequence before the masks reset. */
    static void watch(Native950QuestTestFixture f) {
        f.input.beginTick(); f.player.processEntity(); f.player.processEntityUpdate(); f.input.afterMovement();
        com.rs.game.tasks.WorldTasksManager.processTasks(); Native950QuestNpcs.worldTick();
        if (f.player.getNextAnimation() != null) SEEN.add(f.player.getNextAnimation().getIds()[0]);
        f.channel.write(com.rs.network.protocol.modern950.Native950Packets.tickEnd()); f.drain(); f.player.resetMasks();
    }
    /** A free tile touching the NPC's whole footprint (size-2 spots too) from which the router's route is empty. */
    static void approachSpot(Native950QuestTestFixture f, NPC n) {
        int size = Math.max(1, n.getSize());
        for (int x = n.getX() - 1; x <= n.getX() + size; x++) for (int y = n.getY() - 1; y <= n.getY() + size; y++) {
            boolean corner = (x == n.getX() - 1 || x == n.getX() + size) && (y == n.getY() - 1 || y == n.getY() + size);
            boolean inside = x >= n.getX() && x < n.getX() + size && y >= n.getY() && y < n.getY() + size;
            if (corner || inside || !World.isFloorFree(n.getPlane(), x, y, 1)) continue;
            f.move(x, y, n.getPlane());
            if (f.view.canInteract(f.player, n.getIndex()) && com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, x, y, n.getPlane(), 1,
                    new com.rs.game.route.strategy.EntityStrategy(n), false) == 0 && !com.rs.game.route.RouteFinder.lastIsAlternative()) return;
        }
        throw new AssertionError("no fishing tile beside " + n);
    }
    /** Click the option and tick until a new catch (fish caught counter) or the limit. */
    static boolean fishOnce(Native950QuestTestFixture f, NPC n, int option, int limit) {
        int caught = f.player.getFishCaught();
        approachSpot(f, n); f.npcClick(n, option);
        for (int t = 0; t < limit && f.player.getFishCaught() == caught; t++) watch(f);
        f.player.getActionManager().forceStop(); f.run(1);
        return f.player.getFishCaught() > caught;
    }

    static void reset(Native950QuestTestFixture f) {
        f.player.getActionManager().forceStop(); f.player.getDialogueManager().finishDialogue(); f.player.unlock();
        f.clearInventory();
        for (int s = 0; s < f.player.getEquipment().getItems().getSize(); s++) f.player.getEquipment().getItems().set(s, null);
        Native950FishingSkills15.rolls = prior; Native950FishingDeepSea.rolls = prior;
        f.run(1);
    }

    // ------------------------------------------------------------------ core

    static void core(Native950QuestTestFixture f) {
        // Crayfish: the cache binds sequence 10009 to the crayfish cage (held item 13431); the old row played the lobster pot's 619.
        Native950FishingTables.Spot crayRow = Native950FishingTables.row(6267, 1);
        check(crayRow.animation == 10009 && Native950FishingTables.pinnedSequence(10009), "crayfish spot plays the crayfish cage sequence 10009");
        reset(f); f.level(Skills.FISHING, 99); f.give(13431, 1);
        NPC cray = spot(f, 6267, f.player.transform(1, 0, 0));
        int from = f.frames.size(); SEEN.clear();
        check(fishOnce(f, cray, 1, 30), "a real crayfish catch at level 99 (200/256 -> 256/256)");
        check(SEEN.contains(10009), "the update state carries sequence 10009 while caging crayfish: " + SEEN);
        check(!SEEN.contains(619), "the lobster pot sequence 619 is no longer used for crayfish");
        check(saidSince(f, from, "You catch a crayfish."), "chat reads \"You catch a crayfish.\" (wiki form 'You catch a bass.'): " + f.messages());
        drop(cray);

        // Chat wording and big fish.
        check("You catch a bass.".equals(Native950FishingSkills15.catchMessage(363)), "You catch a bass.");
        check("You catch some shrimps.".equals(Native950FishingSkills15.catchMessage(317)) && "You catch an anchovies.".equals(Native950FishingSkills15.catchMessage(321)) == false, "plural catches read 'some'");
        check(Native950FishingSkills15.bigFish(363, 0.0009) == 7989 && Native950FishingSkills15.bigFish(363, 0.001) == 363, "big bass 1/1000");
        check(Native950FishingSkills15.bigFish(371, 0.00039) == 7991 && Native950FishingSkills15.bigFish(371, 0.0004) == 371, "big swordfish 1/2500");
        check(Native950FishingSkills15.bigFish(383, 0.000199) == 7993 && Native950FishingSkills15.bigFish(383, 0.0002) == 383, "big shark 1/5000");
        check(Native950FishingSkills15.bigFish(359, 0) == 359, "no big tuna");
        reset(f); f.level(Skills.FISHING, 99); f.give(311, 1);
        NPC sharkSpot = spot(f, 313, f.player.transform(1, 0, 0));
        Native950FishingSkills15.rolls = () -> 0.0; // big fish always; nothing else this pins applies here (no rod, no boosts, not the hub)
        double xp = f.xp(Skills.FISHING); from = f.frames.size();
        boolean caught = false;
        for (int i = 0; i < 6 && !caught; i++) caught = fishOnce(f, sharkSpot, 3, 60) && f.amount(7993) == 1;
        check(caught, "a pinned roll lands a big shark at a harpoon spot");
        check(saidSince(f, from, "You catch an enormous shark!"), "\"You catch an enormous shark!\": " + f.messages());
        check(Math.abs(f.xp(Skills.FISHING) - xp - 110 * rate) < 0.01, "a big shark pays the shark's 110 XP: " + (f.xp(Skills.FISHING) - xp));
        drop(sharkSpot);

        // Skillchompas: wielded/backpack, level 31+, consumed per attempt, +10% XP, x1.01 highchance, sequence 23793.
        reset(f); f.level(Skills.FISHING, 99); f.give(13431, 1); f.give(31595, 5);
        check(Native950FishingSkills15.skillchompa(f.player) == 31595, "backpack cobalt skillchompa is used");
        f.level(Skills.FISHING, 30); check(Native950FishingSkills15.skillchompa(f.player) == -1, "cobalt needs Fishing 31");
        f.level(Skills.FISHING, 99);
        check(Native950FishingBoosts.chances(f.player, 48, 256, 1.0, crayRow)[1] == 258, "cobalt multiplies highchance x1.01 (256 -> 258)");
        cray = spot(f, 6267, f.player.transform(1, 0, 0));
        xp = f.xp(Skills.FISHING); from = f.frames.size(); SEEN.clear();
        check(fishOnce(f, cray, 1, 30), "crayfish caught with a skillchompa");
        check(f.amount(31595) == 4, "one skillchompa spent on the (certain) attempt: " + f.amount(31595));
        check(Math.abs(f.xp(Skills.FISHING) - xp - 11 * rate) < 0.01, "+10% base XP: 10 -> 11, got " + (f.xp(Skills.FISHING) - xp));
        check(SEEN.contains(23793), "skillchompa throw sequence 23793 in the update state: " + SEEN);
        xp = f.xp(Skills.FISHING);
        check(!Native950FishingSkills15.afterAttempt(f.player, crayRow, 31595, Native950FishingTables.fish("CRAYFISH"), false) && f.amount(31595) == 3
                && Math.abs(f.xp(Skills.FISHING) - xp - 0.5 * rate) < 0.001, "a miss spends a chompa and pays 5% of a catch (0.5 XP)");
        drop(cray);

        // Tool- and outfit-bound sequences (INFERRED ids, cache-bound by held item).
        reset(f); f.level(Skills.FISHING, 99);
        Native950FishingTables.Spot rodRow = Native950FishingTables.row(316, 3);
        f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(35719));
        check(Native950FishingSkills15.animation(f.player, rodRow) == 27446, "crystal fishing rod -> 27446: tool " + Native950FishingTables.usableTool(f.player, rodRow) + " belt307=" + Native950Toolbelt.has(f.player, 307) + " anim " + Native950FishingSkills15.animation(f.player, rodRow));
        f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(42276));
        check(Native950FishingSkills15.animation(f.player, rodRow) == 31417, "Tavia's rod -> 31417");
        f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
        for (int id : new int[]{34200, 34201, 34202, 34203, 34204}) f.player.getEquipment().getItems().set(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot(), new Item(id));
        check(Native950FishingSkills15.animation(f.player, rodRow) == 26017, "full shark outfit -> 26017");
        reset(f);
        check(Native950FishingSkills15.animation(f.player, rodRow) == 622, "plain rod keeps 622");
        System.out.println("  core: crayfish 10009, chat, big fish, skillchompas, tool sequences");
    }

    // ------------------------------------------------------------------ Deep Sea Fishing boosts and Tavia's rod

    static void boosts(Native950QuestTestFixture f) throws Exception {
        reset(f); f.level(Skills.FISHING, 99);
        Native950FishingTables.Spot crayRow = Native950FishingTables.row(6267, 1);
        Native950BuffBar.attach(f.player); Native950BuffBar.bootstrap(f.player); f.run(1); // a live login attaches the buff bar with the ability book
        int from = f.frames.size();
        Native950FishingSkills15.grant(f.player, Native950FishingSkills15.BOOST_CATCH_RATE, 300, true); f.drain();
        check(Native950FishingSkills15.active(f.player, Native950FishingSkills15.BOOST_CATCH_RATE), "catch rate boost active");
        check(Native950FishingBoosts.chances(f.player, 48, 256, 1.0, crayRow)[1] == 281, "x1.1 highchance (256 -> 281)");
        check(script(f, from, Native950BuffBar.TOGGLE_SCRIPT, 39437), "buff bar shows struct 39437 (CS10624): mounted=" + Native950BuffBar.mounted(f.player) + " driven=" + Native950BuffBar.driven(39437) + " shown=" + Native950BuffBar.shown(f.player, 39437) + " scripts=" + f.count(ServerPacket.RUNCLIENTSCRIPT));
        check(script(f, from, Native950BuffBar.DURATION_SCRIPT, 39437), "its countdown is published (CS4252)");
        Native950FishingSkills15.grant(f.player, Native950FishingSkills15.BOOST_CATCH_RATE, 300, true);
        check(Native950FishingSkills15.boosts(f.player)[0] == 600, "boost items stack their duration");
        for (int t = 0; t < 600; t++) Native950FishingSkills15.tick(f.player);
        check(!Native950FishingSkills15.active(f.player, Native950FishingSkills15.BOOST_CATCH_RATE), "the boost ends after its ticks");
        Native950FishingSkills15.grant(f.player, Native950FishingSkills15.BOOST_XP, 300, true);
        check(Math.abs(Native950FishingSkills15.baseXpFactor(f.player, false) - 1.05) < 1e-9, "XP boost +5% base");

        // Items through encrypted backpack options.
        for (int[] row : new int[][]{{Native950FishingDeepSea.BARREL, 1}, {Native950FishingDeepSea.BROKEN_ROD, 0}, {Native950FishingDeepSea.FISHBOWL, 2}}) {
            f.clearInventory(); f.give(row[0], 2);
            int[] b0 = Native950FishingSkills15.boosts(f.player).clone();
            f.itemOption(f.slot(row[0]), 1); f.run(2);
            check(f.amount(row[0]) == 1 && Native950FishingSkills15.boosts(f.player)[row[1]] == b0[row[1]] + 300, "Interact on " + row[0] + " adds 3 minutes and destroys one");
        }
        f.clearInventory(); f.give(Native950FishingDeepSea.BOTTLE, 1);
        int before = Native950FishingSkills15.boosts(f.player)[0];
        f.itemOption(f.slot(Native950FishingDeepSea.BOTTLE), 1); f.run(2);
        check(Native950OptionSelector.isOpen(f.player), "message in a bottle offers the three boosts");
        f.select(2); f.run(2);
        check(f.amount(Native950FishingDeepSea.BOTTLE) == 0 && Native950FishingSkills15.boosts(f.player)[0] == Math.max(before, 600), "bottle: chosen catch rate boost for 6 minutes");
        f.clearInventory(); f.give(Native950FishingDeepSea.NOTES, 1);
        double xp = f.xp(Skills.FISHING);
        f.itemOption(f.slot(Native950FishingDeepSea.NOTES), 1); f.run(2);
        check(f.amount(Native950FishingDeepSea.NOTES) == 0 && Math.abs(f.xp(Skills.FISHING) - xp - 9703 * rate) < 0.1, "fishing notes give 9,703 XP at 99: " + (f.xp(Skills.FISHING) - xp));

        // Persistence (feature tag 330) through the real save codec.
        int[] saved = Native950FishingSkills15.boosts(f.player).clone();
        Native950FishingSkills15.save(f.player);
        check(java.util.Arrays.equals(Native950FishingSkills15.decode(Native950FishingSkills15.encode(saved)), saved), "boost tag round trip");

        // Tavia's rod: 1/500 on a catch, all three for 10 minutes, the exact chat line.
        reset(f); f.level(Skills.FISHING, 99); f.give(313, 50);
        f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(42276));
        for (int i = 0; i < 3; i++) Native950FishingSkills15.boosts(f.player)[i] = 0;
        check(!Native950FishingSkills15.taviaProc(f.player, 0.002), "Tavia: no proc at 1/500");
        from = f.frames.size();
        check(Native950FishingSkills15.taviaProc(f.player, 0.0019), "Tavia: proc under 1/500"); f.drain();
        int[] b = Native950FishingSkills15.boosts(f.player);
        check(b[0] == 1000 && b[1] == 1000 && b[2] == 1000, "all three boosts for 10 minutes");
        check(saidSince(f, from, Native950FishingSkills15.TAVIA_SELF), "Tavia's chat line");

        // Additional catch at a real spot: 10% (pinned 0) -> a second fish, no extra XP.
        reset(f); f.level(Skills.FISHING, 99); f.give(13431, 1);
        for (int i = 0; i < 3; i++) Native950FishingSkills15.boosts(f.player)[i] = 0;
        Native950FishingSkills15.grant(f.player, Native950FishingSkills15.BOOST_EXTRA_CATCH, 300, false);
        NPC cray = spot(f, 6267, f.player.transform(1, 0, 0));
        Native950FishingDeepSea.rolls = () -> 0.0; Native950FishingSkills15.rolls = () -> 0.5;
        xp = f.xp(Skills.FISHING);
        check(fishOnce(f, cray, 1, 30) && f.amount(13435) == 2, "additional catch boost lands a second crayfish: " + f.amount(13435));
        check(Math.abs(f.xp(Skills.FISHING) - xp - 10 * rate) < 0.01, "the additional catch pays no XP");
        drop(cray);
        for (int i = 0; i < 3; i++) Native950FishingSkills15.boosts(f.player)[i] = 0;
        System.out.println("  boosts: buff bar 39437..39439, items, bottle, notes, Tavia's rod, additional catch");
    }

    // ------------------------------------------------------------------ City of Um

    static void ghostlySole(Native950QuestTestFixture f) {
        reset(f); f.level(Skills.FISHING, 99); f.give(307, 1); f.give(313, 20);
        Native950QuestProgress.set(f.player, Native950QNecromancy.QUEST_KEY, 0, 0);
        f.player.getSkills().setXpWithoutRefresh(Skills.NECROMANCY, 0);
        f.move(1133, 1726, 1);
        NPC sole = spot(f, 30285, new WorldTile(1134, 1726, 1));
        f.move(1134, 1727, 1);
        // FRAMEWORK CHANGE (Native950NpcViewport): a pinned fishing spot whose id the 910 table does not call "same" is published.
        check(f.view.canInteract(f.player, sole.getIndex()), "the ghostly sole spot (post-910 id, pinned) is published to the viewer");
        int from = f.frames.size();
        check(!fishOnce(f, sole, 1, 12), "no ghostly sole before Necromancy!");
        check(saidSince(f, from, "You need to complete Necromancy! to fish here."), "Necromancy! gate message");
        Native950QuestProgress.set(f.player, Native950QNecromancy.QUEST_KEY, 70, 0);
        double xp = f.xp(Skills.FISHING); from = f.frames.size();
        check(fishOnce(f, sole, 1, 60) && f.amount(55302) == 1, "raw ghostly sole after Necromancy!");
        check(Math.abs(f.xp(Skills.FISHING) - xp - 130 * rate) < 0.01, "130 XP");
        check(saidSince(f, from, "You catch a ghostly sole."), "You catch a ghostly sole.");
        check(Native950FishingTables.spawnRows(((1134 >> 6) << 8) | (1726 >> 6)).size() >= 1, "the spot has its wiki spawn row");
        drop(sole);
        reset(f); f.move(3217, 3258, 0);
        NPC karambwan = spot(f, 1176, f.player.transform(1, 0, 0));
        check(!Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, 1176) && Native950FishingTables.pinnedSpot(1176)
                && f.view.canInteract(f.player, karambwan.getIndex()), "the karambwan spot 1176 (REPURPOSED in the 910 table, pinned here) is drawn and clickable");
        drop(karambwan);
        System.out.println("  ghostly sole: Necromancy! gate, 66/130; pinned spots published");
    }

    // ------------------------------------------------------------------ the hub

    static Native950FishingDeepSea.Spot first(String kind) { for (Native950FishingDeepSea.Spot s : Native950FishingDeepSea.spots()) if (s.kind.equals(kind) && s.npc != null) return s; return null; }

    static void hub(Native950QuestTestFixture f) throws Exception {
        reset(f); f.level(Skills.FISHING, 99);
        Native950BSysDeepSeaFishing module = new Native950BSysDeepSeaFishing();
        // Goomah at the Fishing Guild; Travel goes to the hub.
        f.move(2594, 3409, 0);
        module.populateRegion(((2593 >> 6) << 8) | (3410 >> 6));
        NPC goomah = Native950FishingDeepSeaPeople.find(Native950FishingDeepSea.GOOMAH);
        check(goomah != null && goomah.getX() == 2593 && goomah.getY() == 3410, "Goomah stands at his wiki pin");
        f.sync();
        f.level(Skills.FISHING, 67);
        f.approachNpc(goomah); f.npcClick(goomah, 3); f.run(3);
        check(!Native950FishingDeepSea.inHub(f.player), "Fishing 67 cannot travel");
        f.level(Skills.FISHING, 99);
        f.approachNpc(goomah); f.npcClick(goomah, 3); f.run(4);
        check(f.player.getX() == 2135 && f.player.getY() == 7106, "Goomah's Travel lands beside the rowboat: " + f.player);
        f.player.loadMapRegions(); f.player.setClientHasLoadedMapRegion();
        int placed = 0; for (int r : new int[]{8302, 8303, 8558, 8559}) placed += module.populateRegion(r);
        f.sync();
        int minnows = 0, magical = 0, swarm = 0, jellies = 0, sail = 0, frenzy = 0;
        for (Native950FishingDeepSea.Spot s : Native950FishingDeepSea.spots()) {
            if (s.npc == null) continue;
            check(Native950FishingDeepSea.fishable(s.tile, s.size), "spot " + s.kind + " stands in water beside a walkway: " + s.tile);
            switch (s.kind) { case "minnow": minnows++; break; case "magical": magical++; break; case "swarm": swarm++; break; case "jelly": jellies++; break; case "sailfish": case "swift": sail++; break; case "frenzy": frenzy++; break; default: }
        }
        check(minnows == 2 && magical == 8 && swarm == 4 && jellies == 10 && sail == 3 && frenzy == 8, "hub spots: 2 minnow shoals, 8 magical, 4 swarm, 10 jellyfish, 3 sailfish, 8 frenzy: " + minnows + "/" + magical + "/" + swarm + "/" + jellies + "/" + sail + "/" + frenzy);
        check(Native950FishingDeepSeaPeople.find(Native950FishingDeepSea.MISTY) != null && Native950FishingDeepSeaPeople.find(Native950FishingDeepSea.JUDD) != null, "Misty and Judd placed");
        Native950RegionMusicCatalog.Track track = new Native950RegionMusicCatalog().lookup(8559);
        check(track != null && "Deep Sea Fishing".equals(track.name) && track.trackId == 1425, "hub regions play Deep Sea Fishing (1425): " + (track == null ? null : track.name));

        // Minnows: rod, no bait, 1-3 stackable minnows for 140 XP per catch.
        reset(f); f.level(Skills.FISHING, 99); f.give(307, 1);
        Native950FishingDeepSea.Spot shoal = first("minnow");
        double xp = f.xp(Skills.FISHING);
        boolean got = false; for (int i = 0; i < 8 && !got; i++) got = fishOnce(f, shoal.npc, 1, 40);
        check(got && f.amount(Native950FishingDeepSea.MINNOWS) >= 1 && f.amount(Native950FishingDeepSea.MINNOWS) <= 3 * 8, "magnetic minnows caught: " + f.amount(Native950FishingDeepSea.MINNOWS));
        // Fury shark outfit at minnows: one extra minnow, no extra XP (Magnetic minnow).
        for (int id : new int[]{34215, 34216, 34217, 34218, 34219}) f.player.getEquipment().getItems().set(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot(), new Item(id));
        int minnowsBefore = f.amount(Native950FishingDeepSea.MINNOWS); double furyXp = f.xp(Skills.FISHING);
        check(Native950Fishing.awardFuryCatch(f.player, Native950FishingTables.fish("MAGNETIC_MINNOW"), 0) && f.amount(Native950FishingDeepSea.MINNOWS) == minnowsBefore + 1
                && f.xp(Skills.FISHING) == furyXp, "Fury extra catch at minnows: one minnow, no XP");
        for (int s2 = 0; s2 < f.player.getEquipment().getItems().getSize(); s2++) f.player.getEquipment().getItems().set(s2, null);
        check(Math.abs((f.xp(Skills.FISHING) - xp) % (140 * rate)) < 0.01 || Math.abs((f.xp(Skills.FISHING) - xp) / (140 * rate) - Math.round((f.xp(Skills.FISHING) - xp) / (140 * rate))) < 0.001, "minnows pay 140 XP per catch");

        // Jellyfish: electrified stacks, the stun at 10, the 2.5-minute timer; regular jellyfish remove two.
        reset(f); f.level(Skills.FISHING, 99); f.give(307, 1);
        Native950FishingDeepSea.Spot jelly = first("jelly");
        Native950FishingDeepSea.replace(jelly, Native950FishingDeepSea.GREEN_ELECTRIC, null); f.sync();
        Native950FishingDeepSea.State st = Native950FishingDeepSea.state(f.player); st.electricStacks = 0; st.electricCooldown = 0;
        boolean jcaught = false; for (int i = 0; i < 10 && !jcaught; i++) jcaught = fishOnce(f, jelly.npc, 1, 30);
        check(jcaught && st.electricStacks == 1 && f.amount(42256) >= 1, "an electrifying green jellyfish adds one stack: " + st.electricStacks);
        check(Integer.valueOf(1).equals(f.varbits.get(Native950FishingDeepSea.VB_ELECTRIC)), "stack count on varbit 39880 (CS11077 for debuff 39440)");
        st.electricStacks = 10;
        int held = f.amount(42256);
        approachSpot(f, jelly.npc); f.npcClick(jelly.npc, 1);
        for (int t = 0; t < 100 && st.electricCooldown == 0; t++) f.run(1);
        check(st.electricCooldown > 0 && f.amount(42256) == held && f.player.isLocked(), "at 10 stacks a catch is prevented and the player is stunned");
        check(st.electricStacks == 0, "the debuff becomes the 2.5-minute timer");
        f.player.unlock();
        Native950FishingDeepSea.replace(jelly, Native950FishingDeepSea.GREEN, null); f.sync();
        st.electricCooldown = 0; st.electricStacks = 5;
        jcaught = false; for (int i = 0; i < 10 && !jcaught; i++) jcaught = fishOnce(f, jelly.npc, 1, 30);
        check(jcaught && st.electricStacks == 3, "a regular jellyfish removes two stacks: " + st.electricStacks);

        // Magical fishing spots: Throw bait attracts sea turtles to both spots of the group; 50 catches; Scare away.
        reset(f); f.level(Skills.FISHING, 99); f.give(307, 1); f.give(Native950FishingDeepSea.TURTLE_BAIT, 1);
        Native950FishingDeepSea.Spot magic = first("magical");
        approachSpot(f, magic.npc); f.npcClick(magic.npc, 1); f.run(3);
        check(f.amount(Native950FishingDeepSea.TURTLE_BAIT) == 0 && magic.npcId == Native950FishingDeepSea.SEA_TURTLE, "Throw bait turns the spot into sea turtles");
        int group = Native950FishingDeepSea.group(magic), turtles = 0;
        for (Native950FishingDeepSea.Spot s : Native950FishingDeepSea.spots()) if ("magical".equals(s.kind) && Native950FishingDeepSea.group(s) == group && s.npcId == Native950FishingDeepSea.SEA_TURTLE) turtles++;
        check(turtles == 2 && Native950FishingDeepSea.GROUP_LEFT[group] == 50, "both spots of the group, 50 fish");
        f.sync();
        xp = f.xp(Skills.FISHING);
        boolean turtle = false; for (int i = 0; i < 20 && !turtle; i++) turtle = fishOnce(f, magic.npc, 1, 40);
        check(turtle && f.amount(395) == 1 && Native950FishingDeepSea.GROUP_LEFT[group] == 49, "a raw sea turtle and 49 left");
        check(Math.abs(f.xp(Skills.FISHING) - xp - 240 * rate) < 0.01, "sea turtle 240 XP");
        approachSpot(f, magic.npc); f.npcClick(magic.npc, 4); f.run(3);
        check(magic.npcId == Native950FishingDeepSea.MAGICAL && Native950FishingDeepSea.GROUP_CREATURE[group] == 0, "Scare away resets the group");

        // The swarm: level-weighted catches above and below the level; the snag.
        int[] tally = new int[4]; String[] keys = {"SAILFISH", "BLUE_JELLYFISH", "ROCKTAIL", "CAVEFISH"};
        for (int i = 0; i < 2000; i++) {
            Native950FishingTables.Catch c = Native950FishingDeepSea.swarmCatch(99, (i + 0.5) / 2000.0);
            for (int k = 0; k < 4; k++) if (c.key.startsWith(keys[k] + "@")) tally[k]++;
        }
        check(tally[0] > tally[1] && tally[1] > tally[3] && tally[2] > tally[3], "at 99 the swarm favours sailfish, then blue jellyfish/rocktail, then cavefish: " + java.util.Arrays.toString(tally));
        check(Native950FishingDeepSea.swarmCatch(70, 0.999).level == 68 && Native950FishingDeepSea.swarmCatch(70, 0.999).itemId != 42249, "below 81 no sailfish from the swarm");
        reset(f); f.level(Skills.FISHING, 99); f.give(305, 1);
        Native950FishingDeepSea.Spot net = first("swarm");
        Native950FishingDeepSea.rolls = () -> 0.0; // the snag on the first attempt
        int fromSnag = f.frames.size();
        approachSpot(f, net.npc); f.npcClick(net.npc, 1); for (int t = 0; t < 12; t++) f.run(1);
        check(saidSince(f, fromSnag, "A fish snags against the net.") && !(f.player.getActionManager().getAction() instanceof com.rs.game.player.actions.Fishing), "1/150 snag stops the swarm: " + f.messages());
        Native950FishingDeepSea.rolls = prior;

        // Fishing frenzy: Fling, 120 XP, streak HUD 1938 in the HUD Overlays slot, its varbits.
        reset(f); f.level(Skills.FISHING, 99); f.give(307, 1);
        Native950FishingDeepSea.Spot fling = first("frenzy");
        Native950FishingDeepSea.rolls = () -> 0.0; // the fling always lands; spot moves after 1 fling (between(1,3) -> 1)
        st = Native950FishingDeepSea.state(f.player); st.streak = 0;
        xp = f.xp(Skills.FISHING);
        approachSpot(f, fling.npc); f.npcClick(fling.npc, 1); for (int t = 0; t < 8; t++) f.run(1);
        check(st.streak == 1 && Math.abs(f.xp(Skills.FISHING) - xp - 120 * rate) < 0.01, "a fling pays 120 XP and starts the streak: " + st.streak + " " + (f.xp(Skills.FISHING) - xp));
        check(f.opened(1477, 639, 1938), "Fishing Frenzy HUD 1938 mounted in 1477:639");
        check(Integer.valueOf(1).equals(f.varbits.get(39864)) && Integer.valueOf(10).equals(f.varbits.get(42922)) && Integer.valueOf(20).equals(f.varbits.get(42923)), "streak varbits 39864/42922/42923: " + f.varbits);
        check(Native950FishingDeepSea.bonusPercent(9) == 0 && Native950FishingDeepSea.bonusPercent(10) == 1 && Native950FishingDeepSea.bonusPercent(200) == 20 && Native950FishingDeepSea.bonusPercent(500) == 20, "+1% per 10, 20% cap");
        st.streak = 40; st.halved = false; st.idle = 0;
        for (int t = 0; t < 11; t++) Native950FishingDeepSea.playerTick(f.player);
        check(st.streak == 20, "six seconds idle halves the streak: " + st.streak);
        for (int t = 0; t < 30; t++) Native950FishingDeepSea.playerTick(f.player);
        check(st.streak == 20, "and only once until the next fling");
        Native950FishingDeepSea.rolls = prior;

        // Objects: magical net Deposit all fish, the rowboat's Leave.
        reset(f); f.give(42249, 3); f.give(Native950FishingDeepSea.MINNOWS, 10); f.give(Native950FishingDeepSea.BARREL, 1);
        WorldObject netObj = World.getObjectWithId(new WorldTile(2117, 7121, 0), Native950FishingDeepSeaPeople.MAGICAL_NET);
        check(netObj != null, "magical net 110857 on the map at 2117,7121");
        f.approach(netObj); f.objectClick(netObj, 3, netObj.getId()); f.run(3);
        check(f.amount(42249) == 0 && f.player.getBank().getItem(42249) != null && f.amount(Native950FishingDeepSea.MINNOWS) == 10 && f.amount(Native950FishingDeepSea.BARREL) == 1,
                "Deposit all fish banks raw fish only (not minnows or boosts)");
        WorldObject boat = World.getObjectWithId(new WorldTile(2136, 7105, 0), Native950FishingDeepSeaPeople.ROWBOAT);
        check(boat != null, "rowboat 110591 at 2136,7105");
        f.approach(boat); f.objectClick(boat, 5, boat.getId()); f.run(4);
        check(!Native950FishingDeepSea.inHub(f.player) && f.player.withinDistance(new WorldTile(2593, 3410, 0), 3), "the rowboat's Leave returns to the Fishing Guild: " + f.player);

        // Gut: 300 minnows -> bait through the native Make-X (category 13566).
        reset(f); f.give(Native950FishingDeepSea.MINNOWS, 300);
        f.itemOption(f.slot(Native950FishingDeepSea.MINNOWS), 2); f.run(2);
        check(f.player.getInterfaceManager().getNative950ProductionMenu().isNativeOpen(), "Gut opens the native Make-X (1370/1371)");
        f.player.getInterfaceManager().getNative950ProductionMenu().close();

        // Judd combines partial jellyfish.
        reset(f); f.give(42260, 1); f.give(42262, 1); f.give(42269, 2);
        check("There you go.".equals(Native950FishingDeepSeaPeople.combineJellyfish(f.player)) && f.amount(42258) == 1 && f.amount(42267) == 1 && f.amount(42271) == 1,
                "2/3+1/3 green -> 1 whole; 2/3+2/3 blue -> 1 whole + 1/3");
        reset(f);
        check("You don't have any jellyfish to combine!".equals(Native950FishingDeepSeaPeople.combineJellyfish(f.player)), "no jellyfish line");

        // Gregg's ring.
        reset(f); f.give(Native950FishingDeepSea.RING, 1);
        check(!Native950FishingDeepSeaPeople.ringReturned(f.player) && Native950FishingDeepSeaPeople.returnRing(f.player)
                && Native950FishingDeepSeaPeople.ringReturned(f.player) && f.amount(Native950FishingDeepSea.RING) == 0, "returning Gregg's ring sets tag 331");

        // Shared loot table.
        reset(f);
        check(Native950FishingDeepSea.sharedLoot(f.player, 0.0001) && f.amount(Native950FishingDeepSea.NOTES) == 1, "rare hub loot: fishing notes");
        check(!Native950FishingDeepSea.sharedLoot(f.player, 0.5), "most catches find nothing");
        System.out.println("  hub: travel, " + placed + " spots, minnows, jellyfish debuff, magical spots, swarm, frenzy HUD, objects, gut, Judd, Gregg, loot, music");
    }

    // ------------------------------------------------------------------ random events

    static void events(Native950QuestTestFixture f) throws Exception {
        reset(f); f.level(Skills.FISHING, 99); f.move(2104, 7101, 0);
        Native950FishingDeepSeaEvents.worldCleared();
        // Weighted choice over the six enabled events (sea monster/jellyfish/whale 10, whirlpool 5, turtle 1, Arkaneo 1; merchant disabled).
        check(Native950FishingDeepSeaEvents.choose(0.0) == Native950FishingDeepSeaEvents.Kind.SEA_MONSTER && Native950FishingDeepSeaEvents.choose(10.5 / 37) == Native950FishingDeepSeaEvents.Kind.JELLYFISH
                && Native950FishingDeepSeaEvents.choose(35.5 / 37) == Native950FishingDeepSeaEvents.Kind.TREASURE_TURTLE && Native950FishingDeepSeaEvents.choose(36.5 / 37) == Native950FishingDeepSeaEvents.Kind.ARKANEO, "event weights 10/10/10/5/1/1");
        check(Native950FishingDeepSeaEvents.mistyLine().startsWith("No, I've been watching closely, and nothing has happened for "), "Misty without an event: " + Native950FishingDeepSeaEvents.mistyLine());

        // Sea monster: feed it raw fish through the encrypted Feed option until the goal; additional catch boost for 30 minutes.
        for (int i = 0; i < 3; i++) Native950FishingSkills15.boosts(f.player)[i] = 0;
        f.give(42249, 20);
        Native950FishingDeepSeaEvents.start(Native950FishingDeepSeaEvents.Kind.SEA_MONSTER); f.sync();
        NPC misty = Native950FishingDeepSeaPeople.find(Native950FishingDeepSea.MISTY);
        check(misty.getNextForceTalk() != null && "Oh no, it's hungry! Start throwing any raw food you've got at it".equals(misty.getNextForceTalk().getText()), "Misty announces the sea monster (transcript line)");
        check(Native950FishingDeepSeaEvents.mistyLine().startsWith("Take a look! This sea monster has been here for"), "Misty with an event");
        NPC monster = Native950FishingDeepSeaEvents.creature;
        check(monster != null && monster.getId() == Native950FishingDeepSeaEvents.SEA_MONSTER && Native950FishingDeepSeaEvents.goal == 15, "sea monster surfaces, goal 15 for one player");
        approachSpot(f, monster); f.npcClick(monster, 1);
        for (int t = 0; t < 60 && Native950FishingDeepSeaEvents.active != null; t++) f.run(1);
        check(Native950FishingDeepSeaEvents.active == null && f.amount(42249) == 5, "15 raw fish fed ends the event: " + f.amount(42249));
        check(Native950FishingSkills15.boosts(f.player)[1] == 3000, "additional catch boost for 30 minutes (on the world at the start)");

        // Jellyfish invasion: clear the small jellyfish; XP boost.
        Native950FishingDeepSeaEvents.start(Native950FishingDeepSeaEvents.Kind.JELLYFISH); f.sync();
        int jellies = 0; for (NPC n : new ArrayList<>(Native950FishingDeepSeaEvents.eventNpcs)) if (n.getId() == Native950FishingDeepSeaEvents.SMALL_JELLY) jellies++;
        check(jellies == 10, "ten small jellyfish on the deck: " + jellies);
        for (NPC n : new ArrayList<>(Native950FishingDeepSeaEvents.eventNpcs)) { if (Native950FishingDeepSeaEvents.active == null) break; approachSpot(f, n); f.npcClick(n, 1); f.run(2); }
        check(Native950FishingDeepSeaEvents.active == null && Native950FishingSkills15.boosts(f.player)[2] == 3000, "clearing every jellyfish pays the XP boost");

        // Arkaneo: leaves after ~53 seconds and grants all three for 15 minutes.
        for (int i = 0; i < 3; i++) Native950FishingSkills15.boosts(f.player)[i] = 0;
        Native950FishingDeepSeaEvents.start(Native950FishingDeepSeaEvents.Kind.ARKANEO);
        for (int t = 0; t < 90; t++) Native950FishingDeepSeaEvents.worldTick();
        int[] b = Native950FishingSkills15.boosts(f.player);
        check(Native950FishingDeepSeaEvents.active == null && b[0] == 1500 && b[1] == 1500 && b[2] == 1500, "Arkaneo: all three boosts for 15 minutes: " + java.util.Arrays.toString(b));

        // Treasure turtle: Check pays an easy-clue reward once.
        reset(f); f.move(2104, 7101, 0);
        Native950FishingDeepSeaEvents.start(Native950FishingDeepSeaEvents.Kind.TREASURE_TURTLE); f.sync();
        NPC turtle = Native950FishingDeepSeaEvents.creature;
        approachSpot(f, turtle); f.npcClick(turtle, 1); f.run(2);
        int items = 0; for (int s2 = 0; s2 < 28; s2++) if (f.player.getInventory().getItem(s2) != null) items++;
        check(items > 0 && Native950FishingDeepSeaEvents.claimed.contains(f.player.getUsername()), "the turtle's treasure");
        check(!Native950FishingDeepSeaEvents.check(f.player), "only once per turtle");
        Native950FishingDeepSeaEvents.end(false);

        // Whirlpool: Make-wish throws coins away; over 10,000,000 pays a random boost at the end.
        reset(f); f.move(2104, 7101, 0); f.give(995, 10_000_000);
        for (int i = 0; i < 3; i++) Native950FishingSkills15.boosts(f.player)[i] = 0;
        Native950FishingDeepSeaEvents.start(Native950FishingDeepSeaEvents.Kind.WHIRLPOOL); f.sync();
        NPC pool = Native950FishingDeepSeaEvents.creature;
        approachSpot(f, pool); f.npcClick(pool, 4); f.run(2);
        check(Native950OptionSelector.isOpen(f.player), "Make-wish offers amounts");
        f.select(5); f.run(2);
        check(f.amount(995) == 0 && Native950FishingDeepSeaEvents.donated == 10_000_000, "10,000,000 coins thrown in");
        Native950FishingDeepSeaEvents.donated++; // over 10M
        Native950FishingDeepSeaEvents.endsAt = Native950FishingDeepSeaEvents.tick; Native950FishingDeepSeaEvents.worldTick();
        b = Native950FishingSkills15.boosts(f.player);
        check(Native950FishingDeepSeaEvents.active == null && b[0] + b[1] + b[2] == 3000, "the whirlpool's random boost for 30 minutes: " + java.util.Arrays.toString(b));
        check(Native950FishingDeepSeaEvents.nextAt >= Native950FishingDeepSeaEvents.tick + Native950FishingDeepSeaEvents.MIN_GAP, "next event 45-135 minutes later");
        System.out.println("  events: weights, Misty, sea monster, jellyfish, Arkaneo, treasure turtle, whirlpool");
    }

    // ------------------------------------------------------------------ ordinary spots move

    static void movement(Native950QuestTestFixture f) throws Exception {
        reset(f); f.level(Skills.FISHING, 99); f.give(13431, 1);
        WorldTile home = new WorldTile(2901, 3469, 0); // Taverley crayfish, fishing-spawns-950.tsv
        f.move(2901, 3470, 0);
        NPC cray = spot(f, 6267, home);
        check(Native950FishingSpotMovement.moves(cray), "a table spot moves; the ghostly sole and the hub do not");
        Native950FishingSpotMovement.worldCleared();
        Native950FishingSpotMovement.discover();
        int[] clock = Native950FishingSpotMovement.clock(cray);
        check(clock != null && clock[0] >= 320 && clock[0] <= 520 && clock[1] == 2901 && clock[2] == 3469, "a 320-520 tick clock from its spawn tile");
        approachSpot(f, cray); f.npcClick(cray, 1); f.run(3);
        check(f.player.getActionManager().getAction() instanceof com.rs.game.player.actions.Fishing, "fishing the spot");
        clock[0] = 1;
        Native950FishingSpotMovement.worldTick();
        cray.processNative950Movement();
        check(!cray.matches(home) && Math.abs(cray.getX() - 2901) <= 2 && Math.abs(cray.getY() - 3469) <= 2 && Native950FishingDeepSea.fishable(new WorldTile(cray), 1)
                && cray.hasTeleported(), "the spot steps to a nearby fishable square: " + cray);
        f.run(2);
        check(!(f.player.getActionManager().getAction() instanceof com.rs.game.player.actions.Fishing), "the player stops when the spot moves");
        check(Native950FishingSpotMovement.clock(cray)[0] >= 320, "the clock restarts");
        drop(cray); Native950FishingSpotMovement.worldCleared();
        System.out.println("  movement: ordinary spots step to a nearby square every ~4 min 12 s");
    }
}
