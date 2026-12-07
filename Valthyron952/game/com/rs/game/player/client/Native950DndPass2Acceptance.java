package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.nio.file.Paths;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BIG8 PASS 2 "dnd" acceptance: what pass 2 added to the Distractions and Diversions, driven through the real router
 * with ISAAC-encrypted client inputs ({@link Native950QuestTestFixture}) on the paired 950 cache and map, real module
 * ticks and pinned RNG / clock. Prints {@code PASS ...} and exits 0.
 */
public final class Native950DndPass2Acceptance {
    static int checks;
    static final List<String> passed = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
            System.out.println("PASS Native950DndPass2Acceptance: " + checks + " checks; " + String.join("; ", passed));
            System.exit(0);
        } catch (Throwable t) {
            Throwable cause = t instanceof java.util.concurrent.ExecutionException && t.getCause() != null ? t.getCause() : t;
            System.out.println("FAIL Native950DndPass2Acceptance: " + cause);
            cause.printStackTrace(System.out);
            System.exit(1);
        }
    }

    static void check(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }
    static boolean worn(Native950QuestTestFixture f, int id) {
        Item item = f.player.getEquipment().getItem(Equipment.SLOT_WEAPON);
        return item != null && item.getId() == id;
    }

    static Native950BSysDistractions sys;

    /** -Ddnd.only=a,b runs only those acceptance sections (development); unset runs all. */
    static boolean want(String section) { String only = System.getProperty("dnd.only", ""); return only.isEmpty() || java.util.Arrays.asList(only.split(",")).contains(section); }

    static void run() throws Exception {
        sys = Native950BSysDistractions.live();
        check(sys != null, "sys:distractions is loaded from the boss module table");
        sys.verifyCacheBindings();
        passed.add("module row 190 loaded, " + sys.activities.size() + " activities, cache pins verified");
        if (want("trackerVars")) trackerVars();
        if (want("wisps")) wisps();
        if (want("supplyRun")) supplyRun();
        if (want("herbyWerby")) herbyWerby();
        if (want("effigy")) effigy();
        if (want("trollRepair")) trollRepair();
        if (want("jadinko")) jadinko();
        if (want("guthixianCache")) guthixianCache();
        // TESTS-END
    }

    /** One world tick of the D&D module and the player. */
    static void tick(Native950QuestTestFixture f, int n) { for (int i = 0; i < n; i++) { sys.worldTick(); sys.playerTick(f.player); f.run(1); } }

    /** A world tick in which the world-owned NPCs move too (Native950World.worldTick's movement phase). */
    static void tickMoving(Native950QuestTestFixture f, int n) {
        for (int i = 0; i < n; i++) {
            sys.worldTick();
            for (NPC npc : new ArrayList<>(Native950World.getInstance().nativeNpcs())) npc.processNative950Movement();
            sys.playerTick(f.player); f.run(1);
            for (NPC npc : Native950World.getInstance().nativeNpcs()) npc.resetMasks();
        }
    }

    static long utc(int y, int mo, int d, int h, int mi) { return ZonedDateTime.of(y, mo, d, h, mi, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli(); }

    static int varbit(Native950QuestTestFixture f, int id) { Integer v = f.varbits.get(id); return v == null ? Integer.MIN_VALUE : v; }

    /** The retail skill screen's confirmation (1263:74, slot = the client's skill code), as an encrypted dialogue click. */
    static void skillScreen(Native950QuestTestFixture f, int clientCode) {
        io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer(7);
        b.writeByte((101 + f.clientCipher.getAsInt()) & 255); b.writeInt((1263 << 16) | 74); b.writeByte(clientCode >>> 8); b.writeByte(clientCode + 128); f.send(b);
    }

    /** Continues every page, answering option menus with {@code rows} in order; stops when the dialogue closes. */
    static void conversation(Native950QuestTestFixture f, int... rows) {
        int r = 0;
        for (int guard = 0; guard < 60; guard++) {
            int d = f.dialogue();
            if (d == 1188) { if (r >= rows.length) return; f.choose(rows[r++]); }
            else if (d == 1184 || d == 1191 || d == 1186 || d == 1189) f.cont();
            else return;
            f.run(1);
        }
    }

    // ------------------------------------------------------------------ retail D&D tracker

    static void trackerVars() throws Exception {
        final long at = utc(2026, 9, 29, 22, 45); // a Tuesday: 75 minutes to the daily AND weekly reset, 1 day + 75 min to 1 Oct
        Native950Dnd.clock = () -> at;
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndtrack", new WorldTile(3222, 3222, 0))) {
            sys.onLogin(f.player); f.drain();
            check(varbit(f, 20736) == 75, "minutes to the daily reset (varbit 20736): " + varbit(f, 20736));
            check(varbit(f, 20743) == 0, "whole days to the weekly reset (20743): " + varbit(f, 20743));
            check(varbit(f, 20737) == 1, "whole days to the monthly reset (20737): " + varbit(f, 20737));
            check(varbit(f, 20742) == 15, "Big Chinchompa: 15 minutes since half past (20742): " + varbit(f, 20742));
            check(varbit(f, 26630) == 0 && varbit(f, 4882) == 0 && varbit(f, 20753) == 0, "nothing done yet");
            check(varbit(f, 4165) == 1, "the Spy Club visit requirement reads as met");

            Native950Dnd.use(f.player, "tears", Native950Dnd.Period.WEEKLY); f.drain();
            check(varbit(f, 26630) == 1, "Tears of Guthix done this week -> varbit 26630 = 1 at once");
            Native950Dnd.use(f.player, "bigchin", Native950Dnd.Period.DAILY); f.drain();
            check(varbit(f, 20753) == 1 && varbit(f, 4882) == 0, "one Big Chinchompa game today");
            Native950Dnd.use(f.player, "bigchin", Native950Dnd.Period.DAILY); f.drain();
            check(varbit(f, 4882) == 1, "two games: Big Chinchompa done for the day (4882)");
            Native950Dnd.use(f.player, "agoroth", Native950Dnd.Period.WEEKLY); f.drain();
            check(varbit(f, 22285) == 1, "Agoroth kills this week (22285)");
            Native950Dnd.use(f.player, "circus." + Native950DndCircus.RANGED, Native950Dnd.Period.WEEKLY); f.drain();
            check(varbit(f, 5480) == 1 && varbit(f, 5479) == 0, "one circus performance flag per act (5479-5484)");
            Native950Dnd.put(f.player, "penguins.week", Native950DndPenguins.currentWeek());
            Native950Dnd.put(f.player, "penguins.mask", 0b111L | (1L << Native950DndPenguins.BEAR_BIT));
            Native950Dnd.put(f.player, "penguins.points", 7);
            Native950DndTrackerVars.refresh(f.player); f.drain();
            check(varbit(f, 4164) == 4 && varbit(f, 4163) == 7 && varbit(f, 4168) == 1, "penguins: found / points / polar bear (4164/4163/4168)");
            Native950Dnd.put(f.player, "champ.goblin.unlocked", 1);
            Native950Dnd.put(f.player, "champ.goblin.week", Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, at));
            Native950DndTrackerVars.refresh(f.player); f.drain();
            Integer unlocked = f.varps.get(5441), fought = f.varps.get(5442);
            check(unlocked != null && (unlocked & (1 << 3)) != 0 && (unlocked & (1 << 31)) != 0, "champions unlocked mask: goblin bit 3 + leprechaun bit 31 (enum 10046): " + unlocked);
            check(fought != null && fought == (1 << 3), "champions fought this week: goblin only: " + fought);

            // Retail Track button: Adventures > Minigames (1344) -> select Tears of Guthix -> Track pins it as an
            // Activity Tracker type-6 row (varbits 44834/44835 = 6 / enum 6452 key 24); Untrack clears it.
            f.button(1431, 0, 1, 3, -1); f.button(1477, 715, 1, 15, -1);
            check(f.player.getInterfaceManager().getInterfaceParentId(1344) == ((1448 << 16) | 3), "the Minigames tab is open");
            int row = -1; for (int i = 0; i < Native950Minigames.size(0); i++) if (Native950Minigames.activity(0, i) == 1652) row = i;
            check(row == 23, "Tears of Guthix (struct 1652) is row 23 of enum 6452");
            f.button(1344, 23, 1, row, -1);
            f.button(1344, 56, 1, -1, -1);
            check(varbit(f, 44834) == 6 && varbit(f, 44835) == 24, "Track: slot 1 = type 6, key 24: " + varbit(f, 44834) + "/" + varbit(f, 44835));
            Native950ActivityTracker t = Native950ActivityTracker.of(f.player);
            check(t != null && t.isActivityTracked(24), "tracker state holds the activity");
            check(Native950ActivityTracker.decode(Native950ActivityTracker.encode(Native950ActivityTracker.read(f.player))).type[0] == 6, "type-6 rows survive the tag-30 codec");
            f.button(1344, 56, 1, -1, -1);
            check(varbit(f, 44834) == 0 && !t.isActivityTracked(24), "Untrack clears the slot");
        } finally { Native950Dnd.clock = System::currentTimeMillis; }
        passed.add("retail D&D tracker: 1344 status varbits (reset clocks, Big Chinchompa, Tears, Agoroth, circus, penguins, champions) + Track/Untrack to the Activity Tracker (type 6)");
    }

    // ------------------------------------------------------------------ Wisps of the Grove

    static void wisps() throws Exception {
        Native950DndWisps w = Native950DndWisps.live();
        check(w != null, "Wisps of the Grove activity present");
        w.random = Native950BossRandom.scripted(0.1D, 0.3D, 0.5D, 0.1D, 0.9D);
        w.relocateAt = -1; sys.worldTick();
        check(w.teelee != null && w.teelee.matches(Native950DndWisps.TEELEE_TILE), "Teelee stands at the grove's toadstools (1393,5617)");
        for (int c = 0; c < 5; c++) {
            NPC wisp = w.wisps[c];
            check(wisp != null && Native950DndWisps.inGrove(wisp) && World.isFloorFree(0, wisp.getX(), wisp.getY()), Native950DndWisps.COLOURS[c] + " wisp out on the grove: " + wisp);
            check(wisp.getId() == Native950DndWisps.SPAWN_ID[c], "wisp " + c + " uses its cache multiloc / form " + wisp.getId());
        }
        // mushrooms purple, yellow, red, purple, green (blue is not needed)
        w.random = Native950BossRandom.scripted(0.1D, 0.3D, 0.5D, 0.1D, 0.9D);
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndwisp", new WorldTile(2219, 3054, 0))) {
            // The mainland standstone takes the player to the grove path (Solak module, arrival tile fixed in pass 2).
            World.getRegion(new WorldTile(2219, 3056, 0).getRegionId(), true);
            WorldObject stone = World.getObjectWithType(new WorldTile(2219, 3056, 0), 10);
            check(stone != null && stone.getId() == 109805, "the mainland standstone 109805");
            f.approach(stone); f.objectClick(stone, 1, stone.getId()); tick(f, 3);
            check(f.player.matches(new WorldTile(1374, 5537, 0)) && World.isFloorFree(0, 1374, 5537), "Inspect lands on the walkable grove path " + f.player);

            f.move(1392, 5616, 0); f.sync();
            f.talk(w.teelee); conversation(f, 1);
            check(f.amount(Native950DndWisps.JAR) == 1, "Teelee hands over a wisp jar: " + f.messages());
            int[] cs = Native950DndWisps.colours(f.player);
            check(cs != null && cs[0] == 0 && cs[1] == 1 && cs[2] == 2 && cs[3] == 0 && cs[4] == 4, "mushrooms rolled: " + java.util.Arrays.toString(cs));
            for (int i = 0; i < 5; i++) check(varbit(f, 30285 + i) == cs[i], "toadstool " + i + " colour sent on varbit " + (30285 + i) + ": " + varbit(f, 30285 + i));
            check(varbit(f, 30284) == 0, "not done this week (30284 = 0)");

            // Check wisps lists what is missing, in the transcript's colours.
            f.itemOption(f.slot(Native950DndWisps.JAR), 3); f.drain();
            check(f.said("You still need to find a <col=00FF00>green wisp.</col>") && f.said("purple wisp") && !f.said("blue wisp"), "Check wisps: " + f.messages());

            // The blue wisp is not wanted this attempt.
            NPC blue = w.wisps[3];
            f.approachNpc(blue); f.npcClick(blue, 1); tick(f, 2);
            check(f.said("disinterested in pleasing the tree spirits") && (Native950DndWisps.caught(f.player) & 8) == 0, "an unassigned wisp flies away");
            // Catch purple, yellow and red by clicking; green by tapping the jar beside it.
            for (int c : new int[]{0, 1, 2}) {
                NPC wisp = w.wisps[c];
                f.approachNpc(wisp); f.npcClick(wisp, 1); tick(f, 2);
                check((Native950DndWisps.caught(f.player) & (1 << c)) != 0, "caught the " + Native950DndWisps.COLOURS[c] + " wisp: " + f.messages());
            }
            f.approachNpc(w.wisps[0]); f.npcClick(w.wisps[0], 1); tick(f, 2);
            check(f.said("You don't need to catch any more wisps of this colour."), "a colour already in the jar");
            check(!Native950DndWisps.full(f.player), "green still missing");
            f.approachNpc(w.wisps[4]);
            f.itemOption(f.slot(Native950DndWisps.JAR), 1); tick(f, 1);
            check(Native950DndWisps.full(f.player) && f.said("<col=00FF00>Green wisp</col>"), "Tap caught the green wisp nearby: " + f.messages());
            check(f.said("you have all the wisp colours you need"), "the jar is full");

            // Teelee turns the jar into the elixir.
            f.move(1392, 5616, 0); f.sync();
            f.approachNpc(w.teelee); f.npcClick(w.teelee, 3); f.run(2); conversation(f);
            check(f.amount(Native950DndWisps.JAR) == 0 && f.amount(Native950DndWisps.ELIXIR) == 1, "full jar -> wisp elixir");

            // The offering cradle: Hunter + Farming at the medium lamp rate, the week, the tracker flag.
            f.level(Skills.HUNTER, 80); f.level(Skills.FARMING, 60);
            double h = f.xp(Skills.HUNTER), fa = f.xp(Skills.FARMING);
            double expectH = Native950XpLamps.reward(Skills.HUNTER, 80, 1), expectF = Native950XpLamps.reward(Skills.FARMING, 60, 1);
            WorldObject cradle = World.getObjectWithType(new WorldTile(1375, 5669, 0), 10);
            check(cradle != null && cradle.getId() == Native950DndWisps.CRADLE, "the offering cradle 109803 on the map");
            w.random = Native950BossRandom.scripted(0.5D); // no Vinny
            f.approach(cradle); f.objectClick(cradle, 1, cradle.getId()); tick(f, 3);
            check(Math.abs(f.xp(Skills.HUNTER) - h - expectH) < 0.01 && Math.abs(f.xp(Skills.FARMING) - fa - expectF) < 0.01,
                    "medium-lamp XP in Hunter (" + expectH + ") and Farming (" + expectF + "): " + (f.xp(Skills.HUNTER) - h) + " / " + (f.xp(Skills.FARMING) - fa));
            check(f.said("You have been rewarded"), "reward message " + f.messages());
            check(varbit(f, 30284) == 1 && Native950Dnd.used(f.player, "wisps", Native950Dnd.Period.WEEKLY) == 1, "done this week: varbit 30284 = 1 (tracker + uncatchable wisp forms)");
            f.move(1392, 5616, 0); f.sync();
            f.approachNpc(w.teelee); f.npcClick(w.teelee, 3); f.run(2);
            check(f.dialogue() > 0, "Teelee answers"); conversation(f);
            check(f.amount(Native950DndWisps.JAR) == 0, "no second jar this week");

            // A weekly reset token lets the player help again; dying loses the jar and the progress.
            f.give(Native950DndTracker.WEEKLY_TOKEN, 1);
            check(Native950DndTracker.claim(f.player, Native950DndTracker.WEEKLY_TOKEN, Native950DndTracker.entry("wisps")), "weekly token resets Wisps of the Grove");
            f.drain();
            check(varbit(f, 30284) == 0, "reset: 30284 back to 0");
            w.random = Native950BossRandom.scripted(0.9D);
            f.approachNpc(w.teelee); f.npcClick(w.teelee, 3); f.run(2); conversation(f);
            check(f.amount(Native950DndWisps.JAR) == 1 && Native950DndWisps.needed(f.player) == 16, "a new jar; the mushrooms changed (all green)");
            w.onPlayerDeath(f.player);
            check(f.amount(Native950DndWisps.JAR) == 0 && Native950DndWisps.colours(f.player) == null, "death loses the jar and the attempt");
        }
        passed.add("Wisps of the Grove (Lost Grove map, standstone arrival, Teelee jar + per-player toadstool varbits 30285-30289, wisp multilocs on 30284, Catch/Tap/Check, elixir, cradle medium-lamp Hunter+Farming XP, weekly, token, death)");
    }

    // ------------------------------------------------------------------ Goebie Supply Runs

    static void supplyRun() throws Exception {
        Native950DndSupplyRun s = Native950DndSupplyRun.live();
        check(s != null, "Goebie Supply Runs activity present");
        final long[] now = {utc(2026, 9, 29, 12, 10)}; // inside the 12:05-12:25 UTC run
        Native950Dnd.clock = () -> now[0];
        try {
            check(Native950DndSupplyRun.runAt(utc(2026, 9, 29, 0, 4)) == Long.MIN_VALUE && Native950DndSupplyRun.runAt(utc(2026, 9, 29, 0, 5)) != Long.MIN_VALUE
                    && Native950DndSupplyRun.runAt(utc(2026, 9, 29, 0, 25)) == Long.MIN_VALUE, "runs at 00:05 and 12:05 UTC for 20 minutes");
            s.random = Native950BossRandom.scripted(0.5D); // skill pair 1: Farming / Herblore
            sys.worldTick();
            check(s.active && s.left == 250 && s.pair == 1, "the run is on: 250 supplies, pair Farming/Herblore");
            WorldObject rock = World.getObjectWithType(Native950DndSupplyRun.ROCK_TILE, 10);
            check(rock != null && rock.getId() == Native950DndSupplyRun.SUPPLY_ROCK, "the Kanatah rock became the supply rock 97811: " + rock);
            check(s.quercy != null && s.querci != null, "Quercy (Otot) and Querci (Kanatah) placed");
            try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndsupply", new WorldTile(3088, 2871, 0))) {
                World.getRegion(Native950DndSupplyRun.WINDOW_TILE.getRegionId(), true);
                WorldObject window = World.getObjectWithType(Native950DndSupplyRun.WINDOW_TILE, 11);
                check(window != null && window.getId() == Native950DndSupplyRun.WORLD_WINDOW, "the world window 97272 at the desert goebie camp");
                f.approach(window); f.objectClick(window, 1, window.getId()); tick(f, 3);
                check(f.player.matches(Native950DndSupplyRun.MAZCAB_ARRIVAL), "Pass through: Mazcab beside the portal " + f.player);

                f.move(4383, 782, 0); f.sync();
                for (int i = 0; i < 10; i++) { f.approach(rock); f.objectClick(rock, 1, rock.getId()); tick(f, 2); }
                check(f.amount(Native950DndSupplyRun.SUPPLIES) == 10 && s.left == 240, "ten goebie supplies taken: " + f.amount(Native950DndSupplyRun.SUPPLIES));
                check(f.said("You are now flagged for safe PvP.") && Native950DndSupplyRun.flagged(f.player), "flagged for safe PvP");
                f.objectClick(rock, 1, rock.getId()); tick(f, 2);
                check(f.said("You can't deliver any more supplies today.") && f.amount(Native950DndSupplyRun.SUPPLIES) == 10, "ten a day");
                check(s.safeDeath(f.player) != null, "a flagged runner's death is safe (supplies only)");

                f.level(Skills.HERBLORE, 80);
                double before = f.xp(Skills.HERBLORE);
                f.move(4173, 930, 0); f.sync();
                f.approachNpc(s.quercy); f.npcClick(s.quercy, 3); f.run(2); conversation(f, 2);
                double expect = 10 * (80 * 80 / 2.0 - 80 + 50);
                check(Math.abs(f.xp(Skills.HERBLORE) - before - expect) < 0.01, "Quercy: 10 x (L^2/2 - L + 50) Herblore XP = " + expect + ", got " + (f.xp(Skills.HERBLORE) - before));
                check(f.amount(Native950DndSupplyRun.SUPPLIES) == 0 && f.said("handed in all you can for today") && !Native950DndSupplyRun.flagged(f.player), "capped: PvP toggled off");
                f.drain();
                check(varbit(f, Native950DndSupplyRun.TRACKER_VARBIT) == 10 && Native950Dnd.used(f.player, "supplyrun", Native950Dnd.Period.DAILY) == 1, "tracker: 10 handed in today (28796)");

                now[0] = utc(2026, 9, 30, 0, 10); sys.worldTick(); // next day's 00:05 run
                check(Native950DndSupplyRun.handedToday(f.player) == 0 && s.active && s.left == 250, "a new day, a new run");
                f.move(4383, 782, 0); f.sync(); f.objectClick(rock, 1, rock.getId()); tick(f, 2);
                check(f.amount(Native950DndSupplyRun.SUPPLIES) == 1, "supplies again the next day");
                now[0] = utc(2026, 9, 30, 0, 26); sys.worldTick();
                WorldObject idle = World.getObjectWithType(Native950DndSupplyRun.ROCK_TILE, 10);
                check(!s.active && idle != null && idle.getId() == Native950DndSupplyRun.ROCK && f.amount(Native950DndSupplyRun.SUPPLIES) == 0, "the run ends: the rock is plain again and carried supplies vanish");

                WorldObject portal = World.getObjectWithType(Native950DndSupplyRun.PORTAL_TILE, 10);
                check(portal != null && portal.getId() == Native950DndSupplyRun.PORTAL, "the Mazcab portal 97808");
                f.approach(portal); f.objectClick(portal, 1, portal.getId()); tick(f, 3);
                check(f.player.matches(Native950DndSupplyRun.CAMP_ARRIVAL), "Enter: back at the desert goebie camp " + f.player);
            }
        } finally { Native950Dnd.clock = System::currentTimeMillis; }
        passed.add("Goebie Supply Runs (world window / portal to Mazcab, 00:05 + 12:05 UTC 20-minute runs, 250-supply rock 97811, 10 a day, Quercy's skill-pair XP s x (L^2/2 - L + 50), flag, run end, tracker 28796)");
    }

    // ------------------------------------------------------------------ Herby Werby

    static void herbyWerby() throws Exception {
        Native950DndHerbyWerby h = Native950DndHerbyWerby.live();
        check(h != null, "Herby Werby activity present");
        h.random = Native950BossRandom.scripted(0.1D); // every cluster turns corrupt on a cycle (chance 1/2 < 0.1 sample)
        h.nextCycle = 0; sys.worldTick();
        check(h.plants.size() == 11 && h.zygomites.size() == 7, "eleven herb clusters and seven zygomites: " + h.plants.size() + "/" + h.zygomites.size());
        for (Native950DndHerbyWerby.Plant pl : h.plants) {
            WorldObject o = World.getObjectWithType(new WorldTile(pl.row()[2], pl.row()[3], 0), pl.object.getType());
            check(o != null && o.getId() == (pl.corrupt ? pl.row()[1] : pl.row()[0])
                    && java.util.Arrays.equals(o.getNative950MapTransform(), new byte[]{0}),
                    "cluster " + pl.index + " shows its " + (pl.corrupt ? "corrupt" : "healthy") + " form in the map pose: " + o);
            check(pl.row()[6] == 0 ? pl.corrupt : !pl.corrupt, "the east-middle cluster never corrupts (wiki), the rest follow the roll");
        }
        for (Native950DndHerbyWerby.Zygomite z : h.zygomites) check(Native950DndHerbyWerby.inCave(z.npc), "zygomite " + z.npc.getName() + " in the cave");
        check(h.elder != null, "the Ancient Zygomite elder by the surface roots");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndherby", new WorldTile(5617, 2451, 0))) {
            World.getRegion(Native950DndHerbyWerby.SURFACE_ROOTS_TILE.getRegionId(), true);
            WorldObject roots = World.getObjectWithType(Native950DndHerbyWerby.SURFACE_ROOTS_TILE, 10);
            check(roots != null && roots.getId() == Native950DndHerbyWerby.SURFACE_ROOTS, "surface tree roots 113883");
            f.approach(roots); f.objectClick(roots, 1, roots.getId()); tick(f, 3);
            check(Native950DndHerbyWerby.inCave(f.player), "Climb down: in the zygomite cave " + f.player);

            // Pick a corrupt herb at a 4-point south cluster and burn it: points + Herblore + Firemaking XP.
            f.level(Skills.HERBLORE, 90); f.level(Skills.FIREMAKING, 91);
            Native950DndHerbyWerby.Plant south = h.plants.get(9);
            check(south.points() == 4 && south.corrupt, "south cluster: 4 points, corrupt");
            f.approach(south.object); f.objectClick(south.object, 1, south.object.getId()); tick(f, 2);
            check(worn(f, Native950DndHerbyWerby.CORRUPT_HERB[3]), "picked a 4-point corrupt herb into both hands: " + f.messages());
            double hl = f.xp(Skills.HERBLORE), fm = f.xp(Skills.FIREMAKING);
            WorldObject fire = World.getObjectWithType(Native950DndHerbyWerby.FIRE_TILE, 10);
            check(fire != null && fire.getId() == Native950DndHerbyWerby.FIRE, "the ritual fire");
            f.approach(fire); f.objectClick(fire, 1, fire.getId()); tick(f, 2);
            check(Native950DndHerbyWerby.weekPoints(f.player) == 4 && Native950CurrencyPouch.shopBalance(f.player, Native950DndHerbyWerby.POTENT_HERBS) == 4 && f.amount(Native950DndHerbyWerby.POTENT_HERBS) == 0, "4 spirit points credited as potent herbs in the pouch");
            check(Math.abs(f.xp(Skills.HERBLORE) - hl - 4 * 524 / 2.0) < 0.01 && Math.abs(f.xp(Skills.FIREMAKING) - fm - 4 * 114) < 0.01,
                    "burning: 4 x 262 Herblore (half the level-90 taking rate 524) and 4 x 114 Firemaking (wiki row 91): " + (f.xp(Skills.HERBLORE) - hl) + " / " + (f.xp(Skills.FIREMAKING) - fm));

            // Healthy clusters: the zygomites pick ancient herbs and walk them to the fire; Take herb saves one.
            h.random = Native950BossRandom.scripted(0.9D); h.nextCycle = h.tick; tick(f, 1);
            boolean allHealthy = true; for (Native950DndHerbyWerby.Plant pl : h.plants) allHealthy &= !pl.corrupt;
            check(allHealthy, "every cluster healthy after the next cycle");
            Native950DndHerbyWerby.Zygomite carrier = null;
            for (int i = 0; i < 80 && carrier == null; i++) {
                tickMoving(f, 1);
                for (Native950DndHerbyWerby.Zygomite z : h.zygomites) if (z.carrying == 1 && h.tick - h.plants.get(z.plant).changedAt >= Native950DndHerbyWerby.STALE_TICKS) carrier = z;
            }
            StringBuilder zs = new StringBuilder();
            for (Native950DndHerbyWerby.Zygomite z : h.zygomites) zs.append(z.npc.getName()).append('@').append(z.npc.getX()).append(',').append(z.npc.getY()).append(' ').append(z.phase).append(" plant ").append(z.plant).append(" stand ").append(h.plants.get(z.plant).stand).append(" walk=").append(z.npc.hasWalkSteps()).append(" carry=").append(z.carrying).append("; ");
            check(carrier != null, "a zygomite walked to a cluster and picked an ancient herb: " + zs);
            int pts = carrier.points; double before = f.xp(Skills.HERBLORE); int weekBefore = Native950DndHerbyWerby.weekPoints(f.player);
            f.approachNpc(carrier.npc); f.npcClick(carrier.npc, 1); tick(f, 1);
            check(Native950DndHerbyWerby.weekPoints(f.player) == weekBefore + pts && Math.abs(f.xp(Skills.HERBLORE) - before - pts * 524) < 0.01,
                    "Take herb: " + pts + " points and " + pts + " x 524 Herblore XP (level 90 row): " + f.messages());
            check(carrier.carrying == 0 && carrier.phase == Native950DndHerbyWerby.Phase.SCARED, "the zygomite is scared and empty-handed");

            // Burning an ancient herb halves point gains for 30 seconds.
            Native950DndHerbyWerby.Plant north = h.plants.get(0);
            f.approach(north.object); f.objectClick(north.object, 1, north.object.getId()); tick(f, 2);
            check(worn(f, Native950DndHerbyWerby.ANCIENT_HERB[0]), "picked an ancient herb into both hands");
            f.approach(fire); f.objectClick(fire, 1, fire.getId()); tick(f, 2);
            check(f.said("halved for 30 seconds") && h.penalised(f.player), "burning an ancient herb: 30-second penalty");
            Native950Dnd.put(f.player, "herby.points", 97);
            f.approach(south.object);
            h.plants.get(9).corrupt = true; h.plants.get(9).changedAt = -100; h.show(h.plants.get(9));
            f.objectClick(h.plants.get(9).object, 1, h.plants.get(9).object.getId()); tick(f, 2);
            hl = f.xp(Skills.HERBLORE);
            f.approach(fire); f.objectClick(fire, 1, fire.getId()); tick(f, 2);
            check(Native950DndHerbyWerby.weekPoints(f.player) == 99, "penalised: 4 points count as 2 (97 -> 99)");
            check(Math.abs(f.xp(Skills.HERBLORE) - hl - 4 * 262) < 0.01, "the XP per point is not affected by the penalty");
            // Leaving clears the penalty; the action that reaches 100 pays its full XP and completes the week.
            h.leave(f.player);
            check(!h.penalised(f.player), "leaving the cave clears the penalty");
            f.approach(h.plants.get(9).object);
            f.objectClick(h.plants.get(9).object, 1, h.plants.get(9).object.getId()); tick(f, 2);
            hl = f.xp(Skills.HERBLORE);
            f.approach(fire); f.objectClick(fire, 1, fire.getId()); tick(f, 2); f.drain();
            check(Native950DndHerbyWerby.weekPoints(f.player) == 100 && Math.abs(f.xp(Skills.HERBLORE) - hl - 4 * 262) < 0.01, "capped at 100 with the full 4-point XP");
            check(varbit(f, Native950DndHerbyWerby.DONE_VARBIT) == 1 && varbit(f, Native950DndHerbyWerby.POINTS_VARBIT) == 100, "tracker: done (44349) and 100 points (44351)");
            f.approach(h.plants.get(9).object);
            f.objectClick(h.plants.get(9).object, 1, h.plants.get(9).object.getId()); tick(f, 2);
            check(f.said("burnt enough corrupt herbs"), "picking after 100 points is refused");
            Native950DndHerbyWerby.wear(f.player, Native950DndHerbyWerby.CORRUPT_HERB[3]);
            long potent = Native950CurrencyPouch.available(f.player, Native950DndHerbyWerby.POTENT_HERBS);
            f.approach(fire); f.objectClick(fire, 1, fire.getId()); tick(f, 2);
            check(Native950DndHerbyWerby.weekPoints(f.player) == 100 && Native950CurrencyPouch.available(f.player, Native950DndHerbyWerby.POTENT_HERBS) == potent, "a herb already in hand still burns, with no points past the weekly cap");

            // The reward shop (potent herbs), the small Herblore lamp, the ancient seed and the herb bag.
            f.give(Native950DndHerbyWerby.POTENT_HERBS, 400);
            check(h.buy(f.player, Native950DndHerbyWerby.Offer.HERBLORE_LAMP) && f.amount(Native950DndHerbyWerby.SMALL_HERBLORE_LAMP) == 1, "bought a small Herblore lamp for 100");
            tick(f, 2); // the client is shown the new slot before it is clicked
            before = f.xp(Skills.HERBLORE);
            f.itemOption(f.slot(Native950DndHerbyWerby.SMALL_HERBLORE_LAMP), 1); tick(f, 1);
            check(Math.abs(f.xp(Skills.HERBLORE) - before - Native950XpLamps.reward(Skills.HERBLORE, 90, 0)) < 0.01, "Rub: small-lamp Herblore XP " + (f.xp(Skills.HERBLORE) - before) + " " + f.messages());
            check(h.buy(f.player, Native950DndHerbyWerby.Offer.BAG) && !h.buy(f.player, Native950DndHerbyWerby.Offer.BAG), "the herb bag is unique");
            f.give(199, 3); tick(f, 2);
            f.itemOption(f.slot(Native950DndHerbyWerby.HERB_BAG), 1); tick(f, 1);
            check(f.amount(199) == 0 && Native950Dnd.get(f.player, "herbbag.199") == 3, "Fill: three grimy guam stored");
            tick(f, 2); f.itemOption(f.slot(Native950DndHerbyWerby.HERB_BAG), 2); tick(f, 1);
            check(f.amount(199) == 3, "Empty: the herbs come back");
            check(h.buy(f.player, Native950DndHerbyWerby.Offer.SEED) && f.amount(Native950DndHerbyWerby.ANCIENT_SEED) == 1, "bought an ancient seed for 50");
            WorldObject caveRoots = World.getObjectWithType(Native950DndHerbyWerby.CAVE_ROOTS_TILE, 10);
            f.approach(caveRoots); f.objectClick(caveRoots, 1, caveRoots.getId()); tick(f, 3);
            check(!Native950DndHerbyWerby.inCave(f.player) && f.amount(Native950DndHerbyWerby.CORRUPT_HERB[3]) == 0, "Climb up leaves the cave; herbs stay behind " + f.player);
            f.move(3222, 3222, 0); f.sync();
            f.itemOption(f.slot(Native950DndHerbyWerby.ANCIENT_SEED), 1); tick(f, 3);
            check(f.player.withinDistance(Native950DndHerbyWerby.SURFACE_ARRIVAL, 2), "Plant the ancient seed: back at the zygomite roots " + f.player);
        }
        passed.add("Herby Werby (Anachronia cave map, 11 clusters incl. the never-corrupting east cluster, 7 routed zygomites, Take herb / Pick / Burn, wiki per-level XP, 30-second penalty, 100-point weekly cap, potent herbs, reward shop, small lamps, ancient seed, herb bag, tracker 44349/44351)");
    }

    // ------------------------------------------------------------------ Effigy Incubator

    static void effigy() throws Exception {
        Native950DndEffigy ef = Native950DndEffigy.live();
        check(ef != null, "Effigy Incubator activity present");
        ef.random = Native950BossRandom.scripted(0.1D); // rotation: every hotspot dragonflesh; no remnant / starved effigy / dragonkin
        ef.nextRotate = 0; sys.worldTick();
        check(ef.hotspots.size() == 12 && ef.vicendithas != null && Native950DndEffigy.inLab(ef.vicendithas), "12 hotspots and Vicendithas in the laboratory");
        for (Native950DndEffigy.Hotspot h : ef.hotspots) {
            WorldObject o = World.getObjectWithType(h.tile, h.type);
            check(o != null && o.getId() == Native950DndEffigy.Material.DRAGONFLESH.object, "hotspot rotated to dragonflesh: " + o);
        }
        final long[] now = {utc(2026, 9, 29, 10, 0)};
        Native950Dnd.clock = () -> now[0];
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndeffigy", Native950DndEffigy.OUTSIDE)) {
            sys.onLogin(f.player); f.drain();
            check(varbit(f, Native950DndEffigy.QUEST_VARBIT) == 10, "Sins of the Father not ported: varbit 15817 = 10 shows the statue door");
            World.getRegion(Native950DndEffigy.DOOR_TILE.getRegionId(), true);
            WorldObject door = World.getObjectWithType(Native950DndEffigy.DOOR_TILE, 10);
            check(door != null && door.getId() == Native950DndEffigy.STATUE_DOOR, "the statue door multiloc 117958");
            f.move(Native950DndEffigy.OUTSIDE.getX(), Native950DndEffigy.OUTSIDE.getY(), 0); f.sync();
            f.objectClick(door, 1, 117961); tick(f, 3); // the client draws the multiloc's Door form
            check(Native950DndEffigy.inLab(f.player), "Enter: inside the laboratory " + f.player);

            f.level(Skills.CRAFTING, 90); f.level(Skills.MINING, 60); f.level(Skills.PRAYER, 60);
            f.approachNpc(ef.vicendithas); f.npcClick(ef.vicendithas, 3); f.run(2); conversation(f);
            check(Native950DndEffigy.calibrated(f.player), "Set up incubator: calibrated");
            WorldObject lever = World.getObjectWithType(Native950DndEffigy.LEVER_TILE, 10);
            f.approach(lever); f.objectClick(lever, 1, lever.getId()); tick(f, 2); f.drain();
            check(ef.inSession(f.player) && varbit(f, Native950DndEffigy.DONE_VARBIT) == 1, "the lever starts five minutes; powered this month (15893)");

            Native950DndEffigy.Hotspot spot = ef.hotspots.get(1);
            f.approach(spot.object); f.objectClick(spot.object, 1, spot.object.getId()); tick(f, 45);
            int flesh = f.amount(Native950DndEffigy.Material.DRAGONFLESH.enriched);
            check(flesh >= 20, "about one enriched dragonflesh per 2 ticks: " + flesh);
            WorldObject casings = World.getObjectWithType(Native950DndEffigy.CASINGS_TILE, 10);
            f.approach(casings); f.objectClick(casings, 1, casings.getId()); tick(f, 17);
            check(f.amount(Native950DndEffigy.CASING) >= 1, "an effigy casing");
            WorldObject bench = World.getObjectWithType(new WorldTile(5537, 2971, 1), 10);
            check(bench != null && bench.getId() == Native950DndEffigy.WORKBENCH, "Kerapac's workbench");
            double craft = f.xp(Skills.CRAFTING);
            f.approach(bench); f.objectClick(bench, 1, bench.getId()); tick(f, 2);
            check(f.amount(Native950DndEffigy.Effigy.VOLATILE.uncharged) == 1 && Math.abs(f.xp(Skills.CRAFTING) - craft - 2500) < 0.01, "Construct: a volatile effigy (uncharged) and 2,500 Crafting XP");

            WorldObject hatch = World.getObjectWithType(Native950DndEffigy.HATCH_TILE, 10);
            f.approach(hatch); f.objectClick(hatch, 1, hatch.getId()); tick(f, 2); f.drain();
            check(Native950DndEffigy.incubating(f.player) == 2 && varbit(f, Native950DndEffigy.HATCH_VARBIT) == 1, "incubated during the five minutes: doubled to 2; the hatch shows 'Interact with' (47801)");
            now[0] += 10_000;
            f.approachNpc(ef.vicendithas); f.npcClick(ef.vicendithas, 1); f.run(2); conversation(f);
            check(f.amount(Native950DndEffigy.Effigy.VOLATILE.empty) == 2 && Native950DndEffigy.incubating(f.player) == 0, "Vicendithas hands over two charged volatile effigies");

            // Filling: Mining XP activates one and fills it; a D&D reward does not.
            f.player.getSkills().addXp(Skills.MINING, 1000); f.drain();
            check(f.amount(Native950DndEffigy.Effigy.VOLATILE.charged) == 1 && f.amount(Native950DndEffigy.Effigy.VOLATILE.empty) == 1, "Mining XP activates one volatile effigy");
            check(Native950DndEffigy.filling(f.player, Skills.MINING) && Native950Urns.fill(f.player, Skills.MINING, 60, 100) == 0, "effigies take priority over urns");
            Item charged = f.player.getInventory().getItem(f.slot(Native950DndEffigy.Effigy.VOLATILE.charged));
            int before = charged.getCharges();
            Native950Dnd.xp(f.player, Skills.MINING, 5000);
            check(charged.getCharges() == before, "D&D reward XP does not fill effigies");
            f.player.getSkills().addXp(Skills.MINING, 59000); f.drain();
            check(f.amount(Native950DndEffigy.Effigy.VOLATILE.full) == 1, "60,000 XP: the effigy is full");
            tick(f, 2);
            ef.random = Native950BossRandom.scripted(0.5D); // no dragonkin
            f.itemOption(f.slot(Native950DndEffigy.Effigy.VOLATILE.full), 1); tick(f, 2);
            check(f.amount(Native950DndEffigy.Effigy.VOLATILE.reward) == 1, "Crack: an effigy lamp");
            double mining = f.xp(Skills.MINING);
            f.itemOption(f.slot(Native950DndEffigy.Effigy.VOLATILE.reward), 1); f.run(2);
            check(Native950DndSkillChoice.isOpen(f.player) && f.opened(1477, Native950XpLamps.HOST, 1263), "Rub opens the retail skill screen (1263)");
            skillScreen(f, 1); f.run(1); // Attack: not one of the effigy's skills
            check(f.said("cannot grant XP in this skill") && Native950DndSkillChoice.isOpen(f.player) && f.amount(Native950DndEffigy.Effigy.VOLATILE.reward) == 1, "a skill the lamp does not teach is refused; the screen stays");
            skillScreen(f, 13); f.run(1); // client code 13 = Mining
            check(!Native950DndSkillChoice.isOpen(f.player) && Math.abs(f.xp(Skills.MINING) - mining - Native950XpLamps.reward(Skills.MINING, f.player.getSkills().getLevelForXp(Skills.MINING), 1)) < 0.01,
                    "effigy lamp on the retail screen: medium-lamp Mining XP");
            check(Native950DndEffigy.dragonkinXp(Skills.PRAYER, 60) == 10740 && Native950DndEffigy.dragonkinXp(Skills.PRAYER, 99) == 48029, "dragonkin XP: floor((L^3 - 2L^2 + 100L)/20) (60: 10,740; 99: 48,029 - the wiki table)");

            // Leaving trades leftovers for points; the shop sells effigies for 200; one run a month.
            int leftover = f.amount(Native950DndEffigy.Material.DRAGONFLESH.enriched);
            WorldObject exit = World.getObjectWithType(new WorldTile(5510, 2968, 1), 11);
            check(exit != null && exit.getId() == Native950DndEffigy.EXIT_DOOR, "the laboratory exit door");
            f.approach(exit); f.objectClick(exit, 1, exit.getId()); tick(f, 3);
            check(!Native950DndEffigy.inLab(f.player) && Native950DndEffigy.points(f.player) == leftover && !ef.inSession(f.player), "Exit: " + leftover + " leftover enriched materials became incubator points: " + Native950DndEffigy.points(f.player));
            Native950Dnd.put(f.player, "effigy.points", 400);
            check(ef.buyEffigy(f.player, Native950DndEffigy.Effigy.UNSTABLE) && Native950DndEffigy.points(f.player) == 200, "the shop sells an unstable effigy for 200 points");
            check(!ef.buyPet(f.player, Native950DndEffigy.Pet.JEFFY), "pets need Effy");
            f.move(Native950DndEffigy.LAB_ARRIVAL.getX(), Native950DndEffigy.LAB_ARRIVAL.getY(), 1); f.sync();
            boolean again = ef.pull(f.player); f.drain();
            check(!again && f.said("already powered the Effigy Incubator this month"), "once a month");
        } finally { Native950Dnd.clock = System::currentTimeMillis; }
        passed.add("Effigy Incubator (statue door on varbit 15817, laboratory, calibration, monthly lever session, hotspots, casings, workbench 2,500 XP, hatch doubling (47801), charged effigies, XP filling incl. urn priority and the D&D exclusion, crack, effigy/dragonkin lamps, points, shop)");
    }

    /** The last value the client was sent for varc {@code id} (CLIENT_SETVARC_SMALL / _LARGE frames). */
    static int varc(Native950QuestTestFixture f, int id) {
        int v = Integer.MIN_VALUE;
        for (Native950QuestTestFixture.Frame fr : f.frames) {
            byte[] b = fr.body;
            if (fr.kind == com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.CLIENT_SETVARC_SMALL && b.length == 3
                    && ((b[0] & 255) | ((b[1] & 255) << 8)) == id) v = (byte) (128 - (b[2] & 255));
            if (fr.kind == com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.CLIENT_SETVARC_LARGE && b.length == 6
                    && (((b[1] & 255) - 128) & 255 | ((b[0] & 255) << 8)) == id)
                v = ((b[3] & 255) << 24) | ((b[2] & 255) << 16) | ((b[5] & 255) << 8) | (b[4] & 255);
        }
        return v;
    }

    // ------------------------------------------------------------------ Troll Invasion repair mode

    static void trollRepair() throws Exception {
        Native950DndTrollRepair rep = Native950DndTrollRepair.live();
        check(rep != null, "Troll Invasion repair activity present");
        rep.random = Native950BossRandom.scripted(0.0D); // every roll succeeds; the first part to break is the first wall
        check(Math.abs(Native950DndTrollRepair.chance(1, 0) - 103 * 10000.0 / 2550001) < 1e-9 && Math.abs(Native950DndTrollRepair.chance(50, 500)
                - (Math.floor(8 * 49 / 98.0) + Math.floor(416 * 49 / 98.0)) * 10000.0 / 2550001) < 1e-9, "the wiki success chart (regime and level bands)");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndtroll2", new WorldTile(2875, 3563, 0))) {
            NPC jute = Native950Dnd.spawnNpc(Native950DndTrollInvasion.JUTE, new WorldTile(2874, 3565, 0), 0);
            f.approachNpc(jute); f.npcClick(jute, 3); tick(f, 3);
            check(rep.runs.containsKey("dndtroll2") && Native950DndTrollInvasion.inArena(f.player), "Start-repairing: in the gatehouse " + f.player);
            check(f.amount(Native950DndTrollRepair.HAMMER) == 1 && f.amount(Native950DndTrollRepair.TINDERBOX) == 1 && f.amount(Native950DndTrollRepair.EMPTY_OIL) == 5, "hammer, tinderbox and five oil buckets provided");
            check(f.opened(1477, 639, 500), "the retail status HUD (interface 500) in the HUD Overlays slot");
            Native950DndTrollRepair.Run r = rep.runs.get("dndtroll2");
            tick(f, Native950DndTrollRepair.BREAK_TICKS);
            WorldObject broken = World.getObjectWithType(new WorldTile(1770, 4113, 0), 10);
            check(broken != null && broken.getId() == 9576 && r.broken(true) == 1, "a wall breaks (9747 -> Broken wall 9576): " + broken);
            f.drain();
            check(varc(f, Native950DndTrollRepair.VARC_WALLS) == 1 && varc(f, Native950DndTrollRepair.VARC_MINUTES) == 10, "HUD: 1 wall broken, 10 minutes (varcs 1543/1546): " + varc(f, Native950DndTrollRepair.VARC_WALLS) + "/" + varc(f, Native950DndTrollRepair.VARC_MINUTES));
            f.level(Skills.CONSTRUCTION, 50);
            double con = f.xp(Skills.CONSTRUCTION); double hp = r.health;
            f.approach(broken); f.objectClick(broken, 1, broken.getId()); tick(f, 2);
            WorldObject fixed = World.getObjectWithType(new WorldTile(1770, 4113, 0), 10);
            check(fixed != null && fixed.getId() == 9747 && Math.abs(f.xp(Skills.CONSTRUCTION) - con - 10) < 0.01 && r.kills == 10 && r.health > hp,
                    "Repair: the wall is whole, 10 Construction XP, the Defence roll kills 10 trolls, the gate heals: kills " + r.kills);
            WorldObject well = World.getObjectWithType(Native950DndTrollRepair.WELL_TILE, 10);
            f.approach(well); f.objectClick(well, 1, well.getId()); tick(f, 2);
            check(f.amount(Native950DndTrollRepair.OIL) == 5, "the oil well fills every bucket");
            WorldObject drum = World.getObjectWithType(new WorldTile(1772, 4118, 0), 10);
            f.approach(drum); f.objectClick(drum, 1, drum.getId()); tick(f, 2);
            check(r.oil == 2 && f.amount(Native950DndTrollRepair.OIL) == 4, "Fill: oil drum +2 (Strength roll)");
            WorldObject ballista = World.getObjectWithType(Native950DndTrollRepair.BALLISTA_TILE, 10);
            f.approach(ballista); tick(f, 2);
            f.useItemOnObject(Native950DndTrollRepair.HAMMER, ballista); tick(f, 2);
            check(r.ballista == 2, "hammer on the ballista: repaired, ammunition unlit");
            f.useItemOnObject(Native950DndTrollRepair.TINDERBOX, ballista); tick(f, 2); f.drain();
            check(r.ballista == 5 && varc(f, Native950DndTrollRepair.VARC_BALLISTA) == 5, "tinderbox: ammunition alight; HUD ballista 'Fine'");
            r.kills = Native950DndTrollRepair.TROLL_GOAL;
            tick(f, 1);
            check(!rep.runs.containsKey("dndtroll2"), "1,500 trolls: the trolls depart");
            check(Native950Dnd.get(f.player, "troll.best") == 1000 && f.amount(Native950DndTrollRepair.HAMMER) == 0 && !Native950DndTrollInvasion.inArena(f.player),
                    "the month's best counts trolls / 1,500 (" + Native950Dnd.get(f.player, "troll.best") + "); tools taken back; back in Burthorpe");
            // The month's reward book is read on the retail skill screen (pass 1 used a chatbox menu).
            Native950DndTrollInvasion ti = Native950DndTrollInvasion.live();
            check(ti.reward(f.player) && f.amount(Native950DndTrollInvasion.BOOK) == 1, "Captain Jute's reward book after a repair run");
            tick(f, 2);
            f.level(Skills.HERBLORE, 70); double herb = f.xp(Skills.HERBLORE);
            f.itemOption(f.slot(Native950DndTrollInvasion.BOOK), 1); f.run(1);
            check(Native950DndSkillChoice.isOpen(f.player), "Read opens the retail skill screen");
            skillScreen(f, 9); f.run(1); // client code 9 = Herblore
            check(f.amount(Native950DndTrollInvasion.BOOK) == 0 && Math.abs(f.xp(Skills.HERBLORE) - herb - Native950DndTrollInvasion.bookXp(70, 1000)) < 0.01,
                    "book: 8 x 1500/1500 x (70^2 - 140 + 100) = " + Native950DndTrollInvasion.bookXp(70, 1000) + " Herblore XP");
            Native950Dnd.despawnNpc(jute);
        }
        passed.add("Troll Invasion repair mode (Start-repairing, placed gatehouse parts, walls/barricades/oil/ballista with the wiki success chart, Defence troll kills, retail HUD interface 500 on varcs 1540-1547, 1,500-troll/10-minute end, reward fraction)");
    }

    // ------------------------------------------------------------------ Jadinko hunting

    static void jadinko() throws Exception {
        Native950DndJadinko jd = Native950DndJadinko.live();
        check(jd != null, "Jadinko hunting activity present");
        Native950HunterCreatures.Row common = Native950HunterCreatures.forNpc(13119), cannibal = Native950HunterCreatures.forNpc(13155);
        check(common != null && common.trap == Native950HunterCreatures.Trap.MARASAMAW && common.level == 80 && common.xp == 200 && Native950HunterCreatures.supported(common),
                "common jadinko: marasamaw plant, Hunter 80, 200 XP (Anachronia table), pins verified");
        check(Native950HunterTraps.isTrapItem(19965), "the marasamaw plant is a Hunter trap item");
        sys.worldTick();
        check(jd.mambo != null && jd.mambo.withinDistance(Native950DndJadinko.MAMBO_TILE, 3), "Papa Mambo at the Herblore Habitat");
        final long[] now = {utc(2026, 9, 29, 10, 0)};
        Native950Dnd.clock = () -> now[0];
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndjadinko", new WorldTile(5445, 2258, 0))) {
            f.level(Skills.HUNTER, 90);
            f.give(19965, 1); tick(f, 2);
            WorldTile stand = new WorldTile(f.player);
            f.itemOption(f.slot(19965), 1); tick(f, 4);
            WorldObject laid = World.getObjectWithType(stand, 10);
            check(laid != null && laid.getId() == 56806 && f.amount(19965) == 0, "Lay: the marasamaw plant 56806 on the ground " + laid);
            f.move(stand.getX() + 2, stand.getY(), 0); f.sync();
            NPC jad = Native950Dnd.spawnNpc(13119, new WorldTile(stand.getX() + 1, stand.getY(), 0), 0);
            Native950HunterTraps.spring(Native950HunterTraps.at(stand), jad, common, bound -> 0);
            WorldObject shaking = World.getObjectWithType(stand, 10);
            check(shaking != null && shaking.getId() == 56819, "a common jadinko springs it: shaking plant 56819 [Check]");
            double hunter = f.xp(Skills.HUNTER);
            f.approach(shaking); f.objectClick(shaking, 1, shaking.getId()); tick(f, 4); f.drain();
            check(Math.abs(f.xp(Skills.HUNTER) - hunter - 200) < 0.01 && f.amount(19971) == 1 && f.amount(19965) == 1, "Check: 200 Hunter XP, withered vine, plant back");
            check(Native950DndJadinko.regular(f.player) == 1 && varbit(f, 16101) == 1, "the week's collection: common jadinko (tracker varbit 16101)");
            Native950Dnd.despawnNpc(jad);

            // Juju: cannibal, aquatic, camouflaged and draconic jadinkos need a potioned vine blossom.
            f.give(19965, 1); tick(f, 2);
            WorldTile stand2 = new WorldTile(f.player);
            f.itemOption(f.slot(19965), 1); tick(f, 4);
            check(!Native950HunterTraps.catchable(Native950HunterTraps.at(stand2), cannibal), "no juju on the vine blossoms: cannibal jadinkos ignore the plant");
            World.getRegion(new WorldTile(5426, 2280, 0).getRegionId(), true);
            WorldObject blossom = World.getObjectWithType(new WorldTile(5426, 2280, 0), 10);
            check(blossom != null && blossom.getId() == 113942, "a red vine blossom 113942");
            f.give(20023, 1); tick(f, 2);
            f.approach(blossom); f.objectClick(blossom, 1, blossom.getId()); tick(f, 3);
            check(Native950DndJadinko.jujuActive() && f.amount(20024) == 1, "Add potion: one dose, ten minutes for every vine blossom");
            check(Native950HunterTraps.catchable(Native950HunterTraps.at(stand2), cannibal), "potioned: cannibal jadinkos can be caught");

            // The rest of the week's jadinkos, then Papa Mambo.
            for (String n : Native950DndJadinko.REGULAR) Native950DndJadinko.caught(f.player, n + " jadinko");
            f.drain();
            check(Native950DndJadinko.regularComplete(f.player) && varbit(f, Native950DndJadinko.REGULAR_STATE) == 1 && f.said("Papa Mambo would like a word"), "all ten caught: reward waiting (16096 = 1)");
            f.move(Native950DndJadinko.MAMBO_TILE.getX() + 1, Native950DndJadinko.MAMBO_TILE.getY() - 1, 0); f.sync();
            hunter = f.xp(Skills.HUNTER);
            f.approachNpc(jd.mambo); f.npcClick(jd.mambo, 1); f.run(2); conversation(f, 2); // Farming, Hunter, Herblore -> Hunter
            check(Math.abs(f.xp(Skills.HUNTER) - hunter - Native950DndJadinko.rewardXp(90)) < 0.01 && (f.amount(20044) + f.amount(20045)) == 1,
                    "reward: 2L^2 - 4L + 200 = " + Native950DndJadinko.rewardXp(90) + " Hunter XP and a witchdoctor robe or legs");
            f.drain();
            check(varbit(f, Native950DndJadinko.REGULAR_STATE) == 3 && Native950Dnd.used(f.player, "jadinko", Native950Dnd.Period.WEEKLY) == 1, "claimed (16096 = 3)");
            for (String g : Native950DndJadinko.GOD) Native950DndJadinko.caught(f.player, g + " jadinko");
            double herb = f.xp(Skills.HERBLORE); f.level(Skills.HERBLORE, 60); herb = f.xp(Skills.HERBLORE);
            f.npcClick(jd.mambo, 1); f.run(2); conversation(f, 3);
            check(Math.abs(f.xp(Skills.HERBLORE) - herb - Native950DndJadinko.rewardXp(60) / 2) < 0.01 && f.amount(20046) == 1, "god jadinkos: half the XP again and the witchdoctor mask");
            now[0] += 7 * Native950Dnd.DAY_MS;
            check(Native950DndJadinko.regular(f.player) == 0 && Native950DndJadinko.regularState(f.player) == 0, "a new week: the collection starts again");
        } finally { Native950Dnd.clock = System::currentTimeMillis; }
        passed.add("Jadinko hunting (marasamaw plant trap kind + 13 jadinko rows in the Hunter engine, juju-potioned vine blossoms, weekly collection, Papa Mambo 2L^2-4L+200 XP + witchdoctor pieces, god bonus, tracker 16096/16101-16113/16127)");
    }

    // ------------------------------------------------------------------ Guthixian Cache

    static void guthixianCache() throws Exception {
        Native950DndGuthixianCache gc = Native950DndGuthixianCache.live();
        check(gc != null, "Guthixian Cache activity present");
        gc.random = Native950BossRandom.scripted(0.99);
        Native950Divination.Colony colony = Native950Divination.colony("flickering");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndcache", colony.standing())) {
            f.level(Skills.DIVINATION, 90);
            WorldObject rift = World.getObjectWithType(new WorldTile(colony.riftX, colony.riftY, 0), 10);
            check(rift != null && rift.getId() == Native950DndGuthixianCache.COLONY_RIFT, "the flickering colony's rift is multiloc 2571 " + rift);
            f.objectClick(rift, 5, rift.getId()); tick(f, 2); f.drain();
            check(f.said("You need to deposit more memories before you're able to enter the rift. Progress: 0 / 800."), "Progress: 0 / 800 (SKILLS15 divination: Transcript:Energy rift)");

            // 799 converted, then one real conversion through the Divination action raises varbit 52328 to 800 (the cache form).
            Native950DndGuthixianCache.setCounter(f.player, 799);
            f.give(29385, 1); tick(f, 1);
            check(Native950Divination.startConvert(f.player, rift, com.rs.game.player.actions.divination.DivinationConvert.ConvertMode.CONVERT_TO_XP), "convert memories at the rift");
            for (int i = 0; i < 8 && f.amount(29385) > 0; i++) tick(f, 1);
            f.drain();
            check(f.amount(29385) == 0 && Native950DndGuthixianCache.counter(f.player) == 800 && varbit(f, Native950DndGuthixianCache.COUNTER_VARBIT) == 800,
                    "the 800th converted memory opens the rift (varbit 52328 = 800 -> Energy Rift 93489 'Enter cache')");
            check(f.said("The nearby Energy Rift suddenly opens."), "the rift opens (SKILLS15 divination: Transcript:Energy rift)");

            // Enter cache (the client now clicks the cache form 93489).
            f.objectClick(rift, 5, rift.getId()); tick(f, 2); f.drain();
            Native950DndGuthixianCache.Visit v = gc.visit(f.player);
            check(v != null && Native950DndGuthixianCache.inCache(f.player), "Enter cache: in the cache room " + new WorldTile(f.player));
            check(f.opened(1477, 639, 1545) && varbit(f, Native950DndGuthixianCache.VB_POINTS) == 0 && varbit(f, Native950DndGuthixianCache.VB_DAILY) == 0,
                    "retail HUD 1545 in the overlay slot, points varbit 25543 = 0");
            check(gc.autos.size() == 12 && gc.wisps[0] != null, "8 ancient + 2 confused + 2 enraged automatons and 4 unstable wisps");
            check(gc.teleportRefusal(f.player, new WorldTile(3222, 3222, 0)) != null, "no teleporting out of the cache");

            // Take a tiny memory (both hands free) and offer it.
            WorldObject shelf = World.getObjectWithType(new WorldTile(5769, 5782, 2), 0);
            check(shelf != null && shelf.getId() == 93472, "a tiny raw memory shelf 93472 " + shelf);
            for (Native950DndGuthixianCache.Auto a : gc.autos) a.swipeAt = Long.MAX_VALUE; // keep the automatons out of the first run
            f.approach(shelf); f.objectClick(shelf, 1, shelf.getId()); tick(f, 3); f.drain();
            check(v.carrying == Native950DndGuthixianCache.Memory.TINY && f.player.getEquipment().getWeaponId() == 32471, "Take memory: the tiny memory jar in both hands (weapon slot 32471)");
            f.objectClick(shelf, 1, shelf.getId()); tick(f, 2); f.drain();
            check(f.said("only carry one memory"), "one memory at a time");
            WorldObject unstable = World.getObjectWithType(Native950DndGuthixianCache.RIFT_TILE, 10);
            check(unstable != null && unstable.getId() == Native950DndGuthixianCache.UNSTABLE_RIFT, "the unstable rift 93481");
            f.approach(unstable); f.objectClick(unstable, 1, unstable.getId()); tick(f, 3); f.drain();
            check(v.points == 2 && v.carrying == null && f.player.getEquipment().getWeaponId() != 32471, "Offer memory: 2 points (tiny)");
            check(varbit(f, Native950DndGuthixianCache.VB_POINTS) == 2 && varbit(f, Native950DndGuthixianCache.VB_MEMORIES) == 1, "HUD: points 2, memories converted 1");

            // An active automaton swipes a carried memory; immunity protects it.
            for (Native950DndGuthixianCache.Auto a : gc.autos) a.swipeAt = 0;
            f.approach(shelf); f.objectClick(shelf, 1, shelf.getId()); tick(f, 3);
            Native950DndGuthixianCache.Auto first = gc.autos.get(0);
            v.chImmunity = 1;
            f.button(1545, Native950DndGuthixianCache.BTN_IMMUNITY, 1, -1, -1); tick(f, 1); f.drain();
            check(varbit(f, Native950DndGuthixianCache.VB_ON_IMMUNITY) == 1 && varbit(f, Native950DndGuthixianCache.VB_CH_IMMUNITY) == 0, "Immunity (1545:32): 12 seconds, charge spent");
            f.move(first.npc.getX() - 1, first.npc.getY(), 2); f.sync(); tick(f, 1); f.drain();
            check(v.carrying == Native950DndGuthixianCache.Memory.TINY, "immune: the automaton cannot break the jar");
            for (int i = 0; i < Native950DndGuthixianCache.IMMUNITY_TICKS + 1; i++) tick(f, 1);
            f.move(first.npc.getX() - 1, first.npc.getY(), 2); f.sync(); tick(f, 1); f.drain();
            check(v.carrying == null && f.said("knocks the memory out of your hands"), "an active automaton next to a carrier swipes the memory");

            // The Powers of Cres.
            WorldObject statue = World.getObjectWithType(new WorldTile(5773, 5774, 2), 10);
            check(statue != null && statue.getId() == 93485, "Statue of Cres 93485");
            f.approach(statue); f.objectClick(statue, 1, statue.getId()); tick(f, 3); f.drain();
            check(v.cres && varbit(f, Native950DndGuthixianCache.VB_CRES) == 1 && varbit(f, Native950DndGuthixianCache.VB_CRES_COUNT) == 1, "Transform: Cres form (25550 = 1), one player as Cres (27163)");
            Native950DndGuthixianCache.Auto ancient = null, enraged = null;
            for (Native950DndGuthixianCache.Auto a : gc.autos) { if (ancient == null && a.kind == Native950DndGuthixianCache.Kind.ANCIENT) ancient = a; if (enraged == null && a.kind == Native950DndGuthixianCache.Kind.ENRAGED) enraged = a; }
            int before = v.points;
            f.approachNpc(ancient.npc); f.npcClick(ancient.npc, 1); tick(f, 3); f.drain();
            check(!ancient.active() && ancient.npc.getId() == 20195 && v.points == before + 1 && varbit(f, Native950DndGuthixianCache.VB_SUBDUED) == 1,
                    "Disable: the ancient automaton is subdued (20195), +1 point");
            f.level(Skills.DIVINATION, 84);
            f.approachNpc(enraged.npc); f.npcClick(enraged.npc, 1); tick(f, 3); f.drain();
            check(enraged.active() && f.said("You need level 85 Divination to subdue"), "enraged automatons need Divination 85");
            f.level(Skills.DIVINATION, 90);
            before = v.points;
            v.chSubdueAll = 1;
            f.button(1545, Native950DndGuthixianCache.BTN_SUBDUE_ALL, 1, -1, -1); tick(f, 1); f.drain();
            check(v.points == before + 7 * 1 + 2 * 2 + 2 * 3 && v.subdued == 12 && varbit(f, Native950DndGuthixianCache.VB_CH_SUBDUE_ALL) == 0, "Subdue all (1545:40): the 11 still active, 17 points");
            check(v.chCresDouble == 1, "one Cres double-points charge per 10 automatons subdued");
            for (int i = 0; i < Native950DndGuthixianCache.CRES_TICKS + 1 && v.cres; i++) tick(f, 1);
            f.drain();
            check(!v.cres && varbit(f, Native950DndGuthixianCache.VB_CRES) == 0 && f.said("The Powers of Cres fade"), "after 60 seconds the form fades");
            f.approach(statue); f.objectClick(statue, 1, statue.getId()); tick(f, 3); f.drain();
            check(!v.cres && f.said("returns in"), "then a 60-second cooldown");
            for (int i = 0; i < Native950DndGuthixianCache.SUBDUE_TICKS + 1; i++) tick(f, 1);
            check(ancient.active() && ancient.npc.getId() == 20194, "subdued automatons wake up again");

            // Unstable wisps and devices.
            NPC wisp = gc.wisps[3];
            f.approachNpc(wisp); f.npcClick(wisp, 1); tick(f, 10);
            check(f.amount(Native950DndGuthixianCache.ENERGY) >= 3, "Harvest: unstable energy (1-3 a harvest)");
            f.player.getActionManager().forceStop();
            f.give(Native950DndGuthixianCache.UNSTABLE_MEMORY, 2); if (f.amount(Native950DndGuthixianCache.ENERGY) < 4) f.give(Native950DndGuthixianCache.ENERGY, 4 - f.amount(Native950DndGuthixianCache.ENERGY)); tick(f, 2);
            f.itemOption(f.slot(Native950DndGuthixianCache.UNSTABLE_MEMORY), 1); tick(f, 2); f.drain();
            check(f.amount(Native950DndGuthixianCache.DEVICE) == 1 && f.amount(Native950DndGuthixianCache.UNSTABLE_MEMORY) == 0, "Weave: 2 unstable memories + 4 unstable energy = 1 unstable memory device");
            tick(f, 2);
            // The device has a9x9 area: stand beside a real active automaton, not8tiles from one.
            for (Native950DndGuthixianCache.Auto a : gc.autos) if (a.active()) { f.approachNpc(a.npc); break; }
            f.itemOption(f.slot(Native950DndGuthixianCache.DEVICE), 1); tick(f, 2); f.drain();
            boolean pulled = false; for (Native950DndGuthixianCache.Auto a : gc.autos) pulled |= a.distracted;
            check(gc.devices.size() == 1 && f.amount(Native950DndGuthixianCache.DEVICE) == 0 && pulled, "Throw: the device draws nearby automatons to its centre");

            // A logout keeps the points; the Cres cooldown restarts.
            int kept = v.points;
            gc.onLogout(f.player); gc.onLogin(f.player); tick(f, 1); f.drain();
            v = gc.visit(f.player);
            check(v != null && v.points == kept && v.memories == 0 && v.cooldownUntil > gc.tick, "logout/login inside: points kept, counts reset, Cres cooldown restarted");

            // Exit cache: points x the level's rate (level 90: 283), the rift closes, unstable items go.
            f.move(Native950DndGuthixianCache.RIFT_TILE.getX() - 1, Native950DndGuthixianCache.RIFT_TILE.getY() + 2, 2); f.sync();
            double div = f.xp(Skills.DIVINATION);
            int points = v.points;
            f.approach(unstable); f.objectClick(unstable, 2, unstable.getId()); f.run(2); conversation(f, 1); tick(f, 2); f.drain();
            check(gc.visit(f.player) == null && f.player.withinDistance(colony.standing(), 2), "Exit cache: back at the flickering colony's rift");
            check(Math.abs(f.xp(Skills.DIVINATION) - div - points * 283.0) < 0.01, "reward: " + points + " points x 283 XP (level 90) = " + points * 283 + " Divination XP");
            check(Native950DndGuthixianCache.counter(f.player) == 0 && varbit(f, Native950DndGuthixianCache.COUNTER_VARBIT) == 0, "the rift closes again (varbit 52328 = 0)");
            check(f.amount(Native950DndGuthixianCache.ENERGY) == 0 && Native950DndGuthixianCache.boostActive(f.player), "unstable items removed; the benefits are recorded (points / 20 minutes)");

            // A 100-point cache leaves without a question and may award an outfit piece (chance 100 / 200).
            gc.random = Native950BossRandom.scripted(0.0);
            Native950DndGuthixianCache.setCounter(f.player, 800);
            f.objectClick(rift, 5, rift.getId()); tick(f, 2);
            v = gc.visit(f.player); v.points = 100;
            div = f.xp(Skills.DIVINATION);
            f.approach(unstable); f.objectClick(unstable, 2, unstable.getId()); tick(f, 3); f.drain();
            int pieces = 0; for (int piece : Native950DndGuthixianCache.OUTFIT) pieces += f.amount(piece);
            check(gc.visit(f.player) == null && Math.abs(f.xp(Skills.DIVINATION) - div - 28_300) < 0.01 && pieces == 1 && f.said("Diviner's outfit"),
                    "100 points: 28,300 XP at level 90 and a diviner's outfit piece");
        } finally { gc.random = null; }
        passed.add("Guthixian Cache (rift varbit 52328 raised by real conversions -> 93489 Enter cache; room 5766-5816 plane 2; HUD 1545 varbits; memories, swipes, immunity, Cres + subdue, subdue all, wisps/weave/throw, logout, exit XP = points x enum 9394, outfit)");
    }
}
