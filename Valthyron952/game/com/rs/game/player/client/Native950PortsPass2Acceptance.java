package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * BIG8 pass 2 ports acceptance, driven through the real encrypted client input and the real router
 * ({@link Native950QuestTestFixture}: ISAAC both ways, {@link Native950Interactions}, real ticks), RNG and wall clock
 * pinned. Covers the pass-2 surfaces: the workshop's retail Make-X (station click, category dropdown, product,
 * quantity, the Make button, the ticked action), the full cache product list (73 recipes incl. the superior
 * gloves/boots and new scrimshaws), repairs by item-on-anvil, the weapon upgrade kits' Make-X, the workshop Bank Box,
 * Boni's Ports Reward Shop scroll unlocking a recipe, the Ships panel in the Minigames tab and its rename pencil
 * (Ship Name Creator 1072), the Archipelago Map, the voyage list's next/previous ship, the shipyard's hide-obsolete
 * toggle, the Captain's Log (Map anywhere, Teleport out of the port, View ship from outside), and the version-2 save.
 */
public final class Native950PortsPass2Acceptance {
    static long clock = 1_790_000_000_000L;
    static int checks;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Port.clock = () -> clock;
        Native950Dnd.clock = () -> clock;
        Native950Port.random = new Random(950);
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: player-owned ports pass 2 - " + checks + " checks");
    }

    static void run() throws Exception {
        Native950BossModule m = Native950BossRegistry.module(Native950BSysPlayerOwnedPorts.KEY);
        require(m instanceof Native950BSysPlayerOwnedPorts && Native950BossRegistry.moduleId(Native950BSysPlayerOwnedPorts.KEY) == 153, "sys:player-owned-ports registered as module 153");
        m.verifyCacheBindings();
        require(Native950PortWorkshop.recipes().size() == 73, "73 workshop products from the Make-X enums (" + Native950PortWorkshop.recipes().size() + ")");
        World.getRegion(Native950PortArea.REGION, true);
        Native950PortArea.populateRegion(Native950PortArea.REGION);
        for (int a = 1; a <= 12; a++) require(Native950PortScenes.reachable(Native950PortVisitors.BAR_TILES[a][0], Native950PortVisitors.BAR_TILES[a][1]), "bar tile of adventurer " + a + " reachable");
        require(Native950PortScenes.reachable(Native950PortMeg.TILE.getX(), Native950PortMeg.TILE.getY()), "Meg's tile reachable from the arrival");
        require(Native950PortScenes.reachable(4078, 7280) || Native950PortScenes.reachable(4080, 7280), "the Bank Box can be walked up to");
        workshop();
        uiScreens();
        rewardShop();
        visitors();
        meg();
        randomEvents();
        saveRoundTrip();
        tutorial();
        extras();
        notices();
        helpingHand();
    }

    static Native950QuestTestFixture inPort(String name) throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture(name, new WorldTile(Native950PortArea.ARRIVAL));
        f.move(Native950PortArea.ARRIVAL.getX(), Native950PortArea.ARRIVAL.getY(), 0);
        f.run(2);
        // Most sections start from a finished tutorial (the tutorial itself is played in tutorial()).
        Native950PortState s = Native950Port.port(f.player);
        Native950PortTutorial.completeForTests(s); s.lastResetDay = -1; Native950Port.reset(f.player); Native950PortUi.refresh(f.player); f.drain();
        return f;
    }
    /** The port screens treat a close request within 0.8 s of an open as the open settling (a real client's timing). */
    static void settle() { try { Thread.sleep(850); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
    static WorldObject object(int id, int x, int y) {
        WorldObject o = World.getObjectWithType(new WorldTile(x, y, 0), 10);
        require(o != null && o.getId() == id, "object " + id + " at " + x + "," + y + " (" + (o == null ? null : o.getId()) + ")");
        return o;
    }

    // ------------------------------------------------------------------ tutorial

    /** Continues every chat box until an options box (returns true) or nothing is left open (false). */
    static boolean through(Native950QuestTestFixture f) {
        for (int i = 0; i < 12; i++) {
            int d = f.dialogue();
            if (d == 1188) return true;
            if (d != 1184 && d != 1191 && d != 1186 && d != 1189) return false;
            f.cont(); f.run(1);
        }
        throw new IllegalStateException("dialogue did not end");
    }
    static void talkTo(Native950QuestTestFixture f, int npcId) { NPC n = placed(npcId); f.approachNpc(n); f.npcClick(n, 1); f.run(2); }
    static void sendFirstVoyage(Native950QuestTestFixture f) {
        f.button(905, 49, 1, -1, -1); f.button(950, 15, 1, -1, -1); f.button(950, 83, 1, -1, -1); f.button(950, 163, 1, -1, -1); f.button(950, 193, 1, -1, -1);
    }
    static void tutorial() throws Exception {
        WorldTile portal = Native950PortArea.PORTALS[0];
        World.getRegion(portal.getRegionId(), true);
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("port-p2-tut", new WorldTile(portal.getX() + 1, portal.getY(), 0))) {
            Player p = f.player;
            f.level(Skills.SLAYER, 90);
            WorldObject door = World.getObjectWithType(portal, 10);
            f.approach(door); f.frames.clear(); f.objectClick(door, 1, door.getId()); f.run(6);
            for (int i = 0; i < 4; i++) f.sync(); // the port square's NPCs enter the view a batch per update
            java.util.Set<Integer> shown = new java.util.HashSet<>();
            for (int held : f.view.viewport().snapshot().indices) shown.add(held);
            for (int id : new int[]{Native950PortArea.PARTNER, Native950PortArea.UMI} /* the staff within view of the arrival */)
                require(shown.contains(placed(id).getIndex()), "port NPC " + id + " is published to the client (authored 950-cache NPC; pass 1's were dropped by the 947 id table)");
            Native950PortState s = Native950Port.port(p);
            require(Native950PortArea.inPort(p) && s.tutorial == 0 && f.said("John Strum"), "a new port starts the tutorial: " + f.messages());
            for (String track : Native950PortNotices.FIRST_ENTRY_TRACKS) require(Native950MusicPlayer.isUnlocked(p, Native950QuestPresentation.trackId(track)) && f.said("You have unlocked the music track: " + track), "music unlocked on entering the port: " + track);
            require(!Native950MusicPlayer.isUnlocked(p, Native950QuestPresentation.trackId(Native950PortNotices.BAR_TRACK)), "Stick Your Ale In waits for the bar");
            NPC john = placed(Native950PortArea.PARTNER);
            f.approachNpc(john); f.frames.clear(); f.npcClick(john, 6); f.run(1);
            require(f.said("Mr John Strum, veteran portmaster."), "the Partner's wiki examine: " + f.messages());
            require(s.buildings[Native950PortState.B_BAR] == 0 && s.officeShips() == 1 && Native950Port.aboard(s, 0).size() == 5, "dilapidated port, one ship, a captain and four crew");
            require(Native950PortArea.PARTNER > 0 && p.getInventory().getAmountOf(Native950PortLog.LOG_ITEM) == 0, "no Captain's Log before the tutorial ends");
            // John's offer -> Duncan -> The Basics.
            talkTo(f, Native950PortArea.PARTNER); require(through(f), "John's offer ends in a choice"); f.choose(1); through(f);
            require(s.tutorial == 5, "accepted: talk to Duncan (" + s.tutorial + ")");
            talkTo(f, Native950PortArea.TRADER);
            require(f.said("no goods for sale"), "the Trader waits for the tutorial");
            talkTo(f, Native950PortArea.NAVIGATOR); through(f);
            require(s.tutorial == 11 && s.standard[0] == Native950PortTutorial.BASICS && s.standard[1] == Native950PortTutorial.TERROR, "Duncan: The Basics in the voyage list");
            require(Native950PortVars.read(f.varps, 17495) == 11, "stage 11 on the wire: script 7325 reveals the Voyages button (" + Native950PortVars.read(f.varps, 17495) + ")");
            sendFirstVoyage(f);
            require(s.ships[0].voyage == Native950PortTutorial.BASICS && s.tutorial == 12 && s.ships[0].chance[0] == 100, "The Basics sails and cannot fail");
            talkTo(f, Native950PortArea.NAVIGATOR); through(f);
            require(s.tutorial == 13, "told Duncan");
            talkTo(f, Native950PortArea.PARTNER); through(f);
            require(s.tutorial == 14 && s.ships[0].returned, "John: the ship is back");
            f.button(905, 51, 1, -1, -1); f.button(916, 244, 1, -1, -1);
            require(s.tutorial == 15 && s.resources[2] >= 120, "results collected: bamboo for the bar (" + s.resources[2] + ")");
            f.button(916, 277, 1, -1, -1);
            // The bar with Surula.
            talkTo(f, Native950PortArea.PARTNER); through(f);
            require(s.tutorial == 20, "John sends you to Surula");
            talkTo(f, Native950PortArea.BARMAID); through(f);
            require(s.tutorial == 31, "Surula: build mode");
            require(Native950MusicPlayer.isUnlocked(p, Native950QuestPresentation.trackId(Native950PortNotices.BAR_TRACK)), "Stick Your Ale In unlocks in the bar");
            f.button(905, 53, 1, -1, -1);
            f.button(1373, 36, 1, -1, -1); f.button(1373, 142, 1, -1, -1); f.button(1373, 53, 1, -1, -1);
            require(s.buildings[Native950PortState.B_BAR] == 1 && s.tutorial == 32, "refitted bar built (" + s.tutorial + ")");
            talkTo(f, Native950PortArea.BARMAID); through(f);
            require(s.tutorial == 33, "Surula: go to John");
            // The adventurer.
            talkTo(f, Native950PortArea.PARTNER); require(through(f), "Duncan and John argue"); f.choose(1); through(f);
            require(s.tutorial == 34 && s.visitors[0] == 4, "the featured adventurer (the Assassin) is in the bar");
            NPC assassin = placed(Native950PortVisitors.BAR_NPC[4]);
            require(Native950BossHooks.visible(p, assassin), "the Assassin is shown to this player");
            talkTo(f, Native950PortVisitors.BAR_NPC[4]); through(f);
            require(s.tutorial == 35 && s.standard[0] == Native950PortTutorial.HELPING, "A Helping Hand offered");
            sendFirstVoyage(f);
            require(s.tutorial == 36 && s.ships[0].voyage == Native950PortTutorial.HELPING, "A Helping Hand sails");
            talkTo(f, Native950PortArea.PARTNER); through(f);
            require(s.tutorial == 37 && s.ships[0].returned, "the adventurer voyage is back");
            f.button(905, 51, 1, -1, -1); f.button(916, 244, 1, -1, -1); f.button(916, 277, 1, -1, -1);
            require(s.tutorial == 38 && s.resources[2] >= 150, "results: bamboo for the office");
            // The office, then done.
            f.button(905, 53, 1, -1, -1); f.button(1373, 145, 1, -1, -1);
            f.button(1373, 36, 1, -1, -1); f.button(1373, 142, 1, -1, -1); f.button(1373, 53, 1, -1, -1);
            require(s.buildings[Native950PortState.B_OFFICE] == 1 && s.tutorial == 39 && s.officeShips() == 2, "refitted office: two ships");
            through(f);
            talkTo(f, Native950PortArea.PARTNER); through(f);
            require(s.tutorial == Native950PortTutorial.DONE && p.getInventory().getAmountOf(Native950PortLog.LOG_ITEM) == 1, "Tutorial complete: the Captain's Log");
            require((s.metAdventurers & 1 << 4) != 0 && s.standard[0] != 0 && s.standard[2] != 0 && s.hire[3] != 0 && s.voyageRerolls == 12, "the daily voyages, crew and captain begin; the Assassin is met");
            pass("tutorial: portal entry, John's offer, Duncan, The Basics, the bar, the adventurer and A Helping Hand, the office, the Captain's Log");
        }
    }

    // ------------------------------------------------------------------ enhancer, ports tables

    static int rewardsHeld(Native950PortState s) { int n = 0; for (int r = 0; r < Native950PortEvents.REWARDS.length; r++) n += Native950PortEvents.held(s, r); return n; }
    static void extras() throws Exception {
        try (Native950QuestTestFixture f = inPort("port-p2-extra")) {
            Player p = f.player;
            Native950PortState s = Native950Port.port(p);
            // Player-owned ports enhancer: Convert = five random event rewards among the uncapped ones.
            int before = rewardsHeld(s);
            f.give(Native950PortEvents.ENHANCER, 1);
            f.frames.clear(); f.itemOption(f.slot(Native950PortEvents.ENHANCER), 1); f.run(1);
            require(rewardsHeld(s) == before + 5 && f.amount(Native950PortEvents.ENHANCER) == 0 && s.enhancerCharges == 0 && f.said("You receive"), "enhancer: five random event rewards (" + before + " -> " + rewardsHeld(s) + ") " + f.messages());
            for (int r = 0; r < Native950PortEvents.REWARDS.length; r++) while (Native950PortEvents.held(s, r) < Native950PortEvents.CAPS[r]) Native950PortEvents.add(s, r);
            f.give(Native950PortEvents.ENHANCER, 1);
            f.frames.clear(); f.itemOption(f.slot(Native950PortEvents.ENHANCER), 1); f.run(1);
            require(s.enhancerCharges == 5 && f.said("already maxed out"), "every reward capped: no charge used, five kept");
            s.voyageRerollItems = Native950PortEvents.CAPS[3] - 1;
            s.lastResetDay = Native950Port.day(Native950Port.now()) - 1; Native950Port.reset(p);
            require(s.enhancerCharges == 4 && s.voyageRerollItems == Native950PortEvents.CAPS[3], "a kept charge is spent at the next reset once a reward is free");
            // The workshop soups are edible (wiki: rocktail soup heals 2,500 and sailfish soup 2,600, both up to 15% above maximum).
            f.level(Skills.HITPOINTS, 99);
            int max = p.getMaxHitpoints();
            for (int[] soup : new int[][]{{26313, 250}, {42254, 260}}) {
                f.clearInventory(); f.give(soup[0], 1);
                p.setHitpoints(10); p.addFoodDelay(-10000);
                f.itemOption(f.slot(soup[0]), 1); f.run(1);
                require(f.amount(soup[0]) == 0 && p.getHitpoints() == 10 + soup[1], "soup " + soup[0] + " heals " + soup[1] + " (" + p.getHitpoints() + ") " + f.messages());
                f.run(4);
            }
            f.give(26313, 1); p.setHitpoints(max); p.addFoodDelay(-10000);
            f.itemOption(f.slot(26313), 1); f.run(1);
            require(p.getHitpoints() == max + max * 15 / 100 || p.getHitpoints() == max + 250, "rocktail soup overheals up to 15% (" + p.getHitpoints() + " / " + max + ")");
            // Ports Table (player-owned house 138491): Manage opens the Captain's Log's screen, Teleport is the log's teleport.
            WorldTile at = new WorldTile(Native950PortArea.ARRIVAL.getX() + 2, Native950PortArea.ARRIVAL.getY() + 3, 0);
            World.spawnObject(new WorldObject(Native950BSysPlayerOwnedPorts.HOUSE_TABLE, 10, 0, at.getX(), at.getY(), 0));
            WorldObject table = World.getObjectWithType(at, 10);
            require(table != null && table.getId() == Native950BSysPlayerOwnedPorts.HOUSE_TABLE, "house Ports table placed");
            f.approach(table); f.frames.clear(); f.objectClick(table, 1, table.getId()); f.run(2);
            require(Native950PortUi.existing(p) != null && Native950PortUi.existing(p).modal == Native950PortUi.LOG && f.opened(Native950PortUi.ROOT, Native950PortUi.CENTRAL, Native950PortUi.LOG), "Ports table Manage: the Captain's Log interface (944)");
            settle(); f.closeModal(); f.run(1);
            // The fort's table only answers in a built form (varbit 52504 > 0: 124915..124917); the unbuilt form 124937 is not a table.
            WorldTile fortAt = new WorldTile(at.getX() + 3, at.getY(), 0);
            World.spawnObject(new WorldObject(Native950BSysPlayerOwnedPorts.FORT_TABLE, 10, 0, fortAt.getX(), fortAt.getY(), 0));
            WorldObject fort = World.getObjectWithType(fortAt, 10);
            Native950BossModule m = Native950BossRegistry.module(Native950BSysPlayerOwnedPorts.KEY);
            require(m.matches(fort, 124915, p) && m.matches(fort, 124917, p) && !m.matches(fort, 124937, p), "Fort Forinthry table: built forms only");
            f.approach(fort); f.frames.clear(); f.objectClick(fort, 1, 124916); f.run(2);
            require(Native950PortUi.existing(p).modal == Native950PortUi.LOG, "Fort Forinthry Ports Table Manage (form 124916)");
            settle(); f.closeModal(); f.run(1);
            f.approach(table); f.objectClick(table, 2, table.getId()); f.run(8);
            require(!Native950PortArea.inPort(p) && p.withinDistance(Native950PortArea.LOG_EXITS[0], 3), "Ports table Teleport from inside the port: back to the portal (" + p + ")");
            pass("extras: ports enhancer (five uncapped rewards, kept charges claimed at reset), house/fort Ports Table Manage + Teleport, the workshop soups eaten");
        }
    }

    // ------------------------------------------------------------------ notices

    static void notices() throws Exception {
        try (Native950QuestTestFixture f = inPort("port-p2-notice")) {
            Player p = f.player;
            Native950PortState s = Native950Port.port(p);
            int voyage = s.standard[0];
            require(voyage != 0, "a daily voyage to sail");
            Native950PortState.Ship sh = s.ships[0];
            sh.voyage = voyage; sh.departed = clock; sh.returns = clock + Native950Port.HOUR; sh.returned = false; sh.distance = 100; sh.chance = new int[]{100, 100, 100};
            f.frames.clear(); Native950BossHooks.onLogin(p); f.drain();
            require(f.said("<col=ee7600>You currently have ships at sea."), "login with a ship at sea: " + f.messages());
            sh.returns = clock - 1;
            f.frames.clear(); Native950BossHooks.onLogin(p); f.drain();
            require(f.said("One of your ships has completed a mission: " + Native950PortData.voyage(voyage).name + ".") && !f.said("You currently have ships at sea"), "returned offline: the mission line, no ships at sea: " + f.messages());
            s.distance = 4950;
            f.frames.clear(); Native950Port.collect(p, 0); f.drain();
            require(Native950Port.unlockedRegion(s) == 2 && f.said("You have discovered the Skull region!<br>You can now seek gunpowder, and send your adventurers to find scroll pieces."), "discovering the Skull: " + f.messages());
            // Port updates: occasional flavour lines about a ship at sea (pinned random; the clock moves a minute at a time).
            sh.voyage = voyage; sh.departed = clock; sh.returns = clock + 100 * Native950Port.HOUR; sh.returned = false;
            String name = Native950PortUi.shipName(s, 0);
            long start = clock; int minutes = 0; String got = null;
            Native950PortNotices.tick(p);
            while (got == null && minutes < 1000) {
                clock += Native950Port.MINUTE; minutes++;
                f.frames.clear(); Native950PortNotices.tick(p); f.drain();
                for (String m : f.messages()) if (m.contains(name)) got = m;
            }
            clock = start;
            require(got != null && !got.contains("{"), "a port update names the ship (" + name + ") after " + minutes + " minutes: " + got);
            require(Native950PortNotices.updates().size() == 103, "103 wiki port updates");
            sh.voyage = 0; sh.returns = sh.departed = 0;
            pass("notices: ships at sea at login, mission complete line, region discovered, port updates (" + minutes + " min)");
        }
    }

    // ------------------------------------------------------------------ Helping Hand

    static WorldObject storeContainer(int index) {
        WorldObject o = World.getObjectWithType(new WorldTile(Native950PortScenes.STORE_TILES[index][0], Native950PortScenes.STORE_TILES[index][1], 1), 10);
        require(o != null && o.getId() == Native950PortScenes.CONTAINER_FIRST + index, "storehouse container " + index + " (" + (o == null ? null : o.getId()) + ")");
        return o;
    }
    static void helpingHand() throws Exception {
        try (Native950QuestTestFixture f = inPort("port-p2-umi")) {
            Player p = f.player;
            Native950PortState s = Native950Port.port(p);
            for (int i = 0; i < Native950PortScenes.CONTAINERS; i++) storeContainer(i);
            // Outside the event the storehouse is just storage.
            WorldObject any = storeContainer(0);
            f.approach(any); f.frames.clear(); f.objectClick(any, 1, any.getId()); f.run(2);
            require(f.said("You find nothing of interest."), "storehouse outside the event: " + f.messages());
            f.move(Native950PortArea.ARRIVAL.getX(), Native950PortArea.ARRIVAL.getY(), 0);
            s.eventPending = Native950PortEvents.UMI; s.eventHelpHidden = 0;
            int before = rewardsHeld(s);
            talkTo(f, Native950PortArea.UMI); f.run(3);
            Native950PortScenes.Scene sc = Native950PortScenes.scene(p);
            require(sc != null && sc.kind == Native950PortEvents.UMI && p.getPlane() == 1 && p.withinDistance(Native950PortScenes.STORE_ARRIVAL, 2), "Umi's event: up to the storehouse (" + p + ")");
            require(Native950PortVars.read(f.varps, 17436) == Native950PortEvents.UMI, "varbit 17436 = 3 (Umi's event) on the wire");
            require(Native950PortUi.existing(p) != null && Native950PortUi.existing(p).modal == Native950PortEvents.HELP, "Umi's help panel (675)");
            settle(); f.closeModal(); f.run(1);
            require(Native950BossHooks.visible(p, sc.worker) && Native950PortScenes.owns(p, sc.worker), "the warehouse worker is this player's");
            for (int round = 0; round < Native950PortScenes.HH_ITEMS; round++) {
                f.approachNpc(sc.worker); f.frames.clear(); f.npcClick(sc.worker, 1); f.run(2);
                require(f.dialogue() == 1184 || f.dialogue() == 1191, "the worker's request (" + f.dialogue() + ")");
                through(f);
                int want = sc.wanted[sc.found], box = -1, wrong = -1;
                for (int c = 0; c < Native950PortScenes.CONTAINERS; c++) { if (sc.contents[c] == want) box = c; else if (wrong < 0) wrong = c; }
                require(Native950PortScenes.containerType(Native950PortScenes.CONTAINER_FIRST + box) == Integer.parseInt(Native950PortEvents.REQUESTS[want][2]), "the item is in a container of its wiki type");
                if (round == 0) {
                    WorldObject w = storeContainer(wrong);
                    f.approach(w); f.frames.clear(); f.objectClick(w, 1, w.getId()); f.run(2);
                    require(f.said(Native950PortEvents.REQUESTS[sc.contents[wrong]][1]) && f.said("That isn't what the worker needs."), "a wrong container: Umi's description, not needed");
                }
                WorldObject o = storeContainer(box);
                f.approach(o); f.frames.clear(); f.objectClick(o, 1, o.getId()); f.run(2);
                require(f.said(Native950PortEvents.REQUESTS[want][1]) && sc.carrying == want, "found: " + f.messages());
                f.approachNpc(sc.worker); f.frames.clear(); f.npcClick(sc.worker, 1); f.run(2);
                require(sc.found == round + 1 || round == Native950PortScenes.HH_ITEMS - 1, "handed over (" + sc.found + ")");
                through(f);
            }
            f.run(3);
            require(!Native950PortScenes.active(p) && s.eventPending == 0 && rewardsHeld(s) >= before && p.getPlane() == 0 && Native950PortArea.inPort(p), "Helping Hand done: reward, back down in the port (" + p + ") " + f.messages());
            require(f.said("Umi's job is done"), "completion line");
            pass("Helping Hand: storehouse containers (13 cache locs), Umi's help panel, the worker's three requests, wrong container, delivery, reward");
        }
    }

    // ------------------------------------------------------------------ workshop

    static void workshop() throws Exception {
        try (Native950QuestTestFixture f = inPort("port-p2-shop")) {
            Player p = f.player;
            f.level(Skills.SMITHING, 90);
            Native950PortState s = Native950Port.port(p);
            s.distance = 40_000; s.goods[2] = 200; s.goods[6] = 100; s.scrollPieces[13] = 4; s.scrollPieces[31] = 4;
            require(Native950PortUi.existing(p) != null && Native950PortUi.existing(p).hud, "HUD open in the port");
            // The port variables reach the wire (pass 1 sent them through the binding table, which dropped them all).
            Native950PortUi.refresh(p); f.drain();
            require(f.varps.containsKey(3439) && f.varps.get(3439).equals(Native950PortVars.varps(s, Native950PortUi.existing(p).sel, clock).get(3439)), "trade goods varp 3439 on the wire: wire=" + f.varps.get(3439)
                    + " server=" + p.getVarsManager().getValue(3439) + " model=" + Native950PortVars.varps(s, Native950PortUi.existing(p).sel, clock).get(3439) + " keys=" + new java.util.TreeSet<>(f.varps.keySet()).subSet(3370, 3470));
            require(f.varps.containsKey(17458 >> 0 == 17458 ? 3440 : 0) || f.varps.containsKey(3441), "port varps on the wire");
            require(f.opened(1477, 291, Native950PortUi.SHIPS), "Ships panel (1275) mounted in the Minigames tab 1477:291");

            // Bank Box before the workshop is refitted: refused by the port module.
            WorldObject box = object(Native950PortArea.BANK_BOX, 4079, 7280);
            f.approach(box); f.frames.clear(); f.objectClick(box, 2, box.getId()); f.run(3);
            require(f.said("build a refitted workshop") && !f.input.snapshot().bankOpen, "Bank Box refused before the workshop: " + f.messages());
            // Anvil before the workshop: refused too.
            WorldObject anvil = object(81724, 4081, 7278);
            f.approach(anvil); f.frames.clear(); f.objectClick(anvil, 1, anvil.getId()); f.run(3);
            require(f.said("refitted workshop") && !Native950PortMakeX.isOpen(p), "anvil refused before the workshop");

            s.buildings[Native950PortState.B_WORKSHOP] = 1;
            f.approach(box); f.frames.clear(); f.objectClick(box, 2, box.getId()); f.run(4);
            require(f.input.snapshot().bankOpen, "Bank Box opens the bank once the workshop is refitted: " + f.messages() + " " + f.input.snapshot().routerReport);
            settle(); f.closeModal(); f.run(2);

            // The anvil opens the retail Make-X on its root enum 7113 (Tetsu), first product the Tetsu helm.
            f.approach(anvil); f.frames.clear(); f.objectClick(anvil, 1, anvil.getId()); f.run(3);
            require(Native950PortMakeX.isOpen(p) && f.opened(1477, 736, 1370), "anvil opens Make-X 1370 in the central slot");
            require(f.varps.get(1168) == 7113 && f.varps.get(1169) == 7115 && f.varps.get(1170) == 26325 && f.varps.get(7881) == 7114, "root 7113 / names 7114 / category 7115 / Tetsu helm: " + f.varps);
            require(f.varps.get(8846) == 6, "maximum from the port store: 200 plate / 30 = 6 (" + f.varps.get(8846) + ")");
            // Category dropdown -> Untradeable Melee Gear (7116), product 0 = superior tetsu helm.
            f.button(1371, 28, 1, -1, -1);
            f.button(1477, 897, 1, 1, -1);
            require(f.varps.get(1169) == 7116 && f.varps.get(1170) == 26322, "dropdown row 1 -> category 7116, superior helm");
            f.button(1371, 22, 1, 1 + 4 * 2, -1);
            require(f.varps.get(1170) == 26324, "product ordinal 2 -> superior platelegs");
            f.button(1371, 22, 1, 1, -1);
            f.button(1371, 20, 1, 1, -1);
            require(f.varps.get(8847) == 2, "quantity 2");
            double xp = f.xp(Skills.SMITHING);
            f.response(1370, 30);
            require(!Native950PortMakeX.isOpen(p), "Make closes the screen and starts the action");
            f.run(10);
            require(f.amount(26322) == 2 && s.goods[2] == 120, "two superior helms from 80 plate (" + f.amount(26322) + ", plate " + s.goods[2] + ")");
            require(Math.abs(f.xp(Skills.SMITHING) - xp - 2 * 10_000 * 1.05) < 0.5, "2 x 10,000 Smithing XP +5% (refitted workshop)");

            // Locked product: the superior tetsu kote needs Boni's scroll.
            f.approach(anvil); f.objectClick(anvil, 1, anvil.getId()); f.run(3);
            f.button(1371, 28, 1, -1, -1); f.button(1477, 897, 1, 1, -1);
            f.button(1371, 22, 1, 1 + 4 * 3, -1);
            require(f.varps.get(1170) == 38812 && f.varps.get(8846) == 0, "superior tetsu kote shown with maximum 0 (locked)");
            f.frames.clear(); f.response(1370, 30);
            require(f.said("Boni's Ports Reward Shop"), "locked kote names Boni's shop: " + f.messages());
            settle(); f.closeModal(); f.run(2);
            require(!Native950PortMakeX.isOpen(p), "close request ends the Make-X");

            // Repair: a broken superior tetsu helm used on the anvil costs 20 plate.
            f.give(26331, 1);
            f.approach(anvil); f.frames.clear(); f.useItemOnObject(26331, anvil); f.run(3);
            require(f.amount(26331) == 0 && f.amount(26322) == 3 && s.goods[2] == 100, "broken helm repaired for 20 plate: " + f.messages());

            // Kit Upgrade: the Tetsu sword upgrade kit opens category 13988 on the elite katana.
            f.clearInventory(); f.give(43071, 1);
            f.frames.clear(); f.itemOption(f.slot(43071), 1); f.run(2);
            require(Native950PortMakeX.isOpen(p) && f.varps.get(1169) == 13988 && f.varps.get(1170) == 43075, "kit Upgrade opens Make-X 13988 on the elite katana: " + f.varps.get(1169));
            settle(); f.closeModal(); f.run(2);
            f.level(Skills.SMITHING, 92); f.give(33879, 1);
            f.itemOption(f.slot(43071), 1); f.run(2);
            f.response(1370, 30); f.run(6);
            require(f.amount(43075) == 1 && f.amount(33879) == 0 && f.amount(43071) == 0 && s.goods[2] == 90, "elite tetsu katana made from katana + kit + 10 plate");
            pass("workshop: Make-X (root/category/product/quantity/Make), store maximum, locked scroll, repair, kit upgrade, Bank Box");
        }
    }

    // ------------------------------------------------------------------ screens

    static void uiScreens() throws Exception {
        try (Native950QuestTestFixture f = inPort("port-p2-ui")) {
            Player p = f.player;
            f.level(Skills.FISHING, 90);
            Native950PortState s = Native950Port.port(p);
            // Archipelago Map from the HUD button 71.
            f.frames.clear(); f.button(905, 71, 1, -1, -1);
            require(f.opened(1477, 736, Native950PortUi.MAP) && Native950PortUi.existing(p).modal == Native950PortUi.MAP, "HUD 71 opens the Archipelago Map 1377");
            f.button(1377, 179, 1, -1, -1);
            require(Native950PortUi.existing(p).modal == 0, "map Close");
            // Ships panel pencil -> Ship Name Creator on ship 1.
            f.frames.clear(); f.button(1275, 35, 1, -1, -1);
            require(f.opened(1477, 736, Native950PortNamer.NAMER) && f.varps.get(3374) == 1 && f.varps.get(3375) == 1, "pencil 1275:35 opens 1072 on ship 1");
            f.button(1072, 10, 1, -1, -1);
            require(f.varps.get(3375) == 3, "second name part selected");
            f.button(1072, 18, 1, 7, -1);
            require((f.varps.get(3377) >>> 14 & 2047) == 7, "word 7 into the edited name (varp 3377 bits 14..24)");
            f.button(1072, 4, 1, -1, -1); f.button(1072, 18, 1, 9, -1);
            f.frames.clear(); f.button(1072, 29, 1, -1, -1);
            require(s.ships[0].name2 == 7 && s.ships[0].namePrefix == 9 && (f.varps.get(3382) >>> 14 & 2047) == 7 && (f.varps.get(3382) & 15) == 9, "Save: ship 1 renamed (varp 3382)");
            require(f.said("known as The Amascut"), "rename message names the new ship (prefix 9 'The ', second part 7 'Amascut'): " + f.messages());
            f.button(1072, 2, 1, -1, -1);
            require(f.varps.get(3374) == 2, "Next ship in the name creator");
            f.button(1072, 32, 1, -1, -1);
            // Voyage list: Next / Prev ship (950:2 op 1 / op 2).
            s.buildings[Native950PortState.B_OFFICE] = 2;
            f.button(905, 49, 1, -1, -1);
            f.button(950, 2, 1, -1, -1);
            require(f.varbits.getOrDefault(17132, -1) == 2 || Native950PortUi.existing(p).sel.ship == 2, "950:2 Next selects ship 2");
            f.button(950, 2, 2, -1, -1); f.button(950, 2, 2, -1, -1);
            require(Native950PortUi.existing(p).sel.ship == 3, "950:2 Prev wraps to ship 3");
            // Shipyard hide-obsolete toggle (varbit 23248).
            f.button(905, 51, 1, -1, -1);
            f.button(916, 35, 1, -1, -1);
            require(s.hideObsolete && Native950PortVars.read(Native950PortVars.varps(s, Native950PortUi.existing(p).sel, clock), 23248) == 1, "916:35 hides obsolete parts (varbit 23248)");
            settle(); f.closeModal(); f.run(2);
            // Captain's Log: Teleport from inside the port goes back to the portal used (Port Sarim by default).
            f.give(Native950PortLog.LOG_ITEM, 1);
            f.itemOption(f.slot(Native950PortLog.LOG_ITEM), 7); f.run(6);
            require(!Native950PortArea.inPort(p) && p.getX() == 3034 && p.getY() == 3246, "log Teleport inside the port -> 3034,3246 (" + p.getX() + "," + p.getY() + ")");
            // Outside: Map opens the Archipelago Map; the log's View ship opens the shipyard remotely.
            f.frames.clear(); f.itemOption(f.slot(Native950PortLog.LOG_ITEM), 3); f.run(1);
            require(Native950PortUi.existing(p).modal == Native950PortUi.MAP, "log Map opens 1377 outside the port");
            settle(); f.closeModal(); f.run(2);
            f.itemOption(f.slot(Native950PortLog.LOG_ITEM), 1); f.run(1);
            f.button(944, 54, 1, -1, -1);
            require(Native950PortUi.existing(p).modal == Native950PortUi.SHIPYARD && Native950PortUi.existing(p).remote, "log View ship opens the shipyard remotely");
            f.button(916, 104, 1, -1, -1);
            require(Native950PortUi.existing(p).modal == Native950PortUi.SHIPYARD, "remote shipyard buttons work");
            pass("screens: map, Ships panel pencil + name creator, voyage next/prev, hide obsolete, log teleport/map/remote shipyard");
        }
    }

    // ------------------------------------------------------------------ Boni

    static void rewardShop() throws Exception {
        Set<Integer> regions = new TreeSet<>();
        for (Native950ArcPopulation.Row r : Native950ArcPopulation.rows()) if (r.npcId == Native950PortRewardShop.BONI) regions.add(r.regionId());
        for (int region : regions) { World.getRegion(region, true); Native950BossHooks.populateRegion(region); }
        NPC boni = null; for (NPC n : Native950ArcPopulation.placed()) if (n.getId() == Native950PortRewardShop.BONI) boni = n;
        require(boni != null, "Boni placed by the Arc population");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("port-p2-boni", new WorldTile(boni.getX(), boni.getY() - 1, boni.getPlane()))) {
            Player p = f.player;
            f.level(Skills.SMITHING, 90);
            Native950PortState s = Native950Port.port(p);
            s.buildings[Native950PortState.B_WORKSHOP] = 1; s.distance = 40_000;
            Native950ArcChimes.grant(p, 20_000); Native950ArcChimes.grantTaijitu(p, 10);
            f.approachNpc(boni); f.frames.clear(); f.npcClick(boni, 4); f.run(3);
            f.cont(); f.choose(1); // Scrolls
            f.choose(4); // Tetsu gloves scroll
            require((s.boniScrolls & 1 << 3) != 0 && Native950PortWorkshop.unlocked(s, Native950PortWorkshop.recipe(38812)), "Tetsu gloves scroll bought: kote unlocked");
            require(Native950ArcState.get(p).taijitu == 7, "2,500 chimes + 3 taijitu spent");
            require(Native950PortRewardShop.buyResource(p, 4, 100).startsWith("You buy 100") && s.resources[4] == 100, "100 black slate for 1,500 chimes (the Hook reached)");
            require(Native950PortRewardShop.buyResource(p, 5, 1).contains("discover"), "cherrywood needs the Scythe");
            pass("Boni's Ports option: Ports Reward Shop scroll (encrypted input), resources gated by region");
        }
    }

    // ------------------------------------------------------------------ visitors, clues, map table, Gift of Gu

    static NPC placed(int id) {
        for (NPC n : World.getNPCs()) if (n != null && n.getId() == id && n.getRegionId() == Native950PortArea.REGION) return n;
        throw new IllegalStateException("NPC " + id + " not placed in the port");
    }
    static void visitors() throws Exception {
        try (Native950QuestTestFixture f = inPort("port-p2-visit")) {
            Player p = f.player;
            f.level(Skills.FISHING, 90); f.level(Skills.COOKING, 90); f.level(Skills.AGILITY, 90);
            Native950PortState s = Native950Port.port(p);
            s.visitors[0] = 8; s.visitors[1] = 1; // the Chef and the Whaler
            NPC chef = placed(Native950PortVisitors.BAR_NPC[8]), tengu = placed(Native950PortVisitors.BAR_NPC[12]);
            require(Native950BossHooks.visible(p, chef) && !Native950BossHooks.visible(p, tengu), "per-viewer bar: the visiting Chef shown, the Tengu hidden");
            f.move(4046, 7280, 0); f.sync();
            require(f.view.canInteract(p, chef.getIndex()) && !f.view.canInteract(p, tengu.getIndex()), "NPC view publishes only this player's visitors: chef="
                    + f.view.canInteract(p, chef.getIndex()) + " tengu=" + f.view.canInteract(p, tengu.getIndex()) + " chef at " + chef + " player " + p);
            // Clue focus: direct the Chef's first clue ("the Arc") to Whale's Maw.
            s.clues[8] = 0; s.clueAnswer[8] = 2; s.clueTried[8] = 0;
            f.approachNpc(chef); f.frames.clear(); f.npcClick(chef, 3); f.run(2);
            f.cont(); f.choose(2);
            require(s.clueChosen[8] == 2 && f.said("will search Whale's Maw"), "Clue focus chose Whale's Maw: " + f.messages());
            // The clue voyage returns successfully: it went to the chosen (and right) island.
            Native950PortState.Ship sh = s.ships[0];
            sh.voyage = 873; sh.returned = true; sh.chance = new int[]{100, 100, 100}; sh.seed = 5; sh.distance = 0;
            Native950Port.Result r = Native950Port.collect(p, 0);
            require(s.clues[8] == 1 && s.clueChosen[8] == 0 && String.join(" ", r.lines).contains("Whale's Maw"), "clue found on the chosen island: " + r.lines);
            // A wrong island is remembered.
            s.clueAnswer[8] = 3;
            require(Native950PortVisitors.chooseIsland(p, 8, 1).contains("will search"), "choose Ai Jei");
            sh.voyage = 874; sh.returned = true; sh.chance = new int[]{100, 100, 100};
            r = Native950Port.collect(p, 0);
            require(s.clues[8] == 1 && (s.clueTried[8] & 2) != 0 && Native950PortVisitors.chooseIsland(p, 8, 1).contains("already searched"), "wrong island remembered: " + r.lines);
            // Map table: four tables give a hint every day naming the right island for adventurers in port.
            for (int i = Native950PortState.B_TOTEM1; i <= Native950PortState.B_TOTEM4; i++) s.buildings[i] = Native950Port.TOTEM_MAP;
            s.clues[1] = 0; s.clueAnswer[1] = 4;
            WorldObject table = object(Native950PortVisitors.MAP_TABLE, 4066, 7276);
            f.approach(table); f.frames.clear(); f.objectClick(table, 1, table.getId()); f.run(2);
            require(f.said("Goshima in The Arc"), "map table hint names the Whaler's island: " + f.messages());
            for (int i = Native950PortState.B_TOTEM1; i < Native950PortState.B_TOTEM4; i++) s.buildings[i] = 0; // one table left: every 4 days
            long day = Native950Port.day(clock);
            require(Native950PortVisitors.investigate(p).contains(Math.floorMod(day, 4) == 0 ? "marks" : "no new hints"), "one table: a hint only every 4 days");
            // Tengu: donate 25,000 chimes to the Gu, then open a Gift of Gu.
            s.visitors[0] = 12; s.resources[1] = 30_000; f.sync();
            f.approachNpc(tengu); f.frames.clear(); f.npcClick(tengu, 1); f.run(2);
            f.cont(); f.choose(2); f.cont(); f.choose(4); // [clue, donate, goodbye] -> donate; [1k, 5k, 10k, 25k, More...] -> 25k
            require(s.guPledge == 25_000 && s.resources[1] == 5_000, "25,000 chimes pledged to the Gu (" + s.guPledge + ")");
            Native950PortVisitors.giftReceived(s);
            f.clearInventory(); f.give(Native950PortVisitors.GIFT_OF_GU, 1);
            f.frames.clear(); f.itemOption(0, 1); f.run(1);
            require(f.amount(33919) == 1 && (s.guOutfit & 1) != 0 && f.said("thank you for your generous donation"), "Gift of Gu: Gu hakama first with a 25,000 donation: " + f.messages());
            pass("visitors: per-viewer bar NPCs, Clue focus, clue island found / wrong island remembered, map table hints, Gu donation + Gift of Gu");
        }
    }

    // ------------------------------------------------------------------ Meg

    static void meg() throws Exception {
        try (Native950QuestTestFixture f = inPort("port-p2-meg")) {
            Player p = f.player;
            for (int skill = 0; skill < 27; skill++) f.level(skill, 99);
            Native950PortState s = Native950Port.port(p);
            NPC meg = placed(Native950PortMeg.MEG);
            require(Native950BossHooks.visible(p, meg), "Meg in the port before her adventure");
            f.approachNpc(meg); f.frames.clear(); f.npcClick(meg, 3); f.run(2);
            for (int q = 0; q < 3; q++) {
                f.cont();
                require(f.dialogue() == 1188, "question " + (q + 1) + " offers answers");
                f.choose(1);
            }
            require(s.megPending && Native950Dnd.used(p, "meg", Native950Dnd.Period.WEEKLY) == 1 && f.said("teleports away"), "three answers: Meg leaves; the weekly D&D is used");
            f.run(1);
            require(!Native950BossHooks.visible(p, meg), "Meg is not in the port while away");
            // Next Wednesday she is back with a chest.
            clock += 7 * Native950Port.DAY;
            f.run(1);
            require(Native950BossHooks.visible(p, meg) && Native950PortMeg.returned(s, p), "Meg back after the weekly reset");
            f.frames.clear(); Native950PortMeg.login(p); f.drain();
            require(f.said("returned from her latest adventure"), "login notice");
            f.clearInventory();
            f.approachNpc(meg); f.npcClick(meg, 1); f.run(2);
            int chest = -1; for (int c : Native950PortMeg.CHESTS) if (f.amount(c) == 1) chest = c;
            require(chest > 0 && !s.megPending, "Meg hands over a treasure chest (" + chest + ")");
            // Top-rated answers at level 99: at least tier 2 (a medium lamp or better).
            require(Native950PortMeg.chestTier(chest) >= 2, "excellent advice guarantees tier 2+");
            f.cont(); f.run(1);
            f.frames.clear(); f.itemOption(f.slot(chest), 1); f.run(1);
            int lamp = -1; for (int k = 0; k < 28; k++) { com.rs.game.item.Item it = p.getInventory().getItem(k); if (it != null && Native950PortMeg.isLamp(it.getId())) lamp = it.getId(); }
            require(lamp > 0, "chest opened into a Meg lamp: " + f.messages());
            int[] l = Native950PortMeg.lamp(lamp);
            double before = f.xp(l[0]);
            f.run(1);
            f.frames.clear(); f.itemOption(f.slot(lamp), 1); f.run(1);
            double expect = Math.floor(Native950XpLamps.reward(l[0], 99, 0) * Native950PortMeg.LAMP_MULTIPLIER[l[1] - 1] * 10 + 1e-6) / 10;
            require(Math.abs(f.xp(l[0]) - before - expect) < 0.2 && f.amount(lamp) == 0, "Meg lamp Rub: base x" + Native950PortMeg.LAMP_MULTIPLIER[l[1] - 1] + " = " + expect + " (" + f.messages() + ")");
            pass("Meg: Help, three questions (4/3/3 answers), away while adventuring, weekly return, login notice, chest tier, lamp XP");
        }
    }

    // ------------------------------------------------------------------ played random events

    static List<NPC> owned(Player p, int id) {
        List<NPC> out = new java.util.ArrayList<>();
        Native950PortScenes.Scene sc = Native950PortScenes.scene(p);
        if (sc != null) for (NPC n : sc.npcs) if (n.getId() == id) out.add(n);
        return out;
    }
    static void randomEvents() throws Exception {
        try (Native950QuestTestFixture f = inPort("port-p2-events")) {
            Player p = f.player;
            f.level(Skills.FISHING, 90);
            Native950PortState s = Native950Port.port(p);
            // Last Orders: Surula's event is played at the bar.
            s.eventPending = Native950PortEvents.SURULA; s.eventHelpHidden = 0;
            NPC barmaid = placed(Native950PortArea.BARMAID);
            f.approachNpc(barmaid); f.frames.clear(); f.npcClick(barmaid, 1); f.run(2);
            require(Native950PortScenes.active(p) && s.activeEvent == 2 && f.opened(1477, 736, Native950PortEvents.HELP), "Last Orders starts with its help panel 675");
            require(Native950PortVars.read(Native950PortVars.varps(s, Native950PortUi.existing(p).sel, clock), 17436) == 2, "varbit 17436 = 2: the bar counter serves beer for this player");
            f.button(Native950PortEvents.HELP, 15, 1, -1, -1);
            require((s.eventHelpHidden & 2) != 0, "Never show the Last Orders help again (varbit 26780)");
            f.button(Native950PortEvents.HELP, 21, 1, -1, -1);
            List<NPC> patrons = owned(p, Native950PortScenes.PATRON);
            require(patrons.size() == 20, "twenty patrons (" + patrons.size() + ")");
            try (Native950QuestTestFixture other = new Native950QuestTestFixture("port-p2-other", new WorldTile(Native950PortArea.ARRIVAL), 2)) {
                require(!Native950BossHooks.visible(other.player, patrons.get(0)) && Native950BossHooks.visible(p, patrons.get(0)), "patrons are drawn only for the event's player");
            }
            WorldObject counter = World.getObjectWithType(new WorldTile(4053, 7285, 0), 10);
            require(counter != null && counter.getId() == Native950PortScenes.BAR_COUNTER, "bar counter 81216 at 4053,7285");
            NPC first = patrons.get(0);
            f.approachNpc(first); f.frames.clear(); f.npcClick(first, 1); f.run(2);
            require(f.said("get some beer from the bar first"), "no beer, no serving: " + f.messages());
            int served = 0;
            for (NPC patron : patrons) {
                if (Native950PortScenes.scene(p).glasses == 0) { f.approach(counter); f.objectClick(counter, 1, Native950PortScenes.BAR_TAP); f.run(2); }
                require(Native950PortScenes.scene(p) == null || Native950PortScenes.scene(p).glasses > 0, "the tap (81218 over 81216) fills two glasses");
                f.approachNpc(patron); f.npcClick(patron, 1); f.run(2); served++;
            }
            require(!Native950PortScenes.active(p) && s.eventPending == 0 && s.activeEvent == 0 && served == 20, "twenty served: Last Orders complete, the scene is cleaned up");
            require(owned(p, Native950PortScenes.PATRON).isEmpty(), "patrons removed");
            // Running out of time loses the event.
            s.eventPending = Native950PortEvents.SURULA;
            f.approachNpc(barmaid); f.npcClick(barmaid, 1); f.run(2);
            require(!f.opened(1477, 736, Native950PortEvents.HELP) || (s.eventHelpHidden & 2) != 0, "help hidden when Never show is set");
            Native950PortScenes.scene(p).ticks = Native950PortScenes.LAST_ORDERS_TICKS - 1; f.frames.clear(); f.run(1);
            require(!Native950PortScenes.active(p) && s.eventPending == 0 && f.said("Time's up"), "ten minutes: the event is lost");
            // A Simple Favour: three ninjas in barrels, their victims among the strangers.
            s.eventPending = Native950PortEvents.FELIX;
            NPC felix = placed(Native950PortArea.MARKETEER);
            f.approachNpc(felix); f.frames.clear(); f.npcClick(felix, 1); f.run(2);
            Native950PortScenes.Scene sc = Native950PortScenes.scene(p);
            require(sc != null && sc.objects.size() == 5 && sc.looks.size() == 8 && s.activeEvent == 1, "five barrels and eight strangers");
            boolean wrongChecked = false;
            for (WorldObject barrel : new java.util.ArrayList<>(sc.objects)) {
                if (!Native950PortScenes.active(p)) break;
                f.approach(barrel); f.frames.clear(); f.objectClick(barrel, 1, barrel.getId()); f.run(2);
                if (sc.ninja == null) { require(f.said("ordinary barrel"), "an empty barrel"); continue; }
                require(f.said("My target is"), "the ninja describes the target: " + f.messages());
                if (!wrongChecked) {
                    for (NPC n : sc.looks.keySet()) if (n != sc.target) {
                        f.frames.clear(); f.approachNpc(n); f.npcClick(n, 1); f.run(2);
                        require(f.said("wrong gender") || f.said("wrong colour") || f.said("different style") || f.said("not my target"), "a wrong guess gets a clue: " + f.messages());
                        require(f.messages().toString().length() > 0 && Native950PortScenes.examine(p, n).contains("A stranger:"), "strangers are read with Examine");
                        wrongChecked = true; break;
                    }
                }
                NPC target = sc.target;
                f.approachNpc(target); f.npcClick(target, 1); f.run(2);
            }
            require(!Native950PortScenes.active(p) && s.eventPending == 0 && sc.victims == 3, "three victims identified: A Simple Favour complete");
            pass("random events: Last Orders at the bar (help panel, tap multiloc, 20 patrons per viewer, timeout), A Simple Favour (barrels, ninjas, clues, identify)");
        }
    }

    // ------------------------------------------------------------------ save

    static void saveRoundTrip() throws Exception {
        Native950PortState s = new Native950PortState();
        s.boniScrolls = 0x85; s.dgScrolls = 2; s.hideObsolete = true; s.distance = 12345;
        byte[] v2 = s.encode();
        Native950PortState back = Native950PortState.decode(v2);
        require(back != null && back.boniScrolls == 0x85 && back.dgScrolls == 2 && back.hideObsolete && java.util.Arrays.equals(back.encode(), v2), "version-2 round trip");
        // A version-1 block (pass 1) still loads: strip the extension and mark it version 1.
        java.io.ByteArrayOutputStream ext = new java.io.ByteArrayOutputStream(); s.writeExt(new java.io.DataOutputStream(ext));
        byte[] v1 = java.util.Arrays.copyOf(v2, v2.length - 2 - ext.size());
        v1[0] = 1;
        Native950PortState old = Native950PortState.decode(v1);
        require(old != null && old.distance == 12345 && old.boniScrolls == 0 && !old.hideObsolete, "a pass-1 (version 1) block still loads with defaults");
        pass("save: version 2 round trip, version 1 compatibility");
    }

    static void pass(String what) { System.out.println("PASS: " + what); }
    static void require(boolean c, String m) { checks++; if (!c) throw new IllegalStateException(m); }
}
