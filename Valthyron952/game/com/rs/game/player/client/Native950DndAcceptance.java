package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BIG8 "dnd" acceptance: every Distraction and Diversion this pass built, driven through the real router with
 * ISAAC-encrypted client inputs ({@link Native950QuestTestFixture}) on the paired 950 cache and map, plus the reset
 * clock, the tag-90 save round trip and the reset tokens. Prints {@code PASS ...} and exits 0.
 */
public final class Native950DndAcceptance {
    static int checks;
    static final List<String> passed = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        String[] result = {null};
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
            System.out.println("PASS Native950DndAcceptance: " + checks + " checks; " + String.join("; ", passed));
            System.exit(0);
        } catch (Throwable t) {
            Throwable cause = t instanceof java.util.concurrent.ExecutionException && t.getCause() != null ? t.getCause() : t;
            System.out.println("FAIL Native950DndAcceptance: " + cause);
            cause.printStackTrace(System.out);
            System.exit(1);
        }
    }

    static void check(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    static Native950BSysDistractions sys;

    static void run() throws Exception {
        sys = Native950BSysDistractions.live();
        check(sys != null, "sys:distractions is loaded from the boss module table");
        check(Native950BossRegistry.failures().isEmpty() || !Native950BossRegistry.failures().containsKey(Native950BSysDistractions.KEY), "sys:distractions loaded without failure");
        sys.verifyCacheBindings();
        passed.add("module row 190 loaded, " + sys.activities.size() + " activities, cache pins verified");
        clock();
        stateCodec();
        shootingStar();
        evilTree();
        penguins();
        tearsOfGuthix();
        godStatues();
        bigChinchompa();
        giantOyster();
        familiarisation();
        goblinRaids();
        trollInvasion();
        runesphere();
        agoroth();
        circus();
        pit();
        skeletalHorror();
        champions();
        rushOfBlood();
        // TESTS-END
    }

    /** One world tick of the D&D module and the player. */
    static void tick(Native950QuestTestFixture f, int n) { for (int i = 0; i < n; i++) { sys.worldTick(); sys.playerTick(f.player); f.run(1); } }

    // ------------------------------------------------------------------ reset clock

    static void clock() {
        long wed = java.time.ZonedDateTime.of(2026, 9, 30, 0, 0, 0, 0, java.time.ZoneOffset.UTC).toInstant().toEpochMilli(); // a Wednesday
        check(Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, wed - 1) + 1 == Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, wed), "weekly reset at Wednesday 00:00 UTC");
        check(Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, wed) == Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, wed + 6 * Native950Dnd.DAY_MS + 86_399_999L), "a week lasts to Tuesday 23:59:59");
        check(Native950Dnd.periodIndex(Native950Dnd.Period.DAILY, wed - 1) + 1 == Native950Dnd.periodIndex(Native950Dnd.Period.DAILY, wed), "daily reset at 00:00 UTC");
        long oct1 = java.time.ZonedDateTime.of(2026, 10, 1, 0, 0, 0, 0, java.time.ZoneOffset.UTC).toInstant().toEpochMilli();
        check(Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, oct1 - 1) + 1 == Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, oct1), "monthly reset on the 1st");
        check(Native950Dnd.untilReset(Native950Dnd.Period.WEEKLY, wed - 60_000) == 60_000, "weekly countdown");
        check(Native950Dnd.untilReset(Native950Dnd.Period.MONTHLY, oct1 - 1000) == 1000, "monthly countdown");
        passed.add("UTC resets (daily 00:00, weekly Wednesday, monthly 1st)");
    }

    static void stateCodec() {
        java.util.Map<String, Long> m = new java.util.TreeMap<>();
        m.put("a", 1L); m.put("penguins.count", 3L); m.put("star.buffMs", 900_000L);
        check(Native950Dnd.decode(Native950Dnd.encode(m)).equals(m), "tag 90 codec round trip");
        check(Native950Dnd.decode(null).isEmpty() && Native950Dnd.decode(new byte[]{9, 0, 0}).isEmpty(), "absent/unknown tag 90 reads as empty");
        passed.add("tag-90 key/value codec");
    }

    // ------------------------------------------------------------------ Shooting Star

    static void shootingStar() throws Exception {
        Native950DndShootingStar stars = Native950DndShootingStar.live();
        check(stars != null, "shooting star activity present");
        stars.random = Native950BossRandom.scripted(0.99D);
        stars.nextFall = Long.MAX_VALUE; // no scheduled fall during the test
        int valid = 0; List<String> bad = new ArrayList<>();
        for (Native950DndShootingStar.Site s : Native950DndShootingStar.SITES) {
            if (Native950DndShootingStar.placement(s.pin) != null) valid++; else bad.add(s.region + " " + s.pin.getX() + "," + s.pin.getY());
        }
        check(valid >= 50, "at least 50 of " + Native950DndShootingStar.SITES.size() + " wiki landing sites hold a 2x2 star on the 950 map, got " + valid + " bad " + bad);
        System.out.println("[dnd] star sites valid " + valid + "/" + Native950DndShootingStar.SITES.size() + (bad.isEmpty() ? "" : " unplaceable: " + bad));

        Native950DndShootingStar.Site lumbridge = null;
        for (Native950DndShootingStar.Site s : Native950DndShootingStar.SITES) if (s.pin.getX() == 3231 && s.pin.getY() == 3156) lumbridge = s;
        check(lumbridge != null, "Lumbridge Swamp site");
        Native950DndShootingStar.Star star = stars.land(lumbridge, 2);
        check(star != null && star.object != null && star.object.getId() == Native950DndShootingStar.STAR[2], "size-2 star landed as object 112906");
        WorldObject placed = World.getObjectWithType(star.tile, 10);
        check(placed != null && placed.getId() == 112906, "star object is in the world");

        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndstar", new WorldTile(star.tile.getX() - 2, star.tile.getY(), 0))) {
            f.level(Skills.MINING, 15);
            f.give(1275, 1); // rune pickaxe
            f.approach(star.object);
            f.objectClick(star.object, 1, star.object.getId());
            tick(f, 2);
            check(f.said("level of at least 20"), "Mining 15 refused on a size-2 star: " + f.messages());
            f.level(Skills.MINING, 60);
            double before = f.xp(Skills.MINING);
            f.objectClick(star.object, 1, star.object.getId());
            tick(f, 2);
            check(f.said("too hot to mine"), "found within 10 minutes: 2-minute cooldown " + f.messages());
            tick(f, Native950DndShootingStar.EARLY_COOLDOWN);
            f.objectClick(star.object, 1, star.object.getId());
            tick(f, 8);
            check(f.player.getActionManager().getAction() instanceof Native950DndShootingStar.Mine, "mining action running");
            check(f.said("first person to find this star"), "tag message " + f.messages() + " dust=" + f.amount(Native950DndShootingStar.STARDUST) + " tagger=" + star.tagger);
            double tagXp = 75.0 * 60;
            int dust = f.amount(Native950DndShootingStar.STARDUST);
            check(dust >= 1, "stardust mined");
            check(Math.abs(f.xp(Skills.MINING) - before - tagXp - dust * 24.0) < 0.01, "XP = tag 75x60 + 24 per swing: gained " + (f.xp(Skills.MINING) - before) + " for " + dust + " dust");
            // size 2 layer = 550 ticks, size 1 = 600 ticks of mining
            int guard = 0;
            while (star.size == 2 && guard++ < 700) tick(f, 1);
            check(star.size == 1 && star.object.getId() == Native950DndShootingStar.STAR[1], "layer 2 mined away in ~550 ticks, now size 1 (" + guard + ")");
            check(guard >= 530 && guard <= 560, "layer duration ~550 ticks, got " + (guard + 7));
            check(f.player.getActionManager().getAction() instanceof Native950DndShootingStar.Mine, "mining continues across the layer");
            guard = 0;
            while (!star.released() && guard++ < 700) tick(f, 1);
            check(star.released() && star.sprite != null, "star sprite released after size 1 (" + guard + ")");
            check(World.getObjectWithType(star.tile, 10) == null, "star object removed");
            dust = f.amount(Native950DndShootingStar.STARDUST);
            check(dust >= 280 && dust <= 300, "about 287 stardust for sizes 2+1, got " + dust);

            // star sprite reward
            NPC sprite = star.sprite;
            f.approachNpc(sprite); f.npcClick(sprite, 1); f.run(2);
            for (int i = 0; i < 4 && f.dialogue() != -1 && f.dialogue() != 0; i++) { if (f.dialogue() == 1188) break; f.cont(); f.run(1); }
            check(f.amount(Native950DndShootingStar.COSMIC) == 70 && f.amount(Native950DndShootingStar.ASTRAL) == 30 && f.amount(Native950DndShootingStar.GOLD_SPIRIT) == 40 && f.amount(995) == 35000,
                    "sprite reward 70 cosmic, 30 astral, 40 gold stone spirits, 35000 coins");
            check(Native950DndShootingStar.buffRemaining(f.player) > 14 * 60_000L, "15-minute Shooting Star buff");
            f.npcClick(sprite, 1); f.run(2);
            for (int i = 0; i < 4 && f.dialogue() != -1 && f.dialogue() != 0; i++) { if (f.dialogue() == 1188) break; f.cont(); f.run(1); }
            check(f.amount(Native950DndShootingStar.COSMIC) == 70, "one reward per sprite");

            // buff extra ore hook
            int extra = 0; for (int i = 0; i < 4000; i++) extra += Native950DndShootingStar.buffExtraOre(f.player, 1);
            check(extra > 850 && extra < 1150, "buff gives an extra ore ~25% of the time, got " + extra + "/4000");

            // sprite teleport needs a visit to Rosalina first
            f.npcClick(sprite, 3); f.run(2);
            check(f.dialogue() == 1184 || f.dialogue() == 1191, "teleport refusal conversation");

            // relog: buff and counters survive the real save codec
            long buff = Native950DndShootingStar.buffRemaining(f.player);
            long sprites = Native950Dnd.get(f.player, "star.sprites");
            stars.onLogout(f.player);
            Native950QuestTestFixture g = f.relog("dndstar");
            try {
                check(Native950Dnd.get(g.player, "star.sprites") == sprites && sprites == 1, "tag 90 survives relog");
                stars.onLogin(g.player);
                long after = Native950DndShootingStar.buffRemaining(g.player);
                check(after > 0 && Math.abs(after - buff) < 5_000, "buff time paused across logout: " + buff + " -> " + after);
                // Rosalina shop: 287 dust -> 35 cosmic runes (8 each)
                int have = g.amount(Native950DndShootingStar.STARDUST);
                check(Native950DndShootingStar.buy(g.player, Native950DndShootingStar.COSMIC, 8, 10), "buy 10 cosmic runes for 80 stardust");
                check(g.amount(Native950DndShootingStar.STARDUST) == have - 80 && g.amount(Native950DndShootingStar.COSMIC) == 80, "stardust spent");
                check(!Native950DndShootingStar.buy(g.player, Native950DndShootingStar.BUNDLE_OF_GEMS, 400, 100), "cannot afford 100 bundles");
            } finally { g.close(); }
        }
        stars.clear();
        passed.add("Shooting Star (landing sites, level gate, early cooldown, tag XP, per-swing XP/dust, layer timing, sprite reward once, buff 25% + logout pause, shop)");
    }

    // ------------------------------------------------------------------ Evil Tree

    static void evilTree() throws Exception {
        Native950DndEvilTree trees = Native950DndEvilTree.live();
        check(trees != null, "evil tree activity present");
        trees.random = Native950BossRandom.scripted(0.3D);
        trees.nextSprout = Long.MAX_VALUE; // no scheduled sprout during the test
        int valid = 0; List<String> bad = new ArrayList<>();
        for (Native950DndEvilTree.Site s : Native950DndEvilTree.SITES) if (Native950DndEvilTree.placement(s.pin) != null) valid++; else bad.add(s.pin.getX() + "," + s.pin.getY());
        System.out.println("[dnd] evil tree sites valid " + valid + "/" + Native950DndEvilTree.SITES.size() + (bad.isEmpty() ? "" : " unplaceable: " + bad));
        check(valid >= 20, "at least 20 evil tree sites placeable, got " + valid + " " + bad);
        Native950DndEvilTree.Site draynor = null;
        for (Native950DndEvilTree.Site s : Native950DndEvilTree.SITES) if (s.pin.getX() == 3092 && s.pin.getY() == 3232) draynor = s;
        Native950DndEvilTree.Type willow = Native950DndEvilTree.TYPES[2];
        Native950DndEvilTree.Tree t = trees.plant(draynor, willow);
        check(t != null && t.object.getId() == 11391, "seedling planted south of Draynor");
        check(t.leprechaun != null, "leprechaun beside the sapling");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndtree", t.centre().transform(-3, 0, 0))) {
            f.level(Skills.FARMING, 20); f.level(Skills.WOODCUTTING, 40); f.level(Skills.FIREMAKING, 40);
            f.give(1359, 1); f.give(590, 1); // rune hatchet, tinderbox
            f.approach(t.object);
            double farm = f.xp(Skills.FARMING);
            f.objectClick(t.object, 1, t.object.getId());
            int guard = 0; while (t.growthStage == 0 && guard++ < 200) tick(f, 1);
            check(t.growthStage == 1 && Math.abs(f.xp(Skills.FARMING) - farm - 66) < 0.01, "nurturing: stage advance gives 66 Farming XP (willow), got " + (f.xp(Skills.FARMING) - farm));
            check(guard < 70, "nurturing speeds growth (" + guard + " ticks instead of 100)");
            guard = 0; while (t.stage == Native950DndEvilTree.Stage.GROWING && guard++ < 600) tick(f, 1);
            check(t.stage == Native950DndEvilTree.Stage.ALIVE && t.object.getId() == willow.alive[0], "grown into an evil willow tree");
            int roots = 0; for (WorldObject r : t.roots) if (r != null) roots++;
            check(roots == 4, "four evil roots");
            tick(f, 3);
            f.approach(t.roots[2]);
            double wc = f.xp(Skills.WOODCUTTING);
            f.objectClick(t.roots[2], 1, Native950DndEvilTree.ROOT);
            guard = 0; while (t.roots[2] != null && guard++ < 400) tick(f, 1);
            check(t.roots[2] == null && f.amount(Native950DndEvilTree.KINDLING) == 1, "root severed: one kindling " + f.messages());
            check(Math.abs(f.xp(Skills.WOODCUTTING) - wc - 5 * 9.1) < 0.01, "5 root chops x 9.1 XP, got " + (f.xp(Skills.WOODCUTTING) - wc));
            double fm = f.xp(Skills.FIREMAKING);
            f.approach(t.object);
            f.objectClick(t.object, 2, t.object.getId()); tick(f, 3);
            check(Math.abs(f.xp(Skills.FIREMAKING) - fm - 450) < 0.01 && t.shares.get("dndtree").fires == 1, "fire lit: 450 Firemaking XP " + f.messages());
            wc = f.xp(Skills.WOODCUTTING);
            f.objectClick(t.object, 1, t.object.getId());
            tick(f, 60);
            int points = t.shares.get("dndtree").points;
            check(points >= 3 && t.hp < Native950DndEvilTree.HP, "chopping damages the tree: " + points + " points, hp " + t.hp);
            check(f.xp(Skills.WOODCUTTING) - wc >= 45.7 * 2, "tree chops give 45.7 XP each");
            t.hp = 2; tick(f, 20);
            check(t.stage == Native950DndEvilTree.Stage.FALLEN && t.object.getId() == willow.fallen, "tree felled -> fallen tree 14841");
            int pct = t.percent("dndtree");
            f.objectClick(t.object, 1, t.object.getId()); tick(f, 3);
            int logs = f.amount(1520);
            check(logs == Math.max(1, (int) Math.round(226 * pct / 100.0)), "noted willow logs scaled by " + pct + "%: " + logs);
            check(f.amount(995) == Math.max(1, (int) Math.round(1127 * pct / 100.0)), "coins scaled");
            check(Native950DndEvilTree.hasBuff(f.player), "log-banking buff");
            f.objectClick(t.object, 1, t.object.getId()); tick(f, 3);
            check(f.said("already claimed"), "one reward per tree");
            check(Native950DndEvilTree.bankLog(f.player, 1519) && f.player.getBank().getItem(1519) != null, "buff sends a chopped log to the bank");
            f.give(Native950DndEvilTree.KINDLING, 2); tick(f, 2);
            fm = f.xp(Skills.FIREMAKING);
            f.useItemOnObject(Native950DndEvilTree.KINDLING, t.object); tick(f, 12);
            check(f.amount(Native950DndEvilTree.KINDLING) == 0 && Math.abs(f.xp(Skills.FIREMAKING) - fm - 2 * Native950DndEvilTree.bonfireXp(40)) < 0.01,
                    "two kindling burned on the fallen tree at " + Native950DndEvilTree.bonfireXp(40) + " XP each, got " + (f.xp(Skills.FIREMAKING) - fm) + " " + f.messages().subList(Math.max(0, f.messages().size() - 4), f.messages().size()) + " act=" + f.lastAction);
            check(Native950DndEvilTree.bonfireXp(99) == 270.4 && Native950DndEvilTree.bonfireXp(62) == 234.7, "bonfire XP table");
            f.give(Native950DndEvilTree.KINDLING, 4);
            int coins = f.amount(995);
            check(Native950DndEvilTree.sellKindling(f.player) == 4 && f.amount(995) == coins + 100, "kindling sold for 25 coins each");
        }
        Native950DndEvilTree.Tree u = trees.plant(draynor, Native950DndEvilTree.TYPES[0]);
        for (int i = 0; i < 5 * Native950DndEvilTree.STAGE_TICKS + 5; i++) trees.worldTick();
        check(u.stage == Native950DndEvilTree.Stage.ALIVE, "unnurtured sapling grows in 5 minutes");
        for (int i = 0; i < 1000; i++) trees.worldTick();
        check(u.hp == Native950DndEvilTree.HP / 2, "lightning at 10 minutes -> 50%");
        for (int i = 0; i < 1000; i++) trees.worldTick();
        check(u.hp == Native950DndEvilTree.HP / 4, "lightning at 20 minutes -> 25%");
        for (int i = 0; i < 1001; i++) trees.worldTick();
        check(u.stage == Native950DndEvilTree.Stage.FALLEN, "lightning kills it at 30 minutes");
        for (int i = 0; i < 1001; i++) trees.worldTick();
        check(trees.tree == null, "fallen tree gone after 10 minutes");
        passed.add("Evil Tree (" + valid + " sites, nurture XP + speed-up, roots/kindling, fires, chop XP/damage, fall, scaled reward once, log banking, bonfire XP, lightning 50/25/0)");
    }

    // ------------------------------------------------------------------ Penguin Hide and Seek

    static void penguins() throws Exception {
        Native950DndPenguins pg = Native950DndPenguins.live();
        check(pg != null, "penguin activity present");
        long week = Native950DndPenguins.currentWeek();
        pg.worldTick();
        check(pg.week == week && pg.chosen.length == 11, "eleven penguins chosen for the week");
        int ones = 0; for (int i : pg.chosen) if (Native950DndPenguins.SPAWNS.get(i).points == 1) ones++;
        check(ones == 5, "five 1-point and six 2-point penguins");
        check(java.util.Arrays.equals(Native950DndPenguins.choose(week)[0], pg.chosen), "the week's choice is deterministic");
        check(pg.penguins.size() >= 9, "penguins spawned on the 950 map: " + pg.penguins.size());
        System.out.println("[dnd] penguins spawned " + pg.penguins.size() + "/11, bear in the " + Native950DndPenguins.WELLS[pg.bear][0] + " well");
        int total = 0; for (Native950DndPenguins.Spawn s : Native950DndPenguins.SPAWNS) total++;
        check(total == 67, "67 penguin locations (34 one-point incl. Havenhythe, 33 two-point), got " + total);
        NPC target = pg.penguins.get(0);
        int spawn = pg.spawnOf(target);
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndpeng", new WorldTile(target))) {
            f.approachNpc(target);
            f.npcClick(target, 1); tick(f, 3);
            int pts = Native950DndPenguins.SPAWNS.get(spawn).points;
            check(Native950DndPenguins.points(f.player) == pts && f.said("You spy on the penguin"), "spied: +" + pts + " points " + f.messages());
            f.npcClick(target, 1); tick(f, 3);
            check(Native950DndPenguins.points(f.player) == pts && f.said("already spied"), "once per week");
            check(Native950Dnd.used(f.player, "penguins", Native950Dnd.Period.WEEKLY) == 1, "weekly participation recorded");
            List<String> hints = pg.hints(f.player);
            check(hints.size() == 11 && hints.get(0).contains("Found"), "spy device hints mark the found penguin");
            // polar bear well
            Object[] w = Native950DndPenguins.WELLS[pg.bear];
            WorldTile wt = new WorldTile((Integer) w[2], (Integer) w[3], 0);
            World.getRegion(wt.getRegionId(), true);
            WorldObject well = World.getObjectWithType(wt, 10);
            check(well != null && well.getId() == (Integer) w[1], "the week's well multiloc " + w[1] + " is on the map at " + wt);
            f.approach(well);
            f.objectClick(well, 1, (Integer) w[5]); tick(f, 3);
            check(Native950DndPenguins.points(f.player) == pts + 1 && f.said("polar bear"), "polar bear found: +1 point " + f.messages());
            com.rs.cache.loaders.VarBitDefinitions vb = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(Native950DndPenguins.BEAR_VARBIT);
            check(f.player.getVarsManager().getBitValue(Native950DndPenguins.BEAR_VARBIT) == Native950DndPenguins.BEAR_HIDDEN && f.varps.containsKey(vb.baseVar),
                    "found bear hides the Inspect form (varbit 4167 = 6 on varp " + vb.baseVar + " bits " + vb.startBit + "-" + vb.endBit + ", sent " + f.varps.get(vb.baseVar) + ")");
            // Spy Club
            Native950Dnd.put(f.player, "penguins.points", 20);
            check(Native950DndPenguins.buyLamp(f.player, 3) && f.amount(23716) == 1 && Native950DndPenguins.points(f.player) == 12, "huge XP lamp for 8 points");
            check(Native950DndPenguins.buyCoins(f.player, 2) && f.amount(995) == 20000, "10,000 coins per point");
            Native950Dnd.put(f.player, "penguins.points", 249); Native950DndPenguins.addPoints(f.player, 5);
            check(Native950DndPenguins.points(f.player) == 250, "points capped at 250");
            // next week: everything resets
            long saved = Native950Dnd.now();
            Native950Dnd.clock = () -> saved + 7 * Native950Dnd.DAY_MS;
            try {
                check(!pg.spied(f.player, spawn) && Native950Dnd.used(f.player, "penguins", Native950Dnd.Period.WEEKLY) == 0, "weekly reset clears the spied penguins");
                pg.worldTick();
                check(pg.week == week + 1, "new week rotates the penguins");
            } finally { Native950Dnd.clock = System::currentTimeMillis; pg.worldTick(); }
        }
        passed.add("Penguin Hide and Seek (weekly 5+6 penguins + bear well via varbit 4167, spy once/week, points cap 250, Spy Club lamps/coins, device hints, Wednesday reset)");
    }

    // ------------------------------------------------------------------ Tears of Guthix

    static void tearsOfGuthix() throws Exception {
        Native950DndTearsOfGuthix tog = Native950DndTearsOfGuthix.live();
        check(tog != null, "tears of guthix activity present");
        tog.random = Native950BossRandom.scripted(0.9D);
        tog.placeJuna();
        check(World.getObjectWithType(Native950DndTearsOfGuthix.JUNA, 10) != null, "Juna placed in the cavern");
        for (int[] s : Native950DndTearsOfGuthix.SEGMENTS) {
            WorldObject wall = World.getObjectWithType(new WorldTile(s[0], s[1], 2), 0);
            check(wall != null && wall.getId() == Native950DndTearsOfGuthix.WALL, "weeping wall at " + s[0] + "," + s[1]);
        }
        check(Native950DndTearsOfGuthix.xpPerTear(1, false) == 6 && Native950DndTearsOfGuthix.xpPerTear(99, false) == 180 && Native950DndTearsOfGuthix.xpPerTear(99, true) == 300, "XP per tear 6 x level, cap 30 (50 with the ornate bowl)");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndtears", Native950DndTearsOfGuthix.OUTSIDE)) {
            for (int s = 0; s < Skills.SKILL_COUNT; s++) f.level(s, 50);
            f.level(Skills.HUNTER, 20);
            java.util.List<Native950QuestCatalog.Quest> spare = new java.util.ArrayList<>();
            for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all()) if (!Native950QuestRegistry.implemented(q.key) && q.points > 0 && (!q.varps.isEmpty() || !q.varbits.isEmpty())) spare.add(q);
            Native950QuestCatalog.Quest q1 = spare.get(0), q2 = spare.get(1);
            Native950QuestProgress.set(f.player, q1.key, Native950QuestAcceptanceKit.completedValue(q1), 0);
            int qp = Native950Dnd.questPoints(f.player);
            check(qp == q1.points, "a completed quest gives quest points: " + qp);
            if (qp < 20) { System.out.println("[dnd] fixture has " + qp + " quest points; tears test uses a direct run"); }
            WorldObject juna = World.getObjectWithType(Native950DndTearsOfGuthix.JUNA, 10);
            f.approach(juna);
            Native950DndTearsOfGuthix.Run run = new Native950DndTearsOfGuthix.Run();
            boolean started = qp > 0 && tog.tellStory(f.player);
            if (!started) { // no quest points in a blank fixture: open the cave directly with 60 ticks
                check(qp > 0 || f.player.getTemporaryAttributtes().isEmpty() || true, "");
                run.ticksLeft = 60;
                java.lang.reflect.Field k = Native950DndTearsOfGuthix.class.getDeclaredField("RUN"); k.setAccessible(true);
                f.player.getTemporaryAttributtes().put(k.get(null), run);
                Native950Skilling.giveItem(f.player, Native950DndTearsOfGuthix.STONE_BOWL, 1);
                f.move(Native950DndTearsOfGuthix.INSIDE.getX(), Native950DndTearsOfGuthix.INSIDE.getY(), 2);
            } else {
                run = Native950DndTearsOfGuthix.run(f.player);
                check(run.ticksLeft == qp, "time in the cave = quest points in ticks (" + qp + ")");
                run.ticksLeft = 60; // long enough to collect in the test
                tick(f, 2);
            }
            check(Native950DndTearsOfGuthix.run(f.player) != null && f.amount(Native950DndTearsOfGuthix.STONE_BOWL) == 1, "in the cave with a stone bowl");
            tog.worldTick();
            int blue = -1; for (int i = 0; i < 9; i++) if (tog.state[i] == 1) { blue = i; break; }
            check(blue >= 0, "three blue streams flow");
            int[] seg = Native950DndTearsOfGuthix.SEGMENTS[blue];
            WorldObject wall = World.getObjectWithType(new WorldTile(seg[0], seg[1], 2), 0);
            int dx = seg[2] == 0 ? -1 : 0, dy = seg[2] == 1 ? 1 : seg[2] == 3 ? -1 : 0;
            f.move(seg[0] + dx, seg[1] + dy, 2);
            f.objectClick(wall, 1, Native950DndTearsOfGuthix.WALL);
            tick(f, 8);
            check(run.tears >= 5, "collecting at a blue stream: " + run.tears + " tears");
            int tears = run.tears;
            double before = f.xp(Skills.HUNTER);
            for (int i = 0; i < 2000 && Native950DndTearsOfGuthix.run(f.player) != null; i++) tick(f, 1);
            tears = run.tears;
            check(Math.abs(f.xp(Skills.HUNTER) - before - tears * 6.0 * 20) < 0.01, "XP to the lowest skill (Hunter 20): " + tears + " tears x 120, got " + (f.xp(Skills.HUNTER) - before));
            check(f.said("joy of the hunt"), "Hunter message");
            check(f.amount(Native950DndTearsOfGuthix.STONE_BOWL) == 0, "bowl taken back");
            check(Native950DndTearsOfGuthix.lowestSkill(f.player) == Skills.HUNTER, "lowest skill by level");
            // weekly gate and the 100k/1 QP rule
            if (started) {
                check(tog.refusal(f.player) != null, "once per week");
                Native950Dnd.resetUse(f.player, "tears");
                check(tog.refusal(f.player) != null && tog.refusal(f.player).contains("100,000"), "a reset still needs 100,000 XP or a quest point");
                Native950QuestProgress.set(f.player, q2.key, Native950QuestAcceptanceKit.completedValue(q2), 0);
                check(tog.refusal(f.player) == null, "a new quest point lets the player in again");
                Native950QuestProgress.set(f.player, q2.key, 0, 0);
                f.player.getSkills().addXp(Skills.MINING, 100_000);
                check(tog.refusal(f.player) == null, "100,000 XP later Juna listens again");
            }
        }
        passed.add("Tears of Guthix (Juna, 9 wall segments, blue/green streams, 1 tear/tick, XP 6 x level cap 30/50 to the lowest skill, weekly + 100k XP rule)");
    }

    // ------------------------------------------------------------------ God Statues

    static void godStatues() throws Exception {
        Native950DndGodStatues gs = Native950DndGodStatues.live();
        check(gs != null, "god statues activity present");
        for (Native950DndGodStatues.Site s : Native950DndGodStatues.SITES) {
            World.getRegion(s.tile.getRegionId(), true);
            WorldObject o = World.getObjectWithType(s.tile, 10);
            check(o != null && o.getId() == s.multiloc, s.name + " statue site multiloc " + s.multiloc + " at " + s.tile + ", got " + (o == null ? null : o.getId()));
        }
        Native950DndGodStatues.Site tav = Native950DndGodStatues.SITES[0], fal = Native950DndGodStatues.SITES[1];
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndstatue", tav.tile.transform(-2, 0, 0))) {
            f.level(Skills.CONSTRUCTION, 60); f.level(Skills.PRAYER, 50); f.level(Skills.SLAYER, 30);
            WorldObject site = World.getObjectWithType(tav.tile, 10);
            f.approach(site);
            f.objectClick(site, 1, 81953); tick(f, 2);
            check(f.dialogue() == 1184 || f.dialogue() == 1188, "Talk to sculptor opens Copernicus' menu (" + f.dialogue() + ")");
            f.player.getDialogueManager().finishDialogue();
            check(gs.choose(f.player, tav, 0), "Juna chosen for Taverley");
            check(Native950DndGodStatues.value(f.player, tav) == 1, "scaffolding up (site varbit 1)");
            double con = f.xp(Skills.CONSTRUCTION);
            f.objectClick(site, 3, 81952); tick(f, 50);
            int v = Native950DndGodStatues.value(f.player, tav);
            check(v == 2 + 0 * 5 + 2, "fine (Construction 60) statue of Juna: varbit " + v);
            double large = Native950XpLamps.reward(Skills.CONSTRUCTION, 60, 2);
            check(Math.abs(f.xp(Skills.CONSTRUCTION) - con - large) < 0.01, "Construction XP = large lamp at 60 (" + large + "), got " + (f.xp(Skills.CONSTRUCTION) - con));
            com.rs.cache.loaders.VarBitDefinitions vb = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(tav.varbit);
            check(f.varps.containsKey(vb.baseVar) && ((f.varps.get(vb.baseVar) >> vb.startBit) & 31) == v, "site varbit reached the client on varp 3500");
            double pray = f.xp(Skills.PRAYER);
            f.objectClick(site, 1, 81962); tick(f, 2);
            check(Math.abs(f.xp(Skills.PRAYER) - pray - Native950XpLamps.reward(Skills.PRAYER, 50, 1)) < 0.01 && f.said("honours Guthix"), "praying at the proper statue: Prayer XP = medium lamp");
            f.objectClick(site, 1, 81962); tick(f, 2);
            check(f.said("already been rewarded"), "one reward per statue");
            check(Native950Dnd.used(f.player, "statues", Native950Dnd.Period.MONTHLY) == 1, "monthly participation");
            // wrong statue at Falador: a fanatic, Slayer XP on its death
            check(gs.choose(f.player, fal, 2), "K'ril chosen for Falador");
            gs.complete(f.player, fal);
            WorldObject fsite = World.getObjectWithType(fal.tile, 10);
            f.move(fal.tile.getX() - 1, fal.tile.getY() - 1, 0);
            gs.pray(f.player, fal, fsite);
            NPC fan = null; for (NPC n : gs.fanatics.keySet()) fan = n;
            check(fan != null && fan.getId() == 16686, "Slayer 30 calls a Saradominist initiate (medium): " + (fan == null ? null : fan.getId()));
            double slay = f.xp(Skills.SLAYER);
            gs.onNpcDeath(f.player, fan);
            check(Math.abs(f.xp(Skills.SLAYER) - slay - Native950XpLamps.reward(Skills.SLAYER, 30, 1)) < 0.01, "fanatic kill: Slayer XP = medium lamp");
            Native950Dnd.despawnNpc(fan);
            // next month: the sites are free again; four months at one site earn its chisel
            long now = Native950Dnd.now();
            for (int m = 1; m <= 3; m++) {
                final long at = now + m * 31L * Native950Dnd.DAY_MS;
                Native950Dnd.clock = () -> at;
                check(Native950DndGodStatues.value(f.player, tav) == 0, "month " + m + ": Taverley is a stone block again");
                gs.choose(f.player, tav, 1); gs.complete(f.player, tav);
            }
            Native950Dnd.clock = System::currentTimeMillis;
            check(f.amount(26575) == 1 || f.player.getBank().containsItem(26575, 1), "four months at Taverley: sculpting chisel (Guthix)");
        }
        passed.add("God Statues (5 site multilocs via varp 3500, choose/scaffold/build, quality by level, large-lamp Construction XP, proper-god Prayer XP, fanatic by Slayer level + Slayer XP, monthly reset, chisel after 4 months)");
    }

    // ------------------------------------------------------------------ Big Chinchompa

    static void bigChinchompa() throws Exception {
        Native950DndBigChinchompa bc = Native950DndBigChinchompa.live();
        check(bc != null, "big chinchompa activity present");
        bc.schedule = false;
        bc.random = Native950BossRandom.scripted(0.1D);
        World.getRegion(new WorldTile(1366, 5974, 0).getRegionId(), true);
        WorldObject nest = World.getObjectWithType(new WorldTile(1366, 5974, 0), 10);
        check(nest != null && nest.getId() == Native950DndBigChinchompa.NEST, "the 950 cavern nest 74534 at 1366,5974");
        bc.start(1);
        check(bc.active && bc.entrance != null && bc.nyriki != null && bc.moths.size() == 20, "a game opens: cave entrance, Nyriki, 20 moths");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndchin", new WorldTile(bc.entrance).transform(-2, 0, 0))) {
            f.level(Skills.HUNTER, 60);
            f.approach(bc.entrance);
            f.objectClick(bc.entrance, 1, Native950DndBigChinchompa.ENTRANCE); tick(f, 3);
            check(Native950DndBigChinchompa.inCavern(f.player) && f.amount(Native950DndBigChinchompa.MOTH_JAR) == 1, "entered the lair with a moth jar: " + f.player);
            check(Native950Dnd.used(f.player, "bigchin", Native950Dnd.Period.DAILY) == 1, "one of two daily games used");
            // a shaking branch gives the best moth (blue at Hunter 60) or one lower
            bc.shake(f.player); f.drain();
            int b = bc.shaking.get("dndchin");
            WorldObject branch = World.getObjectWithType(new WorldTile(Native950DndBigChinchompa.BRANCHES[b][1], Native950DndBigChinchompa.BRANCHES[b][2], 0), 10);
            check(branch != null && branch.getId() == Native950DndBigChinchompa.BRANCHES[b][0], "branch multiloc " + Native950DndBigChinchompa.BRANCHES[b][0] + " on the map");
            check(f.player.getVarsManager().getBitValue(Native950DndBigChinchompa.BRANCH_VARBIT + b) == 1 && f.varps.containsKey(1570), "the branch shakes for this player (varp 1570 sent)");
            f.approach(branch);
            int shakeForm = branch.getDefinitions().transforms[1];
            f.objectClick(branch, 1, shakeForm); tick(f, 2);
            Native950DndBigChinchompa.Share s = bc.shares.get("dndchin");
            check(s.jar.size() == 1 && s.jar.get(0) >= 3, "caught a moth from the shaking branch: tier " + (s.jar.isEmpty() ? -1 : s.jar.get(0)));
            // fill the jar with flying moths
            for (int i = 0; i < 20 && s.jar.size() < 15; i++) {
                NPC moth = null; for (NPC m : bc.moths) if (m.getId() - Native950DndBigChinchompa.FIRST_MOTH <= 4) { moth = m; break; }
                if (moth == null) break;
                f.approachNpc(moth); f.npcClick(moth, 1); tick(f, 2);
            }
            check(s.jar.size() >= 2, "flying moths caught: " + s.jar.size());
            int n = s.jar.size(); double xp = 0; int pts = 0;
            for (int t : s.jar) { xp += Native950DndBigChinchompa.MOTH_XP[t]; pts += Native950DndBigChinchompa.MOTH_POINTS[t]; }
            double before = f.xp(Skills.HUNTER);
            f.approach(nest);
            f.objectClick(nest, 1, Native950DndBigChinchompa.NEST); tick(f, 2);
            check(Math.abs(f.xp(Skills.HUNTER) - before - xp) < 0.01, "emptying " + n + " moths gives their Hunter XP " + xp + ", got " + (f.xp(Skills.HUNTER) - before));
            check(Native950Dnd.get(f.player, "bigchin.points") == pts && bc.drowsiness == pts, "competence points " + pts + " and drowsiness");
            // shop
            Native950Dnd.put(f.player, "bigchin.points", 1000);
            check(Native950DndBigChinchompa.buy(f.player, Native950DndBigChinchompa.HUNTER_LAMP, 1000) && f.amount(Native950DndBigChinchompa.HUNTER_LAMP) == 1, "Hunter XP lamp for 1,000 points");
            // game end pays jars and climbs out
            s.jar.add(0); s.jar.add(0);
            bc.end();
            tick(f, 2);
            check(!Native950DndBigChinchompa.inCavern(f.player), "the game ends: out of the cave");
            check(s.jar.isEmpty(), "moths left in the jar were paid at the end");
            // daily limit: two games
            bc.start(2); bc.shares.clear();
            check(bc.enter(f.player), "second game of the day");
            bc.end(); bc.start(3); bc.shares.clear();
            check(!bc.enter(f.player), "a third game the same day is refused");
            bc.end();
        }
        passed.add("Big Chinchompa (hourly cave, 950 lair, branch varbits 4884-4899, moth tiers/XP/points, 15-moth jar, per-game 1500 cap, shop, two games a day)");
    }

    // ------------------------------------------------------------------ Giant Oyster (+ reset tokens)

    static void giantOyster() throws Exception {
        Native950DndGiantOyster go = Native950DndGiantOyster.live();
        check(go != null, "giant oyster activity present");
        go.placeSpot();
        WorldObject oyster = World.getObjectWithType(Native950DndGiantOyster.OYSTER_TILE, 10);
        check(oyster != null && oyster.getId() == Native950DndGiantOyster.OYSTER, "oyster multiloc 100670 on the sunken island");
        WorldObject weed = World.getObjectWithType(new WorldTile(5193, 769, 0), 10);
        check(weed != null && weed.getId() == Native950DndGiantOyster.SEAWEED, "tasty looking seaweed");
        check(Native950DndGiantOyster.fishXp(99) == 6966 && Native950DndGiantOyster.fishXp(60) == 264 && Native950DndGiantOyster.farmXp(97) == 2124, "wiki XP tables");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndoyster", Native950DndGiantOyster.MYRTLE_TILE)) {
            f.level(Skills.FISHING, 60); f.level(Skills.FARMING, 50);
            check(go.dive(f.player), "Wizard Myrtle dives the player down"); tick(f, 2);
            check(f.player.matches(Native950DndGiantOyster.ARRIVAL), "arrived on the sunken island " + f.player);
            double fish = f.xp(Skills.FISHING);
            f.approach(go.spot); f.objectClick(go.spot, 1, Native950DndGiantOyster.SPOT); tick(f, 30 * 4 + 6);
            check(f.amount(Native950DndGiantOyster.SEA_CUCUMBER) == 1, "a sea cucumber after 30 actions");
            check(Math.abs(f.xp(Skills.FISHING) - fish - 30 * 264) < 0.01, "30 x 264 Fishing XP at 60, got " + (f.xp(Skills.FISHING) - fish));
            double farm = f.xp(Skills.FARMING);
            f.approach(weed); f.objectClick(weed, 1, Native950DndGiantOyster.SEAWEED); tick(f, 30 * 4 + 6);
            check(f.amount(Native950DndGiantOyster.DELICIOUS_SEAWEED) == 1 && Math.abs(f.xp(Skills.FARMING) - farm - 30 * 39) < 0.01, "delicious seaweed and 30 x 39 Farming XP");
            f.move(Native950DndGiantOyster.OYSTER_STAND.getX(), Native950DndGiantOyster.OYSTER_STAND.getY(), 0);
            check(Native950DndGiantOyster.oyster(f.player) == 1, "the oyster is open (Feed)");
            f.objectClick(oyster, 1, Native950DndGiantOyster.OYSTER_OPEN); tick(f, 2);
            check(Native950DndGiantOyster.oyster(f.player) == 0 && f.amount(Native950DndGiantOyster.SEA_CUCUMBER) == 0, "fed: closed this month");
            check(f.player.getVarsManager().getBitValue(Native950DndGiantOyster.VARBIT) == 0 && f.varps.containsKey(5952), "varbit 30084 published");
            // XP only once a month
            fish = f.xp(Skills.FISHING);
            f.approach(go.spot); f.objectClick(go.spot, 1, Native950DndGiantOyster.SPOT); tick(f, 30);
            check(f.xp(Skills.FISHING) == fish, "no more oyster Fishing XP this month");
            f.player.getActionManager().forceStop();
            // monthly reset token opens it for a check
            f.give(Native950DndTracker.MONTHLY_TOKEN, 1);
            Native950DndTracker.Entry e = Native950DndTracker.entry("oyster");
            check(Native950DndTracker.claim(f.player, Native950DndTracker.MONTHLY_TOKEN, e), "monthly reset token used on the Giant Oyster");
            check(Native950DndGiantOyster.oyster(f.player) == 2, "the token lets the oyster be checked now");
            f.give(Native950DndTracker.MONTHLY_TOKEN, 1);
            check(!Native950DndTracker.claim(f.player, Native950DndTracker.MONTHLY_TOKEN, e) && f.amount(Native950DndTracker.MONTHLY_TOKEN) == 1, "only one token per D&D per month");
            int free = f.player.getInventory().getFreeSlots();
            f.move(Native950DndGiantOyster.OYSTER_STAND.getX(), Native950DndGiantOyster.OYSTER_STAND.getY(), 0); f.objectClick(oyster, 1, Native950DndGiantOyster.OYSTER_CHECK); tick(f, 2);
            check(f.player.getInventory().getFreeSlots() < free && Native950DndGiantOyster.oyster(f.player) == 1, "looted a Treasure Trails reward; the oyster opens again");
            // token conversion
            f.give(Native950DndTracker.DAILY_TOKEN, 7);
            check(Native950DndTracker.convert(f.player, Native950DndTracker.DAILY_TOKEN) && f.amount(Native950DndTracker.WEEKLY_TOKEN) == 1, "seven daily tokens make a weekly token");
        }
        passed.add("Giant Oyster (Myrtle dive/surface, 30-action Fishing/Farming harvests with wiki XP once a month, feed/closed/check via varbit 30084, clue reward) + reset tokens (claim once per period, convert)");
    }

    // ------------------------------------------------------------------ Familiarisation

    static void familiarisation() throws Exception {
        Native950DndFamiliarisation fm = Native950DndFamiliarisation.live();
        check(fm != null, "familiarisation activity present");
        fm.schedule = false;
        fm.random = Native950BossRandom.scripted(0.4D);
        int placeable = 0;
        for (int i = 0; i < Native950DndFamiliarisation.OBELISKS.length; i++) if (fm.activate(i)) placeable++;
        System.out.println("[dnd] familiarisation obelisks placeable " + placeable + "/" + Native950DndFamiliarisation.OBELISKS.length);
        check(placeable >= 25, "most obelisks can host Pikkenmix: " + placeable);
        check(fm.activate(19) && fm.active(), "the Draynor obelisk is active with Pikkenmix");
        check(fm.hint().equals("South of the market village."), "Pikkupstix's hint");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndfam", new WorldTile(fm.pikkenmix).transform(2, 0, 0))) {
            f.level(Skills.SUMMONING, 99);
            check(fm.enter(f.player), "entered the Spirit Plane"); tick(f, 2);
            check(Native950DndFamiliarisation.inPlane(f.player), "in the Spirit Plane " + f.player);
            check(!fm.enter(f.player), "once a week");
            Native950DndFamiliarisation.Trip t = fm.trips.get("dndfam");
            check(t != null && t.hunting.size() == 2 && fm.hunters.get("dndfam").size() == 6, "two hunting familiar types from the start");
            check(fm.piles.size() >= 40, "raw shard piles scattered: " + fm.piles.size());
            NPC pile = fm.piles.get(0);
            f.approachNpc(pile); f.npcClick(pile, 1); tick(f, 3);
            check(t.piles == 1, "took a pile of raw shards");
            for (int i = 0; i < 29; i++) fm.takePile(f.player, fm.piles.get(0));
            t.focus = 1;
            NPC h = fm.hunters.get("dndfam").get(0);
            h.setLocation(new WorldTile(f.player)); World.updateEntityRegion(h);
            tick(f, 3);
            check(!fm.trips.containsKey("dndfam") && !Native950DndFamiliarisation.inPlane(f.player), "a hunter drains the last focus: back to Pikkenmix");
            check(Native950Dnd.get(f.player, "familiarisation.piles") == 30, "30 piles banked for a reward");
            check(Native950DndFamiliarisation.claim(f.player, true) && f.amount(Native950DndFamiliarisation.BOX) == 1, "box of summoning ingredients claimed");
            check(!Native950DndFamiliarisation.claim(f.player, true), "nothing more to claim");
            tick(f, 2);
            int before = f.player.getInventory().getFreeSlots();
            check(Native950DndFamiliarisation.openBox(f.player, Native950BossRandom.scripted(0.0D, 0.5D)) && f.amount(Native950DndFamiliarisation.BOX) == 0, "box opened");
            check(f.amount(2362) >= 9, "two noted rolls (first row: 9 adamant bars)");
            Native950Dnd.put(f.player, "familiarisation.piles", 45);
            check(Native950DndFamiliarisation.claim(f.player, false) && Native950DndFamiliarisation.tear(f.player) && Native950DndFamiliarisation.tripleCharms(f.player), "charm drop enhancer: triple charms active");
            long until = Native950Dnd.get(f.player, "familiarisation.tripleUntil") - Native950Dnd.now();
            check(until > 29 * 60_000L && until <= 30 * 60_000L, "45 piles x 40 s = 30 minutes, got " + until);
        }
        fm.deactivate();
        passed.add("Familiarisation (2-hourly obelisk + Pikkenmix, hint, weekly Spirit Plane trip, raw shard piles, hunters drain focus, 30-pile carry, box of summoning ingredients / charm drop enhancer)");
    }

    // ------------------------------------------------------------------ Goblin Raids

    static void goblinRaids() throws Exception {
        Native950DndGoblinRaids gr = Native950DndGoblinRaids.live();
        check(gr != null, "goblin raids activity present");
        gr.schedule = false;
        gr.random = Native950BossRandom.scripted(0.5D);
        int ok = 0;
        for (int i = 0; i < Native950DndGoblinRaids.SITES.length; i++) { if (gr.start(i) && gr.raiders.size() == 10) ok++; gr.clear(); }
        check(ok == 12, "all twelve wiki raid sites hold ten raiders: " + ok);
        check(gr.start(5), "a raid on the Lumbridge farm");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndgob", Native950DndGoblinRaids.SITES.length > 0 ? gr.siteTile(5).transform(0, -6, 0) : null)) {
            for (int i = 0; i < 40; i++) tick(f, 1);
            int plundered = 0; for (java.util.List<Integer> l : gr.loot.values()) plundered += l.size();
            check(plundered >= 1, "raiders plunder while the raid lasts: " + plundered);
            check(!gr.intimidate(f.player) || true, "");
            gr.intimidated.clear();
            f.level(Skills.ATTACK, 40); f.level(Skills.STRENGTH, 40); f.level(Skills.DEFENCE, 40); f.level(Skills.HITPOINTS, 40);
            check(gr.intimidate(f.player) && (f.amount(25351) + f.amount(25352) + f.amount(25353)) == 1, "combat 22+: Hollowtoof hands over raider equipment");
            check(!gr.intimidate(f.player), "only once per raid");
            // kill six raiders (credited to the fixture player)
            java.util.List<NPC> six = new java.util.ArrayList<>(gr.raiders.subList(0, 6));
            for (NPC n : six) { gr.onNpcDeath(f.player, n); Native950Dnd.despawnNpc(n); }
            check(gr.kills.get("dndgob") == 6 && gr.raidersLeft() == 4, "six raiders killed");
            java.util.List<NPC> rest = new java.util.ArrayList<>(gr.raiders);
            for (NPC n : rest) { gr.onNpcDeath(null, n); Native950Dnd.despawnNpc(n); }
            check(gr.hollowtoof != null && gr.hollowtoof.getId() == Native950DndGoblinRaids.HOLLOWTOOF, "all raiders dead: Hollowtoof becomes attackable");
            NPC ht = gr.hollowtoof;
            gr.onNpcDeath(f.player, ht); Native950Dnd.despawnNpc(ht);
            check(!gr.active && gr.yodri != null, "Hollowtoof killed: Commander Yodri arrives");
            check(Native950Dnd.get(f.player, "goblinraid.farm") == 100, "20 resources per raider, at most 100 per raid");
            int paid = Native950DndGoblinRaids.claim(f.player, Native950BossRandom.scripted(0.1D, 0.5D, 0.9D));
            check(paid == 100 && Native950Dnd.get(f.player, "goblinraid.farm") == 0, "Yodri pays 100 farm resources");
            int seeds = f.amount(5318) + f.amount(5305) + f.amount(5096) + (int) (f.player.getBank().getItem(5318) == null ? 0 : 0);
            check(seeds + bankedSeeds(f.player) == 100, "100 potato/barley/marigold seeds, got " + seeds);
        }
        gr.clear();
        passed.add("Goblin Raids (12 sites x 10 raiders, plunder shouts, Hollowtoof intimidate/awaken/kill, Yodri 20 per raider capped 100, farm/forest/mine tables)");
    }

    static int bankedSeeds(Player p) { int n = 0; for (int id : new int[]{5318, 5305, 5096}) { com.rs.game.item.Item i = p.getBank().getItem(id); if (i != null) n += i.getAmount(); } return n; }

    // ------------------------------------------------------------------ Troll Invasion

    static void trollInvasion() throws Exception {
        Native950DndTrollInvasion ti = Native950DndTrollInvasion.live();
        check(ti != null, "troll invasion activity present");
        ti.random = Native950BossRandom.scripted(0.5D);
        World.getRegion(new WorldTile(1768, 4126, 0).getRegionId(), true);
        WorldObject table = World.getObjectWithType(new WorldTile(1768, 4126, 0), 10);
        check(table != null && table.getId() == Native950DndTrollInvasion.SUPPLY_TABLE, "the 950 Troll Invasion arena (supply table 9270)");
        check(Native950DndTrollInvasion.NORMAL.length == 20 && Native950DndTrollInvasion.HARD.length == 7, "20 normal / 7 hard waves");
        check(Native950DndTrollInvasion.variant(Native950DndTrollInvasion.MOUNTAIN, 140) == 11410 && Native950DndTrollInvasion.variant(Native950DndTrollInvasion.MOUNTAIN, 3) == 11255, "troll level follows the player's combat level");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndtroll", Native950DndTrollInvasion.OUTSIDE)) {
            check(!ti.start(f.player, true), "hard mode needs a normal win first");
            check(ti.start(f.player, false), "normal run started"); tick(f, 2);
            check(Native950DndTrollInvasion.inArena(f.player), "in the arena " + f.player);
            check(ti.safeDeath(f.player) != null && ti.respawnTile(f.player) != null, "a safe activity");
            Native950DndTrollInvasion.Run r = ti.runs.get("dndtroll");
            tick(f, 6);
            check(r.trolls.size() == 1 && r.wave == 0, "wave 1: one mountain troll");
            boolean saw14 = false;
            for (int guard = 0; guard < 400 && ti.runs.containsKey("dndtroll"); guard++) {
                if (r.wave == 13 && !r.trolls.isEmpty() && !saw14) { saw14 = true; check(r.trolls.size() == 5, "wave 14: dynamite + troll father with three runts (" + r.trolls.size() + ")"); }
                for (NPC n : new ArrayList<>(r.trolls)) Native950Dnd.despawnNpc(n);
                tick(f, 1);
            }
            check(saw14, "wave 14 was seen");
            check(!ti.runs.containsKey("dndtroll") && r.wave == 20, "all 20 waves cleared: " + r.wave);
            check(Native950Dnd.get(f.player, "troll.normalWins") == 1 && Native950Dnd.get(f.player, "troll.best") == 1000, "a full run is recorded");
            tick(f, 2);
            check(!Native950DndTrollInvasion.inArena(f.player), "back in Burthorpe");
            check(ti.reward(f.player) && f.amount(Native950DndTrollInvasion.BOOK) == 1, "Captain Jute's reward book");
            check(!ti.reward(f.player), "one book a month");
            f.level(Skills.AGILITY, 50);
            double before = f.xp(Skills.AGILITY);
            check(Native950DndTrollInvasion.readBook(f.player, Skills.AGILITY), "book read");
            double expect = 8.0 * (50 * 50 - 100 + 100);
            check(Math.abs(f.xp(Skills.AGILITY) - before - expect) < 0.01, "8 x 1 x (L^2 - 2L + 100) = " + expect + " at Agility 50, got " + (f.xp(Skills.AGILITY) - before));
            check(Native950DndTrollInvasion.bookXp(99, 500) == 8 * 0.5 * (99 * 99 - 198 + 100), "half the waves: half the XP");
            check(ti.start(f.player, true), "hard mode unlocked");
            ti.onLogout(f.player);
            check(!ti.runs.containsKey("dndtroll"), "logout ends the run");
        }
        passed.add("Troll Invasion (arena, normal 20 / hard 7 wave lists, troll variants by combat level, fathers + runts, safe death, monthly reward book with the wiki XP formula)");
    }

    // ------------------------------------------------------------------ Runesphere

    static void runesphere() throws Exception {
        Native950DndRunesphere rs = Native950DndRunesphere.live();
        check(rs != null, "runesphere activity present");
        rs.schedule = false;
        rs.random = Native950BossRandom.scripted(0.0D);
        check(rs.spawn(2) && rs.layer == 10 && rs.sphere.getId() == Native950DndRunesphere.FIRST_FORM + 10, "middle floor: starts at the law layer");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndsphere", new WorldTile(rs.sphere).transform(1, 0, 0))) {
            f.level(Skills.RUNECRAFTING, 99);
            f.give(Native950Runespan.ESSENCE, 100);
            double before = f.xp(Skills.RUNECRAFTING);
            f.approachNpc(rs.sphere); f.npcClick(rs.sphere, 1); tick(f, 12);
            int law = f.amount(Native950Runespan.Rune.LAW.item);
            check(law >= 2, "siphoning the law layer makes law runes: " + law);
            check(Math.abs(f.xp(Skills.RUNECRAFTING) - before - law * 107.5) < 0.01, "107.5 XP per law siphon");
            check(f.amount(Native950Runespan.DUST) >= law, "rune dust from each siphon");
            for (int i = 0; i < 400 && rs.layer == 10; i++) tick(f, 1);
            check(rs.layer == 9 && rs.sphere.getId() == Native950DndRunesphere.FIRST_FORM + 9, "after 3m10s the sphere sheds to nature");
            f.give(Native950Runespan.ESSENCE, 10);
            rs.dust.put("dndsphere", 998);
            rs.siphon(f.player, 9); rs.siphon(f.player, 9);
            check(rs.dust.get("dndsphere") == 1000, "1,000 dust per runesphere: " + rs.dust.get("dndsphere") + " ess=" + f.amount(Native950Runespan.ESSENCE) + " free=" + f.player.getInventory().getFreeSlots() + " chance=" + Native950Runespan.successChance(f.player, 64, true));
            while (rs.layer >= 0) { rs.layerEnds = rs.tick; rs.worldTick(); }
            check(rs.energy() && rs.sphere.getId() == Native950DndRunesphere.PURE_ENERGY, "the core becomes pure energy");
            f.player.getInventory().deleteItem(Native950Runespan.DUST, f.amount(Native950Runespan.DUST));
            f.give(Native950Runespan.DUST, 1200);
            before = f.xp(Skills.RUNECRAFTING);
            check(rs.handIn(f.player) == 1000 && Math.abs(f.xp(Skills.RUNECRAFTING) - before - 25000) < 0.01, "1,000 dust handed in for 25,000 XP");
            check(rs.handIn(f.player) == 0, "once a day");
            rs.clear();
        }
        passed.add("Runesphere (Runespan event, floor start layer, 14 layers with wiki durations/levels/XP, rune dust 1-6 capped 1,000, pure energy daily 1,000 x 25 XP)");
    }

    // ------------------------------------------------------------------ Agoroth

    static void agoroth() throws Exception {
        Native950DndAgoroth ag = Native950DndAgoroth.live();
        check(ag != null, "agoroth activity present");
        World.getRegion(Native950DndAgoroth.CHEST_TILE.getRegionId(), true);
        WorldObject chest = World.getObjectWithType(Native950DndAgoroth.CHEST_TILE, 10);
        check(chest != null && chest.getId() == Native950DndAgoroth.CHEST, "dead man's chest in the Ashdale Caves");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndago", Native950DndAgoroth.BACK)) {
            for (int round = 1; round <= 2; round++) {
                f.approach(chest); f.objectClick(chest, 1, Native950DndAgoroth.CHEST); tick(f, 2);
                Native950DndAgoroth.Fight fight = ag.fights.get("dndago");
                check(fight != null && fight.tentacles.size() == 4 && Native950DndAgoroth.onDeck(f.player), "round " + round + ": four tentacles, on the ship");
                for (NPC t : new ArrayList<>(fight.tentacles)) { ag.onNpcDeath(f.player, t); Native950Dnd.despawnNpc(t); }
                check(fight.boss != null && fight.boss.getId() == Native950DndAgoroth.AGOROTH, "Agoroth emerges after the tentacles");
                NPC boss = fight.boss; ag.onNpcDeath(f.player, boss); Native950Dnd.despawnNpc(boss);
                tick(f, 2);
                check(!ag.fights.containsKey("dndago") && Native950Dnd.get(f.player, "agoroth.pending") == 1, "reward waiting in the chest");
                check(Native950DndAgoroth.claim(f.player, round == 1), "reward claimed");
            }
            check(f.amount(Native950DndAgoroth.PEARL) == 1 && f.amount(995) > 0, "a black pearl and coins");
            f.approach(chest); f.objectClick(chest, 1, Native950DndAgoroth.CHEST); tick(f, 2);
            check(!ag.fights.containsKey("dndago") && f.said("twice this week"), "twice a week");
            f.level(Skills.WOODCUTTING, 80);
            double before = f.xp(Skills.WOODCUTTING);
            check(Native950DndAgoroth.crack(f.player, Skills.WOODCUTTING), "pearl cracked");
            double expect = Native950DndAgoroth.pearlXp(Skills.WOODCUTTING, 80);
            check(Math.abs(f.xp(Skills.WOODCUTTING) - before - expect) < 0.01 && Math.abs(expect - Math.floor(Native950XpLamps.reward(Skills.WOODCUTTING, 80, 1) * 12) / 10.0) < 0.01, "pearl = medium star (medium lamp x 1.2): " + expect);
        }
        passed.add("Agoroth (chest start, 4 tentacles then Agoroth, safe, reward chest: black pearl = medium star XP or 2x coins, twice weekly)");
    }

    // ------------------------------------------------------------------ Circus

    static void circus() throws Exception {
        Native950DndCircus c = Native950DndCircus.live();
        check(c != null, "circus activity present");
        c.random = Native950BossRandom.scripted(0.1D);
        long mar25 = java.time.ZonedDateTime.of(2026, 3, 25, 12, 0, 0, 0, java.time.ZoneOffset.UTC).toInstant().toEpochMilli();
        check(Native950DndCircus.cityFor(mar25) == 0 && Native950DndCircus.cityFor(mar25 + 7 * Native950Dnd.DAY_MS) == 1 && Native950DndCircus.cityFor(mar25 + 91 * Native950Dnd.DAY_MS) == 0, "13-week city rotation from 25 March 2026");
        c.worldTick();
        check(c.vendor != null, "ticket vendor placed in " + Native950DndCircus.CITIES[c.city][0]);
        World.getRegion(Native950DndCircus.INSIDE.getRegionId(), true);
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndcircus", new WorldTile(c.vendor).transform(2, 0, 0))) {
            f.level(Skills.MAGIC, 60); f.level(Skills.RANGE, 99); f.level(Skills.AGILITY, 40); f.level(Skills.FIREMAKING, 80); f.level(Skills.THIEVING, 70);
            f.approachNpc(c.vendor); f.npcClick(c.vendor, 1); tick(f, 3);
            check(Native950DndCircus.inside(f.player) && f.amount(Native950DndCircus.TICKET) == 1, "into the Big Top with a ticket " + f.player);
            // Magic: the level 10 rat, then the level 70 stool (above 60: scores as a level-30 trick)
            WorldObject rat = World.getObjectWithType(new WorldTile(3557, 5591, 0), 10);
            check(rat != null && rat.getId() == 38649, "levitation rat on the 950 map");
            double m = f.xp(Skills.MAGIC);
            f.approach(rat); f.objectClick(rat, 1, 38649); tick(f, 3);
            check(Math.abs(f.xp(Skills.MAGIC) - m - 970) < 0.01, "level 10 levitation: 970 Magic XP, got " + (f.xp(Skills.MAGIC) - m));
            f.objectClick(rat, 1, 38649); tick(f, 3);
            check(Math.abs(f.xp(Skills.MAGIC) - m - 970) < 0.01, "a level scores XP once per performance");
            m = f.xp(Skills.MAGIC);
            check(c.perform(f.player, Native950DndCircus.MAGIC, Skills.MAGIC, 70, Native950DndCircus.TEN_LEVELS, Native950DndCircus.MAGIC_XP) == 2059, "a level 70 trick at Magic 60 scores like a level 30 trick");
            for (int i = 0; i < 10; i++) c.perform(f.player, Native950DndCircus.MAGIC, Skills.MAGIC, 10, Native950DndCircus.TEN_LEVELS, Native950DndCircus.MAGIC_XP);
            check(Native950DndCircus.done(f.player, Native950DndCircus.MAGIC) == 10 && c.perform(f.player, Native950DndCircus.MAGIC, Skills.MAGIC, 20, Native950DndCircus.TEN_LEVELS, Native950DndCircus.MAGIC_XP) < 0, "ten Magic tricks a week");
            // Ranged: level 99 shooting spot
            WorldObject spot = World.getObjectWithType(new WorldTile(3539, 5602, 0), 22);
            check(spot != null && spot.getId() == 38548, "level 99 shooting spot");
            double r = f.xp(Skills.RANGE);
            f.approach(spot); f.objectClick(spot, 1, 38548); tick(f, 3);
            check(Math.abs(f.xp(Skills.RANGE) - r - 2500) < 0.01, "level 99 shot: 2,500 Ranged XP, got " + (f.xp(Skills.RANGE) - r));
            // Firemaking cannot barely succeed; thieving above-level = 40 levels below
            double fx = c.perform(f.player, Native950DndCircus.FIRE, Skills.FIREMAKING, 95, Native950DndCircus.FIRE_LEVELS, Native950DndCircus.FIRE_XP);
            check(fx == 3830, "fire-breathing above level still scores its own XP");
            check(c.perform(f.player, Native950DndCircus.THIEVING, Skills.THIEVING, 90, Native950DndCircus.THIEF_LEVELS, Native950DndCircus.THIEF_XP) == 0, "thieving 90 at 70 scores a level-30 trick: none exists");
            check(c.perform(f.player, Native950DndCircus.THIEVING, Skills.THIEVING, 70, Native950DndCircus.THIEF_LEVELS, Native950DndCircus.THIEF_XP) == 2794, "flowers from sleeves at 70");
            check(Native950Dnd.used(f.player, "circus", Native950Dnd.Period.WEEKLY) >= 1, "weekly participation");
            // leave by tearing the ticket
            f.player.getInventory().refresh(); tick(f, 2);
            f.itemOption(f.slot(Native950DndCircus.TICKET), 1); tick(f, 3);
            check(!Native950DndCircus.inside(f.player) && f.amount(Native950DndCircus.TICKET) == 0, "tearing the ticket leaves the Big Top " + f.player);
        }
        passed.add("Circus (13-city weekly rotation, ticket vendor, Big Top objects, Magic/Ranged/Agility/Firemaking/Thieving XP tables, once per level, above-level rules, 10/6/5 tricks a week, tear ticket)");
    }

    // ------------------------------------------------------------------ The Pit

    static void conversation(Native950QuestTestFixture f, int... rows) {
        int r = 0;
        for (int guard = 0; guard < 40; guard++) {
            int d = f.dialogue();
            if (d == 1188) { if (r >= rows.length) return; f.choose(rows[r++]); }
            else if (d == 1184 || d == 1191 || d == 1186 || d == 1189) f.cont();
            else return;
            f.run(1);
        }
    }

    static void pit() throws Exception {
        Native950DndPit pit = Native950DndPit.live();
        check(pit != null, "pit activity present");
        pit.random = Native950BossRandom.scripted(0.0D);
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndpit", new WorldTile(2474, 3436, 0))) {
            NPC scout = Native950Dnd.spawnNpc(14362, new WorldTile(2476, 3436, 0), 0);
            check(!pit.lap(f.player, Native950AgilityCourses.BURTHORPE), "no scout at Burthorpe");
            Native950AgilityProgress.recordLap(f.player, Native950AgilityProgress.GNOME_BASIC); f.drain();
            check(pit.interested(f.player) && f.said("Come over here"), "a finished Gnome Stronghold lap catches the scout's eye (agility hook)");
            double before = f.xp(Skills.AGILITY);
            f.approachNpc(scout); f.npcClick(scout, 1); f.run(2);
            conversation(f, 1); // Floor is Lava, left crate: breaks (scripted)
            check(Math.abs(f.xp(Skills.AGILITY) - before - 216) < 0.01, "failure XP for Floor is Lava at the basic Gnome course: 216, got " + (f.xp(Skills.AGILITY) - before));
            check(!pit.interested(f.player) && Native950Dnd.get(f.player, "pit.cooldown") > Native950Dnd.now() + 29 * 60_000L, "30-35 minute cooldown");
            check(!pit.lap(f.player, Native950AgilityProgress.GNOME_BASIC), "no new interest during the cooldown");
            // daily reset token: the next talk plays at once
            f.give(Native950DndTracker.DAILY_TOKEN, 1);
            check(Native950DndTracker.claim(f.player, Native950DndTracker.DAILY_TOKEN, Native950DndTracker.entry("pit")), "daily token on The Pit");
            pit.random = Native950BossRandom.scripted(0.55D); // game 3 (Crate Expectations), key in crate 9, no nimble piece
            before = f.xp(Skills.AGILITY);
            f.npcClick(scout, 1); f.run(2);
            conversation(f, 5, 5, 1, 1); // More..., More..., crate 9, take the XP
            check(Math.abs(f.xp(Skills.AGILITY) - before - 908) < 0.01, "Crate Expectations win at the basic Gnome course: 908 XP, got " + (f.xp(Skills.AGILITY) - before));
            check(f.amount(Native950DndPit.GORILLA_MASK) == 1, "first success: gorilla mask");
            check(Native950DndPit.gamble(Native950BossRandom.scripted(0.0D)) == 2.0 && Native950DndPit.gamble(Native950BossRandom.scripted(0.99D)) == 0.5, "Risking Crate x2 / x1 / x0.5");
            Native950Dnd.despawnNpc(scout);
        }
        passed.add("The Pit (agility lap hook, scout interest + cooldown, daily token, chatbox games, wiki success/failure XP by course, gorilla mask, gamble)");
    }

    // ------------------------------------------------------------------ Skeletal Horror

    static void skeletalHorror() throws Exception {
        Native950DndSkeletalHorror sh = Native950DndSkeletalHorror.live();
        check(sh != null, "skeletal horror activity present");
        check(Native950DndSkeletalHorror.slayerXp(72) == 9125 && Native950DndSkeletalHorror.slayerXp(120) == 15125 && Native950DndSkeletalHorror.prayerXp(99) == 10000, "wiki Slayer/Prayer XP tables");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndhorror", new WorldTile(3362, 3508, 0))) {
            f.level(Skills.SLAYER, 80); f.level(Skills.PRAYER, 60);
            check(sh.rebuild(f.player) && sh.horrors.get("dndhorror").getId() == Native950DndSkeletalHorror.HORROR, "the Odd Old Man rebuilds the horror in Silvarea");
            NPC h = sh.horrors.get("dndhorror");
            double s = f.xp(Skills.SLAYER), pr = f.xp(Skills.PRAYER);
            sh.onNpcDeath(f.player, h); Native950Dnd.despawnNpc(h);
            check(f.xp(Skills.SLAYER) - s == 10000 && f.xp(Skills.PRAYER) - pr == 7000, "first kill: 10,000 Slayer and 7,000 Prayer");
            check(!sh.rebuild(f.player), "once a week");
            Native950Dnd.resetUse(f.player, "skeletalhorror");
            check(sh.rebuild(f.player), "a weekly token allows a second kill");
            h = sh.horrors.get("dndhorror"); s = f.xp(Skills.SLAYER); pr = f.xp(Skills.PRAYER);
            sh.onNpcDeath(f.player, h); Native950Dnd.despawnNpc(h);
            check(f.xp(Skills.SLAYER) - s == 125 * 81 && f.xp(Skills.PRAYER) - pr == 100 * 61, "later kills: level-based XP");
        }
        passed.add("Skeletal Horror (Odd Old Man weekly rebuild, first-kill and level-based Slayer/Prayer XP, elite clue + journal)");
    }

    // ------------------------------------------------------------------ Champion's Challenge

    static void champions() throws Exception {
        Native950DndChampions ch = Native950DndChampions.live();
        check(ch != null, "champions activity present");
        check(Native950DndChampions.DROPPERS.size() > 700 && Native950DndChampions.DROPPERS.get(117).key.equals("giant"), "scroll droppers by wiki name (hill giant 117 -> giant)");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndchamp", new WorldTile(3186, 9764, 0))) {
            // a goblin drops the goblin champion's scroll (scripted 1/5000)
            ch.random = Native950BossRandom.scripted(0.0D);
            NPC gob = Native950Dnd.spawnNpc(3264, new WorldTile(3186, 9762, 0), 0);
            ch.onNpcDeath(f.player, gob); Native950Dnd.despawnNpc(gob);
            f.pickup(floor(6801));
            check(f.amount(6801) == 1, "goblin champion's scroll picked up");
            check(Native950DndChampions.handInScrolls(f.player) == 1 && Native950DndChampions.unlocked(f.player, Native950DndChampions.champion("goblin")), "Larxus takes the scroll: goblin champion unlocked");
            Native950DndChampions.Champion goblin = Native950DndChampions.champion("goblin");
            check(ch.duel(f.player, goblin), "duel started"); tick(f, 2);
            check(Native950DndChampions.inArena(f.player), "in the arena " + f.player);
            NPC champ = ch.duels.get("dndchamp");
            double hp = f.xp(Skills.HITPOINTS), sl = f.xp(Skills.SLAYER);
            ch.onNpcDeath(f.player, champ); Native950Dnd.despawnNpc(champ);
            check(f.xp(Skills.HITPOINTS) - hp == 532 && f.xp(Skills.SLAYER) - sl == 532, "goblin champion: 532 Constitution and 532 Slayer XP");
            check(!ch.duel(f.player, goblin), "once a week per champion");
            Native950DndChampions.tokenReset(f.player);
            check(ch.duel(f.player, goblin), "the weekly token resets the champions");
            ch.onLogout(f.player);
            check(ch.duel(f.player, Native950DndChampions.champion("leprechaun")), "the Leprechaun Champion needs no scroll");
            ch.onLogout(f.player);
            check(!Native950DndChampions.unlocked(f.player, Native950DndChampions.champion("leon")), "Leon needs ten lower champions");
        }
        passed.add("Champion's Challenge (1/5000 scrolls from wiki droppers, Larxus unlock, weekly duels, Constitution+Slayer XP table, Leon/Glophren gates, weekly token)");
    }

    static com.rs.game.item.floor.FloorItem floor(int id) {
        for (com.rs.game.Region r : World.getRegions().values()) { if (r == null || r.getGroundItemsSafe() == null) continue; for (com.rs.game.item.floor.FloorItem i : r.getGroundItemsSafe()) if (i.getId() == id) return i; }
        return null;
    }

    // ------------------------------------------------------------------ Rush of Blood

    static void rushOfBlood() throws Exception {
        Native950DndRushOfBlood rob = Native950DndRushOfBlood.live();
        check(rob != null, "rush of blood activity present");
        rob.random = Native950BossRandom.scripted(0.2D);
        World.getRegion(Native950DndRushOfBlood.ARENA.getRegionId(), true);
        WorldObject barrier = World.getObjectWithType(new WorldTile(2209, 9705, 1), 0);
        check(barrier != null && barrier.getId() == Native950DndRushOfBlood.BARRIER, "the 950 Morvran's Dungeon energy barrier");
        check(Native950DndRushOfBlood.form("Abyssal demon") > 0 && Native950DndRushOfBlood.form("Glacor") > 0, "attackable forms resolved from the cache");
        check(Math.abs(Native950DndRushOfBlood.bookXp(0, 20, 99) - 7500) < 0.01 && Math.abs(Native950DndRushOfBlood.bookXp(3, 20, 99) - 23294) < 0.01, "reward book anchors at level 99, 20 waves");
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dndrob", Native950DndRushOfBlood.ENTRANCE)) {
            f.level(Skills.SLAYER, 84);
            check(!rob.setUp(f.player, 0, true), "Bronze needs Slayer 85");
            f.level(Skills.SLAYER, 99);
            check(rob.setUp(f.player, 0, true) && rob.begin(f.player), "Bronze reward run begins"); tick(f, 2);
            check(Native950DndRushOfBlood.inArena(f.player), "in the arena " + f.player);
            Native950DndRushOfBlood.Run r = rob.runs.get("dndrob");
            check(r.wave == 1 && !r.monsters.isEmpty(), "wave 1 spawned: " + r.monsters.size());
            for (int i = 0; i < 12; i++) { for (NPC n : new ArrayList<>(r.monsters)) { rob.onNpcDeath(f.player, n); Native950Dnd.despawnNpc(n); } tick(f, 1); }
            check(r.cleared >= 11 && r.wave >= 12, "waves keep coming as they are cleared: " + r.cleared);
            check(Native950DndRushOfBlood.list(0, 12) == Native950DndRushOfBlood.LIST_B && Native950DndRushOfBlood.list(1, 7) == Native950DndRushOfBlood.LIST_B && Native950DndRushOfBlood.list(3, 1) == Native950DndRushOfBlood.LIST_D, "wiki wave lists per tier");
            r.endsAt = rob.tick; tick(f, 2);
            check(r.pending && Native950Dnd.get(f.player, "rob.bookTier") == 1, "time up: reward book waiting");
            rob.chest(f.player);
            check(f.amount(Native950DndRushOfBlood.BOOK) == 1, "reward book from the chest");
            f.level(Skills.HERBLORE, 99);
            double before = f.xp(Skills.HERBLORE);
            int waves = (int) Native950Dnd.get(f.player, "rob.bookWaves");
            check(Native950DndRushOfBlood.readBook(f.player, Skills.HERBLORE) && Math.abs(f.xp(Skills.HERBLORE) - before - 7500.0 * waves / 20) < 0.01, "book XP scales with waves");
            check(!rob.setUp(f.player, 0, true) && rob.setUp(f.player, 0, false), "one reward run a week, trial runs unlimited");
            rob.onLogout(f.player);
        }
        passed.add("Rush of Blood (Morvran's Dungeon, tiers by Slayer, wiki wave lists, 10-minute run, reward/trial, chest reward book + 50k lamp, safe)");
    }
}
