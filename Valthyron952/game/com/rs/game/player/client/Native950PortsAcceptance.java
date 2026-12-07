package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950PortData.Voyage;
import com.rs.game.player.client.Native950PortState.Member;
import com.rs.network.protocol.modern950.Native950Actions;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * BIG8 player-owned ports, headless on the paired 950 cache: cache bindings (voyages, parts, crew, traits, workshop
 * recipes), the new-port state, the daily reset, the wiki voyage-time formula, sending a voyage (level gate,
 * captain gate), offline completion by the wall clock, success and failure outcomes, distance and region unlocks,
 * crew recruitment/dismissal, ship part unlocks, building upgrades, the office salary and chime cap, workshop making,
 * and the save round trip (feature tag 60). No listener, no save files.
 */
public final class Native950PortsAcceptance {
    static long clock = 1_790_000_000_000L; // fixed UTC instant
    static int checks;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Port.clock = () -> clock;
        Native950Port.random = new Random(950);
        Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: player-owned ports - " + checks + " checks (cache tables, new port, reset, voyage time/success/"
                + "failure, offline returns, distance and regions, crew, parts, buildings, salary, workshop, save round trip)");
    }

    static int slots = 1;
    static Player player(String name) {
        com.rs.network.modern.Native950GameTransport transport = new com.rs.network.modern.Native950GameTransport(() -> 0, () -> 0, Thread.currentThread());
        EmbeddedChannel channel = new EmbeddedChannel(transport);
        Player p = Player.createNative950(name, new WorldTile(3017, 3215, 0), channel);
        p.setActive(true); Native950World.installVarpSink(p); World.addNative950Player(p, slots++); World.updateEntityRegion(p);
        p.loadMapRegions(); p.setClientHasLoadedMapRegion(); p.resetMasks();
        Native950Skilling.attach(p, new Native950Containers(p, new Native950ItemCatalog(new ArrayList<>()).withLegacyDrops()));
        p.setNative950Dialogues(new Native950Dialogues(p, channel, () -> {}));
        return p;
    }
    static void level(Player p, int skill, int lvl) { p.getSkills().setXp(skill, Skills.getXPForLevel(skill, lvl)); p.getSkills().set(skill, lvl); }

    static void run() throws Exception {
        Native950PortData.verifyCacheBindings(); ok();
        require(Native950PortData.voyages().size() >= 990, "voyage enum 1022 read (" + Native950PortData.voyages().size() + ")");
        require(Native950PortWorkshop.recipes().size() >= 55, "workshop recipes read from item params (" + Native950PortWorkshop.recipes().size() + ")");
        Native950PortWorkshop.Recipe helm = Native950PortWorkshop.recipe(26325);
        require(helm != null && helm.level == 90 && helm.xp == 10000 && helm.skill == Skills.SMITHING && helm.scroll() == 13
                && helm.inputs[0] == 26320 && helm.counts[0] == 30, "Tetsu helm: 30 plate, 90 Smithing, 10,000 XP, scroll 13");
        Native950PortWorkshop.Recipe dart = Native950PortWorkshop.recipe(30574);
        require(dart != null && dart.amount == 25 && dart.xp == 250 && dart.station == Native950PortWorkshop.WORKBENCH, "Death Lotus darts: 25 per make, 250 XP, workbench");

        // Wiki "Time required": the Arc at min speed 33 min, at max speed 20 min.
        Voyage arc = Native950PortData.voyage(1);
        require(arc != null && arc.region() == 1 && arc.speed == 400 && arc.baseDistance() == 250, "Arc voyage 1 shape");
        require(Native950Port.minutes(arc, 300) == 33 && Native950Port.minutes(arc, 500) == 20 && Native950Port.minutes(arc, 9999) == 20
                && Native950Port.minutes(arc, 1) == 33, "wiki Arc voyage times 33/20 min");
        Voyage hookTrade = Native950PortData.voyage(135);
        require(hookTrade != null && hookTrade.type == Native950PortData.T_TRADE && Native950Port.minutes(hookTrade, 99999) == 144, "Hook trade voyage 1.5x time (144 min)");
        require(Native950Port.minutes(Native950PortData.voyage(46), 1000) == 48 && Native950Port.minutes(Native950PortData.voyage(46), 600) == 80, "Skull 48/80 min");
        require(Native950Port.barChance(250, 500) == 50 && Native950Port.barChance(900, 500) == 100 && Native950Port.barChance(0, 0) == 100, "adversity bars");

        Player p = player("port-probe");
        Native950PortState s = Native950Port.port(p);
        Native950PortTutorial.completeForTests(s); // pass 2: new ports play the tutorial; these checks start at its end
        require(s.officeShips() == 2 && s.buildings[Native950PortState.B_BAR] == 1, "tutorial end state: refitted office (2 ships) and bar");
        require(Native950Port.captainOf(s, 0) != null && Native950Port.aboard(s, 0).size() == 5, "first ship: captain + four crew");
        require(Native950Port.partUnlocked(s, 1, 0) && Native950Port.partUnlocked(s, 2, 1) && Native950Port.partUnlocked(s, 4, 0) && !Native950Port.partUnlocked(s, 1, 1), "free parts unlocked only");
        int morale = Native950Port.shipStat(s, 0, 0, 0);
        require(morale > 100, "ship morale counts parts, captain and crew (" + morale + ")");

        require(Native950Port.reset(p) && !Native950Port.reset(p), "reset once a day");
        require(s.standard[0] != 0 && s.standard[1] != 0 && s.standard[2] != 0 && s.voyageRerolls == 12, "three voyages, 12 rerolls left");
        require(s.hire[0] != 0 && s.hire[1] != 0 && s.hire[2] != 0 && s.hire[3] != 0 && s.crewRerolls == 12, "three crew and a captain for hire");
        for (int v : s.standard) require(Native950PortData.voyage(v).region() == 1, "Arc-only voyages before any distance");

        // Level gate (wiki: level 90 in one of twelve skills to send ships).
        String gate = Native950Port.send(p, 0, false, 0);
        require(gate != null && gate.contains("level 90"), "level gate: " + gate);
        level(p, Skills.FISHING, 90);
        require(Native950Port.send(p, 1, false, 0).contains("captain"), "no captain, no voyage");
        s.standard[0] = 1; // A Daring Raid (combat 500)
        int[] expect = Native950Port.chances(s, 0, arc, 0);
        require(Native950Port.send(p, 0, false, 0) == null, "voyage sent");
        require(s.ships[0].voyage == 1 && Arrays.equals(s.ships[0].chance, expect), "voyage and chances fixed at departure");
        long minutes = (s.ships[0].returns - s.ships[0].departed) / Native950Port.MINUTE;
        int shown = Native950Port.minutes(arc, Native950Port.shipStat(s, 0, 3, 0));
        require(Math.abs(minutes - shown) <= 7 && minutes >= 15, "duration from the ship's speed, within the Arc's +-7 minutes (pass 2): " + minutes + " vs " + shown);
        require(s.standard[0] != 0 && s.voyageRerolls == 11, "slot refilled from a reroll");
        require(Native950Port.cannotSail(s, 0).contains("mission"), "ship at sea");
        require(Native950Port.collect(p, 0) == null, "nothing to collect before return");

        // Offline: the clock moves on without the player.
        clock += minutes * Native950Port.MINUTE;
        require(Native950Port.arrivals(p) == 1 && s.ships[0].returned, "ship returned by wall clock");
        long before = s.resources[1] + s.resources[2];
        Native950Port.Result r = Native950Port.collect(p, 0);
        require(r != null && r.distance == arc.travelled() && s.distance == arc.travelled(), "distance travelled " + (r == null ? -1 : r.distance));
        require(s.ships[0].voyage == 0 && Native950Port.cannotSail(s, 0) == null, "ship docked again");
        if (r.success) require(s.resources[1] + s.resources[2] > before && r.resources[2] >= 50, "success pays bamboo/chimes: " + r.lines);
        ok();

        // Forced success / failure with fixed seeds.
        forceVoyage(p, s, 0, Native950PortData.voyage(7), new int[]{100, 100, 100});
        r = Native950Port.collect(p, 0);
        require(r.success && r.resources[1] == (int) Math.floor(100 * 1.02), "chimes reward x dilapidated warehouse 2%: " + r.resources[1]);
        forceVoyage(p, s, 0, Native950PortData.voyage(416), new int[]{0, 0, 0});
        s.resources[2] = 0;
        r = Native950Port.collect(p, 0);
        require(!r.success && r.lines.get(0).startsWith("Mission Failed"), "zero chance fails: " + r.lines);

        // Distance and region unlock (wiki: the Skull at 5,000).
        s.distance = 4990;
        forceVoyage(p, s, 0, Native950PortData.voyage(21), new int[]{100, 100, 100});
        r = Native950Port.collect(p, 0);
        require(Native950Port.unlockedRegion(s) == 2 && r.regionUnlocked == 2, "the Skull unlocked at 5,000 distance");
        s.focusRegion = 1;
        forceVoyage(p, s, 0, Native950PortData.voyage(21), new int[]{100, 100, 100});
        long d0 = s.distance; Native950Port.collect(p, 0);
        require(s.distance - d0 == 125, "older region pays half the standard distance (" + (s.distance - d0) + ")");

        // Crew: recruit, costs, dismiss.
        s.resources[1] = 10_000; s.resources[2] = 10_000;
        s.hire[0] = 26202; s.hireWord[0] = 0; // Brimhaven Pirate: 80 chimes
        int crewBefore = Native950Port.crewCount(s);
        require(Native950Port.recruit(p, 0) == null && Native950Port.crewCount(s) == crewBefore + 1 && s.resources[1] == 10_000 - 80, "recruit pays 80 chimes");
        int slot = -1; for (int i = 0; i < 30; i++) if (s.roster[i].item == 26202) slot = i;
        require(slot > 0 && !s.roster[slot].assigned, "recruit waits unassigned");
        require(Native950Port.assign(p, slot, 0, 5) == null && s.roster[5].item == 26202 && s.roster[5].assigned, "assigned to ship 1 seat 5");
        require(Native950Port.dismiss(p, 5) == null && s.roster[5].item == 0, "dismissed");
        s.hire[3] = 26271; s.captains[6].first = 3; s.captains[6].last = 4;
        require(Native950Port.recruit(p, 3) == null && Native950Port.captainOf(s, 1) != null, "captain recruited onto the empty second ship");
        require(Native950Port.captainOf(s, 1).tag() >= 1 && Native950Port.captainOf(s, 1).tag() <= 5, "captain identity seat");

        // Parts.
        s.resources[1] = 0; s.resources[2] = 0;
        require(Native950Port.unlockPart(p, 1, 1).contains("need"), "Reinforced Hull needs resources");
        s.resources[1] = 1000; s.resources[2] = 1000;
        require(Native950Port.unlockPart(p, 1, 1) == null && s.resources[1] == 800 && s.resources[2] == 820, "Reinforced Hull 200 chimes + 180 bamboo");
        require(Native950Port.equipPart(p, 0, 1, 1) == null && s.ships[0].parts[1] == 1, "equipped");
        require(Native950Port.equipPart(p, 0, 1, 2) != null, "locked part refused");

        // Buildings.
        s.resources[2] = 3000; s.resources[4] = 4000;
        require(Native950PortBuildings.build(p, Native950PortState.B_OFFICE, 3) != null, "cannot skip an office tier");
        require(Native950PortBuildings.build(p, Native950PortState.B_OFFICE, 2) == null && s.officeShips() == 3, "renovated office: 3 ships");
        require(Native950PortBuildings.build(p, Native950PortState.B_WORKSHOP, 1).contains("Hook"), "workshop needs the Hook");

        // Reset: salary 50 (renovated office), chime soft cap.
        s.resources[1] = 199_990; clock += Native950Port.DAY;
        Native950Port.reset(p);
        require(s.resources[1] == 200_000, "salary then 200,000 soft cap");
        s.resources[1] = 100; clock += Native950Port.DAY; Native950Port.reset(p);
        require(s.resources[1] == 150, "renovated office salary 50");

        // Workshop.
        s.distance = 40_000; s.buildings[Native950PortState.B_WORKSHOP] = 1; s.goods[2] = 40; s.scrollPieces[13] = 4;
        require(Native950PortWorkshop.make(p, 26325).contains("Smithing"), "Tetsu needs 90 Smithing");
        level(p, Skills.SMITHING, 90);
        double xp0 = p.getSkills().getXp(Skills.SMITHING);
        require(Native950PortWorkshop.make(p, 26325) == null && p.getInventory().containsItem(26325, 1) && s.goods[2] == 10, "Tetsu helm made from 30 plate");
        require(Math.abs(p.getSkills().getXp(Skills.SMITHING) - xp0 - 10500) < 0.01, "10,000 XP +5% refitted workshop");
        s.scrollPieces[14] = 3;
        require(Native950PortWorkshop.make(p, 26326).contains("scroll"), "incomplete scroll refused");

        // Save round trip.
        Native950Port.save(p);
        byte[] saved = Native950FeatureState.stored(p).get(Native950PortState.TAG);
        Native950PortState back = Native950PortState.decode(saved);
        require(back != null && Arrays.equals(back.encode(), saved), "save round trip");
        require(Native950PortState.decode(new byte[]{9, 9, 9}) == null && Native950PortState.decode(Arrays.copyOf(saved, saved.length - 1)) == null, "corrupt blocks rejected");
        Native950Port.forget(p);
        require(Native950Port.port(p).distance == s.distance, "reloaded from the saved tag");
        ok();
        area();
        ui();
        stories();
    }

    // ------------------------------------------------------------------ special voyages and random events

    static void stories() throws Exception {
        java.util.List<Voyage> whaler = Native950PortStories.story(1);
        require(whaler.size() == 6 && whaler.get(0).id == 32766 && whaler.get(0).name.startsWith("Meet the Whaler") && whaler.get(5).id == 32761, "Whaler story order: Meet the Whaler first, The Whale Whisperer last");
        require(whaler.get(5).rewardType[1] == 13, "last Whaler story pays spices (100)");
        java.util.List<Voyage> chef = Native950PortStories.ofType(Native950PortData.T_CLUE, 8);
        require(chef.size() == 3 && chef.get(0).id == 873 && chef.get(2).id == 875, "Chef clue voyages 873..875 in order");
        require(Native950PortStories.finals(0).size() == 3, "Whaler/Assassin final story missions");

        Player p = player("port-stories");
        level(p, Skills.FISHING, 90); level(p, Skills.COOKING, 90);
        Native950PortState s = Native950Port.port(p);
        Native950PortTutorial.completeForTests(s);
        clock += Native950Port.DAY; Native950Port.reset(p);
        require(Integer.bitCount(s.metAdventurers) == 1, "the tutorial adventurer is met at the first reset");
        int met = Integer.numberOfTrailingZeros(s.metAdventurers), other = met == 1 ? 8 : 1;
        s.visitors[0] = other; s.visitors[1] = 0; java.util.Arrays.fill(s.special, 0);
        java.util.List<Voyage> offers = Native950PortStories.offersFor(s, other, 1, 1);
        require(offers.size() == 1 && offers.get(0).name.startsWith("Meet the"), "an unmet visitor offers only their Meet voyage: " + offers);
        s.special[0] = offers.get(0).id;
        require(Native950Port.send(p, 0, true, 0) == null, "Meet voyage sent");
        require(s.ships[0].distance == 0, "story voyages add no distance");
        s.ships[0].chance = new int[]{100, 100, 100}; clock = s.ships[0].returns; Native950Port.arrivals(p);
        Native950Port.Result r = Native950Port.collect(p, 0);
        require(r.success && (s.metAdventurers & 1 << other) != 0 && s.story[other] == 1 && s.storiesDone == 1, "adventurer met after their Meet voyage");
        offers = Native950PortStories.offersFor(s, other, 1, 1);
        require(offers.isEmpty() || !offers.get(0).name.startsWith("Meet the"), "Meet voyage not offered again");

        // Clue voyage: the right island is found within five successful voyages.
        s.clues[8] = 0; s.clueAnswer[8] = 3; s.clueTried[8] = 0;
        int attempts = 0;
        int islands = Native950PortVisitors.islands(Native950PortData.voyage(873).region()).length; // pass 2: the region's islands
        while (s.clues[8] == 0 && attempts < islands + 1) {
            attempts++;
            Native950PortState.Ship sh = s.ships[0];
            sh.voyage = 873; sh.returned = true; sh.chance = new int[]{100, 100, 100}; sh.seed = attempts; sh.distance = 0;
            Native950Port.collect(p, 0);
        }
        require(s.clues[8] == 1 && attempts <= islands && s.cluesFound == 1, "clue found within " + islands + " voyages (" + attempts + ")");

        // Random events: caps and Umi's Helping Hand (pass 2: played in the storehouse; the fixture run is in the pass-2 acceptance).
        s.voyageRerollItems = 2;
        for (int i = 0; i < 50; i++) Native950PortEvents.reward(p);
        require(s.voyageRerollItems == 2 && s.captainRerollItems <= 2 && s.effectStore[4] <= 1 && s.crewRerollItems <= 3, "reward caps (voyage rerolls 2, captain 2, lifeboat 1, others 3)");
        s.eventPending = Native950PortEvents.UMI;
        int before = s.adventurerRerollItems + s.captainRerollItems + s.crewRerollItems + s.voyageRerollItems;
        require(Native950PortEvents.start(p, Native950PortArea.UMI), "Umi's event starts");
        Native950PortScenes.Scene hh = Native950PortScenes.scene(p);
        require(hh != null && hh.kind == Native950PortEvents.UMI && hh.worker != null, "Helping Hand scene with the warehouse worker");
        for (int round = 0; round < 3; round++) {
            int want = hh.wanted[hh.found], box = -1;
            for (int c = 0; c < Native950PortScenes.CONTAINERS; c++) if (hh.contents[c] == want) box = c;
            require(Native950PortScenes.containerType(Native950PortScenes.CONTAINER_FIRST + box) == Integer.parseInt(Native950PortEvents.REQUESTS[want][2]), "item in a container of its wiki type");
            com.rs.game.WorldObject o = new com.rs.game.WorldObject(Native950PortScenes.CONTAINER_FIRST + box, 10, 0, Native950PortScenes.STORE_TILES[box][0], Native950PortScenes.STORE_TILES[box][1], 1);
            require(Native950PortScenes.searchContainer(p, o).contains("This is what the worker needs"), "found the requested item");
            Native950PortScenes.talkWorker(p, hh.worker);
        }
        require(s.eventPending == 0, "Helping Hand completed after three items");
    }

    // ------------------------------------------------------------------ area

    static void area() throws Exception {
        for (WorldTile t : Native950PortArea.PORTALS) World.getRegion(t.getRegionId(), true);
        World.getRegion(Native950PortArea.REGION, true);
        for (int i = 0; i < 3; i++) {
            WorldTile t = Native950PortArea.PORTALS[i];
            com.rs.game.WorldObject o = World.getObjectWithType(t, 10);
            require(o != null && (o.getId() == Native950PortArea.PORTAL || o.getId() == Native950PortArea.PRIF_PORTAL), "port portal at " + t + " (" + (o == null ? null : o.getId()) + ")");
            require(Native950PortArea.entryIndex(o) == i, "portal index " + i);
            WorldTile exit = Native950PortArea.EXITS[i];
            require(World.isFloorFree(exit.getPlane(), exit.getX(), exit.getY()), "portal exit free: " + exit);
        }
        WorldTile arrive = Native950PortArea.ARRIVAL;
        require(arrive.getRegionId() == Native950PortArea.REGION && World.isFloorFree(0, arrive.getX(), arrive.getY()), "arrival tile free in region 63,113");
        com.rs.game.WorldObject exitPortal = World.getObjectWithType(new WorldTile(4062, 7272, 0), 10);
        require(exitPortal != null && exitPortal.getId() == Native950PortArea.EXIT_PORTAL, "exit portal 81847 in the port square");
        for (int[] st : Native950PortArea.STAFF) require(World.isFloorFree(0, st[1], st[2]), "staff tile free " + st[0] + " " + st[1] + "," + st[2]);
        for (int[] st : Native950PortArea.STATIONS) {
            com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(st[0]);
            for (int dx = 0; dx < d.sizeX; dx++) for (int dy = 0; dy < d.sizeY; dy++)
                require(World.isFloorFree(0, st[1] + dx, st[2] + dy), "station footprint free " + st[0] + " " + (st[1] + dx) + "," + (st[2] + dy));
        }
        Native950PortArea.populateRegion(Native950PortArea.REGION);
        int staff = 0;
        for (com.rs.game.npc.NPC n : World.getNPCs()) if (n != null && n.getRegionId() == Native950PortArea.REGION) staff++;
        require(staff >= 6, "six port staff placed (" + staff + ")");
        com.rs.game.WorldObject anvil = World.getObjectWithType(new WorldTile(4081, 7278, 0), 10);
        require(anvil != null && anvil.getId() == 81724, "anvil at its pin");
    }

    // ------------------------------------------------------------------ interfaces

    static Native950Actions.InterfaceAction click(int iface, int comp, int slot, int option) {
        int h = iface << 16 | comp, sl = slot < 0 ? 0xffff : slot;
        byte[] b = {(byte) 255, (byte) 255, (byte) 255, (byte) (h >> 16), (byte) (h >> 24), (byte) h, (byte) (h >> 8), (byte) (sl >> 8), (byte) sl};
        int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
        Native950Actions.InterfaceAction a = (Native950Actions.InterfaceAction) Native950Actions.decode(opcodes[option - 1], b);
        require(a != null && a.interfaceId() == iface && a.componentId() == comp && a.slot() == slot, "decoded " + iface + ":" + comp);
        return a;
    }
    static void press(Player p, int iface, int comp) { require(Native950PortUi.handle(p, click(iface, comp, -1, 1)), "handled " + iface + ":" + comp); }
    static void press(Player p, int iface, int comp, int slot, int option) { require(Native950PortUi.handle(p, click(iface, comp, slot, option)), "handled " + iface + ":" + comp + "/" + slot); }
    static int bit(Player p, int varbit) { return p.getVarsManager().getBitValue(varbit); }

    static void ui() throws Exception {
        Player p = player("port-ui");
        level(p, Skills.SLAYER, 90);
        p.setLocation(new WorldTile(Native950PortArea.ARRIVAL)); World.updateEntityRegion(p); p.resetMasks();
        require(Native950PortArea.inPort(p), "in the port square");
        Native950PortArea.tick(p);
        Native950PortUi.View view = Native950PortUi.existing(p);
        require(view != null && view.hud, "HUD opened in the port");
        Native950PortState s = Native950Port.port(p);
        Native950PortTutorial.completeForTests(s); s.lastResetDay = -1; Native950Port.reset(p); Native950PortUi.refresh(p);
        require(bit(p, 17495) == 63 && bit(p, 17398) == 1 && p.getVarsManager().getValue(3441) == s.resources[1], "tutorial done, office level, chimes varp");
        require(bit(p, 17115) == s.standard[0] && bit(p, 17121) == s.voyageRerolls, "voyage slots projected");
        require(bit(p, Native950PortVars.ADVENTURER_MET[4]) == 2, "Assassin visiting (Slayer 90): state 2 in port");
        require(bit(p, 21323) == s.traderStock && bit(p, 21322) == 10 + s.traderGood && bit(p, 17463) == s.blackStock, "trader and black market on the HUD");
        long before = s.resources[s.traderResource]; s.resources[s.traderResource] = 999_999;
        String traded = Native950PortTraders.traderBuy(p, 1);
        require(traded.startsWith("You trade") && s.goods[s.traderGood] >= 1, "Trader trades one: " + traded);
        s.resources[s.traderResource] = before;

        press(p, 905, 49);
        require(view.modal == Native950PortUi.VOYAGES, "Voyages opened from the HUD");
        s.standard[0] = 1; Native950PortUi.refresh(p);
        press(p, 950, 15); press(p, 950, 83);
        require(bit(p, 17130) == 1 && bit(p, 17132) == 1, "voyage 1 and ship 1 selected");
        int[] c = Native950Port.chances(s, 0, Native950PortData.voyage(1), 0);
        require(bit(p, 17126) == c[0] && bit(p, 17127) == c[1] && bit(p, 17128) == c[2] && p.getVarsManager().getValue(3409) == 500, "adversity bars and adversity varps");
        s.effectStore[1] = 2; Native950PortUi.refresh(p);
        press(p, 950, 171);
        require(s.ships[0].boost[1] == 1 && s.effectStore[1] == 1 && bit(p, 17074) == 10, "ration pack used on ship 1 (+10% morale)");
        press(p, 950, 163);
        press(p, 950, 193);
        require(s.ships[0].voyage == 1 && bit(p, 17071) == 1 && bit(p, 17081) == 1, "sent from the voyage list; ship 1 sailing on timer 1");
        long returns = s.ships[0].returns;
        require(bit(p, 16962) == returns / Native950Port.MINUTE - 22_000_000, "timer 1 holds the return minute");

        clock = returns + 1;
        Native950PortArea.tick(p);
        require(s.ships[0].returned && bit(p, 17072) == 1, "returned flag set while in the port");
        press(p, 950, 85);
        require(view.modal == Native950PortUi.SHIPYARD && p.getVarsManager().getValue(3390) == 1, "View ship opens the shipyard on ship 1");
        s.ships[0].chance = new int[]{100, 100, 100};
        press(p, 916, 244);
        require(view.sel.resultMode == 1 && !s.ships[0].returned && view.sel.resultShip == 0 && bit(p, 17071) == 1, "results on show keep the voyage id for the client");
        press(p, 916, 277);
        require(view.sel.resultShip < 0 && bit(p, 17071) == 0, "results closed");

        // Shipyard parts: select the hull hotspot, a part, buy then equip.
        s.resources[1] = 5000; s.resources[2] = 5000;
        press(p, 916, 104);
        require(p.getVarsManager().getValue(3392) == 1, "hull hotspot selected");
        press(p, 916, 112, 2, 1);
        require(p.getVarsManager().getValue(3391) == 2, "Sleek Hull selected");
        press(p, 916, 144);
        require(Native950Port.partUnlocked(s, 1, 2) && (p.getVarsManager().getValue(3378) & 4) != 0, "Sleek Hull unlocked (varp 3378 bit 2)");
        press(p, 916, 144);
        require(s.ships[0].parts[1] == 2 && bit(p, 17035) == 2, "Sleek Hull equipped on ship 1");

        // Crew roster: recruit hire slot 0 with its buttons; the recruit waits unassigned.
        press(p, 905, 50);
        require(view.modal == Native950PortUi.CREW, "Crew Roster opened");
        s.hire[0] = 26203; Native950PortUi.refresh(p);
        int crew = Native950Port.crewCount(s);
        press(p, 1276, 37, -1, 2);
        require(Native950Port.crewCount(s) == crew + 1, "recruited from hire slot 0");
        int slot = -1; for (int i = 0; i < 30; i++) if (s.roster[i].item == 26203 && !s.roster[i].assigned) slot = i;
        require(slot >= 0, "new Catherby Fisherman in the roster");
        press(p, 1276, 7, slot, 1);
        require(bit(p, 17147) == slot, "Info selects the crewman (17147)");

        // Shipyard crew: pick a seat on ship 1 and assign the fisherman to it.
        press(p, 905, 51);
        press(p, 916, 186, 5, 1);
        require(p.getVarsManager().getValue(3393) == 5, "seat 5 selected");
        press(p, 916, 191, slot, 1);
        require(s.roster[5].item == 26203 && s.roster[5].assigned && (p.getVarsManager().getValue(3404) & 1 << 5) != 0, "assigned to ship 1 seat 5 (varp 3404 bit 5)");

        // Buildings: renovated office.
        press(p, 905, 53);
        require(view.modal == Native950PortUi.BUILDINGS, "Upgrade Buildings opened");
        press(p, 1373, 145);
        s.resources[2] = 3000; s.resources[4] = 4000;
        press(p, 1373, 33);
        require(bit(p, 17432) == 2, "option 2 selected");
        press(p, 1373, 142); press(p, 1373, 53);
        require(s.buildings[Native950PortState.B_OFFICE] == 2 && bit(p, 17398) == 2, "renovated office built");

        // Port management: focus the Arc; walking away closes a screen.
        press(p, 905, 52);
        press(p, 1379, 83);
        require(s.focusRegion == 1 && bit(p, 17496) == 1, "focus region set");
        p.setLocation(new WorldTile(4064, 7268, 0)); World.updateEntityRegion(p);
        Native950PortArea.tick(p);
        require(view.modal == 0, "walking closes the port screen");
        require(!Native950PortUi.closeModal(p), "nothing left to close");

        // Leaving the port closes the HUD.
        p.setLocation(new WorldTile(3033, 3241, 0)); World.updateEntityRegion(p);
        Native950PortArea.tick(p);
        require(!view.hud, "HUD closed outside the port");
    }

    static void forceVoyage(Player p, Native950PortState s, int ship, Voyage v, int[] chance) {
        Native950PortState.Ship sh = s.ships[ship];
        sh.voyage = v.id; sh.departed = clock; sh.returns = clock; sh.chance = chance.clone(); sh.seed = 1; sh.returned = true;
        sh.distance = v.region() == Native950Port.unlockedRegion(s) ? v.travelled() : v.baseDistance() / 2;
    }
    static void ok() { checks++; }
    static void require(boolean c, String m) { checks++; if (!c) throw new IllegalStateException(m); }
}
